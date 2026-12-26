package com.projectvoid.botsim;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.os.Handler;
import android.util.Log;
import java.util.Random;

/**
 * Continuous hold/drag gesture controller (was HoldGestureController): keeps one stroke alive across
 * repeated calls (continueStroke), releases on cancel and resets on timeout.
 */
public final class HoldGestureController extends AccessibilityService.GestureResultCallback implements Runnable {
    private static HoldGestureController active;
    private static final Random random = new Random();
    private final AccessibilityService service;
    private final Handler handler;
    private final AccessibilityService.GestureResultCallback callback;
    private final GestureDescription.StrokeDescription stroke;
    private final float endX;
    private final float endY;
    private final boolean continuous;
    private boolean finished;

    private HoldGestureController(AccessibilityService accessibilityService, Handler handler, AccessibilityService.GestureResultCallback callback, GestureStrokeSpec q1, HoldGestureController previous) {
        this.service = accessibilityService;
        this.handler = handler;
        this.callback = callback;
        float startX = previous == null ? q1.a : previous.endX;
        float startY = previous == null ? q1.b : previous.endY;
        float toX = q1.c;
        float toY = q1.d;
        boolean samePoint = Math.abs(toX - startX) < 1.5f && Math.abs(toY - startY) < 1.5f;
        boolean cont = previous == null || !previous.continuous;
        this.continuous = cont;
        if (samePoint) {
            float offset = (!cont && startX >= 1.0f) ? -1.0f : 1.0f;
            toX = offset + startX;
            toY = startY;
        }
        this.endX = toX;
        this.endY = toY;
        Path path = b(startX, startY, toX, toY);
        long duration = random.nextInt(21) + 100;
        this.stroke = previous == null
                ? new GestureDescription.StrokeDescription(path, 0L, duration, true)
                : previous.stroke.continueStroke(path, 0L, duration, true);
    }

    public static void a(AccessibilityService accessibilityService, GestureStrokeSpec q1, boolean z, AccessibilityService.GestureResultCallback callback, Handler handler) {
        HoldGestureController current = active;
        if (current != null && current.service != accessibilityService) {
            c(current.service);
            current = null;
        }
        if (current != null) {
            handler.removeCallbacks(current);
        }
        try {
            HoldGestureController controller = new HoldGestureController(accessibilityService, handler, callback, q1, current);
            GestureDescription.Builder builder = new GestureDescription.Builder().addStroke(controller.stroke);
            if (z) {
                long duration = q1.i;
                if (duration <= 0) {
                    duration = random.nextInt(31) + 25;
                }
                builder.addStroke(new GestureDescription.StrokeDescription(b(q1.e, q1.f, q1.g, q1.h), current != null ? 20L : 0L, duration));
            }
            if (accessibilityService.dispatchGesture(builder.build(), controller, handler)) {
                active = controller;
                handler.postDelayed(controller, 2000L);
                return;
            }
        } catch (RuntimeException e) {
            Log.w("Mecha", "Dispatch failed", e);
        }
        c(accessibilityService);
        callback.onCancelled(null);
    }

    private static Path b(float f, float f2, float f3, float f4) {
        Path path = new Path();
        path.moveTo(f, f2);
        if (f != f3 || f2 != f4) {
            path.lineTo(f3, f4);
        }
        return path;
    }

    public static void c(AccessibilityService accessibilityService) {
        HoldGestureController controller = active;
        if (controller == null || controller.service != accessibilityService) {
            return;
        }
        active = null;
        controller.handler.removeCallbacks(controller);
        try {
            float x = controller.endX;
            float y = controller.endY;
            accessibilityService.dispatchGesture(new GestureDescription.Builder().addStroke(controller.stroke.continueStroke(b(x, y, (x > 1.0f ? -1 : 1) + x, y), 0L, 80L, false)).build(), null, controller.handler);
        } catch (RuntimeException e) {
            Log.w("Mecha", "Release failed", e);
        }
    }

    @Override // android.accessibilityservice.AccessibilityService.GestureResultCallback
    public void onCancelled(GestureDescription gestureDescription) {
        if (active != this || this.finished) {
            return;
        }
        this.finished = true;
        this.handler.removeCallbacks(this);
        active = null;
        this.callback.onCancelled(gestureDescription);
    }

    @Override // android.accessibilityservice.AccessibilityService.GestureResultCallback
    public void onCompleted(GestureDescription gestureDescription) {
        if (active != this || this.finished) {
            return;
        }
        this.finished = true;
        this.callback.onCompleted(gestureDescription);
    }

    @Override // java.lang.Runnable
    public void run() {
        if (active != this) {
            return;
        }
        c(this.service);
        if (this.finished) {
            return;
        }
        this.callback.onCancelled(null);
    }
}
