package com.projectvoid.botsim;

import android.content.Context;

/**
 * Delayed ADB binding steps:
 * 0 = 25s UserService bind timeout,
 * 1 = retry binding after 700 ms,
 * 2 = reconnect check after the service disconnected.
 * (was AdbBindRunnable)
 */
public final class AdbBindRunnable implements Runnable {
    public final int a;
    public final Context b;

    public AdbBindRunnable(Context context, int step) {
        this.a = step;
        this.b = context;
    }

    @Override // java.lang.Runnable
    public final void run() {
        switch (this.a) {
            case 0: {
                Context context = this.b;
                if (AdbInput.L) {
                    AdbInput.L = false;
                    AdbInput.O = L10n.c("UserService не ответил за 25с (попытка ") + AdbInput.P + ")";
                    AdbInput.w(context);
                }
                break;
            }
            case 1:
                AdbInput.d(this.b);
                break;
            case 2: {
                Context context = this.b;
                if (AdbInput.K == null || AdbInput.K.a == null) {
                    AdbInput.a(context);
                }
                break;
            }
            default:
                break;
        }
    }
}
