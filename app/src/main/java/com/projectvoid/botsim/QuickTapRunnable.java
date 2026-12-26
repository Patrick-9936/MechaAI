package com.projectvoid.botsim;

import android.accessibilityservice.GestureDescription;
import android.util.DisplayMetrics;
import android.view.WindowManager;

/**
 * Queued quick tap (normalized screen fractions):
 * - ADB mode: enqueue the tap for {@link AdbInput}'s animation loop;
 * - accessibility mode: inject a jittered quick tap gesture directly;
 * - callback mode: invoke a {@link TapResultCallback} as success.
 * (was QuickTapRunnable)
 */
public final class QuickTapRunnable implements Runnable {
    public static final int MODE_CALLBACK = 0;
    public static final int MODE_ADB = 1;
    public static final int MODE_ACCESSIBILITY = 2;

    public final int a;
    public final float b;
    public final float c;
    public final Object d;

    /** Callback mode: reports a successful tap (x, y). */
    public QuickTapRunnable(TapResultCallback callback, float x, float y) {
        this.a = MODE_CALLBACK;
        this.d = callback;
        this.b = x;
        this.c = y;
    }

    /** ADB mode: enqueue a tap at normalized (x, y). */
    public QuickTapRunnable(AdbInput adbInput, float x, float y) {
        this.a = MODE_ADB;
        this.d = adbInput;
        this.b = x;
        this.c = y;
    }

    /** Accessibility mode: quick tap at normalized (x, y). */
    public QuickTapRunnable(BotAccessibilityService service, float x, float y) {
        this.a = MODE_ACCESSIBILITY;
        this.d = service;
        this.b = x;
        this.c = y;
    }

    @Override // java.lang.Runnable
    public final void run() {
        switch (this.a) {
            case MODE_CALLBACK:
                ((TapResultCallback) this.d).b(this.b, this.c, true);
                break;
            case MODE_ADB: {
                AdbInput adb = (AdbInput) this.d;
                adb.t();
                adb.E.add(new float[]{
                        AdbInput.f(adb.e, this.b * adb.e),
                        AdbInput.f(adb.f, this.c * adb.f)
                });
                if (!adb.G) {
                    adb.G = true;
                    adb.o.post(adb.H);
                }
                break;
            }
            default: {
                BotAccessibilityService service = (BotAccessibilityService) this.d;
                float fx = this.b;
                float fy = this.c;
                WindowManager wm = (WindowManager) service.getSystemService("window");
                if (wm == null) {
                    break;
                }
                DisplayMetrics metrics = new DisplayMetrics();
                wm.getDefaultDisplay().getRealMetrics(metrics);
                float jitter = Math.min(metrics.widthPixels, metrics.heightPixels) * 0.009f;
                float x = BotAccessibilityService.e(metrics.widthPixels, Jitter.b(jitter) + (metrics.widthPixels * fx));
                float y = BotAccessibilityService.e(metrics.heightPixels, Jitter.b(jitter) + (metrics.heightPixels * fy));
                BotState.c(fx, fy, BotAccessibilityService.l.isEmpty() ? "ТАП (БОЙ)" : BotAccessibilityService.l);
                BotAccessibilityService.l = "";
                GestureDescription gesture = new GestureDescription.Builder()
                        .addStroke(new GestureDescription.StrokeDescription(
                                BotAccessibilityService.h(x, y, x, y), 0L, Jitter.a(60L, 20L)))
                        .build();
                service.dispatchGesture(gesture, null, service.a);
                break;
            }
        }
    }
}
