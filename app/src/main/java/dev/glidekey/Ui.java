package dev.glidekey;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.os.Build;
import android.widget.*;

final class Ui {
    static final int BG = 0xff10151c, PANEL = 0xff1a222d, KEY = 0xff2b3746,
        TEXT = 0xfff3f7fa, MUTED = 0xffb2c0d0, MINT = 0xff89f1cd,
        DARK = 0xff0c2822, SOFT = 0xff203e3c, WARNING = 0xffffc390;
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
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(active ? 0x33000000 : 0x44ffffff),
            shape(active ? MINT : KEY, 14), null));
    }

    LinearLayout heading(String status) {
        boolean stack = context.getResources().getConfiguration().fontScale > 1.3f
            && context.getResources().getConfiguration().screenWidthDp < 480;
        LinearLayout row = box(true);
        ImageView mark = new ImageView(context);
        mark.setImageDrawable(context.getApplicationInfo().loadIcon(context.getPackageManager()));
        row.addView(mark, dp(38), dp(38));
        add(row, label("GlideKey", 22, TEXT, true), 1, 10);
        TextView pill = label(status, 13, MINT, true);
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
