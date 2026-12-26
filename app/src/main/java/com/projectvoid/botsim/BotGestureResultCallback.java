package com.projectvoid.botsim;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;

/**
 * Gesture result callback for the looped two-stroke gesture in
 * {@link BotAccessibilityService#f(int)}: schedules a retry on cancel and continues on
 * completion.
 * (was BotGestureResultCallback)
 */
public final class BotGestureResultCallback extends AccessibilityService.GestureResultCallback {
    public final int a;
    public final BotAccessibilityService b;

    public BotGestureResultCallback(BotAccessibilityService service, int gestureId) {
        this.b = service;
        this.a = gestureId;
    }

    @Override // android.accessibilityservice.AccessibilityService.GestureResultCallback
    public final void onCancelled(GestureDescription gestureDescription) {
        BotAccessibilityService service = this.b;
        service.e = false;
        service.a.postDelayed(new RetryLastGestureRunnable(service, this.a), 8L);
    }

    @Override // android.accessibilityservice.AccessibilityService.GestureResultCallback
    public final void onCompleted(GestureDescription gestureDescription) {
        BotAccessibilityService service = this.b;
        service.e = false;
        service.f(this.a);
    }
}
