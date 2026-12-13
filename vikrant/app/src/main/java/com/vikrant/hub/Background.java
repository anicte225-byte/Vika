package com.vikrant.hub;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;
import java.util.Random;

/** Gehra gradient, upar udte hue chamakte particles. */
public class Background extends View {
    private static final int COUNT = 60;
    private final float[][] dots = new float[COUNT][4];   // x, y, size, speed
    private final Paint sky = new Paint();
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);

    public Background(Context c) {
        super(c);
        Random r = new Random();
        for (float[] d : dots) {
            d[0] = r.nextFloat(); d[1] = r.nextFloat();
            d[2] = 3 + r.nextFloat() * 9; d[3] = 0.015f + r.nextFloat() * 0.04f;
        }
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        sky.setShader(new LinearGradient(0, 0, w, h,
                new int[]{0xFF120C1F, 0xFF3A1E2B, 0xFF0B0B14}, null, Shader.TileMode.CLAMP));
    }

    @Override protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        canvas.drawRect(0, 0, w, h, sky);
        float t = SystemClock.uptimeMillis() / 1000f;
        for (float[] d : dots) {
            float y = ((d[1] - t * d[3]) % 1f + 1f) % 1f;
            float x = d[0] * w + (float) Math.sin(t + d[1] * 10) * 24;
            glow.setColor(0x22FFB27A);
            canvas.drawCircle(x, y * h, d[2] * 3, glow);
            glow.setColor(0xAAFFD2A8);
            canvas.drawCircle(x, y * h, d[2] / 2, glow);
        }
        postInvalidateOnAnimation();
    }
}
