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
    private Ui ui;
    private BluetoothAdapter adapter;
    private FrameLayout root;
    private Session session;
    private String notice;
    private static final int ACCESS = 10, ENABLE = 11;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ui = new Ui(this);
        adapter = getSystemService(BluetoothManager.class).getAdapter();
        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(root);
        render();
    }

    private boolean allowed() {
        return Build.VERSION.SDK_INT < 31 ||
            (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
            && checkSelfPermission(Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED);
    }

    private void start() {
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
            session.start();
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
        if (code == ENABLE) {
            if (result == RESULT_OK) start();
            else {
                notice = "Turn on Bluetooth to connect to a computer.";
                render();
            }
        }
    }

    private void stop() {
        if (session != null) session.close();
        session = null;
    }

    @Override protected void onStop() {
        super.onStop();
        stop();
        render();
    }

    @Override public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        render();
    }

    private void render() {
        root.removeAllViews();
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        int width = Math.min(ui.dp(568), getResources().getDisplayMetrics().widthPixels);
        root.addView(scroll, new FrameLayout.LayoutParams(width, -1, Gravity.CENTER));
        LinearLayout page = ui.box(false);
        ui.pad(page, 24, 24);
        scroll.addView(page);
        boolean ready = session != null && session.ready;
        ui.add(page, ui.heading(ready ? "HID ready" : "Bluetooth"), 0, 0);
        if (session != null && session.error != null) notice = session.error;
        if (notice != null) ui.add(page, ui.label(notice, 16, WARNING, false), 0, 24);
        if (ready) {
            ui.add(page, ui.label("Ready to pair", 30, TEXT, true), 0, 28);
        } else if (session == null || session.error != null) {
            ui.add(page, ui.label("Your computer,\nat your fingertips.", 32, TEXT, true), 0, 32);
            ui.add(page, ui.label("Use this device as a keyboard and trackpad. No desktop app needed.", 17, MUTED, false), 0, 12);
            LinearLayout tips = ui.box(false);
            ui.pad(tips, 20, 20);
            tips.setBackground(ui.shape(PANEL, 22));
            ui.add(tips, ui.label("01    Allow Nearby devices", 17, MINT, true), 0, 0);
            ui.add(tips, ui.label("GlideKey checks whether Android can act as a Bluetooth input device.", 15, MUTED, false), 0, 8);
            ui.add(tips, ui.label("02    Pair from your computer", 17, MINT, true), 0, 20);
            ui.add(tips, ui.label("Open Bluetooth settings on Windows, Linux or macOS. Keep GlideKey open.", 15, MUTED, false), 0, 8);
            ui.add(page, tips, 0, 24);
            ui.add(page, ui.action(notice == null ? "Connect a computer" : "Try again", true, this::start), 0, 24);
            if (!allowed() && notice != null) ui.add(page, ui.action("App settings", false,
                () -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:" + getPackageName())))), 0, 10);
        } else {
            ui.add(page, ui.label("Checking Bluetooth HID support…", 20, TEXT, true), 0, 28);
        }
        if (session != null) ui.add(page, ui.action("Cancel", false, () -> {
            stop();
            notice = null;
            render();
        }), 0, 12);
    }
}
