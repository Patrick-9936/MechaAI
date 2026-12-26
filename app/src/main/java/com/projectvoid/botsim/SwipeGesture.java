package com.projectvoid.botsim;

import android.accessibilityservice.GestureDescription;
import android.graphics.Path;

/** One-finger swipe/straight gesture helper on top of BotAccessibilityService (was SwipeGesture). */
final class SwipeGesture {
    private SwipeGesture() {
    }

    static GestureDescription.StrokeDescription stroke(float x, float y, float dx, float dy, long start, long duration) {
        Path path = new Path();
        path.moveTo(x, y);
        path.lineTo(x + dx, y + dy);
        return new GestureDescription.StrokeDescription(path, start, duration);
    }

    static void swipe(BotAccessibilityService service, float x, float y, float dx, float dy, boolean doubleTap) {
        GestureDescription.Builder builder = new GestureDescription.Builder();
        builder.addStroke(stroke(x, y, dx, dy, 0L, doubleTap ? 1L : 2L));
        if (doubleTap) {
            builder.addStroke(stroke(x, y, -dx, -dy, 2L, 1L));
        }
        service.dispatchGesture(builder.build(), null, null);
    }
}
