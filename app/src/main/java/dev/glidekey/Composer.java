package dev.glidekey;

import android.app.AlertDialog;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;

/** Keep text only in the open dialog. Never replay a queue after a disconnect. */
final class Composer {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private AlertDialog dialog;

    void show(Ui ui, Input input) {
        dismiss();
        EditText text = new EditText(ui.context);
        text.setHint("Text to type");
        text.setMinLines(2);
        text.setMaxLines(5);
        text.setFilters(new InputFilter[]{new InputFilter.LengthFilter(500)});
        text.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
            | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        text.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        text.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        text.setSaveEnabled(false);
        android.widget.FrameLayout frame = new android.widget.FrameLayout(ui.context);
        ui.pad(frame, 22, 8);
        frame.addView(text);
        dialog = new AlertDialog.Builder(ui.context)
            .setTitle("Type text")
            .setMessage("Use a US keyboard layout on your computer. Each new line presses Enter.")
            .setView(frame)
            .setPositiveButton("Send", null).setNegativeButton("Cancel", null).create();
        dialog.setOnDismissListener(d -> handler.removeCallbacksAndMessages(null));
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        dialog.show();
        text.requestFocus();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String value = text.getText().toString();
            if (value.isEmpty()) {
                text.setError("Enter some text first.");
                return;
            }
            for (int i = 0; i < value.length(); i++) {
                if (Keys.character(value.charAt(i), false) == null) {
                    text.setSelection(i);
                    text.setError("Unsupported character at position " + (i + 1) + ". Use US keyboard characters.");
                    return;
                }
            }
            v.setEnabled(false);
            text.setEnabled(false);
            handler.post(new Runnable() {
                int index;
                @Override public void run() {
                    // Keep at most one composed key in flight on a slow link.
                    if (input.busy()) {
                        handler.postDelayed(this, 4);
                        return;
                    }
                    if (!input.type(Keys.character(value.charAt(index), input.capsLock))) {
                        dismiss();
                        return;
                    }
                    if (++index == value.length()) dismiss();
                    else handler.postDelayed(this, 12);
                }
            });
        });
    }

    void dismiss() {
        handler.removeCallbacksAndMessages(null);
        if (dialog != null) dialog.dismiss();
        dialog = null;
    }
}
