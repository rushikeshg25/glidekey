# Verification

## What was checked

- JDK 21 compiled the Android app with SDK 37.0 and Build Tools 36.0.0. The local APK passed Android signature verification.
- `scripts/test.sh` checks HID descriptor lengths, all 95 printable ASCII characters, representative key mappings, key releases, mouse reports, motion splitting, fractional scrolling, failed sends and reset behavior.
- The Android 17 emulator displayed the real Nearby devices prompt. After approval, the system registered the HID application and granted a 120-second visibility request. These checks used the Android Bluetooth service.
- The emulator test uses a separate controller test APK with a simulated host for swipes, right-click, drag and drop, Ctrl+Tab, live Gboard input, Ctrl+C, Backspace, Enter, F12 and text composition. It checks a 375 dp wide phone, landscape controls and a 2408 × 1720 tablet viewport at 320 dpi. The tablet check opens the keyboard with one tap. A separate input connection test checks unfinished words, Tab ordering, canceled drafts, stale callbacks, uppercase shortcuts and rejected characters. The screenshots show the emulator, with a simulated Ubuntu host for the controls. The normal APK handles the HID registration and cancellation checks.

## Input latency checks

The [latency guide](latency.md) explains the sender and its measurements. The JVM test blocks the first Bluetooth send and queues a burst of movement, drag and keyboard events. The caller must stay responsive. The test checks movement totals, report count, click boundaries, key order and cancellation on disconnect. It cannot measure wireless latency.

For a physical check, move the pointer in a text editor and immediately press a letter. Repeat after leaving the connection idle for 30 seconds. Compare continuous motion with the first movement after idle. Check for delayed movement, lost characters and stuck keys.

## Repeat the emulator check

Use a disposable English Android 17 AVD named `GlideKeyTest`. Enable Bluetooth and use the default US English Gboard layout. The soft key taps assume the stock keyboard height at the phone test resolution. With the AVD running and the APK built, run the following command with its emulator serial.

```sh
python3 scripts/smoke.py emulator-5582
```

The script checks the AVD name, builds and installs the test APK, installs GlideKey with permissions granted, changes its display dimensions, saves screenshots under `build/`, and resets the display overrides on exit. The test does not pair a computer.

## Hardware checks still required

Repeat this checklist on a physical Android phone and the OnePlus Pad Go against Windows, Ubuntu and macOS. Record OS builds, controller firmware and Bluetooth adapters. None of these physical combinations has been verified yet.

1. Open GlideKey and check for **HID ready**. Pair from the computer, confirm the displayed code, and check the host name on the controller.
2. Open a blank text editor with US English selected. Type `Hello, world! 123 @ #`. Toggle Caps Lock on the computer and repeat using **Type text**. Verify letter case and punctuation.
3. Move the pointer, test both clicks, scroll with two fingers, and drag a selection. Tap **Drop**. Verify movement no longer changes the selection.
4. Try Ctrl+A on Windows or Linux and Command+A on macOS. Type another letter to confirm the modifier was released.
5. End the session, reconnect from the paired list, then switch apps during a drag. Check that no button remains held and no queued text reaches a new connection.
6. On the tablet, rotate between portrait and landscape. Check both panels with the tablet’s normal display scaling.

If registration works but the paired desktop never recognizes input, note whether the host lists the Android device as a keyboard or mouse and whether the app displays the connected host. Registration, pairing and input delivery are distinct checks.
