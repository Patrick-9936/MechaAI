package com.projectvoid.botsim;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import java.util.Locale;

/**
 * Full-screen overlay view: draws module debug layers (when DEBUG VISION is on) and recent
 * AI tap markers with fading alpha.
 * (was OverlayCanvas)
 */
public final class OverlayCanvas extends View {
    public static final int[] i = {-11751600, -14247169, -43401, -5194043};
    public final Paint a;
    public final Paint b;
    public final Paint c;
    public final Paint d;
    public final Paint e;
    public final Paint f;
    public final Paint g;
    public final Paint h;

    public OverlayCanvas(OverlayService overlayService) {
        super(overlayService);
        Paint stroke = new Paint(1);
        this.a = stroke;
        Paint textSmall = new Paint(1);
        this.b = textSmall;
        Paint tapDot = new Paint(1);
        this.c = tapDot;
        Paint tapText = new Paint(1);
        this.d = tapText;
        Paint tapRing = new Paint(1);
        this.e = tapRing;
        Paint fill = new Paint();
        this.f = fill;
        Paint strokeThin = new Paint(1);
        this.g = strokeThin;
        Paint textOther = new Paint(1);
        this.h = textOther;
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(3.0f);
        textSmall.setTextSize(28.0f);
        textSmall.setShadowLayer(2.0f, 0.0f, 0.0f, -16777216);
        tapDot.setStyle(Paint.Style.FILL);
        tapDot.setColor(-50384);
        tapRing.setStyle(Paint.Style.STROKE);
        tapRing.setStrokeWidth(4.0f);
        tapRing.setColor(-50384);
        tapText.setTextSize(30.0f);
        tapText.setColor(-1);
        tapText.setShadowLayer(3.0f, 0.0f, 0.0f, -16777216);
        fill.setStyle(Paint.Style.FILL);
        strokeThin.setStyle(Paint.Style.STROKE);
        strokeThin.setStrokeWidth(3.0f);
        strokeThin.setColor(-5317);
        textOther.setTextSize(24.0f);
        textOther.setColor(-5317);
        textOther.setShadowLayer(2.0f, 0.0f, 0.0f, -16777216);
    }

    @Override // android.view.View
    public final void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        if (BotState.m && OverlayCaptureGuard.b(this, canvas)) {
            UltimateDetector.b(canvas);
            OverlayTracker.a(this, canvas);
        }
        if (BotState.n) {
            long now = System.currentTimeMillis();
            int count = BotState.w;
            int total = BotState.v;
            for (int i4 = 0; i4 < count; i4++) {
                int idx = (((total - 1) - i4) + 1600) % 16;
                long age = now - BotState.u[idx];
                if (age > 4000) {
                    continue;
                }
                float alpha = Math.max(0.25f, 1.0f - (age / 4000.0f));
                float[] xs = BotState.r;
                float x = xs[idx] * width;
                float[] ys = BotState.s;
                float y = ys[idx] * height;
                String label = BotState.t[idx];
                int alphaInt = (int) (alpha * 255.0f);
                this.c.setAlpha(alphaInt);
                this.e.setAlpha(alphaInt);
                this.d.setAlpha(alphaInt);
                canvas.drawCircle(x, y, 18.0f, this.c);
                canvas.drawCircle(x, y, 34.0f, this.e);
                String text = String.format(Locale.US, "%.2f,%.2f", Float.valueOf(xs[idx]), Float.valueOf(ys[idx]));
                if (label != null && !label.isEmpty()) {
                    text = text + " · " + label;
                }
                float textY = y - 44.0f;
                if (textY < 40.0f) {
                    textY = y + 60.0f;
                }
                canvas.drawText(text, Math.max(8.0f, x - 60.0f), textY, this.d);
            }
        }
    }
}
