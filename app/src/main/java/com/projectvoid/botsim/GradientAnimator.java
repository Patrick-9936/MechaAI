package com.projectvoid.botsim;

import android.animation.ValueAnimator;
import android.os.SystemClock;

/**
 * Animator update listener for {@link GradientTextView}; throttles colour updates to 80 ms.
 * (was GradientAnimator)
 */
public final class GradientAnimator implements ValueAnimator.AnimatorUpdateListener {
    public final GradientTextView a;

    public GradientAnimator(GradientTextView view) {
        this.a = view;
    }

    @Override // android.animation.ValueAnimator.AnimatorUpdateListener
    public final void onAnimationUpdate(ValueAnimator valueAnimator) {
        long now = SystemClock.uptimeMillis();
        GradientTextView view = this.a;
        if (now - view.d < 80) {
            return;
        }
        view.d = now;
        view.setTextColor(((Integer) valueAnimator.getAnimatedValue()).intValue());
    }
}
