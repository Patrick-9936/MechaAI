package com.projectvoid.botsim;

/**
 * ADB hold-tap used for UI clicks outside the game: presses pointer slot 3 at a jittered
 * normalized position, holds for a random 30-80 ms, releases and reports the tap at the
 * actual pressed coordinates. (was AdbHoldTapRunnable)
 */
public final class AdbHoldTapRunnable implements Runnable {
    public final AdbInput a;
    public final TapResultCallback b;
    public final float c;
    public final float d;
    public final boolean e;

    /** Initial press: schedules release after the hold delay. */
    public AdbHoldTapRunnable(AdbInput adb, float x, float y, TapResultCallback callback) {
        this.a = adb;
        this.b = callback;
        this.c = x;
        this.d = y;
        this.e = false;
    }

    /** Second phase: releases the pointer and reports the tap at (px, py). */
    private AdbHoldTapRunnable(AdbInput adb, TapResultCallback callback, float px, float py, boolean releaseOnly) {
        this.a = adb;
        this.b = callback;
        this.c = px;
        this.d = py;
        this.e = releaseOnly;
    }

    @Override // java.lang.Runnable
    public final void run() {
        AdbInput adb = this.a;
        if (this.e) {
            adb.r(adb.l);
            AdbInput.I.post(new QuickTapRunnable(this.b, this.c, this.d));
            return;
        }
        adb.t();
        adb.v();
        int width = adb.e;
        float px = adb.n(adb.e, AdbInput.f(width, this.c * width));
        int height = adb.f;
        float py = adb.n(adb.f, AdbInput.f(height, this.d * height));
        long delay = Jitter.a(55L, 25L);
        adb.q(adb.l, px, py);
        adb.o.postDelayed(new AdbHoldTapRunnable(adb, this.b, px, py, true), delay);
    }
}
