package dev.glidekey;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import static dev.glidekey.Ui.*;

final class Trackpad extends View {
    private final Input input;
    private final Ui ui;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int slop;
    private float x, y, startX, startY;
    private final float density;
    private boolean multi, moved, drag;
    private int fingers;
    float speed = 1.5f;

    Trackpad(Ui ui, Input input) {
        super(ui.context);
        this.input = input;
        this.ui = ui;
        density = getResources().getDisplayMetrics().density;
        slop = Math.min(ui.dp(4), ViewConfiguration.get(getContext()).getScaledTouchSlop());
        setBackground(ui.shape(PANEL, 24));
        setMinimumHeight(ui.dp(140));
        setClickable(true);
        setFocusable(true);
        setContentDescription("Trackpad. Tap to click, move one finger to point, two to scroll.");
    }

    void drag(boolean on) {
        drag = on;
        input.button(on ? 1 : 0);
        invalidate();
    }

    @Override public boolean performClick() {
        super.performClick();
        if (!drag) input.click(1);
        return true;
    }

    private float centerY(MotionEvent e) {
        return e.getPointerCount() == 1 ? e.getY() : (e.getY(0) + e.getY(1)) / 2;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                requestUnbufferedDispatch(e);
                getParent().requestDisallowInterceptTouchEvent(true);
                x = startX = e.getX();
                y = startY = e.getY();
                multi = moved = false;
                fingers = 1;
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                multi = true;
                fingers = e.getPointerCount();
                startY = y = centerY(e);
                if (fingers > 2) moved = true;
                break;
            case MotionEvent.ACTION_POINTER_UP:
                fingers = e.getPointerCount() - 1;
                break;
            case MotionEvent.ACTION_MOVE:
                float nx = e.getX(), ny = centerY(e);
                if (multi && fingers < 2) break;
                if (!moved && (Math.abs(nx - startX) > slop || Math.abs(ny - startY) > slop))
                    moved = true;
                if (moved) {
                    if (!multi) input.move((nx - x) * speed / density, (ny - y) * speed / density, 0);
                    else if (e.getPointerCount() == 2 && !drag) input.move(0, 0, (y - ny) / ui.dp(14));
                    x = nx;
                    y = ny;
                }
                break;
            case MotionEvent.ACTION_UP:
                if (!moved && !drag && e.getEventTime() - e.getDownTime() < 350) {
                    if (multi) input.click(2);
                    else performClick();
                }
                // Fall through to end tracking.
            case MotionEvent.ACTION_CANCEL:
                if (moved) input.finishMotion();
                fingers = 0;
                getParent().requestDisallowInterceptTouchEvent(false);
                break;
        }
        postInvalidateOnAnimation();
        return true;
    }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (fingers == 0) {
            paint.setColor(drag ? MINT : MUTED);
            if (getHeight() > ui.dp(150)) {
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
            c.drawText(drag ? "Tap Drop to release" : "Two fingers to scroll",
                getWidth()/2f, getHeight()/2f + ui.dp(getHeight() > ui.dp(150) ? 26 : 5), paint);
        }
        if (fingers > 0) {
            paint.setColor(0x5589f1cd);
            c.drawCircle(x, y, ui.dp(26), paint);
            paint.setColor(MINT);
            c.drawCircle(x, y, ui.dp(6), paint);
        }
    }
}
