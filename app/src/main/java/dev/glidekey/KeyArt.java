package dev.glidekey;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Two sculpted keys. The drawing scales as a unit, including in landscape. */
final class KeyArt extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path cursor = new Path();

    KeyArt(Context context) {
        super(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        cursor.moveTo(-19, -21);
        cursor.lineTo(24, -3);
        cursor.lineTo(5, 2);
        cursor.lineTo(0, 21);
        cursor.close();
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override protected void onDraw(Canvas c) {
        float scale = Math.min(getWidth() / 264f, getHeight() / 162f);
        c.translate(getWidth() / 2f, getHeight() / 2f);
        c.scale(scale, scale);
        c.rotate(-11);
        c.translate(-55, -8);
        cap(c, 0xff807e78, 0xffc7c3b9, 0xfffffcf3, 0xffdfdcd4);
        paint.setColor(0xff303234);
        paint.setStrokeWidth(3);
        paint.setStyle(Paint.Style.STROKE);
        c.drawRoundRect(-26,-17,26,17,5,5,paint);
        paint.setStyle(Paint.Style.FILL);
        for (int y = -9; y <= 0; y += 9)
            for (int x = -18; x <= 18; x += 9)
                c.drawRoundRect(x-2,y-2,x+2,y+2,1,1,paint);
        c.drawRoundRect(-12,7,12,11,2,2,paint);

        c.translate(110, 0);
        cap(c, 0xff9e4618, 0xffed8134, 0xffffc480, 0xffff9c49);
        paint.setColor(Ui.DARK);
        c.drawPath(cursor, paint);
        paint.setStrokeWidth(6);
        c.drawLine(0,-1,16,15,paint);
        paint.setStrokeWidth(4);
        c.drawLine(-20,9,-16,9,paint);
        c.drawLine(-20,17,-10,17,paint);
    }

    private void cap(Canvas c, int base, int side, int top, int bottom) {
        paint.setColor(0x59000000);
        c.drawRoundRect(-51,-36,51,67,18,18,paint);
        paint.setAlpha(255);
        paint.setShader(new LinearGradient(-50,0,50,0, new int[]{base, side, side, base},
            new float[]{0,0.18f,0.8f,1}, Shader.TileMode.CLAMP));
        c.drawRoundRect(-50,-43,50,60,16,16,paint);
        paint.setShader(new LinearGradient(0,-46,0,44,top,bottom,Shader.TileMode.CLAMP));
        c.drawRoundRect(-47,-46,47,44,14,14,paint);
        paint.setShader(null);
        paint.setColor(0x55ffffff);
        paint.setStrokeWidth(1.5f);
        paint.setStyle(Paint.Style.STROKE);
        c.drawRoundRect(-46,-45,46,43,13,13,paint);
        paint.setStyle(Paint.Style.FILL);
    }
}
