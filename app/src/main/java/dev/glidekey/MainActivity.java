package dev.glidekey;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import static dev.glidekey.Ui.*;

public final class MainActivity extends Activity {
    private final Composer composer = new Composer();
    private Ui ui;
    private BluetoothAdapter adapter;
    private FrameLayout root;
    private Session session;
    private String notice;
    private static final int ACCESS = 10, ENABLE = 11, VISIBLE = 12;
    private boolean requestingVisibility;
    private final Handler timer = new Handler(Looper.getMainLooper());
    private final Runnable expired = () -> {
        if (session != null && session.ready && session.host == null) {
            notice = "Visibility ended. Make this device visible again if pairing did not finish.";
            render();
        }
    };
    private final BroadcastReceiver bonds = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (session == null || (session.ready && session.host == null)) render();
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ui = new Ui(this);
        adapter = getSystemService(BluetoothManager.class).getAdapter();
        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        Ui.fitWindow(root);
        setContentView(root);
        IntentFilter filter = new IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(bonds, filter, RECEIVER_EXPORTED);
        else registerReceiver(bonds, filter);
        render();
    }

    private boolean allowed() {
        return Build.VERSION.SDK_INT < 31 ||
            (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
            && checkSelfPermission(Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED);
    }

    private void start() { start(null); }

    private void start(BluetoothDevice reconnect) {
        notice = null;
        if (adapter == null) {
            notice = "Android could not find a Bluetooth adapter.";
            render();
        } else if (!allowed()) {
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_ADVERTISE}, ACCESS);
        } else if (!adapter.isEnabled()) {
            startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE), ENABLE);
        } else {
            stop();
            session = new Session(this, adapter, this::render);
            render();
            session.start(reconnect);
        }
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (allowed()) start();
        else {
            notice = "Allow Nearby devices to connect. You can change this in App settings.";
            render();
        }
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code == VISIBLE) {
            requestingVisibility = false;
            notice = result > 0 ? "Visible for " + result + " seconds. Confirm the matching code on both devices."
                : "Visibility cancelled. You can still use paired computers.";
            timer.removeCallbacks(expired);
            if (session != null && session.ready) {
                session.error = null;
                if (result > 0) timer.postDelayed(expired, result * 1000L);
            }
            render();
        }
        if (code == ENABLE) {
            if (result == RESULT_OK) start();
            else {
                notice = "Turn on Bluetooth to connect to a computer.";
                render();
            }
        }
    }

    private void stop() {
        timer.removeCallbacks(expired);
        composer.dismiss();
        if (session != null) session.close();
        session = null;
    }

    @Override protected void onPause() {
        composer.dismiss();
        if (session != null && session.host != null) {
            render();
        }
        super.onPause();
    }

    @Override protected void onStop() {
        super.onStop();
        if (requestingVisibility) return;
        notice = null;
        stop();
        render();
    }

    @Override public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        render();
    }

    @Override protected void onDestroy() {
        unregisterReceiver(bonds);
        stop();
        super.onDestroy();
    }

    private String name(BluetoothDevice device) {
        String label = device.getName();
        return label == null || label.trim().isEmpty() ? device.getAddress() : label;
    }

    private BluetoothDevice lastHost() {
        if (adapter == null || !allowed() || !adapter.isEnabled()) return null;
        String address = Preferences.store(this).getString("lastHost", null);
        if (address == null) return null;
        for (BluetoothDevice device : adapter.getBondedDevices())
            if (address.equals(device.getAddress())) return device;
        Preferences.store(this).edit().remove("lastHost").apply();
        return null;
    }

    private void devices(LinearLayout page) {
        if (session.pending != null) {
            ui.add(page, ui.label("Connecting to " + name(session.pending) + "…", 22, TEXT, true), 0, 24);
            return;
        }
        ui.add(page, ui.label("Pair a computer", 30, TEXT, true), 0, 28);
        ui.add(page, ui.label("Make this device visible, then choose “" + adapter.getName()
            + "” in your computer’s Bluetooth settings. Only accept a pairing you started.", 16, MUTED, false), 0, 12);
        ui.add(page, ui.action("Make visible for 2 minutes", true, () -> {
            requestingVisibility = true;
            startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
                .putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 120), VISIBLE);
        }), 0, 20);
        ui.add(page, ui.label("Paired devices", 19, TEXT, true), 0, 28);
        java.util.Set<BluetoothDevice> paired = adapter.getBondedDevices();
        if (paired.isEmpty()) ui.add(page, ui.label("Your computer will appear here after pairing.", 15, MUTED, false), 0, 8);
        for (BluetoothDevice device : paired) {
            String address = device.getAddress();
            ui.add(page, ui.action(name(device) + "  ·  " + address.substring(address.length() - 5),
                false, () -> session.connect(device)), 0, 10);
        }
    }

    private void showController(Input input, String name) {
        root.addView(new Controller(ui, input, composer, name, () -> {
            stop();
            notice = null;
            render();
        }).view());
    }

    private void render() {
        composer.dismiss();
        root.removeAllViews();
        if (session != null && session.host != null) {
            timer.removeCallbacks(expired);
            notice = null;
            session.input.release();
            Preferences.store(this).edit().putString("lastHost", session.host.getAddress()).apply();
            showController(session.input, name(session.host));
            return;
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        int width = Math.min(ui.dp(568), getResources().getDisplayMetrics().widthPixels);
        root.addView(scroll, new FrameLayout.LayoutParams(width, -1, Gravity.CENTER));
        LinearLayout page = ui.box(false);
        ui.pad(page, 24, 24);
        scroll.addView(page);
        boolean ready = session != null && session.ready;
        boolean home = !ready && (session == null || session.error != null);
        if (home) {
            ImageView icon = new ImageView(this);
            icon.setImageDrawable(getApplicationInfo().loadIcon(getPackageManager()));
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(ui.dp(72), ui.dp(72));
            size.gravity = Gravity.CENTER_HORIZONTAL;
            page.addView(icon, size);
            TextView title = ui.label("GlideKey", 34, TEXT, true);
            title.setGravity(Gravity.CENTER);
            ui.add(page, title, 0, 18);
            TextView subtitle = ui.label("Bluetooth keyboard & trackpad", 17, MUTED, false);
            subtitle.setGravity(Gravity.CENTER);
            ui.add(page, subtitle, 0, 6);
        } else {
            ui.add(page, ui.heading(ready ? "HID ready" : "Bluetooth"), 0, 0);
        }
        if (session != null && session.error != null) {
            timer.removeCallbacks(expired);
            notice = session.error;
        }
        if (notice != null) ui.add(page, ui.label(notice, 16, notice.startsWith("Visible for") ? ACCENT : WARNING, false), 0, 24);
        if (ready) {
            devices(page);
        } else if (home) {
            BluetoothDevice last = lastHost();
            if (last == null) {
                ui.add(page, ui.action(notice == null ? "Connect a computer" : "Try again", true, this::start), 0, 36);
            } else {
                Button reconnect = ui.action("Reconnect to " + name(last), true, () -> start(last));
                reconnect.setSingleLine();
                reconnect.setEllipsize(android.text.TextUtils.TruncateAt.END);
                ui.add(page, reconnect, 0, 36);
                ui.add(page, ui.action("Other computers", false, this::start), 0, 10);
            }
            Button help = ui.action("How to pair", false, () -> new android.app.AlertDialog.Builder(this)
                .setTitle("Pair your computer")
                .setMessage("1. Tap Connect a computer and allow Nearby devices if prompted.\n\n"
                    + "2. Tap Make visible for 2 minutes.\n\n"
                    + "3. Select this device in your computer’s Bluetooth settings. Confirm the code on both devices.")
                .setPositiveButton("Got it", null).show());
            help.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(SOFT), null, ui.shape(PANEL, 14)));
            help.setTextColor(MUTED);
            ui.add(page, help, 0, 6);
            if (!allowed() && notice != null) ui.add(page, ui.action("App settings", false,
                () -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:" + getPackageName())))), 0, 10);
        } else {
            ui.add(page, ui.label("Checking Bluetooth HID support…", 20, TEXT, true), 0, 28);
        }
        if (session != null && !home) ui.add(page, ui.action("Cancel", false, () -> {
            stop();
            notice = null;
            render();
        }), 0, 12);
    }
}
