package com.projectvoid.botsim;

import android.media.Image;
import android.os.SystemClock;
import java.nio.ByteBuffer;

/**
 * Frame budget helper for the camp_free mode (was FrameBudget): keeps a 64x36 RGB
 * thumbnail and decides whether the current frame may be skipped when nothing
 * on screen changed since the previous probe.
 */
public final class FrameBudget {
    static final int COLS = 64;
    static final int ROWS = 36;
    static final int[] thumbnail = new int[2304];
    static int lastWidth;
    static int lastHeight;
    static long nextProbeTime;
    static long stableSince;

    public static boolean skip(BotEngine session, Image image) {
        long now = SystemClock.uptimeMillis();
        if (session != CampDetector.activeSession || !session.r || !CampDetector.locked
                || now >= CampDetector.nextDecisionTime || now < CampDetector.slowAnalyzeUntil
                || now < CampDetector.suppressTouchUntil || now - CampDetector.lastFrameTime > 200) {
            nextProbeTime = 0L;
            return false;
        }
        try {
            int width = image.getWidth();
            int height = image.getHeight();
            Image.Plane plane = image.getPlanes()[0];
            ByteBuffer buffer = plane.getBuffer();
            int position = buffer.position();
            int rowStride = plane.getRowStride();
            int pixelStride = plane.getPixelStride();
            boolean sizeChanged = !(nextProbeTime != 0 && width == lastWidth && height == lastHeight);
            int diffs = 0;
            int k = 0;
            for (int row = 0; row < ROWS; row++) {
                int rowBase = (((((row * 2) + 1) * height) / 72) * rowStride) + position;
                for (int col = 0; col < COLS; col++) {
                    try {
                        int idx = (((((col * 2) + 1) * width) / 128) * pixelStride) + rowBase;
                        int r = buffer.get(idx) & 255;
                        int g = buffer.get(idx + 1) & 255;
                        int b = buffer.get(idx + 2) & 255;
                        int prev = thumbnail[k++];
                        if (Math.abs(r - (prev >> 16)) + Math.abs(g - ((prev >> 8) & 255)) + Math.abs(b - (prev & 255)) > 86) {
                            diffs++;
                        }
                        thumbnail[k - 1] = (r << 16) | (g << 8) | b;
                    } catch (RuntimeException unused) {
                        return false;
                    }
                }
            }
            if (!sizeChanged && diffs >= 4) {
                stableSince = 180 + now;
            }
            lastWidth = width;
            lastHeight = height;
            if (!sizeChanged && now < nextProbeTime && now >= stableSince) {
                return true;
            }
            nextProbeTime = now + 80;
            return false;
        } catch (RuntimeException unused2) {
            return false;
        }
    }
}
