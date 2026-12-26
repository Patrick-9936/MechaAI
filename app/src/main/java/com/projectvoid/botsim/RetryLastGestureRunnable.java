package com.projectvoid.botsim;

/**
 * Re-posts the gesture loop after a cancelled/failed accessibility gesture.
 * (was RetryLastGestureRunnable)
 */
public final class RetryLastGestureRunnable implements Runnable {
    public final BotAccessibilityService a;
    public final int b;

    public RetryLastGestureRunnable(BotAccessibilityService service, int gestureId) {
        this.a = service;
        this.b = gestureId;
    }

    @Override // java.lang.Runnable
    public final void run() {
        this.a.f(this.b);
    }
}
