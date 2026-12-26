package com.projectvoid.botsim;

import android.accessibilityservice.GestureDescription;
import android.graphics.Path;

/** Swipe implementation backed by BotAccessibilityService or Shizuku taps (was AccessibilitySwipeAction). */
public final class AccessibilitySwipeAction implements SwipeAction {
    @Override // com.projectvoid.botsim.SwipeAction
    public boolean a() {
        return SwipeBridge.center();
    }

    @Override // com.projectvoid.botsim.SwipeAction
    public boolean b(float f, float f2, float f3, float f4, int i, int i2) {
        BotAccessibilityService botAccessibilityService = BotAccessibilityService.m;
        if (botAccessibilityService == null) {
            float f5 = i;
            float f6 = f * f5;
            float f7 = i2;
            return SwipeBridge.slide(f6, f2 * f7, f3 * f5, f4 * f7, i, i2);
        }
        Path path = new Path();
        float f8 = i;
        float f9 = i2;
        path.moveTo(f * f8, f2 * f9);
        path.lineTo(f3 * f8, f4 * f9);
        return botAccessibilityService.dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path, 0L, 150L)).build(), null, null);
    }
}
