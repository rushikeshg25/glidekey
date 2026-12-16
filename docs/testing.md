# Verification

## What was checked

- JDK 21 compiled the Android app with SDK 37.0 and Build Tools 36.0.0. The local APK passed Android signature verification.
- `scripts/test.sh` checks HID descriptor lengths, all 95 printable ASCII characters, representative key mappings, key releases, mouse reports, motion splitting, fractional scrolling, failed sends and reset behavior.
- The Android 17 emulator displayed the real Nearby devices prompt. After approval, the system registered the HID application and granted a 120-second visibility request. These checks used the Android Bluetooth service.
- The emulator test uses a separate controller test APK with a simulated host for swipes, right-click, drag and drop, Ctrl+Tab, live Gboard input, Ctrl+C, Backspace, Enter, F12 and text composition. It checks a 375 dp wide phone, landscape controls and a 2408 × 1720 tablet viewport at 320 dpi. The tablet check opens the keyboard with one tap. A separate input connection test checks unfinished words, Tab ordering, canceled drafts, stale callbacks, uppercase shortcuts and rejected characters. The screenshots show the emulator, with a simulated Ubuntu host for the controls. The normal APK handles the HID registration and cancellation checks.

## v1.0.0 controller checks

The Android 17 emulator accepted v1.0.0 over v0.2.0 without an uninstall. Both APKs have the same package ID and signing certificate. The UI test removes the previous screen dump before each check so a failed capture cannot pass with stale results.

The emulator test selects all three computer presets and all three scroll speeds. It checks the selected state of each option, both input tabs, the drag lock and Ctrl. It also expands the gesture guide and checks the first and last groups of actions. The screenshots use an English emulator with Gboard. A separate visual check at 320 dp wide with 140% font scaling confirmed that the header stays readable and Settings stacks the choices vertically. The keyboard appearance follows the Android input method.

## v0.2.0 checks

- [GesturesTest](../tests/GesturesTest.java) feeds time-stamped touch sequences to the recognizer. It checks button reports and releases, shortcut mappings, acceleration, pinch direction, interrupted motion, reversal after a flick and cancellation during a drag.
- The emulator checks the settings dialog, changes scroll speed and computer type, moves the pointer on the mini trackpad, then types on Gboard without switching tabs. The simulated host verifies that both inputs arrive. The emulator also accepted an in-place upgrade from v0.1.2 to v0.2.0.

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

1. Open GlideKey, tap **Connect a computer** or **Other computers**, and check for **HID ready**. Pair from the computer, confirm the displayed code, and check the host name on the controller.
2. Open a blank text editor with US English selected. Type `Hello, world! 123 @ #`. Toggle Caps Lock on the computer and repeat using **Type text**. Verify letter case and punctuation.
3. Move the pointer, test both clicks, scroll with two fingers, and drag a selection. Tap **Drop**. Verify movement no longer changes the selection.
4. Try Ctrl+A on Windows or Linux and Command+A on macOS. Type another letter to confirm the modifier was released.
5. End the session, reconnect from the paired list, then switch apps during a drag. Check that no button remains held and no queued text reaches a new connection.
6. On the tablet, rotate between portrait and landscape. Check both panels with the tablet’s normal display scaling.
7. End the connection and tap **Reconnect to …**. Check that the same computer receives input and that **Other computers** opens pairing. Remove the bond on the Android test device and verify that quick reconnect disappears.
8. Select the computer type in Settings. Try the [gesture table](../README.md#trackpad-settings) in a browser with two workspaces. Stop a flick with a tap over a link and confirm the link stays closed.
9. Toggle acceleration, natural scrolling, haptics and the mini trackpad. Reopen GlideKey and confirm the settings persist. Enable **Keep screen awake**, wait past the usual screen timeout, then end the session and verify normal screen timeout returns.

If registration works but the paired desktop never recognizes input, note whether the host lists the Android device as a keyboard or mouse and whether the app displays the connected host. Registration, pairing and input delivery are distinct checks.
