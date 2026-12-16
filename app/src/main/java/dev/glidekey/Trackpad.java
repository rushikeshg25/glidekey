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
    private final float[] contacts = new float[8];
    private int visibleContacts;
    private final android.graphics.drawable.GradientDrawable surface;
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
        surface = ui.shape(PANEL, 16);
        surface.setStroke(ui.dp(1), 0xff36383c);
        setBackground(surface);
        setClickable(true);
        setFocusable(!mini);
        setContentDescription((mini ? "Mini trackpad" : "Trackpad") + ". Tap to click, slide to move, two fingers to scroll.");
    }

    void drag(boolean on) {
        drag = on;
        surface.setStroke(ui.dp(1), on ? ACCENT : 0xff36383c);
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
        float x = 0, y = 0;
        visibleContacts = 0;
        int lifted = e.getActionMasked() == MotionEvent.ACTION_POINTER_UP ? e.getActionIndex() : -1;
        for (int i = 0; i < count; i++) {
            if (i != lifted && visibleContacts < contacts.length) {
                contacts[visibleContacts++] = e.getX(i);
                contacts[visibleContacts++] = e.getY(i);
            }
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
        paint.setStyle(Paint.Style.FILL);
        if (touching) {
            for (int i = 0; i < visibleContacts; i += 2) {
                paint.setColor(0x33ffad62);
                c.drawCircle(contacts[i], contacts[i+1], ui.dp(27), paint);
                paint.setColor(ACCENT);
                c.drawCircle(contacts[i], contacts[i+1], ui.dp(5), paint);
            }
            return;
        }

        float mid = getWidth() / 2f, center = getHeight() / 2f;
        boolean tall = getHeight() > ui.dp(108);
        if (tall) {
            paint.setColor(drag ? ACCENT : 0xff72767c);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            // Small alignment marks leave the working surface clear.
            for (int i = 0; i < 4; i++) {
                c.save();
                c.translate(i % 2 == 0 ? 0 : getWidth(), i < 2 ? 0 : getHeight());
                c.scale(i % 2 == 0 ? density : -density, i < 2 ? density : -density);
                paint.setStrokeWidth(1);
                c.drawLine(16, 16, 25, 16, paint);
                c.drawLine(16, 16, 16, 25, paint);
                c.restore();
            }
            c.save();
            c.translate(mid, center - ui.dp(14));
            c.scale(density, density);
            paint.setStrokeWidth(1.8f);
            paint.setColor(drag ? ACCENT : MUTED);
            if (mini || drag) {
                c.drawRoundRect(-11,-16,11,16,11,11,paint);
                c.drawLine(0,-9,0,-4,paint);
            } else {
                c.drawRoundRect(-18,-10,-7,13,6,6,paint);
                c.drawRoundRect(-2,-14,9,9,6,6,paint);
                paint.setColor(ACCENT);
                c.drawLine(17,-9,17,9,paint);
                c.drawLine(13,-5,17,-9,paint);
                c.drawLine(21,-5,17,-9,paint);
                c.drawLine(13,5,17,9,paint);
                c.drawLine(21,5,17,9,paint);
            }
            c.restore();
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(drag ? ACCENT : MUTED);
        String hint = drag ? "Tap Drop to release" : mini ? "Slide to move" : "Two fingers to scroll";
        paint.setTextSize(14 * getResources().getDisplayMetrics().scaledDensity);
        float available = getWidth() - ui.dp(28);
        if (available <= 0) return;
        float width = paint.measureText(hint);
        if (width > available) paint.setTextSize(paint.getTextSize() * available / width);
        if (getHeight() >= paint.getTextSize() + ui.dp(6))
            c.drawText(hint, mid, center + ui.dp(tall ? 15 : 0) - (paint.ascent() + paint.descent()) / 2, paint);
    }
}
