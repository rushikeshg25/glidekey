# GlideKey web demo

Open [index.html](index.html) in a browser. The page works from a local folder or a static web server. It needs no build step or account.

![Desktop preview](previews/desktop.webp)

[See the mobile layout](previews/mobile.webp)

## Try the controls

- Drag on the phone’s trackpad to move the TV pointer. Tap when the clock icon lights up to open it. You can also focus the trackpad, use the arrow keys and press Enter. Hold Shift for smaller steps.
- Choose **Right** to change the wallpaper or reset the desktop.
- Switch to **Keyboard** and type a note. **Reset demo** clears it.

The phone and TV simulate a connection inside the page. The demo keeps text in memory and makes no Bluetooth requests. **Download APK** links to the Android development build on GitHub. Its version and release link are pinned in [index.html](index.html).

## Browser checks

Run these commands from the repository root with Node.js and npm. They install test tools in the ignored build directory.

```sh
npm install --prefix build/ui-tests --no-save playwright@1.66.0 axe-core@4.14.1
build/ui-tests/node_modules/.bin/playwright install chromium
NODE_PATH="$PWD/build/ui-tests/node_modules" node UI/tests/smoke.cjs
```

If you already have Chrome, set `CHROME_BIN` to the executable path and skip the Chromium download. The suite checks mouse, touch, keyboard, reset, pairing help, external requests and accessibility at nine portrait and landscape sizes. At 390 × 844 it also checks that the mouse buttons fit on the initial screen and that the TV note stays visible as the viewport shrinks.

## Assets

DM Sans and Caveat are bundled with their [DM Sans](assets/dm-sans-LICENSE.txt) and [Caveat](assets/caveat-LICENSE.txt) licenses. The mountain wallpaper was generated for the demo. The phone and TV use HTML, CSS and SVG.
