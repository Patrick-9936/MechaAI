package com.projectvoid.botsim;

import android.os.SystemClock;

/**
 * Small helper posted on the ADB touch handler:
 * 0 = reset all pointer slots, 1 = mark last activity timestamp.
 * (was AdbInputRunnable)
 */
public final class AdbInputRunnable implements Runnable {
    public final int a;
    public final AdbInput b;

    public AdbInputRunnable(AdbInput adb, int action) {
        this.a = action;
        this.b = adb;
    }

    @Override // java.lang.Runnable
    public final void run() {
        if (this.a == 0) {
            this.b.v();
        } else {
            this.b.u = SystemClock.uptimeMillis();
        }
    }
}
