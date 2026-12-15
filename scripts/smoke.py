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


def find(label):
    for _ in range(5):
        shell("uiautomator", "dump", "/data/local/tmp/glide.xml")
        tree = ET.fromstring(shell("cat", "/data/local/tmp/glide.xml"))
        for node in tree.iter("node"):
            if node.get("text", "").casefold() == label.casefold() or node.get("content-desc") == label:
                return list(map(int, re.findall(r"\d+", node.get("bounds"))))
        time.sleep(1)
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
    screen("750x1624", "320")
    shell("am", "start", "-W", "-n", app + "/.MainActivity")
    find("Connect a computer")
    capture("phone")
    shell("am", "start", "-W", "-n", "dev.glidekey.test/dev.glidekey.ControllerTestActivity")
    find("Drag")
    capture("trackpad")
    shell("input", "swipe", "150", "600", "550", "850", "100")
    find("Pointer moved")
    tap("Drag")
    tap("Drop")
    tap("Right")
    find("Right click")
    tap("Keyboard")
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
    screen("2408x1720", "320")
    find("Type text")
    find("Drag")
    assert find("F12")[3] < 1720
    capture("tablet")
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
    print("PASS: local input, rotation, tablet typing, HID registration and cancellation")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("serial")
    serial = parser.parse_args().serial
    if not re.fullmatch(r"emulator-\d+", serial) or adb("emu", "avd", "name").splitlines()[0] != b"GlideKeyTest":
        raise SystemExit("Expected disposable GlideKeyTest emulator")
    try:
        smoke()
    finally:
        shell("wm", "size", "reset")
        shell("wm", "density", "reset")
