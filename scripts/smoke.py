"""Check GlideKey on an English, disposable Android 17 emulator named GlideKeyTest."""
import argparse
import build as apk_builder
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[1]
build = root / "build"
app = "dev.glidekey"


def adb(*args):
    return subprocess.check_output(["adb", "-s", serial, *args], timeout=90)


def shell(*args):
    return adb("shell", *args).decode().strip()


def find(label, *, selected=False):
    path = "/data/local/tmp/glide.xml"
    tree = None
    for _ in range(5):
        # Android can report a null root with exit code zero and leave the old dump intact.
        shell("rm", "-f", path)
        shell("uiautomator", "dump", path)
        try:
            tree = ET.fromstring(shell("cat", path))
        except (ET.ParseError, subprocess.CalledProcessError):
            time.sleep(1)
            continue
        for node in tree.iter("node"):
            if selected and node.get("selected") != "true":
                continue
            if node.get("text", "").casefold() == label.casefold() or node.get("content-desc") == label:
                return list(map(int, re.findall(r"\d+", node.get("bounds"))))
        time.sleep(1)
    if tree is None:
        raise AssertionError("No readable UI dump while looking for " + label)
    raise AssertionError("Missing " + label + ": " + str([n.get("text") for n in tree.iter("node")]))


def tap(label):
    x, y, right, bottom = find(label)
    shell("input", "tap", str((x + right) // 2), str((y + bottom) // 2))


def capture(name):
    time.sleep(1)
    (build / (name + ".png")).write_bytes(adb("exec-out", "screencap", "-p"))
    print("Captured", name, flush=True)


def screen(size, dpi):
    shell("wm", "density", dpi)
    shell("wm", "size", size)
    time.sleep(2)


def smoke():
    apk_builder.build(controller_test=True)
    adb("install", "-r", str(build / "controller-test.apk"))
    adb("install", "-r", "-g", str(build / "glidekey-debug.apk"))
    shell("settings", "put", "secure", "show_ime_with_hard_keyboard", "1")
    screen("750x1624", "320")
    shell("am", "start", "-W", "-n", app + "/.MainActivity")
    find("Connect a computer")
    capture("phone")
    tap("How to pair")
    tap("Got it")
    shell("am", "start", "-W", "-n", "dev.glidekey.test/dev.glidekey.ControllerTestActivity")
    find("Drag")
    capture("trackpad")
    tap("Settings")
    find("Pointer acceleration")
    for option in ("Windows", "macOS", "Ubuntu", "Fast", "Slow", "Normal"):
        tap(option)
        find(option, selected=True)
    capture("settings")
    tap("Show gesture guide")
    find("Middle click")
    find("Show desktop")
    capture("guide")
    tap("Done")
    find("Drag")
    shell("input", "swipe", "150", "600", "550", "850", "100")
    find("Pointer moved")
    tap("Drag")
    find("Drop", selected=True)
    capture("drag")
    tap("Drop")
    tap("Right")
    find("Right click")
    find("Trackpad", selected=True)
    tap("Keyboard")
    find("Keyboard", selected=True)
    mini = "Mini trackpad. Tap to click, slide to move, two fingers to scroll."
    x, y, right, bottom = find(mini)
    mid = str((y + bottom) // 2)
    shell("input", "swipe", str(x + 40), mid, str(right - 40), mid, "180")
    find("Pointer moved")
    find(mini)
    # US Gboard on the test AVD, at the fixed phone resolution above.
    shell("input", "tap", "375", "1285")
    find("Live g")
    shell("input", "tap", "690", "1380")
    find("Backspace")
    shell("input", "tap", "685", "1470")
    find("Enter")
    tap("Ctrl")
    find("Ctrl", selected=True)
    shell("input", "tap", "298", "1380")
    find("Copy")
    tap("Ctrl")
    tap("Tab")
    find("Ctrl Tab 1")
    capture("keyboard")
    tap("Shift")
    tap("Trackpad")
    tap("Keyboard")
    tap("Ctrl")
    tap("Tab")
    find("Ctrl Tab 2")
    screen("1624x750", "320")
    find("End")
    capture("landscape")
    tap("Keyboard")
    find("Typing directly on your computer")
    find("Ctrl")
    capture("landscape-typing")
    shell("input", "keyevent", "BACK")
    screen("2408x1720", "320")
    find("Type text")
    find("Drag")
    tap("Tap to type on your computer")
    find("Typing directly on your computer")
    capture("tablet")
    tap("Fn")
    tap("F12")
    find("F12 pressed")
    tap("Type text")
    find("Text to type")
    shell("input", "text", "GlideKey42")
    tap("SEND")
    find("Typed 10")
    tap("End")
    shell("am", "start", "-W", "-n", app + "/.MainActivity")
    tap("Connect a computer")
    find("HID ready")
    capture("paired")
    tap("Cancel")
    find("Connect a computer")
    shell("am", "start", "-W", "-S", "-n", "dev.glidekey.test/dev.glidekey.ControllerTestActivity",
          "--ez", "imeTest", "true")
    find("Composition passed")
    print("PASS: local input, rotation, tablet typing, HID registration and cancellation")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("serial")
    serial = parser.parse_args().serial
    if not re.fullmatch(r"emulator-\d+", serial) or adb("emu", "avd", "name").splitlines()[0] != b"GlideKeyTest":
        raise SystemExit("Expected disposable GlideKeyTest emulator")
    ime_setting = shell("settings", "get", "secure", "show_ime_with_hard_keyboard")
    try:
        smoke()
    finally:
        if ime_setting == "null":
            shell("settings", "delete", "secure", "show_ime_with_hard_keyboard")
        else:
            shell("settings", "put", "secure", "show_ime_with_hard_keyboard", ime_setting)
        shell("wm", "size", "reset")
        shell("wm", "density", "reset")
