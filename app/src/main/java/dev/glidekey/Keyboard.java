package dev.glidekey;

import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import java.util.LinkedHashMap;
import java.util.Map;
import static dev.glidekey.Ui.*;

final class Keyboard extends ScrollView {
    private final Ui ui;
    private final Input input;
    private final LinearLayout keys;
    private final Map<Button,Integer> modifiers = new LinkedHashMap<>();
    private int mods;

    Keyboard(Ui ui, Input input, boolean wide, Runnable compose) {
        super(ui.context);
        this.ui = ui;
        this.input = input;
        keys = ui.box(false);
        addView(keys);
        setVerticalScrollBarEnabled(true);
        LinearLayout first = row();
        ui.add(first, ui.action("Type text", true, () -> {
            clearModifiers();
            compose.run();
        }), 1.5f, 0);
        key(first, "Esc", 41);
        key(first, "Tab", 43);
        key(first, "⌫", 42).setContentDescription("Backspace");
        LinearLayout shortcuts = row();
        modifier(shortcuts, "Ctrl", Keys.CTRL);
        modifier(shortcuts, "Alt", Keys.ALT);
        modifier(shortcuts, "Shift", Keys.SHIFT);
        modifier(shortcuts, "⌘ / Win", Keys.META);
        if (wide) {
            letters("1234567890");
            letters("qwertyuiop");
            letters("asdfghjkl;");
            letters("zxcvbnm,./");
        }
        LinearLayout nav = row();
        key(nav, "←", 80).setContentDescription("Left arrow");
        key(nav, "↑", 82).setContentDescription("Up arrow");
        key(nav, "↓", 81).setContentDescription("Down arrow");
        key(nav, "→", 79).setContentDescription("Right arrow");
        LinearLayout space = row();
        key(space, "Del", 76);
        key(space, "Space", 44);
        Button enter = key(space, "Enter", 40);
        enter.setTextColor(MINT);
        if (!wide) {
            for (String group : new String[]{"12345","67890","qwert","yuiop","asdfg","hjkl;","zxcvb","nm,./"})
                letters(group);
        }
        LinearLayout more = row();
        key(more, "Home", 74);
        key(more, "End", 77);
        key(more, "PgUp", 75);
        key(more, "PgDn", 78);
        int columns = wide ? 6 : 4;
        for (int i = 0; i < 12; i += columns) {
            LinearLayout functions = row();
            for (int k = i; k < i + columns; k++) key(functions, "F" + (k + 1), 58 + k);
        }
        ui.add(keys, ui.label("Modifiers apply to the next key. Use ⌘ / Win for Command or Super.",
            14, MUTED, false), 0, 14);
    }

    private LinearLayout row() {
        LinearLayout row = ui.box(true);
        ui.add(keys, row, 0, keys.getChildCount() == 0 ? 0 : 7);
        return row;
    }

    private void letters(String values) {
        LinearLayout row = row();
        for (char c : values.toCharArray())
            key(row, String.valueOf(Character.toUpperCase(c)), Keys.character(c, false)[2]);
    }

    private Button key(LinearLayout row, String label, int code) {
        Button button = ui.action(label, false, () -> {
            input.type(Keys.press(mods, code));
            clearModifiers();
        });
        ui.pad(button, 2, 8);
        ui.add(row, button, 1, row.getChildCount() == 0 ? 0 : 6);
        return button;
    }

    private void modifier(LinearLayout row, String label, int value) {
        Button button = ui.action(label, false, () -> {
            mods ^= value;
            refresh();
        });
        modifiers.put(button, value);
        ui.pad(button, 2, 8);
        ui.add(row, button, 1, row.getChildCount() == 0 ? 0 : 6);
    }

    void clearModifiers() {
        if (mods == 0) return;
        mods = 0;
        refresh();
    }

    private void refresh() {
        for (Map.Entry<Button,Integer> entry : modifiers.entrySet()) {
            boolean selected = (mods & entry.getValue()) != 0;
            if (entry.getKey().isSelected() == selected) continue;
            entry.getKey().setSelected(selected);
            ui.paint(entry.getKey(), selected);
        }
    }
}
