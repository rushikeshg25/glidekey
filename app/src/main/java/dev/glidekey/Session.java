package dev.glidekey;

import android.bluetooth.*;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import static android.bluetooth.BluetoothProfile.*;

/** Profile callbacks stay on the main thread. Each connected host owns its sender. */
final class Session extends BluetoothHidDevice.Callback implements BluetoothProfile.ServiceListener {
    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable changed;
    final BluetoothAdapter adapter;
    Input input;
    private ReportSender sender;
    private BluetoothHidDevice hid;
    private boolean closed, requested;
    boolean ready;
    BluetoothDevice host, pending;
    private BluetoothDevice reconnectTarget;
    String error;

    Session(Context context, BluetoothAdapter adapter, Runnable changed) {
        this.context = context;
        this.adapter = adapter;
        this.changed = changed;
    }

    void start(BluetoothDevice reconnect) {
        reconnectTarget = reconnect;
        main.postDelayed(() -> fail("HID Device did not respond. Check Bluetooth and close other remote apps."), 12000);
        if (!adapter.getProfileProxy(context, this, HID_DEVICE))
            fail("This Android device does not offer Bluetooth HID Device mode.");
    }

    @Override public void onServiceConnected(int profile, BluetoothProfile proxy) {
        if (closed) {
            adapter.closeProfileProxy(profile, proxy);
            return;
        }
        hid = (BluetoothHidDevice) proxy;
        BluetoothHidDeviceAppSdpSettings settings = new BluetoothHidDeviceAppSdpSettings(
            "GlideKey", "Keyboard and mouse", "GlideKey", BluetoothHidDevice.SUBCLASS1_COMBO,
            Hid.descriptor());
        requested = hid.registerApp(settings, null, null, context.getMainExecutor(), this);
        if (!requested) fail("HID registration failed. Close any other Bluetooth remote and retry.");
    }

    @Override public void onServiceDisconnected(int profile) {
        if (!closed) fail("Bluetooth service stopped. Check Bluetooth and retry.");
    }

    @Override public void onAppStatusChanged(BluetoothDevice plugged, boolean registered) {
        if (closed) return;
        main.removeCallbacksAndMessages(null);
        if (!registered) {
            fail("Android ended HID mode. Keep GlideKey open and retry.");
            return;
        }
        ready = true;
        BluetoothDevice target = reconnectTarget;
        reconnectTarget = null;
        if (target != null && target.getBondState() != BluetoothDevice.BOND_BONDED) {
            fail("This computer is no longer paired. Connect again to choose a computer.");
            return;
        }
        for (BluetoothDevice device : hid.getConnectedDevices()) {
            if (target != null && !device.equals(target)) continue;
            onConnectionStateChanged(device, STATE_CONNECTED);
            if (host != null) return;
        }
        if (target != null) {
            connect(target);
            return;
        }
        changed.run();
    }

    void connect(BluetoothDevice device) {
        if (!ready || pending != null || host != null) return;
        error = null;
        pending = device;
        if (!hid.connect(device)) {
            pending = null;
            error = "Could not connect. Open Bluetooth settings on the computer and try again.";
        } else {
            main.postDelayed(() -> {
                if (pending != null) fail("Connection timed out. Make sure the computer is awake and paired.");
            }, 20000);
        }
        changed.run();
    }

    @Override public void onConnectionStateChanged(BluetoothDevice device, int state) {
        if (closed || !ready) return;
        if (state == STATE_CONNECTED) {
            if ((pending != null && !device.equals(pending)) || (host != null && !device.equals(host))) {
                hid.disconnect(device);
                return;
            }
            if (device.equals(host)) return;
            main.removeCallbacksAndMessages(null);
            pending = null;
            error = null;
            host = device;
            leds = 0;
            BluetoothHidDevice profile = hid;
            sender = new ReportSender((id, report) -> profile.sendReport(device, id, report),
                () -> main.post(() -> {
                    if (host == device && sender != null && sender.failed())
                        fail("Input interrupted. Reconnect before continuing.");
                }));
            input = new Input(sender);
            changed.run();
        } else if (state == STATE_DISCONNECTED && (device.equals(host) || device.equals(pending))) {
            main.removeCallbacksAndMessages(null);
            if (sender != null) sender.stop(() -> {});
            sender = null;
            input = null;
            host = pending = null;
            error = "Computer disconnected. Select a paired device to reconnect.";
            changed.run();
        }
    }

