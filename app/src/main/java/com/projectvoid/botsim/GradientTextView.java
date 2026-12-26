package com.projectvoid.botsim;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.ContextWrapper;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.TextPaint;
import android.view.animation.LinearInterpolator;
import android.widget.TextView;

/**
 * TextView with animated rainbow gradient fill and dark outline (credits labels).
 * (was GradientTextView)
 */
public final class GradientTextView extends TextView {
    public static final int[] e = {-37177, -5745161, -1, -13058568, -37177};
    public final int a;
    public final float b;
    public ValueAnimator c;
    public long d;

    public GradientTextView(ContextWrapper context) {
        super(context);
        new Paint(1);
        this.a = -16777216;
        this.b = UiKit.d(context, 2.5f);
        setShadowLayer(UiKit.d(context, 3.0f), 0.0f, UiKit.d(context, 2.0f), -1442840576);
        a();
    }

    public final void a() {
        ValueAnimator animator = this.c;
        if (animator == null || !animator.isRunning()) {
            ArgbEvaluator evaluator = new ArgbEvaluator();
            int[] colors = e;
            Integer[] frames = new Integer[5];
            for (int i = 0; i < 5; i++) {
                frames[i] = Integer.valueOf(colors[i]);
            }
            ValueAnimator valueAnimator = ValueAnimator.ofObject(evaluator, frames);
            this.c = valueAnimator;
            valueAnimator.setDuration(4000L);
            this.c.setRepeatCount(-1);
            this.c.setRepeatMode(1);
            this.c.setInterpolator(new LinearInterpolator());
            this.c.addUpdateListener(new GradientAnimator(this));
            this.c.start();
        }
    }

    @Override // android.widget.TextView, android.view.View
    public final void onAttachedToWindow() {
        super.onAttachedToWindow();
        a();
    }

    @Override // android.view.View
    public final void onDetachedFromWindow() {
        ValueAnimator animator = this.c;
        if (animator != null) {
            animator.cancel();
            this.c = null;
        }
        super.onDetachedFromWindow();
    }

    @Override // android.widget.TextView, android.view.View
    public final void onDraw(Canvas canvas) {
        TextPaint paint = getPaint();
        int currentTextColor = getCurrentTextColor();
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(this.b);
        paint.setColor(this.a);
        super.onDraw(canvas);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(currentTextColor);
        super.onDraw(canvas);
    }
}
