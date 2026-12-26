package com.projectvoid.botsim;

/**
 * Posts a {@link GestureStrokeSpec} to the accessibility service on its main handler.
 * (was GestureCommandRunnable)
 */
public final class GestureCommandRunnable implements Runnable {
    public final int a;
    public final BotAccessibilityService b;
    public final GestureStrokeSpec c;

    public GestureCommandRunnable(BotAccessibilityService service, GestureStrokeSpec spec, int unused) {
        this.a = unused;
        this.b = service;
        this.c = spec;
    }

    @Override // java.lang.Runnable
    public final void run() {
        this.b.a(this.c);
    }
}