    private byte leds;

    @Override public void onGetReport(BluetoothDevice device, byte type, byte id, int size) {
        if (!device.equals(host)) return;
        byte[] report = null;
        if (type == BluetoothHidDevice.REPORT_TYPE_INPUT) {
            if (id == Hid.KEYBOARD) report = new byte[8];
            if (id == Hid.MOUSE) report = input.mouse(0, 0, 0);
        } else if (type == BluetoothHidDevice.REPORT_TYPE_OUTPUT && id == Hid.KEYBOARD) {
            report = new byte[]{leds};
        }
        if (report == null) {
            hid.reportError(device, BluetoothHidDevice.ERROR_RSP_INVALID_RPT_ID);
            return;
        }
        if (size > 0 && size < report.length) report = java.util.Arrays.copyOf(report, size);
        hid.replyReport(device, type, id, report);
    }

    @Override public void onSetReport(BluetoothDevice device, byte type, byte id, byte[] data) {
        if (!device.equals(host)) return;
        if (type != BluetoothHidDevice.REPORT_TYPE_OUTPUT || id != Hid.KEYBOARD) {
            hid.reportError(device, BluetoothHidDevice.ERROR_RSP_INVALID_RPT_ID);
        } else if (data == null || data.length != 1) {
            hid.reportError(device, BluetoothHidDevice.ERROR_RSP_INVALID_PARAM);
        } else {
            onInterruptData(device, id, data);
            hid.reportError(device, BluetoothHidDevice.ERROR_RSP_SUCCESS);
        }
    }

    @Override public void onInterruptData(BluetoothDevice device, byte id, byte[] data) {
        if (device.equals(host) && id == Hid.KEYBOARD && data != null && data.length == 1) {
            leds = data[0];
            input.capsLock = (leds & 2) != 0;
        }
    }

    @Override public void onSetProtocol(BluetoothDevice device, byte protocol) {
        if (device.equals(host)) input.boot = protocol == BluetoothHidDevice.PROTOCOL_BOOT_MODE;
    }

    @Override public void onVirtualCableUnplug(BluetoothDevice device) {
        onConnectionStateChanged(device, STATE_DISCONNECTED);
    }

    private void fail(String message) {
        if (closed) return;
        error = message;
        close();
        changed.run();
    }

    void close() {
        if (closed) return;
        main.removeCallbacksAndMessages(null);
        closed = true;
        ready = false;
        BluetoothDevice device = host;
        if (sender != null) {
            // Drop any backlog, then release after the last in-flight report.
            byte[] released = new byte[input.boot ? 3 : 4];
            sender.stop(() -> {
                try {
                    hid.sendReport(device, Hid.MOUSE, released);
                    hid.sendReport(device, Hid.KEYBOARD, new byte[8]);
                } catch (SecurityException revoked) {
                    // No further reports are permitted.
                } finally {
                    main.post(() -> disconnect(device));
                }
            });
            sender = null;
            input = null;
        } else if (hid != null) {
            disconnect(pending);
        }
        host = pending = null;
    }

    private void disconnect(BluetoothDevice device) {
        try {
            if (device != null) hid.disconnect(device);
            if (requested) hid.unregisterApp();
        } catch (SecurityException revoked) {
            // Android can revoke Bluetooth access while the app is paused.
        } finally {
            adapter.closeProfileProxy(HID_DEVICE, hid);
        }
    }
}
