package dev.glidekey;

import android.view.View;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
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
    private android.app.AlertDialog settings;
    private Trackpad trackpad;
    private static final String[] SPEED_LABELS = {"½×", "1×", "2×"};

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
        root.setKeepScreenOn(ui.options.awake);
        root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            public void onViewAttachedToWindow(View v) {}
            public void onViewDetachedFromWindow(View v) {
                if (settings != null) settings.dismiss();
            }
        });
        ui.pad(root, split ? 24 : 16, shortScreen ? 6 : 16);
    }

    View view() {
        root.removeAllViews();
        int gap = shortScreen ? 6 : 12;
        LinearLayout top = ui.box(true);
        View connected = new View(ui.context);
        connected.setBackground(ui.shape(0xff8bd5a5, 5));
        top.addView(connected, ui.dp(9), ui.dp(9));
        TextView device = ui.label(host, 19, TEXT, true);
        device.setContentDescription("Connected to " + host);
        device.setSingleLine(true);
        device.setEllipsize(android.text.TextUtils.TruncateAt.END);
        ui.add(top, device, 1, 10);
        if (!split && shortScreen)
            ui.add(top, ui.action(keyboard ? "Trackpad" : "Keyboard", false, () -> tab(!keyboard)), 0, 8);
        if (!keyboard) {
            Button sensitivity = ui.quiet(speedLabel(), () -> {});
            sensitivity.setMinWidth(ui.dp(48));
            sensitivity.setSingleLine();
            sensitivity.setContentDescription("Pointer speed, " + SPEED_LABELS[ui.options.speed]);
            sensitivity.setOnClickListener(v -> {
                int speed = (ui.options.speed + 1) % SPEED_LABELS.length;
                ui.options.speed = speed;
                Preferences.store(ui.context).edit().putInt("speed", speed).apply();
                sensitivity.setText(speedLabel());
                sensitivity.setContentDescription("Pointer speed, " + SPEED_LABELS[speed]);
            });
            ui.pad(sensitivity, 8, 8);
            ui.add(top, sensitivity, 0, 6);
        }
        Button prefs = ui.quiet("⚙︎", () -> {
            if (trackpad != null) trackpad.cancelMotion();
            if (keys != null && !keys.preparePointer()) return;
            settings = new Preferences(ui).show(() -> {
                root.setKeepScreenOn(ui.options.awake);
                if (keys != null) keys.updatePad();
            });
        });
        prefs.setContentDescription("Settings");
        prefs.setTextSize(22);
        prefs.setMinWidth(ui.dp(48));
        ui.pad(prefs, 4, 0);
        ui.add(top, prefs, 0, 6);
        Button end = ui.quiet("End", exit);
        end.setMinWidth(ui.dp(48));
        ui.pad(end, 8, 8);
        end.setTextColor(WARNING);
        ui.add(top, end, 0, 4);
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
            ui.add(left, ui.label("Keyboard", 20, TEXT, true), 0, 0);
            ui.add(right, ui.label("Trackpad", 20, TEXT, true), 0, 0);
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
                ui.add(tabs, mode("Trackpad", false), 1, 0);
                ui.add(tabs, mode("Keyboard", true), 1, 0);
                ui.add(root, tabs, 0, 0);
            }
            ui.add(root, keyboard ? keyboard() : pad(), 1, gap);
        }
        return root;
    }

    private String speedLabel() {
        android.content.res.Configuration config = ui.context.getResources().getConfiguration();
        String prefix = config.screenWidthDp < 355 || config.fontScale > 1.25f ? "" : "Speed  ";
        return prefix + SPEED_LABELS[ui.options.speed];
    }

    private Button mode(String label, boolean showKeys) {
        boolean selected = showKeys == keyboard;
        Button button = ui.quiet(label, () -> tab(showKeys));
        button.setSelected(selected);
        button.setTextSize(17);
        button.setTextColor(selected ? TEXT : MUTED);
        ui.pad(button, 2, 8);
        LayerDrawable layers = new LayerDrawable(new Drawable[]{
            button.getBackground(), ui.shape(selected ? ACCENT : EDGE, 1)
        });
        layers.setLayerGravity(1, Gravity.BOTTOM | Gravity.FILL_HORIZONTAL);
        layers.setLayerHeight(1, selected ? ui.dp(3) : ui.dp(1));
        button.setBackground(layers);
        return button;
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
        Trackpad pad = new Trackpad(ui, input, false);
        trackpad = pad;
        if (split) pad.beforeTouch = keys::preparePointer;
        ui.add(panel, pad, 1, 0);
        LinearLayout buttons = ui.box(true);
        Button drag = ui.action("Drag", false, () -> {});
        Button left = ui.action("Left", false, () -> pad.click(1));
        Button right = ui.action("Right", false, () -> pad.click(2));
        for (Button button : new Button[]{left, drag, right}) {
            ui.keycap(button, false);
            button.setMinHeight(ui.dp(shortScreen ? 48 : 56));
        }
        drag.setOnClickListener(v -> {
            boolean active = !v.isSelected();
            if (active && split && !keys.preparePointer()) return;
            pad.drag(active);
            ui.tick(v);
            v.setSelected(active);
            ui.keycap(drag, active);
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
