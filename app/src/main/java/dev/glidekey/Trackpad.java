package dev.glidekey;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import static dev.glidekey.Ui.*;

final class Trackpad extends View {
    private final Input input;
    private final Ui ui;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Gestures gestures;
    private final boolean mini;
    private final float density;
    java.util.function.BooleanSupplier beforeTouch;
    private boolean drag, touching;
    private float x, y;
    private final Runnable coast = new Runnable() {
        @Override public void run() {
            if (gestures.frame(SystemClock.uptimeMillis())) postOnAnimation(this);
        }
    };

    Trackpad(Ui ui, Input input, boolean mini) {
        super(ui.context);
        this.ui = ui;
        this.input = input;
        this.mini = mini;
        density = getResources().getDisplayMetrics().density;
        gestures = new Gestures(input, ui.options, () -> ui.tick(this));
        setBackground(ui.shape(PANEL, mini ? 16 : 24));
        setClickable(true);
        setFocusable(!mini);
        setContentDescription((mini ? "Mini trackpad" : "Trackpad") + ". Tap to click, slide to move, two fingers to scroll.");
    }

    void drag(boolean on) {
        drag = on;
        gestures.lock(on);
        invalidate();
    }

    @Override public boolean performClick() {
        super.performClick();
        click(1);
        return true;
    }

    void click(int mask) {
        if (drag || (beforeTouch != null && !beforeTouch.getAsBoolean())) return;
        input.click(mask);
        ui.tick(this);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            if (beforeTouch != null && !beforeTouch.getAsBoolean()) return true;
        } else if (!touching) return true;
        int count = e.getPointerCount();
        long time = e.getEventTime();
        x = y = 0;
        for (int i = 0; i < count; i++) {
            x += e.getX(i);
            y += e.getY(i);
        }
        x /= count;
        y /= count;
        float span = count == 2 ? (float)Math.hypot(e.getX(0)-e.getX(1), e.getY(0)-e.getY(1)) / density : 0;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                removeCallbacks(coast);
                requestUnbufferedDispatch(e);
                getParent().requestDisallowInterceptTouchEvent(true);
                touching = true;
                // Fall through to establish a new centroid.
            case MotionEvent.ACTION_POINTER_DOWN:
                gestures.down(count, x / density, y / density, span, time);
                break;
            case MotionEvent.ACTION_MOVE:
                gestures.move(x / density, y / density, span, time);
                break;
            case MotionEvent.ACTION_POINTER_UP:
                gestures.lift(time);
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (e.getActionMasked() == MotionEvent.ACTION_CANCEL) gestures.cancel();
                else gestures.up(time);
                if (gestures.coasting()) postOnAnimation(coast);
                touching = false;
                getParent().requestDisallowInterceptTouchEvent(false);
                break;
        }
        postInvalidateOnAnimation();
        return true;
    }

    void cancelMotion() {
        removeCallbacks(coast);
        gestures.cancel();
        touching = false;
        invalidate();
    }

    @Override protected void onDetachedFromWindow() {
        cancelMotion();
        if (drag) drag(false);
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (touching) {
            paint.setColor(0x5589f1cd);
            c.drawCircle(x, y, ui.dp(26), paint);
            paint.setColor(ACCENT);
            c.drawCircle(x, y, ui.dp(6), paint);
            return;
        }
        paint.setColor(drag ? ACCENT : MUTED);
        boolean icon = getHeight() > ui.dp(mini ? 110 : 150);
        if (icon) {
            float mid = getWidth()/2f, top = getHeight()/2f - ui.dp(32);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(ui.dp(2));
            c.drawRoundRect(mid-ui.dp(11), top, mid+ui.dp(11), top+ui.dp(33),
                ui.dp(11), ui.dp(11), paint);
            c.drawLine(mid, top+ui.dp(7), mid, top+ui.dp(14), paint);
            paint.setStyle(Paint.Style.FILL);
        }
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(ui.dp(14));
        c.drawText(drag ? "Tap Drop to release" : mini ? "Slide to move · Tap to click" : "Two fingers to scroll",
            getWidth()/2f, getHeight()/2f + ui.dp(icon ? 26 : 5), paint);
    }
}
