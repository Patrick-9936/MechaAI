package com.projectvoid.botsim;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.graphics.Path;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import com.projectvoid.botsim.protection.ProtectionConfig;
import com.projectvoid.botsim.protection.ProtectionManager;

/**
 * Gesture AccessibilityService: injects taps, swipes and the continuous combat gesture
 * (one or two strokes, optionally continued through {@link HoldGestureController}) and receives the
 * engine's tap commands via its static helpers.
 * Original Rm signature check is present but gated by {@link ProtectionConfig#ENABLED}.
 */
public final class BotAccessibilityService extends AccessibilityService {
    /** Label attached to the next tap (shown in the debug overlay / log). */
    public static volatile String l = "";
    public static volatile BotAccessibilityService m;

    public GestureStrokeSpec b;
    public boolean c;
    public boolean d;
    public boolean e;
    public long f;
    public long g;
    public int h;
    public int i;
    public boolean j;
    public final Handler a = new Handler(Looper.getMainLooper());
    public final UiRunnable k = new UiRunnable(UiRunnable.ACTION_BOT_MENU_TAP, this);

    public static boolean d() {
        return m != null || AdbInput.l();
    }

    public static float e(int limit, float value) {
        return Math.max(1.0f, Math.min(limit - 2, value));
    }

    /** Continue the current primary gesture. */
    public static void g() {
        AdbInput adb = AdbInput.c();
        if (adb != null) {
            adb.o.post(new AdbInputRunnable(adb, 1));
            return;
        }
        BotAccessibilityService service = m;
        if (service != null) {
            service.a.post(new BotGestureRunnable(service, 1));
        }
    }

    public static Path h(float x1, float y1, float x2, float y2) {
        Path path = new Path();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        return path;
    }

    /** Cancel the current gesture. */
    public static void i() {
        AdbInput adb = AdbInput.c();
        if (adb != null) {
            adb.o.post(new AdbInputRunnable(adb, 0));
            return;
        }
        BotAccessibilityService service = m;
        if (service != null) {
            service.a.post(new BotGestureRunnable(service, 2));
        }
    }

    public static void j(TapResultCallback callback, boolean ok, String status, float x, float y) {
        if (callback != null) {
            callback.b(x, y, ok);
        }
    }

    /** Stop/cancel the current gesture. */
    public static void m() {
        AdbInput adb = AdbInput.c();
        if (adb != null) {
            adb.o.post(new AdbInputRunnable(adb, 0));
            return;
        }
        BotAccessibilityService service = m;
        if (service != null) {
            service.a.post(new BotGestureRunnable(service, 0));
        }
    }

    /** Quick tap at normalized (x, y). */
    public static void n(float x, float y) {
        if (s() || !q(x, y)) {
            AdbInput adb = AdbInput.c();
            if (adb != null) {
                adb.o.post(new QuickTapRunnable(adb, x, y));
                return;
            }
            BotAccessibilityService service = m;
            if (service == null) {
                return;
            }
            service.a.post(new QuickTapRunnable(service,
                    Math.max(0.0f, Math.min(1.0f, x)),
                    Math.max(0.0f, Math.min(1.0f, y))));
        }
    }

    /** Tap at normalized (x, y) with result callback. Returns false when no input backend. */
    public static boolean o(float x, float y, TapResultCallback callback) {
        AdbInput adb = AdbInput.c();
        if (adb != null) {
            adb.o.post(new AdbHoldTapRunnable(adb, x, y, callback));
            return true;
        }
        BotAccessibilityService service = m;
        if (service == null) {
            return false;
        }
        service.a.post(new JitterTapRunnable(service,
                Math.max(0.0f, Math.min(1.0f, x)),
                Math.max(0.0f, Math.min(1.0f, y)), callback));
        return true;
    }

    /** Continuous joystick swipe from (x1, y1) to (x2, y2) in frame pixel coordinates. */
    public static void p(final float x1, final float y1, final float x2, final float y2, int frameW, int frameH) {
        final AdbInput adb = AdbInput.c();
        if (adb != null) {
            final float px1 = e(frameW, x1);
            final float py1 = e(frameH, y1);
            final float px2 = e(frameW, x2);
            final float py2 = e(frameH, y2);
            adb.o.post(new Runnable() {
                @Override // java.lang.Runnable
                public final void run() {
                    adb.u();
                    adb.g(px1, py1);
                    adb.y(px2, py2);
                    adb.u = SystemClock.uptimeMillis();
                    if (adb.G) {
                        return;
                    }
                    adb.G = true;
                    adb.o.post(adb.H);
                }
            });
            return;
        }
        BotAccessibilityService service = m;
        if (service == null) {
            return;
        }
        service.a.post(new GestureCommandRunnable(service, new GestureStrokeSpec(
                e(frameW, x1), e(frameH, y1), e(frameW, x2), e(frameH, y2)), 0));
    }

    /** True when (x, y) is over the in-game bottom-left joystick area. */
    public static boolean q(float x, float y) {
        return x < 0.25f && y > 0.58f && y < 0.9f;
    }

    public static boolean s() {
        return System.currentTimeMillis() - BotState.lastLobbySeen < 1200;
    }

    public static void t() {
        BotState.lastLobbySeen = System.currentTimeMillis();
    }

    /** Starts a new gesture command (from the engine). */
    public final void a(GestureStrokeSpec spec) {
        GestureStrokeSpec old = this.b;
        this.i++;
        boolean enteredTwoStroke = spec.j && (old == null || !old.j);
        this.b = spec;
        this.f = System.currentTimeMillis();
        this.d = false;
        if (enteredTwoStroke) {
            this.g = 0L;
        }
        if (this.c || this.e) {
            return;
        }
        l();
    }

