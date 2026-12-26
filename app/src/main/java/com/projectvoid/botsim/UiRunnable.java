package com.projectvoid.botsim;

import android.accessibilityservice.GestureDescription;
import android.os.Handler;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.WindowManager;

/**
 * Multipurpose UI runnable:
 * 0 = {@link AdbInput} pointer animation / queue pump (posted every 10 ms),
 * 2 = continuous accessibility tap loop for the overlay "bot menu" button,
 * 8 = open the brawler picker page in MainActivity.
 * (was UiRunnable — the original synthetic class also carried branches for merged
 * library classes which are dropped)
 */
public final class UiRunnable implements Runnable {
    public static final int ACTION_ADB_TICK = 0;
    public static final int ACTION_BOT_MENU_TAP = 2;
    public static final int ACTION_OPEN_BRAWLER_PAGE = 8;

    public final int a;
    public final Object b;

    public UiRunnable(int action, Object target) {
        this.a = action;
        this.b = target;
    }

    @Override // java.lang.Runnable
    public final void run() {
        switch (this.a) {
            case ACTION_ADB_TICK: {
                long now = SystemClock.uptimeMillis();
                AdbInput adb = (AdbInput) this.b;
                if (now - adb.u > 1200) {
                    adb.v();
                    return;
                }
                PointerSlot primary = adb.i;
                if (primary.b) {
                    float progress = Math.min(1.0f, (now - adb.t) / 130.0f);
                    float sx = adb.r;
                    float nx = ((adb.p - sx) * progress) + sx;
                    float sy = adb.s;
                    float ny = ((adb.q - sy) * progress) + sy;
                    if (Math.abs(nx - primary.c) > 0.4f || Math.abs(ny - primary.d) > 0.4f) {
                        primary.c = nx;
                        primary.d = ny;
                        adb.k();
                    } else if (now >= adb.v) {
                        adb.v = Jitter.a(260L, 90L) + now;
                        primary.c = AdbInput.f(adb.e, Jitter.b(1.6f) + adb.p);
                        primary.d = AdbInput.f(adb.f, Jitter.b(1.6f) + adb.q);
                        adb.k();
                    }
                }
                PointerSlot secondary = adb.j;
                if (secondary.b && now >= adb.C) {
                    adb.r(secondary);
                }
                if (adb.w && !secondary.b && now >= adb.D) {
                    float amount = Math.min(adb.e, adb.f) * 0.008f;
                    float fx = AdbInput.f(adb.e, Jitter.b(amount) + adb.x);
                    float fy = AdbInput.f(adb.f, Jitter.b(amount) + adb.y);
                    adb.q(secondary, fx, fy);
                    if (Math.hypot(adb.z - fx, adb.A - fy) > 4.0d) {
                        secondary.c = AdbInput.f(adb.e, adb.z);
                        secondary.d = AdbInput.f(adb.f, adb.A);
                        adb.k();
                    }
                    long hold = adb.B;
                    if (hold <= 0) {
                        hold = Jitter.a(55L, 20L);
                    }
                    long releaseAt = hold + now;
                    adb.C = releaseAt;
                    adb.D = Jitter.a(300L, 70L) + releaseAt;
                }
                PointerSlot third = adb.k;
                if (third.b && now >= adb.F) {
                    adb.r(third);
                }
                if (!third.b && !adb.E.isEmpty()) {
                    float[] point = (float[]) adb.E.poll();
                    if (point != null) {
                        adb.q(third, point[0], point[1]);
                        adb.F = Jitter.a(60L, 25L) + now;
                    }
                }
                for (PointerSlot slot : adb.m) {
                    if (slot.b) {
                        adb.o.postDelayed(this, 10L);
                        return;
                    }
                }
                if (adb.E.isEmpty() && now - adb.u > 1200) {
                    adb.G = false;
                    return;
                }
                adb.o.postDelayed(this, 10L);
                break;
            }
            case ACTION_BOT_MENU_TAP: {
                BotAccessibilityService service = (BotAccessibilityService) this.b;
                if (service.j && service.c && service.b != null) {
                    WindowManager wm = (WindowManager) service.getSystemService("window");
                    Handler handler = service.a;
                    if (wm == null) {
                        handler.postDelayed(this, 310L);
                        return;
                    }
                    DisplayMetrics metrics = new DisplayMetrics();
                    wm.getDefaultDisplay().getRealMetrics(metrics);
                    float jitter = Math.min(metrics.widthPixels, metrics.heightPixels) * 0.006f;
                    float x = BotAccessibilityService.e(metrics.widthPixels, Jitter.b(jitter) + (0.315f * metrics.widthPixels));
                    float y = BotAccessibilityService.e(metrics.heightPixels, Jitter.b(jitter) + (0.175f * metrics.heightPixels));
                    long duration = Jitter.a(300L, 60L);
                    GestureDescription gesture = new GestureDescription.Builder()
                            .addStroke(new GestureDescription.StrokeDescription(
                                    BotAccessibilityService.h(x, y, x, y), 0L, duration, false))
                            .build();
                    service.dispatchGesture(gesture, null, null);
                    handler.postDelayed(this, Jitter.a(duration + 10, 40L));
                }
                break;
            }
            case ACTION_OPEN_BRAWLER_PAGE:
                ((MainActivity) this.b).m(1);
                break;
            default:
                break;
        }
    }
}
