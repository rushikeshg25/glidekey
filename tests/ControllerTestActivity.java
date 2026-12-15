package dev.glidekey;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.FrameLayout;
import java.util.ArrayList;
import java.util.Arrays;

/** Emulator-only transport fixture. This class is never packaged in GlideKey. */
public final class ControllerTestActivity extends Activity {
    private final Composer composer = new Composer();
    private ReportSender sender;
    private FrameLayout root;
    private int typed, shortcuts;

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused && getIntent().getBooleanExtra("imeTest", false)) {
            getIntent().removeExtra("imeTest");
            root.post(this::checkKeyboard);
        }
    }

    private void checkKeyboard() {
        ArrayList<byte[]> reports = new ArrayList<>();
        Input input = new Input((id, data) -> reports.add(data));
        Keyboard keys = new Keyboard(new Ui(this), input, () -> {});
        root.removeAllViews();
        root.addView(keys);
        ArrayList<View> matches = new ArrayList<>();
        keys.findViewsWithText(matches, "Ctrl", View.FIND_VIEWS_WITH_TEXT);
        View ctrl = matches.get(0);
        keys.findViewsWithText(matches, "Tap to type", View.FIND_VIEWS_WITH_TEXT);
        LiveEditor editor = (LiveEditor) matches.get(1);
        editor.requestFocus();
        InputConnection ime = editor.onCreateInputConnection(new EditorInfo());
        ime.setComposingText("a", 1);
        ime.setComposingText("ab", 1);
        if (!reports.isEmpty()) throw new AssertionError("Sent unfinished composition");
        keys.press(43);
        if (ime.commitText("ab", 1)) throw new AssertionError("Accepted a stale callback");
        ime = editor.onCreateInputConnection(new EditorInfo());
        ctrl.performClick();
        ime.commitText("C", 1);
        ctrl.performClick();
        ime.commitText("x☃", 1);
        ime.commitText("d", 1);
        ime.setComposingText("discard", 1);
        ime.closeConnection();
        byte[][] expected = {Keys.press(0, 4), Keys.press(0, 5), Keys.press(0, 43),
            Keys.press(Keys.CTRL, 6), Keys.press(0, 7)};
        if (reports.size() != expected.length * 2) throw new AssertionError("Unexpected key count");
        for (int i = 0; i < expected.length; i++)
            if (!Arrays.equals(reports.get(i*2), expected[i])
                    || !Arrays.equals(reports.get(i*2+1), new byte[8]))
                throw new AssertionError("Incorrect key or release " + i);
        root.setContentDescription("Composition passed");
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);
        Ui.fitWindow(root);
        setContentView(root);
        sender = new ReportSender(this::receive, () -> { throw new AssertionError(); });
        render();
    }

    @Override public void onConfigurationChanged(android.content.res.Configuration config) {
        super.onConfigurationChanged(config);
        render();
    }

    private void render() {
        root.removeAllViews();
        View controls = new Controller(new Ui(this), new Input(sender), composer, "Ubuntu", this::finish).view();
        root.addView(controls);
    }

    private boolean receive(int id, byte[] data) {
        String event;
        if (id == Hid.MOUSE) {
            if (data[0] == 2) event = "Right click";
            else if (data[1] != 0 || data[2] != 0) event = "Pointer moved";
            else return true;
        } else {
            if (data[2] == 0) return true;
            if (data[0] == Keys.CTRL && data[2] == 43) event = "Ctrl Tab " + (++shortcuts);
            else if (data[0] == 0 && data[2] == 10 && typed == 0) event = "Live g";
            else if (data[0] == 0 && data[2] == 42) event = "Backspace";
            else if (data[0] == 0 && data[2] == 40) event = "Enter";
            else if (data[0] == Keys.CTRL && data[2] == 6) event = "Copy";
            else if (data[0] == 0 && data[2] == 69) event = "F12 pressed";
            else {
                if (!java.util.Arrays.equals(data, Keys.character("GlideKey42".charAt(typed++), false)))
                    throw new AssertionError("Unexpected typed key");
                event = "Typed " + typed;
            }
        }
        root.post(() -> root.setContentDescription(event));
        return true;
    }

    @Override protected void onDestroy() {
        composer.dismiss();
        sender.stop(() -> {});
        super.onDestroy();
    }
}
