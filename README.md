# GlideKey

Use an Android phone or tablet as a Bluetooth keyboard and trackpad for a computer. GlideKey uses the standard Bluetooth Human Interface Device (HID) profile. The computer needs no companion app.

![Landscape tablet controls in offline practice mode](docs/tablet.png)

**Compatibility target** — Windows, Ubuntu and other Linux desktops, and macOS. Android 9 or newer must expose the HID Device profile. A successful hardware connection depends on both Bluetooth stacks. See [compatibility research](docs/compatibility.md) and [verification](docs/testing.md).

## Connect

1. Install the development APK on the Android device. Open **GlideKey**. Try **Practice offline** to explore without Bluetooth.
2. Tap **Connect a computer**, allow Nearby devices if prompted, then enable Bluetooth if requested.
3. Wait for **HID ready**. Tap **Make visible for 2 minutes** and approve Android’s visibility prompt.
4. In the computer’s Bluetooth settings, select the Android device name shown in GlideKey. Confirm the pairing code on both devices. Only accept a pairing you initiated.
5. If the controller does not open automatically, select the computer from **Paired devices**. Check the name at the top before typing.

Keep GlideKey visible and the screen unlocked. Tap **End** to disconnect. To reconnect, tap **Connect a computer** and select the paired computer. Ending the session preserves the Bluetooth bond. Android controls the visibility window separately.

## Controls

| Action | Gesture or key |
| --- | --- |
| Move and click | Slide one finger. Tap once for left click or tap with two fingers for right click. |
| Scroll | Slide two fingers vertically. |
| Drag | Tap **Drag**, move one finger, then tap **Drop**. |
| Adjust speed | Tap the speed value to cycle through Normal, Fast and Slow. |
| Type | Use the on-screen keys or **Type text** to compose and send up to 500 characters. |
| Shortcuts | Tap one or more modifiers and then the key. For copy, use **Ctrl** then **C**, or **⌘ / Win** then **C** on macOS. |

Use a US English keyboard layout on the computer. Text entry supports printable ASCII, tabs and newlines. A newline presses Enter and can submit a form. Unsupported characters block the entire batch. A disconnect can interrupt a batch that has already started. Avoid typing sensitive text. Android’s selected input method handles the composition field.

Wide windows (at least 936 × 480 dp) show both controls. On the OnePlus Pad Go, use full-screen landscape for the most space. Narrow windows use switchable controls. Scroll the keyboard for more keys. The app does not request internet, location, microphone or accessibility access, save typed text, or run a background service.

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
