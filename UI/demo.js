"use strict";

const $ = selector => document.querySelector(selector);
const desktop = $(".screen");
const cursor = $("#cursor");
const pad = $("#pad");
const phone = $(".phone");
const contact = $(".contact");
const popup = $(".popup");
const draft = $("#draft");
const notes = $("#notes");
const placeholder = notes.textContent;
let x, y, gesture, target;
let wallpaper = 0;

function move(nextX, nextY) {
  // Leave the cursor tip in view where the handset overlaps the TV.
  const screen = desktop.getBoundingClientRect();
  const handset = phone.getBoundingClientRect();
  y = Math.max(0, Math.min(93, nextY));
  const overlaps = screen.top + screen.height * y / 100 >= handset.top;
  const minX = overlaps ? (handset.right - screen.left) * 100 / screen.width : 0;
  x = Math.max(minX, Math.min(96, nextX));
  cursor.style.left = x + "%";
  cursor.style.top = y + "%";

  // Use the virtual pointer's tip, independent of the physical mouse location.
  const tipX = screen.left + screen.width * x / 100;
  const tipY = screen.top + screen.height * y / 100;
  target?.classList.remove("target");
  target = Array.from(desktop.querySelectorAll("button")).find(button => {
    const box = button.getBoundingClientRect();
    return box.width && tipX >= box.left && tipX <= box.right && tipY >= box.top && tipY <= box.bottom;
  });
  if (!cursor.hidden) target?.classList.add("target");
}

function show(app) {
  popup.hidden = !app;
  for (const panel of popup.querySelectorAll(":scope > div")) {
    panel.hidden = panel.id !== app;
  }
  move(x, y);
}

function reset() {
  draft.value = "";
  notes.textContent = placeholder;
  wallpaper = 0;
  desktop.dataset.wallpaper = "0";
  x = 48;
  y = 43;
  typing(false);
  show(null);
}

function updateClock() {
  const now = new Date();
  const time = now.toLocaleTimeString([], {hour: "2-digit", minute: "2-digit", hour12: false});
  $(".status time").textContent = time;
  $("#clock strong").textContent = time;
  $("#clock span").textContent = now.toLocaleDateString([], {
    weekday: "long", month: "short", day: "numeric"
  });
}

desktop.addEventListener("click", event => {
  const app = event.target.closest("button")?.dataset.app;
  if (app === "photos") {
    wallpaper = (wallpaper + 1) % 3;
    desktop.dataset.wallpaper = wallpaper;
    show(null);
  } else if (app === "reset") {
    reset();
  } else {
    show(app && $("#" + app).hidden ? app : null);
  }
});

function clickAtPointer() {
  move(x, y);
  if (!matchMedia("(prefers-reduced-motion: reduce)").matches) {
    cursor.animate([{scale: 1}, {scale: .68}, {scale: 1}], {duration: 260});
    $("#pulse").animate([{scale: .3, opacity: 1}, {scale: 2.2, opacity: 0}], {duration: 450});
  }
  if (target) target.click();
  else show(null);
}

pad.addEventListener("pointerdown", event => {
  if (event.button !== 0 || gesture) return;
  pad.setPointerCapture(event.pointerId);
  gesture = {id: event.pointerId, startX: event.clientX, startY: event.clientY, x, y, moved: false};
  contact.style.left = event.offsetX + "px";
  contact.style.top = event.offsetY + "px";
});

pad.addEventListener("pointermove", event => {
  if (gesture?.id !== event.pointerId) return;
  const dx = event.clientX - gesture.startX;
  const dy = event.clientY - gesture.startY;
  if (!gesture.moved && Math.hypot(dx, dy) < 4) return;
  gesture.moved = true;
  contact.style.left = event.offsetX + "px";
  contact.style.top = event.offsetY + "px";
  move(gesture.x + dx * 100 / pad.clientWidth, gesture.y + dy * 100 / pad.clientHeight);
});

pad.addEventListener("pointerup", event => {
  if (gesture?.id === event.pointerId && !gesture.moved) clickAtPointer();
});
pad.addEventListener("lostpointercapture", event => {
  if (gesture?.id !== event.pointerId) return;
  gesture = null;
  contact.removeAttribute("style");
});

// Native keyboard and assistive technology activation have no pointer sequence.
pad.addEventListener("click", event => {
  if (!event.detail) clickAtPointer();
});
pad.addEventListener("keydown", event => {
  const delta = {ArrowUp: [0,-1], ArrowDown: [0,1], ArrowLeft: [-1,0], ArrowRight: [1,0]}[event.key];
  if (!delta) return;
  event.preventDefault();
  const step = event.shiftKey ? 1 : 4;
  move(x + delta[0] * step, y + delta[1] * step);
});
$("#left").addEventListener("click", clickAtPointer);
$("#right").addEventListener("click", () => show($("#menu").hidden ? "menu" : null));

function typing(enabled) {
  $("#keyboard").setAttribute("aria-pressed", String(enabled));
  $("#mouse").setAttribute("aria-pressed", String(!enabled));
  pad.hidden = $(".clicks").hidden = enabled;
  $(".typing").hidden = !enabled;
  cursor.hidden = enabled;
  $(".hint span").textContent = enabled ? "Type on the TV!" : "Try the trackpad!";
  if (enabled) {
    mirror();
    draft.focus({preventScroll: true});
  } else {
    move(x, y);
  }
}

function mirror() {
  notes.textContent = draft.value || "Start typing…";
  show("notes");
  notes.scrollTop = notes.scrollHeight;
}

// Mobile keyboards can shrink the visible area without resizing the page.
function keepNoteVisible() {
  if (document.activeElement !== draft || notes.hidden || popup.hidden) return;
  const viewport = window.visualViewport;
  if (viewport && viewport.scale !== 1) return;
  const top = viewport?.offsetTop ?? 0;
  const height = viewport?.height ?? innerHeight;
  const noteTop = popup.getBoundingClientRect().top - top;
  const fieldBottom = draft.getBoundingClientRect().bottom - top;
  if (noteTop < 0 || fieldBottom > height) {
    // When space is especially tight, keep the field within reach.
    window.scrollBy(0, Math.max(noteTop - 8, fieldBottom - height + 8));
  }
}

draft.addEventListener("focus", keepNoteVisible);
window.visualViewport?.addEventListener("resize", keepNoteVisible);
$("#keyboard").addEventListener("click", () => typing(true));
$("#mouse").addEventListener("click", () => typing(false));
draft.addEventListener("input", mirror);
$(".typing").addEventListener("click", event => {
  const button = event.target.closest("button");
  if (!button) return;
  let start = draft.selectionStart;
  let end = draft.selectionEnd;
  if (button.id === "clear") {
    start = 0;
    end = draft.value.length;
  } else if (button.id === "erase" && start === end && start > 0) {
    // Keep surrogate pairs together when deleting a pasted symbol.
    start -= Array.from(draft.value.slice(0, start)).pop().length;
  }
  const text = button.id === "enter" ? "\n" : button.dataset.insert || "";
  if (draft.value.length - (end - start) + text.length <= draft.maxLength) {
    draft.setRangeText(text, start, end, "end");
    mirror();
  }
  draft.focus({preventScroll: true});
});

updateClock();
setInterval(updateClock, 10000);
reset();
window.addEventListener("resize", () => move(x, y));

$("#reset").addEventListener("click", reset);
$("#setup").addEventListener("click", event => {
  event.preventDefault();
  $("dialog").showModal();
});
