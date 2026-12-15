package dev.glidekey;

import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.inputmethod.*;
import android.widget.TextView;
import android.widget.Toast;
import static dev.glidekey.Ui.*;

/** A remote text target. Keep only the input method's uncommitted composition. */
final class LiveEditor extends TextView {
    private final Keyboard keyboard;
    private Connection connection;
    private boolean live;

    LiveEditor(Ui ui, Keyboard keyboard) {
        super(ui.context);
        this.keyboard = keyboard;
        setFocusableInTouchMode(true);
        setGravity(Gravity.CENTER);
        setTextSize(16);
        setTextColor(MUTED);
        boolean compact = getResources().getConfiguration().screenHeightDp < 480;
        setMinHeight(compact ? 0 : ui.dp(52));
        setBackground(ui.shape(PANEL, 16));
        setSaveEnabled(false);
        setImportantForAutofill(IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        // A touch-mode view consumes the first tap to acquire focus on tablets.
        setOnFocusChangeListener((v, focused) -> {
            if (focused) post(this::showKeyboard);
        });
        setOnClickListener(v -> open());
        setOnApplyWindowInsetsListener((v, insets) -> {
            boolean shown = android.os.Build.VERSION.SDK_INT >= 30
                ? insets.isVisible(android.view.WindowInsets.Type.ime())
                : insets.getSystemWindowInsetBottom() > ui.dp(120);
            live = shown;
            keyboard.updatePad();
            if (connection == null || connection.getEditable().length() == 0) hint();
            return insets;
        });
        hint();
    }

    boolean isLive() { return live; }

    void open() {
        if (!isAttachedToWindow()) return;
        if (hasFocus()) showKeyboard();
        else requestFocus();
    }

    private void showKeyboard() {
        if (isAttachedToWindow() && hasFocus())
            getContext().getSystemService(InputMethodManager.class).showSoftInput(this, 0);
    }

    // Send a pending word before changing the desktop cursor or applying a shortcut.
    boolean finishDraft() {
        if (connection == null || connection.getEditable().length() == 0) return true;
        if (!connection.active()) return false;
        boolean sent = connection.send(connection.getEditable().toString());
        connection = null;
        getContext().getSystemService(InputMethodManager.class).restartInput(this);
        return sent;
    }

    private void hint() {
        String label = live ? "Typing directly on your computer" : "Tap to type on your computer";
        if (!label.contentEquals(getText())) setText(label);
    }

    @Override public boolean onCheckIsTextEditor() { return true; }

    @Override public InputConnection onCreateInputConnection(EditorInfo info) {
        info.inputType = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS;
        info.imeOptions = EditorInfo.IME_ACTION_NONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI
            | EditorInfo.IME_FLAG_NO_FULLSCREEN | EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING;
        info.initialSelStart = info.initialSelEnd = 0;
        connection = new Connection();
        hint();
        return connection;
    }

    @Override protected void onDetachedFromWindow() {
        live = false;
        connection = null;
        hint();
        super.onDetachedFromWindow();
    }

    @Override public boolean onKeyDown(int code, KeyEvent event) {
        switch (code) {
            case KeyEvent.KEYCODE_DEL: keyboard.press(42); return true;
            case KeyEvent.KEYCODE_FORWARD_DEL: keyboard.press(76); return true;
            case KeyEvent.KEYCODE_ENTER: keyboard.press(40); return true;
            case KeyEvent.KEYCODE_TAB: keyboard.press(43); return true;
            case KeyEvent.KEYCODE_DPAD_LEFT: keyboard.press(80); return true;
            case KeyEvent.KEYCODE_DPAD_UP: keyboard.press(82); return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT: keyboard.press(79); return true;
            case KeyEvent.KEYCODE_DPAD_DOWN: keyboard.press(81); return true;
            default:
                int c = event.getUnicodeChar();
                if (c >= 32 && c <= 126) {
                    if (finishDraft()) keyboard.type(String.valueOf((char)c));
                    return true;
                }
                return super.onKeyDown(code, event);
        }
    }

    private final class Connection extends BaseInputConnection {
        Connection() { super(LiveEditor.this, true); }

        private boolean active() {
            return this == connection && isAttachedToWindow() && hasFocus() && hasWindowFocus();
        }

        @Override public void closeConnection() {
            // BaseInputConnection finishes composition on close. Never send a canceled draft.
            if (this == connection) {
                connection = null;
                hint();
            }
            super.closeConnection();
        }

        @Override public boolean commitText(CharSequence text, int cursor) {
            if (!active()) return false;
            send(text.toString());
            return true;
        }

        private boolean send(String text) {
            getEditable().clear();
            hint();
            if (keyboard.type(text)) return true;
            Toast.makeText(getContext(),
                "Use US keyboard characters. For longer text, tap Type text.", Toast.LENGTH_SHORT).show();
            return false;
        }

        @Override public boolean setComposingText(CharSequence text, int cursor) {
            if (!active()) return false;
            super.setComposingText(text, cursor);
            if (text.length() == 0) hint();
            else setText("Composing…");
            return true;
        }

        @Override public boolean finishComposingText() {
            if (active() && getEditable().length() > 0)
                return commitText(getEditable().toString(), 1);
            return super.finishComposingText();
        }

        @Override public boolean deleteSurroundingText(int before, int after) {
            if (!active()) return false;
            if (before < 0 || after < 0 || before > 24 || after > 24 - before) return false;
            if (getEditable().length() > 0) return false;
            for (int i = 0; i < before; i++) keyboard.press(42);
            for (int i = 0; i < after; i++) keyboard.press(76);
            return true;
        }

        @Override public boolean deleteSurroundingTextInCodePoints(int before, int after) {
            return deleteSurroundingText(before, after);
        }

        @Override public boolean performEditorAction(int action) {
            if (!active()) return false;
            keyboard.press(40);
            return true;
        }

        @Override public boolean sendKeyEvent(KeyEvent event) {
            if (!active()) return false;
            return event.getAction() == KeyEvent.ACTION_UP || onKeyDown(event.getKeyCode(), event);
        }
    }
}
