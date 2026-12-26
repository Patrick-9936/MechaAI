package com.projectvoid.botsim;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.view.Display;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.PathInterpolator;

/** Small UI motion helpers (page/panel entrance animations, high refresh-rate window). */
public final class Motion {
    private static final PathInterpolator CURVE = new PathInterpolator(0.18f, 0.83f, 0.22f, 1.0f);

    private static void animateIn(View view, float startScale, float startTranslationY, int duration) {
        view.animate().cancel();
        if (!ValueAnimator.areAnimatorsEnabled()) {
            view.setAlpha(1.0f);
            view.setScaleX(1.0f);
            view.setScaleY(1.0f);
            view.setTranslationY(0.0f);
            return;
        }
        view.setAlpha(0.68f);
        view.setTranslationY(startTranslationY * view.getResources().getDisplayMetrics().density);
        view.setScaleX(startScale);
        view.setScaleY(startScale);
        view.animate().alpha(1.0f).translationY(0.0f).scaleX(1.0f).scaleY(1.0f).setDuration(duration).setInterpolator(CURVE).start();
    }

    public static void page(View view) {
        animateIn(view, 1.0f, 6.0f, 155);
    }

    public static void panel(View view, boolean z) {
        if (!z) {
            view.animate().cancel();
            return;
        }
        view.setPivotX(0.0f);
        view.setPivotY(0.0f);
        animateIn(view, 0.94f, -4.0f, 185);
    }

    public static void window(Activity activity) {
        Window window = activity.getWindow();
        Display defaultDisplay = activity.getWindowManager().getDefaultDisplay();
        if (defaultDisplay == null) {
            return;
        }
        Display.Mode mode = defaultDisplay.getMode();
        float refreshRate = mode.getRefreshRate();
        for (Display.Mode mode2 : defaultDisplay.getSupportedModes()) {
            if (mode2.getPhysicalWidth() == mode.getPhysicalWidth() && mode2.getPhysicalHeight() == mode.getPhysicalHeight()) {
                refreshRate = Math.max(refreshRate, mode2.getRefreshRate());
            }
        }
        WindowManager.LayoutParams attributes = window.getAttributes();
        if (refreshRate <= 60.0f || attributes.preferredRefreshRate == refreshRate) {
            return;
        }
        attributes.preferredRefreshRate = refreshRate;
        window.setAttributes(attributes);
    }
}
