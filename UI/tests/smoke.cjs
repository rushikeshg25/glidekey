const { chromium } = require("playwright");
const assert = require("node:assert/strict");
const path = require("node:path");
const { pathToFileURL } = require("node:url");

async function check(browser, width, height) {
  const page = await browser.newPage({
    viewport: { width, height },
    hasTouch: true,
    isMobile: width < 600 || height < 500,
    reducedMotion: width === 320 ? "reduce" : "no-preference",
  });
  page.setDefaultTimeout(3000);
  const errors = [];
  page.on("pageerror", (e) => errors.push(String(e)));
  page.on("request", (req) => {
    if (/^https?:/.test(req.url())) errors.push(req.url());
  });
  await page.goto(pathToFileURL(path.resolve(__dirname, "../index.html")).href);
  await page.evaluate(() => document.fonts.ready);
  assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth));
  if (width === 390) {
    const buttons = await page.locator(".clicks").boundingBox();
    assert.ok(buttons.y + buttons.height <= height, "mouse buttons fit on initial screen");
  }
  for (const button of await page.locator(".dock button").all()) {
    await button.click({ trial: true });
  }
  await page.click("#setup");
  assert.ok(await page.isVisible("dialog"));
  await page.keyboard.press("Escape");
  assert.ok(!(await page.isVisible("dialog")));
  await page.locator(".demo").evaluate((el) => el.scrollIntoView({ block: "center" }));
  const pad = page.locator("#pad");
  const cursor = page.locator("#cursor");
  const p = await pad.boundingBox();
  const cx = p.x + p.width / 2,
    cy = p.y + p.height / 2;
  const initial = await cursor.boundingBox();
  await page.mouse.move(cx, cy);
  await page.mouse.down();
  await page.mouse.move(cx + 20, cy - 20, { steps: 4 });
  await page.mouse.up();
  const after = await cursor.boundingBox();
  assert.ok(after.x > initial.x && after.y < initial.y, "swipe");
  await pad.press("ArrowLeft");
  assert.ok((await cursor.boundingBox()).x < after.x);
  await page.click("#reset");
  await page.locator(".demo").evaluate((el) => el.scrollIntoView({ block: "center" }));
  // Drag to the clock using the actual pad and screen sizes at this viewport.
  const coords = await page.evaluate(() => {
    const rect = (sel) => document.querySelector(sel).getBoundingClientRect();
    const p = rect("#pad"),
      icon = rect(".dock [data-app=clock]"),
      screen = rect(".screen"),
      tip = rect("#cursor");
    const x = p.x + p.width / 2,
      y = p.y + p.height * 0.25;
    return [
      x,
      y,
      x +
        ((icon.x + icon.width / 2 - tip.x) / screen.width) * document.querySelector("#pad").clientWidth,
      y +
        ((icon.y + icon.height / 2 - tip.y) / screen.height) *
          document.querySelector("#pad").clientHeight,
    ];
  });
  const session = await page.context().newCDPSession(page);
  for (const [type, points] of [
    ["touchStart", coords],
    ["touchMove", coords.slice(2)],
    ["touchEnd", []],
  ]) {
    await session.send("Input.dispatchTouchEvent", {
      type,
      touchPoints: points.length ? [{ x: points[0], y: points[1] }] : [],
    });
  }
  await page.waitForSelector(".dock [data-app=clock].target");
  assert.ok(!(await page.isVisible("#clock")), "drag must not click");
  await pad.tap();
  assert.ok(await page.isVisible("#clock"), "tap clock");
  await page.click("#left");
  assert.ok(!(await page.isVisible("#clock")));
  await page.click("#right");
  await page.click("#menu [data-app=photos]");
  assert.equal(await page.getAttribute(".screen", "data-wallpaper"), "1");
  await page.click("#keyboard");
  if (width === 390) {
    await page.setViewportSize({ width, height: 390 });
    await page.waitForFunction(() => {
      const note = document.querySelector("#notes").getBoundingClientRect();
      const input = document.querySelector("#draft").getBoundingClientRect();
      return note.top >= 0 && input.bottom <= visualViewport.height;
    });
    await page.setViewportSize({ width, height });
  }
  await page.fill("#draft", "GlideKey <b> 🚀");
  await page.click("#erase");
  assert.equal(await page.textContent("#notes"), "GlideKey <b> ");
  await page.click("#enter");
  await page.click("[data-insert='Hello!']");
  assert.equal(await page.textContent("#notes"), "GlideKey <b> \nHello!");
  await page.fill("#draft", "Hello, world!");
  assert.ok(!(await cursor.isVisible()), "typing keeps the note unobstructed");
  await page.addScriptTag({ path: require.resolve("axe-core/axe.min.js") });
  const violations = await page.evaluate(async () =>
    (await axe.run(document)).violations.map((v) => [v.id, v.nodes.map((n) => n.target)]),
  );
  assert.deepEqual(violations, [], "Keyboard mode accessibility");
  await page.click("#reset");
  assert.ok(await pad.isVisible());
  assert.ok(await cursor.isVisible());
  await pad.focus();
  for (let i = 0; i < 14; i++) await pad.press("ArrowLeft");
  const edge = await cursor.boundingBox();
  const phone = await page.locator(".phone").boundingBox();
  assert.ok(edge.y < phone.y || edge.x + 1 >= phone.x + phone.width, "phone covers cursor");
  const issues = await page.evaluate(async () => (await axe.run(document)).violations.map((v) => v.id));
  assert.deepEqual(issues, [], "Trackpad mode accessibility");
  assert.equal(await page.inputValue("#draft"), "");
  assert.equal(await page.getAttribute(".screen", "data-wallpaper"), "0");
  assert.deepEqual(errors, []);
  console.log("PASS", width, height);
  await page.close();
}

(async () => {
  const browser = await chromium.launch({ executablePath: process.env.CHROME_BIN });
  try {
    const sizes = [[320, 568], [390, 844], [412, 915], [640, 800], [768, 1024],
      [844, 390], [901, 720], [1024, 768], [1440, 900]];
    for (const [width, height] of sizes) await check(browser, width, height);
  } finally {
    await browser.close();
  }
})();
