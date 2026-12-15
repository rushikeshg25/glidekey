package dev.glidekey;

import android.bluetooth.*;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import static android.bluetooth.BluetoothProfile.*;

/** All callbacks, including input dispatch, run on the main thread. */
final class Session extends BluetoothHidDevice.Callback implements BluetoothProfile.ServiceListener {
    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable changed;
    final BluetoothAdapter adapter;
    final Input input = new Input(this::send);
    private BluetoothHidDevice hid;
    private boolean closed, requested;
    boolean ready;
    BluetoothDevice host, pending;
    String error;

    Session(Context context, BluetoothAdapter adapter, Runnable changed) {
        this.context = context;
        this.adapter = adapter;
        this.changed = changed;
    }

    void start() {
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
        for (BluetoothDevice device : hid.getConnectedDevices()) {
            onConnectionStateChanged(device, STATE_CONNECTED);
        }
        changed.run();
    }

    void connect(BluetoothDevice device) {
        if (!ready || pending != null || host != null) return;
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
            input.reset();
            changed.run();
        } else if (state == STATE_DISCONNECTED && (device.equals(host) || device.equals(pending))) {
            main.removeCallbacksAndMessages(null);
            host = pending = null;
            input.reset();
            error = "Computer disconnected. Select a paired device to reconnect.";
            changed.run();
        }
    }

    private boolean send(int id, byte[] bytes) {
        if (host == null || closed) return false;
        if (hid.sendReport(host, id, bytes)) return true;
        main.post(() -> fail("Input interrupted. Reconnect before continuing."));
        return false;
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
        if (host != null) input.release();
        closed = true;
        ready = false;
        if (hid != null) {
            if (host != null) hid.disconnect(host);
            if (pending != null) hid.disconnect(pending);
            if (requested) hid.unregisterApp();
            adapter.closeProfileProxy(HID_DEVICE, hid);
        }
        host = pending = null;
        input.reset();
    }
}
