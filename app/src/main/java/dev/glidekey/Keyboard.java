package dev.glidekey;

import android.app.AlertDialog;
import android.view.Gravity;
import android.widget.*;
import java.util.LinkedHashMap;
import java.util.Map;
import static dev.glidekey.Ui.*;

final class Keyboard extends ScrollView {
    private final Ui ui;
    private final Input input;
    private final LinearLayout content;
    private final Map<Button,Integer> modifiers = new LinkedHashMap<>();
    private final LiveEditor editor;
    private AlertDialog extra;
    private int mods;
    private Trackpad mini;

    Keyboard(Ui ui, Input input, Runnable compose) {
        super(ui.context);
        this.ui = ui;
        this.input = input;
        setFillViewport(true);
        content = ui.box(false);
        content.setGravity(Gravity.BOTTOM);
        addView(content);
        editor = new LiveEditor(ui, this);
        FrameLayout area = new FrameLayout(ui.context);
        area.addView(editor);
        ui.add(content, area, 1, 0);
        boolean compact = getResources().getConfiguration().screenHeightDp < 480;
        if (!compact && getResources().getConfiguration().screenWidthDp < 936) {
            mini = new Trackpad(ui, input, true);
            mini.setVisibility(GONE);
            mini.beforeTouch = this::preparePointer;
            area.addView(mini);
        }
        LinearLayout first = row();
        key(first, "Esc", 41);
        key(first, "Tab", 43);
        modifier(first, "Ctrl", Keys.CTRL);
        modifier(first, "Alt", Keys.ALT);
        modifier(first, "Shift", Keys.SHIFT);
        modifier(first, "⌘", Keys.META).setContentDescription("Command, Windows or Super");
        LinearLayout second = compact ? first : row();
        key(second, "←", 80).setContentDescription("Left arrow");
        key(second, "↑", 82).setContentDescription("Up arrow");
        key(second, "↓", 81).setContentDescription("Down arrow");
        key(second, "→", 79).setContentDescription("Right arrow");
        button(second, "Fn", () -> {
            if (editor.finishDraft()) showExtra();
        });
        button(second, "Type text", () -> {
            if (!editor.finishDraft()) return;
            clearModifiers();
            compose.run();
        });
    }

    boolean preparePointer() {
        if (!editor.finishDraft()) return false;
        clearModifiers();
        return true;
    }

    void updatePad() {
        if (mini == null) return;
        boolean show = ui.options.mini && editor.isLive();
        if (!show) mini.cancelMotion();
        mini.setVisibility(show ? VISIBLE : GONE);
    }

    void open() { editor.post(editor::open); }

    private LinearLayout row() {
        HorizontalScrollView scroll = new HorizontalScrollView(ui.context);
        scroll.setFillViewport(true);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = ui.box(true);
        scroll.addView(row);
        ui.add(content, scroll, 0, 8);
        return row;
    }

    private Button button(LinearLayout row, String label, Runnable action) {
        Button b = ui.action(label, false, () -> { ui.tick(this); action.run(); });
        ui.keycap(b, false);
        ui.pad(b, 6, 8);
        b.setMinWidth(ui.dp(48));
        b.setMinimumWidth(ui.dp(48));
        b.setSingleLine();
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2, 1);
        if (row.getChildCount() > 0) p.leftMargin = ui.dp(5);
        row.addView(b, p);
        return b;
    }

    private Button key(LinearLayout row, String label, int code) {
        Button b = button(row, label, () -> press(code));
        if (code >= 79 && code <= 82) {
            b.setTextSize(21);
            ui.pad(b, 3, 2);
        }
        return b;
    }

    private Button modifier(LinearLayout row, String label, int bit) {
        Button b = button(row, label, () -> {
            if (!editor.finishDraft()) return;
            mods ^= bit;
            refresh();
        });
        modifiers.put(b, bit);
        return b;
    }

    void press(int code) {
        if (!editor.finishDraft()) return;
        input.type(Keys.press(mods, code));
        clearModifiers();
    }

    boolean type(CharSequence text) {
        int firstMods = mods;
        clearModifiers();
        if (text.length() > 24) return false;
        for (int i = 0; i < text.length(); i++)
            if (Keys.character(text.charAt(i), false) == null) return false;
        for (int i = 0; i < text.length(); i++) {
            byte[] report = Keys.character(text.charAt(i), input.capsLock);
            if (i == 0) {
                // Caps Lock and automatic capitalization must not turn Ctrl+C into Ctrl+Shift+C.
                if ((firstMods & (Keys.CTRL | Keys.META | Keys.ALT)) != 0
                        && report[2] >= 4 && report[2] <= 29) report[0] = 0;
                report[0] |= firstMods;
            }
            if (!input.type(report)) return false;
        }
        return true;
    }

    void clearModifiers() {
        if (mods == 0) return;
        mods = 0;
        refresh();
    }

    private void refresh() {
        for (Map.Entry<Button,Integer> entry : modifiers.entrySet()) {
            boolean selected = (mods & entry.getValue()) != 0;
            Button b = entry.getKey();
            if (b.isSelected() == selected) continue;
            b.setSelected(selected);
            ui.keycap(b, selected);
        }
    }

    private void showExtra() {
        ScrollView scroll = new ScrollView(ui.context);
        LinearLayout panel = ui.box(false);
        ui.pad(panel, 14, 12);
        scroll.addView(panel);
        String[] names = {"Home", "End", "PgUp", "PgDn", "Del", "Enter", "Space", "⌫"};
        int[] codes = {74, 77, 75, 78, 76, 40, 44, 42};
        for (int i = 0; i < 20; i += 4) {
            LinearLayout row = ui.box(true);
            ui.add(panel, row, 0, 6);
            for (int j = i; j < i + 4; j++) {
                int code = j < 8 ? codes[j] : 58 + j - 8;
                Button b = ui.action(j < 8 ? names[j] : "F" + (j - 7), false, () -> {
                    ui.tick(this);
                    press(code);
                    extra.dismiss();
                });
                ui.keycap(b, false);
                ui.pad(b, 1, 6);
                ui.add(row, b, 1, j == i ? 0 : 5);
            }
        }
        extra = new AlertDialog.Builder(ui.context).setView(scroll)
            .setNegativeButton("Close", null).show();
    }

    @Override protected void onDetachedFromWindow() {
        if (mini != null) mini.setVisibility(GONE);
        if (extra != null) extra.dismiss();
        super.onDetachedFromWindow();
    }
}
