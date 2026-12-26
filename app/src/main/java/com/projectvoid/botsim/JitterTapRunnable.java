package com.projectvoid.botsim;

import android.util.DisplayMetrics;
import android.view.WindowManager;

/**
 * Tap at a normalized screen position:
 * - ADB mode (used by the lobby auto-swipe): releases the joystick pointer slot and posts
 *   the success callback;
 * - accessibility mode: Jittered quick tap via the accessibility service, validating that
 *   the point is not covered by the floating overlay; passes the result to the callback.
 * (was JitterTapRunnable)
 */
public final class JitterTapRunnable implements Runnable {
    public final boolean adbMode;
    public final AdbInput adb;
    public final BotAccessibilityService service;
    public final TapResultCallback callback;
    public final float x;
    public final float y;

    /** ADB variant: release joystick and report the tap. */
    public JitterTapRunnable(AdbInput adb, TapResultCallback callback, float x, float y) {
        this.adbMode = true;
        this.adb = adb;
        this.service = null;
        this.callback = callback;
        this.x = x;
        this.y = y;
    }

    /** Accessibility variant: jittered tap at normalized (x, y). */
    public JitterTapRunnable(BotAccessibilityService service, float x, float y, TapResultCallback callback) {
        this.adbMode = false;
        this.adb = null;
        this.service = service;
        this.callback = callback;
        this.x = x;
        this.y = y;
    }

    @Override // java.lang.Runnable
    public final void run() {
        if (this.adbMode) {
            AdbInput adb = this.adb;
            adb.r(adb.l);
            AdbInput.I.post(new QuickTapRunnable(this.callback, this.x, this.y));
            return;
        }
        BotAccessibilityService service = this.service;
        WindowManager wm = (WindowManager) service.getSystemService("window");
        DisplayMetrics metrics = new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(metrics);
        float jitter = Math.min(metrics.widthPixels, metrics.heightPixels) * 0.009f;
        float tx = BotAccessibilityService.e(metrics.widthPixels, Jitter.b(jitter) + (metrics.widthPixels * this.x));
        float ty = BotAccessibilityService.e(metrics.heightPixels, Jitter.b(jitter) + (metrics.heightPixels * this.y));
        BotState.c(this.x, this.y, BotAccessibilityService.l.isEmpty() ? "ТАП МЕНЮ" : BotAccessibilityService.l);
        BotAccessibilityService.l = "";
        if (!BotState.a(tx, ty)) {
            int id = service.i + 1;
            service.i = id;
            service.k();
            service.c(id, tx, ty, System.currentTimeMillis() + 1500, this.callback);
        } else {
            BotAccessibilityService.j(this.callback, false, "OVERLAY_BLOCKED", tx, ty);
        }
    }
}
