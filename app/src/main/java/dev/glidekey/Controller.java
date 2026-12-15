package dev.glidekey;

import android.view.View;
import android.widget.*;
import static dev.glidekey.Ui.*;

final class Controller {
    private final Ui ui;
    private final Input input;
    private final Composer composer;
    private final Runnable exit;
    private final String host;
    private TextView device;
    private final LinearLayout root;
    private final int width;
    private final boolean split, shortScreen;
    private boolean keyboard;
    private int speed = 1;

    Controller(Ui ui, Input input, Composer composer, String host, Runnable exit) {
        this.ui = ui;
        this.input = input == null ? new Input(this::preview) : input;
        this.composer = composer;
        this.exit = exit;
        this.host = host;
        width = ui.context.getResources().getConfiguration().screenWidthDp;
        shortScreen = ui.context.getResources().getConfiguration().screenHeightDp < 480;
        split = width >= 936 && !shortScreen;
        root = ui.box(false);
        ui.pad(root, split ? 24 : 16, shortScreen ? 6 : 16);
    }

    View view() {
        root.removeAllViews();
        int gap = shortScreen ? 6 : 14;
        LinearLayout top = ui.box(true);
        ImageView mark = new ImageView(ui.context);
        mark.setImageDrawable(ui.context.getApplicationInfo().loadIcon(ui.context.getPackageManager()));
        top.addView(mark, ui.dp(32), ui.dp(32));
        device = ui.label(host, 17, MINT, true);
        device.setSingleLine(true);
        device.setEllipsize(android.text.TextUtils.TruncateAt.END);
        ui.add(top, device, 1, 10);
        if (!split && shortScreen)
            ui.add(top, ui.action(keyboard ? "Trackpad" : "Keyboard", false, () -> tab(!keyboard)), 0, 8);
        ui.add(top, ui.action("End", false, exit), 0, 8);
        ui.add(root, top, 0, 0);

        if (split) {
            LinearLayout panels = ui.box(true);
            LinearLayout left = ui.box(false), right = ui.box(false);
            ui.add(left, ui.label("Keyboard", 24, TEXT, true), 0, 0);
            ui.add(right, ui.label("Trackpad", 24, TEXT, true), 0, 0);
            ui.add(left, keyboard(true), 1, gap);
            ui.add(right, pad(), 1, gap);
            panels.addView(left, new LinearLayout.LayoutParams(0, -1, 0.62f));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 0.38f);
            p.leftMargin = ui.dp(24);
            panels.addView(right, p);
            ui.add(root, panels, 1, gap);
        } else {
            if (!shortScreen) {
                LinearLayout tabs = ui.box(true);
                ui.add(tabs, ui.action("Trackpad", !keyboard, () -> tab(false)), 1, 0);
                ui.add(tabs, ui.action("Keyboard", keyboard, () -> tab(true)), 1, 8);
                ui.add(root, tabs, 0, gap);
            }
            ui.add(root, keyboard ? keyboard(width >= 568) : pad(), 1, gap);
        }
        return root;
    }

    private boolean preview(int id, byte[] data) {
        String event;
        if (id == Hid.KEYBOARD) {
            if (data[2] == 0) return true;
            event = (data[0] == 0 ? "Key" : "Shortcut") + " detected";
        } else if (data[3] != 0) event = data[3] > 0 ? "Scroll up" : "Scroll down";
        else if (data[1] != 0 || data[2] != 0) event = data[0] == 0 ? "Move" : "Drag";
        else if (data[0] != 0) event = data[0] == 1 ? "Left click" : "Right click";
        else return true;
        device.setText("Practice  ·  " + event);
        return true;
    }

    private void tab(boolean showKeys) {
        if (showKeys == keyboard) return;
        input.release();
        keyboard = showKeys;
        view();
    }

    private View keyboard(boolean wide) {
        return new Keyboard(ui, input, wide, () -> composer.show(ui, input));
    }

    private LinearLayout pad() {
        LinearLayout panel = ui.box(false);
        Trackpad pad = new Trackpad(ui, input);
        String[] speeds = {"Slow", "Normal", "Fast"};
        float[] factors = {0.8f, 1.5f, 2.5f};
        pad.speed = factors[speed];
        ui.add(panel, pad, 1, 0);
        LinearLayout buttons = ui.box(true);
        Button drag = ui.action("Drag", false, () -> {});
        Button left = ui.action("Left", false, () -> input.click(1));
        Button right = ui.action("Right", false, () -> input.click(2));
        drag.setOnClickListener(v -> {
            boolean active = !v.isSelected();
            pad.drag(active);
            v.setSelected(active);
            ui.paint(drag, active);
            drag.setText(active ? "Drop" : "Drag");
            left.setEnabled(!active);
            right.setEnabled(!active);
            left.setAlpha(active ? 0.45f : 1f);
            right.setAlpha(active ? 0.45f : 1f);
        });
        ui.add(buttons, left, 1, 0);
        ui.add(buttons, drag, 1, 8);
        ui.add(buttons, right, 1, 8);
        ui.add(panel, buttons, 0, 8);
        if (!shortScreen) {
            LinearLayout options = ui.box(true);
            Button sensitivity = ui.action(speeds[speed], false, () -> {});
            sensitivity.setOnClickListener(v -> {
                speed = (speed + 1) % factors.length;
                pad.speed = factors[speed];
                sensitivity.setText(speeds[speed]);
            });
            ui.add(options, ui.label("Pointer speed", 15, MUTED, false), 1, 0);
            ui.add(options, sensitivity, 0, 4);
            ui.add(panel, options, 0, 8);
        }
        return panel;
    }
}
