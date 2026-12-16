package dev.glidekey;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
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
        choose("Computer", "desktop", new String[]{"Ubuntu", "Windows", "macOS"}, options.desktop, i -> options.desktop = i);
        choose("Scroll speed", "scroll", new String[]{"Slow", "Normal", "Fast"}, options.scroll, i -> options.scroll = i);
        section("Trackpad");
        toggle("Pointer acceleration", "accelerate", options.accelerate, v -> options.accelerate = v);
        toggle("Natural scrolling", "natural", options.natural, v -> options.natural = v);
        toggle("Momentum scrolling", "momentum", options.momentum, v -> options.momentum = v);
        toggle("Double-tap to drag", "tapDrag", options.tapDrag, v -> options.tapDrag = v);
        toggle("Gesture shortcuts", "shortcuts", options.shortcuts, v -> options.shortcuts = v);
        guide();
        section("Session");
        toggle("Mini trackpad while typing", "mini", options.mini, v -> options.mini = v);
        toggle("Haptic feedback", "haptics", options.haptics, v -> options.haptics = v);
        toggle("Keep screen awake", "awake", options.awake, v -> options.awake = v);
        AlertDialog dialog = new AlertDialog.Builder(ui.context).setTitle("Settings").setView(scroll)
            .setPositiveButton("Done", null).setOnDismissListener(d -> update.run()).show();
        dialog.getWindow().setBackgroundDrawable(ui.shape(PANEL, 24));
        Button done = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        done.setAllCaps(false);
        done.setTextColor(ACCENT);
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
        section(title);
        android.content.res.Configuration config = ui.context.getResources().getConfiguration();
        boolean across = config.screenWidthDp >= 345 && config.fontScale <= 1.2f;
        LinearLayout row = ui.box(across);
        ui.add(panel, row, 0, 8);
        Button[] choices = new Button[labels.length];
        for (int i = 0; i < choices.length; i++) {
            int index = i;
            Button b = ui.action(labels[i], i == selected, () -> {
                change.accept(index);
                store.edit().putInt(key, index).apply();
                for (int j = 0; j < choices.length; j++) {
                    choices[j].setSelected(j == index);
                    ui.paint(choices[j], j == index);
                }
                ui.tick(choices[index]);
            });
            b.setTextSize(14);
            b.setSelected(i == selected);
            ui.pad(b, 2, 6);
            choices[i] = b;
            ui.add(row, b, across ? 1 : 0, i == 0 ? 0 : 5);
        }
    }

    private void guide() {
        LinearLayout list = ui.box(false);
        list.setVisibility(View.GONE);
        String[][] gestures = {
            {"Two-finger tap", "Right click"}, {"Three-finger tap", "Middle click"},
            {"Two fingers sideways", "Browser history"}, {"Pinch", "Zoom"},
            {"Three fingers sideways", "Workspaces"}, {"Three fingers up", "Overview"},
            {"Four-finger tap", "Show desktop"}
        };
        for (String[] pair : gestures) {
            LinearLayout row = ui.box(true);
            ui.add(row, ui.label(pair[0], 14, MUTED, false), 1, 0);
            TextView result = ui.label(pair[1], 14, TEXT, true);
            result.setGravity(android.view.Gravity.END);
            ui.add(row, result, 1, 8);
            ui.add(list, row, 0, 12);
        }
        Button toggle = ui.quiet("Show gesture guide", () -> {});
        toggle.setTextColor(ACCENT);
        toggle.setOnClickListener(v -> {
            boolean open = list.getVisibility() != View.VISIBLE;
            list.setVisibility(open ? View.VISIBLE : View.GONE);
            toggle.setText(open ? "Hide gesture guide" : "Show gesture guide");
            if (open) list.post(() -> list.requestRectangleOnScreen(
                new android.graphics.Rect(0, 0, list.getWidth(), list.getHeight())));
        });
        ui.add(panel, toggle, 0, 0);
        ui.add(panel, list, 0, 0);
    }
}
