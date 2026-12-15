package dev.glidekey;

import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import static dev.glidekey.Ui.*;

final class Controller {
    private final Ui ui;
    private final Input input;
    private final Composer composer;
    private final Runnable exit;
    private final String host;
    private final LinearLayout root;
    private final boolean split, shortScreen;
    private boolean keyboard;
    private Keyboard keys;
    private int speed = 1;
    private Trackpad trackpad;
    private static final float[] SPEEDS = {0.75f, 1.5f, 3f};
    private static final String[] SPEED_LABELS = {"Speed  ½×", "Speed  1×", "Speed  2×"};

    Controller(Ui ui, Input input, Composer composer, String host, Runnable exit) {
        this.ui = ui;
        this.input = input;
        this.composer = composer;
        this.exit = exit;
        this.host = host;
        int width = ui.context.getResources().getConfiguration().screenWidthDp;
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
        TextView device = ui.label(host, 17, MINT, true);
        device.setSingleLine(true);
        device.setEllipsize(android.text.TextUtils.TruncateAt.END);
        ui.add(top, device, 1, 10);
        if (!split && shortScreen)
            ui.add(top, ui.action(keyboard ? "Trackpad" : "Keyboard", false, () -> tab(!keyboard)), 0, 8);
        if (!keyboard) {
            Button sensitivity = ui.action(SPEED_LABELS[speed], false, () -> {});
            sensitivity.setContentDescription("Pointer speed, " + SPEED_LABELS[speed]);
            sensitivity.setOnClickListener(v -> {
                speed = (speed + 1) % SPEEDS.length;
                trackpad.speed = SPEEDS[speed];
                sensitivity.setText(SPEED_LABELS[speed]);
                sensitivity.setContentDescription("Pointer speed, " + SPEED_LABELS[speed]);
            });
            ui.pad(sensitivity, 8, 8);
            ui.add(top, sensitivity, 0, 6);
        }
        ui.add(top, ui.action("End", false, exit), 0, 8);
        ui.add(root, top, 0, 0);
        if (shortScreen) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                boolean typing = android.os.Build.VERSION.SDK_INT >= 30
                    ? insets.isVisible(android.view.WindowInsets.Type.ime())
                    : insets.getSystemWindowInsetBottom() > ui.dp(120);
                top.setVisibility(typing && keyboard ? View.GONE : View.VISIBLE);
                return insets;
            });
        }

        if (split) {
            LinearLayout panels = ui.box(true);
            LinearLayout left = ui.box(false), right = ui.box(false);
            ui.add(left, ui.label("Keyboard", 24, TEXT, true), 0, 0);
            ui.add(right, ui.label("Trackpad", 24, TEXT, true), 0, 0);
            ui.add(left, keyboard(), 1, gap);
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
            ui.add(root, keyboard ? keyboard() : pad(), 1, gap);
        }
        return root;
    }

    private void tab(boolean showKeys) {
        if (showKeys == keyboard) {
            if (showKeys) keys.open();
            return;
        }
        if (!showKeys) ui.context.getSystemService(InputMethodManager.class)
            .hideSoftInputFromWindow(root.getWindowToken(), 0);
        input.release();
        keyboard = showKeys;
        view();
        if (showKeys) keys.open();
    }

    private View keyboard() {
        // Reuse the key views when switching back from the trackpad.
        if (keys == null) keys = new Keyboard(ui, input, () -> composer.show(ui, input));
        else keys.clearModifiers();
        return keys;
    }

    private LinearLayout pad() {
        LinearLayout panel = ui.box(false);
        Trackpad pad = new Trackpad(ui, input);
        trackpad = pad;
        pad.speed = SPEEDS[speed];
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
        return panel;
    }
}
