package dev.glidekey;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.widget.*;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import static dev.glidekey.Ui.*;

final class Preferences {
    private final Ui ui;
    private final Gestures.Options options;
    private final SharedPreferences store;
    private final LinearLayout panel;

    static SharedPreferences store(Context context) {
        return context.getSharedPreferences("controls", Context.MODE_PRIVATE);
    }

    static Gestures.Options read(Context context) {
        SharedPreferences p = store(context);
        Gestures.Options o = new Gestures.Options();
        o.speed = p.getInt("speed", 1);
        o.scroll = p.getInt("scroll", 1);
        o.desktop = p.getInt("desktop", 0);
        o.accelerate = p.getBoolean("accelerate", true);
        o.momentum = p.getBoolean("momentum", true);
        o.natural = p.getBoolean("natural", false);
        o.shortcuts = p.getBoolean("shortcuts", true);
        o.tapDrag = p.getBoolean("tapDrag", true);
        o.haptics = p.getBoolean("haptics", true);
        o.awake = p.getBoolean("awake", false);
        o.mini = p.getBoolean("mini", true);
        return o;
    }

    Preferences(Ui ui) {
        this.ui = ui;
        options = ui.options;
        store = store(ui.context);
        panel = ui.box(false);
        ui.pad(panel, 20, 8);
    }

    AlertDialog show(Runnable update) {
        ScrollView scroll = new ScrollView(ui.context);
        scroll.addView(panel);
        section("Trackpad");
        choose("Scroll speed", "scroll", new String[]{"Slow", "Normal", "Fast"}, options.scroll, i -> options.scroll = i);
        toggle("Pointer acceleration", "accelerate", options.accelerate, v -> options.accelerate = v);
        toggle("Natural scrolling", "natural", options.natural, v -> options.natural = v);
        toggle("Momentum scrolling", "momentum", options.momentum, v -> options.momentum = v);
        toggle("Double-tap to drag", "tapDrag", options.tapDrag, v -> options.tapDrag = v);
        section("Gestures");
        choose("Computer", "desktop", new String[]{"Ubuntu", "Windows", "macOS"}, options.desktop, i -> options.desktop = i);
        toggle("Gesture shortcuts", "shortcuts", options.shortcuts, v -> options.shortcuts = v);
        ui.add(panel, ui.label("Swipe sideways with two fingers for browser history. Pinch to zoom. "
            + "Swipe with three fingers to switch workspaces or up for overview. Tap with four to show the desktop.", 14, MUTED, false), 0, 4);
        ui.add(panel, ui.label("Tap with two fingers for right click or three fingers for middle click.", 14, MUTED, false), 0, 10);
        section("Session");
        toggle("Mini trackpad while typing", "mini", options.mini, v -> options.mini = v);
        toggle("Haptic feedback", "haptics", options.haptics, v -> options.haptics = v);
        toggle("Keep screen awake", "awake", options.awake, v -> options.awake = v);
        AlertDialog dialog = new AlertDialog.Builder(ui.context).setTitle("Settings").setView(scroll)
            .setPositiveButton("Done", null).setOnDismissListener(d -> update.run()).show();
        dialog.getWindow().setBackgroundDrawable(ui.shape(PANEL, 24));
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ACCENT);
        return dialog;
    }

    private void section(String title) {
        ui.add(panel, ui.label(title, 16, ACCENT, true), 0, 16);
    }

    private void toggle(String title, String key, boolean value, Consumer<Boolean> change) {
        Switch button = new Switch(ui.context);
        button.setText(title);
        button.setTextColor(TEXT);
        button.setTextSize(15);
        button.setMinHeight(ui.dp(48));
        button.setSwitchPadding(ui.dp(12));
        button.setChecked(value);
        button.setOnCheckedChangeListener((v, checked) -> {
            change.accept(checked);
            store.edit().putBoolean(key, checked).apply();
            ui.tick(v);
        });
        ui.add(panel, button, 0, 0);
    }

    private void choose(String title, String key, String[] labels, int selected, IntConsumer change) {
        LinearLayout row = ui.box(true);
        row.setGravity(Gravity.CENTER_VERTICAL);
        ui.add(row, ui.label(title, 15, TEXT, false), 1, 0);
        Button b = ui.action(labels[selected], false, () -> {});
        b.setOnClickListener(v -> {
            int next = (store.getInt(key, selected) + 1) % labels.length;
            change.accept(next);
            store.edit().putInt(key, next).apply();
            b.setText(labels[next]);
            ui.tick(b);
        });
        ui.add(row, b, 0, 8);
        ui.add(panel, row, 0, 8);
    }
}