    /** Dispatches a two-point swipe with a result callback (used by lobby swipe helper). */
    public final void b(final int gestureId, final float x1, final float y1, final float x2, final float y2,
            final long timeout, final TapResultCallback callback) {
        if (gestureId != this.i) {
            j(callback, false, "SUPERSEDED", x1, y1);
            return;
        }
        if (!BotState.b) {
            j(callback, false, "BOT_STOPPED", x1, y1);
            return;
        }
        if (!this.c && !this.e) {
            GestureDescription gesture = new GestureDescription.Builder()
                    .addStroke(new GestureDescription.StrokeDescription(
                            h(x1, y1, x2, y2), 0L, Jitter.a(Math.max(1L, 400L), 40L)))
                    .build();
            if (dispatchGesture(gesture, new SimpleGestureResultCallback(callback, x1, y1), this.a)) {
                return;
            }
            j(callback, false, "REJECTED", x1, y1);
        } else if (System.currentTimeMillis() < timeout) {
            this.a.postDelayed(new Runnable() {
                @Override // java.lang.Runnable
                public final void run() {
                    b(gestureId, x1, y1, x2, y2, timeout, callback);
                }
            }, Jitter.a(40L, 15L));
        } else {
            j(callback, false, "RELEASE_TIMEOUT", x1, y1);
        }
    }

    /** Dispatches a single tap with a result callback. */
    public final void c(final int gestureId, final float x, final float y, final long timeout,
            final TapResultCallback callback) {
        if (gestureId != this.i) {
            j(callback, false, "SUPERSEDED", x, y);
            return;
        }
        if (!BotState.b) {
            j(callback, false, "BOT_STOPPED", x, y);
            return;
        }
        if (!this.c && !this.e) {
            GestureDescription gesture = new GestureDescription.Builder()
                    .addStroke(new GestureDescription.StrokeDescription(
                            h(x, y, x, y), 0L, Jitter.a(55L, 25L)))
                    .build();
            if (dispatchGesture(gesture, new SimpleGestureResultCallback(callback, x, y), this.a)) {
                return;
            }
            j(callback, false, "REJECTED", x, y);
        } else if (System.currentTimeMillis() < timeout) {
            this.a.postDelayed(new Runnable() {
                @Override // java.lang.Runnable
                public final void run() {
                    c(gestureId, x, y, timeout, callback);
                }
            }, Jitter.a(40L, 15L));
        } else {
            j(callback, false, "RELEASE_TIMEOUT", x, y);
        }
    }

    /** Sends (or continues) the current combat gesture for gesture generation {@code gestureId}. */
    public final void f(int gestureId) {
        if (gestureId != this.h || !this.c) {
            return;
        }
        GestureStrokeSpec spec = this.b;
        if (spec == null || this.d || System.currentTimeMillis() - this.f > 1200 || !BotState.b) {
            this.c = false;
            HoldGestureController.c(this);
            this.e = false;
            this.j = false;
            this.a.removeCallbacks(this.k);
            return;
        }
        long now = System.currentTimeMillis();
        boolean twoStroke = spec.j && now - this.g >= Jitter.a(300L, 70L);
        if (twoStroke) {
            this.g = now;
        }
        if (this.j && Build.VERSION.SDK_INT >= 26) {
            this.e = true;
            HoldGestureController.a(this, spec, twoStroke, new BotGestureResultCallback(this, gestureId), this.a);
            return;
        }
        GestureDescription.Builder builder = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(
                        h(spec.a, spec.b, spec.c, spec.d), 0L, Jitter.a(900L, 120L)));
        if (twoStroke) {
            long secondDuration = spec.i;
            if (secondDuration <= 0) {
                secondDuration = Jitter.a(40L, 15L);
            }
            builder.addStroke(new GestureDescription.StrokeDescription(
                    h(spec.e, spec.f, spec.g, spec.h), 0L, secondDuration));
        }
        this.e = true;
        if (dispatchGesture(builder.build(), new BotGestureResultCallback(this, gestureId), this.a)) {
            return;
        }
        this.e = false;
        this.a.postDelayed(new RetryLastGestureRunnable(this, gestureId), 8L);
    }

    /** Aborts the current gesture. */
    public final void k() {
        HoldGestureController.c(this);
        this.b = null;
        this.d = true;
        this.h++;
        this.c = false;
        this.e = false;
        this.j = false;
        this.a.removeCallbacks(this.k);
    }

    /** Begins a new gesture generation for the current command. */
    public final void l() {
        if (this.b == null || !BotState.b) {
            return;
        }
        this.h++;
        this.c = true;
        this.j = ProfileStore.a(this).r;
        f(this.h);
    }

    @Override // android.accessibilityservice.AccessibilityService
    public final void onAccessibilityEvent(AccessibilityEvent accessibilityEvent) {
        DialogWatcher.onEvent(this, accessibilityEvent);
    }

    @Override // android.app.Service
    public final void onDestroy() {
        this.i++;
        k();
        if (m == this) {
            m = null;
        }
        super.onDestroy();
    }

    @Override // android.accessibilityservice.AccessibilityService
    public final void onInterrupt() {
        this.i++;
        k();
    }

    @Override // android.accessibilityservice.AccessibilityService
    public final void onServiceConnected() {
        // Original protection hook: Rm.b(this) -> disableSelf()
        if (ProtectionConfig.ENABLED && !ProtectionManager.checkIntegrity(this)) {
            disableSelf();
            return;
        }
        m = this;
        BotState.b(this);
        DialogWatcher.start(this);
    }

    @Override // android.app.Service
    public final boolean onUnbind(Intent intent) {
        this.i++;
        k();
        if (m == this) {
            m = null;
        }
        return super.onUnbind(intent);
    }
}
