package com.projectvoid.botsim;

/**
 * Original default-package helper SwipeBridge (from classes.dex): bridges swipe requests
 * to BotAccessibilityService gestures or Shizuku/ADB injection.
 */
public final class SwipeBridge {
    private SwipeBridge() {}

    public static boolean center() {
        return BotAccessibilityService.o(0.5f, 0.5f, null);
    }

    public static boolean slide(float x1, float y1, float x2, float y2, int frameW, int frameH) {
        if (AdbInput.c() == null) {
            return false;
        }
        BotAccessibilityService.p(x1, y1, x2, y2, frameW, frameH);
        return true;
    }
}
