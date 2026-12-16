# GlideKey

Use an Android phone or tablet as a Bluetooth keyboard and trackpad for a computer. GlideKey uses the standard Bluetooth Human Interface Device (HID) profile. The computer needs no companion app.

<p>
  <img src="docs/phone.png" width="31%" alt="Connect a computer">
  <img src="docs/trackpad.png" width="31%" alt="Trackpad and pointer speed">
  <img src="docs/keyboard.png" width="31%" alt="Mini trackpad and shortcuts above Gboard">
</p>

**Compatibility target** — Windows, Ubuntu and other Linux desktops, and macOS. Android 9 or newer must expose the HID Device profile. A successful hardware connection depends on both Bluetooth stacks. See [compatibility research](docs/compatibility.md), [verification](docs/testing.md) and [the latency fix](docs/latency.md).

## Connect

1. Install the development APK on the Android device. Open **GlideKey**.
2. Tap **Connect a computer**, allow Nearby devices if prompted, then enable Bluetooth if requested.
3. Wait for **HID ready**. Tap **Make visible for 2 minutes** and approve Android’s visibility prompt.
4. In the computer’s Bluetooth settings, select the Android device name shown in GlideKey. Confirm the pairing code on both devices. Only accept a pairing you initiated.
5. If the controller does not open automatically, select the computer from **Paired devices**. Check the name at the top before typing.

Keep GlideKey visible and the screen unlocked. Tap **End** to disconnect. After your first successful connection with v0.2.0, tap **Reconnect to …** on Home. Choose **Other computers** to pair or select another device. Ending the session preserves the Bluetooth bond. Android controls the visibility window separately.

## Controls

| Action | Gesture or key |
| --- | --- |
| Move and click | Slide one finger. Tap with one, two or three fingers for left, right or middle click. |
| Scroll | Slide two fingers vertically. Flick for momentum. Tap to stop without clicking. |
| Drag | Tap once, touch down again nearby and slide. Lift to release. For longer moves use **Drag** and **Drop**. |
| Adjust speed | Tap the speed value in the header to cycle through 1×, 2× and ½×. |
| Type | Open **Keyboard** to type directly with your Android keyboard. Move or click on the mini trackpad above the shortcut rows without hiding the keyboard. On a wide tablet, tap the typing area and use the trackpad beside it. |
| Compose | Use **Type text** to review and send up to 500 characters. |
| Desktop keys | Use the rows above the keyboard. Tap **Fn** for F1–F12, navigation and editing keys. |
| Shortcuts | Tap one or more modifiers and then the key. For copy, use **Ctrl** then **C**, or **⌘** then **C** on macOS. |

### Trackpad settings

Tap the gear in the controller header. Under **Computer**, select Ubuntu, Windows or macOS. Tap **Show gesture guide** for a quick reminder while connected. Apps and desktop environments can override these shortcuts. Turn off **Gesture shortcuts** to keep standard pointing, taps, dragging and vertical scrolling only.

| Gesture | Ubuntu / GNOME | Windows | macOS |
| --- | --- | --- | --- |
| Two fingers left or right for browser history | Alt + ← / → | Alt + ← / → | ⌘ + [ / ] |
| Pinch apart or together for zoom | Ctrl + = / − | Ctrl + = / − | ⌘ + = / − |
| Three fingers left or right to switch workspaces | Super + PgUp / PgDn | Win + Ctrl + ← / → | Control + ← / → |
| Three fingers up for overview | Super | Win + Tab | Control + ↑ |
| Four-finger tap for desktop | Super + D | Win + D | F11 |

**Pointer acceleration** gives fine control at low speeds and covers more distance on a quick swipe. **Natural scrolling** reverses wheel direction. Under **Scroll speed**, select Slow, Normal or Fast.

Settings also control momentum, double-tap dragging, the mini trackpad and haptic feedback. Haptics follow Android's system preferences. **Keep screen awake** is off by default and only applies while the controller is visible. The mini trackpad appears on single-panel screens at least 480 dp tall when Android shows the keyboard. Short landscape screens prioritize the shortcut row.

GlideKey stores settings and the last connected computer’s Bluetooth address locally. Quick reconnect requires a current pairing and an explicit tap.

<details>
<summary>View Settings and the gesture guide</summary>

<img src="docs/settings.png" width="42%" alt="Computer, scroll speed and trackpad options">
<img src="docs/guide.png" width="42%" alt="Expanded gesture guide and session settings">

</details>

### Text and layout

Use a US English keyboard layout on the computer. Text entry supports printable ASCII, tabs and newlines. A newline presses Enter and can submit a form. Live typing accepts up to 24 characters per keyboard update. Use **Type text** for longer pastes. Unsupported characters block the entire update. A disconnect can interrupt a batch that has already started. Avoid typing sensitive text. Your selected Android keyboard handles both live typing and composition. Its language and layout settings determine the keys you see.

Wide windows (at least 936 × 480 dp) show both controls. On the OnePlus Pad Go, use full-screen landscape for the most space. Narrow windows use switchable controls. Swipe the shortcut rows horizontally if a key is offscreen. On short screens, use Android Back to dismiss the keyboard and see the header. The app does not request internet, location, microphone or accessibility access, save typed text, or run a background service.

![Tablet controls with the Android keyboard open in the emulator](docs/tablet.png)

## Troubleshooting

- **HID registration failed** — Close other Bluetooth remote apps. Enable Bluetooth and retry. Some Android builds omit HID Device support even when they can use an external keyboard.
- **Computer can’t find the device** — Start visibility from GlideKey after registration. Check that the computer supports Bluetooth Classic. If an old pairing was made outside GlideKey and fails repeatedly, forget that pairing on both ends and pair again.
- **Wrong punctuation** — Select US English on the desktop. HID sends physical key positions. The desktop interprets them.
- **Bluetooth keyboard connected to the tablet stopped working** — End the session. Android can suspend its own HID host service while GlideKey is active.

## Build locally

Use Python 3, Bash, JDK 21 and an Android SDK with platform `android-37.0` and Build Tools `36.0.0`. Set `ANDROID_HOME` if the SDK is outside `~/Android/Sdk`. Put the JDK’s bin directory first on PATH. No Gradle download or third-party app library is needed.

```sh
scripts/test.sh
python3 scripts/build.py
adb -s YOUR_DEVICE_SERIAL install -r build/glidekey-debug.apk
```

The build generates a local development key under `build/`, signs the APK and verifies the signature. Keep that key for local updates. Do not distribute it or use it for production. A different key cannot update an existing installation in place.
