package com.projectvoid.botsim;

import android.media.Image;
import java.nio.ByteBuffer;

/**
 * Detects whether the gadget / hypercharge buttons are lit (available) by counting
 * saturated bright pixels in small circles around the calibrated button positions.
 */
public final class AbilityDetector {
    /** Ability flags published to Navigator/BotEngine. */
    public final C0273a flags = new C0273a();
    /** Debounce counters (>= 2 for 2 consecutive frames flips a flag). */
    public int superStreak;
    public int gadgetStreak;
    public int hyperStreak;

    /**
     * Counts pixels in a circle around (cx, cy) with radius r that are bright and
     * colourful: max(R,G,B) >= 140 and max-min >= 45. Samples every 3rd pixel.
     */
    public static int a(Image image, float cx, float cy, float r) {
        Image.Plane plane = image.getPlanes()[0];
        ByteBuffer buffer = plane.getBuffer();
        int base = buffer.position();
        int pixelStride = plane.getPixelStride();
        int rowStride = plane.getRowStride();
        int limit = buffer.limit();
        int width = image.getWidth();
        int height = image.getHeight();
        int x0 = Math.max(0, (int) (cx - r));
        int x1 = Math.min(width - 1, (int) (cx + r));
        int y1 = Math.min(height - 1, (int) (cy + r));
        float r2 = r * r;
        int count = 0;
        for (int y = Math.max(0, (int) (cy - r)); y <= y1; y += 3) {
            int rowBase = (y * rowStride) + base;
            float dy = y - cy;
            for (int x = x0; x <= x1; x += 3) {
                float dx = x - cx;
                if ((dy * dy) + (dx * dx) > r2) {
                    continue;
                }
                int idx = (x * pixelStride) + rowBase;
                int idx2 = idx + 2;
                if (idx2 >= limit) {
                    continue;
                }
                int r0 = buffer.get(idx) & 255;
                int g0 = buffer.get(idx + 1) & 255;
                int b0 = buffer.get(idx2) & 255;
                int mx = Math.max(r0, Math.max(g0, b0));
                int mn = Math.min(r0, Math.min(g0, b0));
                if (mx >= 140 && mx - mn >= 45) {
                    count++;
                }
            }
        }
        return count;
    }
}
