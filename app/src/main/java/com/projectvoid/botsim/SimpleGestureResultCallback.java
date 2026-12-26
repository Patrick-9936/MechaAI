package com.projectvoid.botsim;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;

/**
 * Gesture result callback for single taps/swipes dispatched by
 * {@link BotAccessibilityService}: forwards success/failure to the {@link TapResultCallback}.
 * (was SimpleGestureResultCallback)
 */
public final class SimpleGestureResultCallback extends AccessibilityService.GestureResultCallback {
    public final TapResultCallback a;
    public final float b;
    public final float c;

    public SimpleGestureResultCallback(TapResultCallback callback, float x, float y) {
        this.a = callback;
        this.b = x;
        this.c = y;
    }

    @Override // android.accessibilityservice.AccessibilityService.GestureResultCallback
    public final void onCancelled(GestureDescription gestureDescription) {
        BotAccessibilityService.j(this.a, false, "CANCELLED", this.b, this.c);
    }

    @Override // android.accessibilityservice.AccessibilityService.GestureResultCallback
    public final void onCompleted(GestureDescription gestureDescription) {
        BotAccessibilityService.j(this.a, true, "COMPLETED", this.b, this.c);
    }
}
