# Bluetooth compatibility

GlideKey runs on the Android **controller**. The **host** is the computer you want to control. It needs Bluetooth Classic and a working HID host driver. No desktop agent, LAN, account or root access is required.

## Why this can work

[Appground's listing](https://play.google.com/store/apps/details?id=io.appground.blek&hl=en) describes direct Bluetooth keyboard and trackpad input. GlideKey implements this concept independently. The listing does not establish compatibility for GlideKey.

Android 9 (API 28) introduced [BluetoothHidDevice](https://developer.android.com/reference/android/bluetooth/BluetoothHidDevice). Registration advertises one keyboard and mouse combination. Android permits one registered app and can revoke registration in the background. While registered, Android can disable the phone's own HID host service. Disconnect external keyboards or mice connected to the controller before testing.

On Android 12 and later, [Nearby devices](https://developer.android.com/develop/connectivity/bluetooth/bt-permissions) covers CONNECT for bonded devices and ADVERTISE for temporary visibility. The computer initiates discovery. GlideKey does not scan for nearby devices.

## Hosts to test

| Host | Pairing path | Evidence for the design |
| --- | --- | --- |
| Ubuntu / Linux | Settings → Bluetooth → select the Android device | [Ubuntu pairing](https://help.ubuntu.com/stable/ubuntu-help/bluetooth-connect-device.html.en) and [Linux HID reports](https://docs.kernel.org/hid/hidintro.html) |
| Windows 11 | Settings → Bluetooth & devices → Add device → Bluetooth | [Microsoft lists HID 1.1.1](https://learn.microsoft.com/en-us/windows-hardware/drivers/bluetooth/general-bluetooth-support-in-windows) |
| macOS | System Settings → Bluetooth → Nearby Devices → Connect | [Apple's Bluetooth input guide](https://support.apple.com/guide/mac-help/blth1004/mac) |

The desktop interprets HID key positions using its active input layout. Use English (US) for literal typing. The GUI modifier maps to Command on macOS, Windows on Windows and Super on Ubuntu.

## OnePlus Pad Go

[OnePlus specifications](https://www.oneplus.in/oneplus-pad-go/specs) list a 2408 × 1720 display, OxygenOS 13.2 and Bluetooth. They do not confirm the optional HID peripheral role. Android version and pairing alone cannot prove support. Verify registration in GlideKey, then check actual input on each host. Bluetooth firmware, organizational policies and driver versions can affect results.
