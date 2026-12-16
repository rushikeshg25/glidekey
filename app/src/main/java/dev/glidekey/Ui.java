package dev.glidekey;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.os.Build;
import android.widget.*;

final class Ui {
    static final int BG = 0xff18191b, PANEL = 0xff26282b, KEY = 0xff383b40,
        TEXT = 0xfff5f2eb, MUTED = 0xffb5b7bb, ACCENT = 0xffffad62,
        DARK = 0xff221a12, SOFT = 0xff403226, WARNING = 0xffff997d,
        EDGE = 0xff494c51;
    final Context context;

    final Gestures.Options options;

    Ui(Context context) {
        this.context = context;
        options = Preferences.read(context);
    }

    void tick(View v) {
        if (options.haptics) v.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
    }

    static void fitWindow(View root) {
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets safe = insets.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            } else {
                v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
    }

    int dp(float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    LinearLayout box(boolean horizontal) {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(horizontal ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        return box;
    }

    void pad(View view, int x, int y) {
        view.setPadding(dp(x), dp(y), dp(x), dp(y));
    }

    void add(LinearLayout parent, View child, float weight, int gap) {
        boolean row = parent.getOrientation() == LinearLayout.HORIZONTAL;
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
            row ? (weight > 0 ? 0 : -2) : -1, !row && weight > 0 ? 0 : -2, weight);
        if (row) p.leftMargin = dp(gap);
        else p.topMargin = dp(gap);
        parent.addView(child, p);
    }

    TextView label(String value, int size, int color, boolean bold) {
        TextView v = new TextView(context);
        v.setText(value);
        v.setTextColor(color);
        v.setTextSize(size);
        v.setIncludeFontPadding(false);
        v.setLineSpacing(0, 1.12f);
        v.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return v;
    }

    Button action(String text, boolean primary, Runnable click) {
        Button b = new Button(context);
        b.setAllCaps(false);
        b.setText(text);
        b.setTextSize(15);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setLetterSpacing(0);
        b.setGravity(Gravity.CENTER);
        b.setMinimumWidth(0);
        b.setMinWidth(0);
        b.setMinHeight(dp(48));
        b.setMinimumHeight(dp(48));
        b.setStateListAnimator(null);
        pad(b, 14, 10);
        paint(b, primary);
        b.setOnClickListener(v -> click.run());
        return b;
    }

    void paint(Button b, boolean active) {
        b.setTextColor(active ? DARK : TEXT);
        GradientDrawable face = shape(active ? ACCENT : KEY, 10);
        face.setStroke(dp(1), active ? 0xffffc18a : EDGE);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(active ? 0x33000000 : 0x33ffffff),
            face, null));
    }

    void keycap(Button b, boolean active) {
        b.setTextColor(active ? DARK : TEXT);
        GradientDrawable face = shape(active ? ACCENT : KEY, 9);
        face.setStroke(dp(1), active ? 0xffffc592 : 0xff505359);
        LayerDrawable raised = new LayerDrawable(new Drawable[]{
            shape(active ? 0xffab5e26 : 0xff111214, 9), face
        });
        raised.setLayerInset(1, 0, 0, 0, dp(3));
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, shape(active ? 0xffee964e : 0xff505359, 9));
        states.addState(new int[]{android.R.attr.state_focused}, shape(active ? ACCENT : 0xff575a60, 9));
        states.addState(new int[0], raised);
        b.setBackground(states);
    }

    Button quiet(String title, Runnable action) {
        Button b = action(title, false, action);
        b.setTextColor(MUTED);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff), null, shape(KEY, 10)));
        return b;
    }

    LinearLayout heading(String status) {
        boolean stack = context.getResources().getConfiguration().fontScale > 1.3f
            && context.getResources().getConfiguration().screenWidthDp < 480;
        LinearLayout row = box(true);
        ImageView mark = new ImageView(context);
        mark.setImageDrawable(context.getApplicationInfo().loadIcon(context.getPackageManager()));
        row.addView(mark, dp(38), dp(38));
        add(row, label("GlideKey", 22, TEXT, true), 1, 10);
        TextView pill = label(status, 13, ACCENT, true);
        pill.setBackground(shape(SOFT, 24));
        pad(pill, 14, 8);
        if (stack) {
            LinearLayout header = box(false);
            add(header, row, 0, 0);
            LinearLayout statusRow = box(true);
            add(statusRow, pill, 0, 0);
            add(header, statusRow, 0, 12);
            return header;
        }
        add(row, pill, 0, 6);
        return row;
    }
}
