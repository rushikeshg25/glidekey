package dev.glidekey;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;

/** Emulator-only transport fixture. This class is never packaged in GlideKey. */
public final class ControllerTestActivity extends Activity {
    private final Composer composer = new Composer();
    private ReportSender sender;
    private FrameLayout root;
    private int typed, shortcuts;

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
