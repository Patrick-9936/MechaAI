package com.projectvoid.botsim;

import android.media.Image;
import android.os.SystemClock;
import java.lang.ref.WeakReference;
import java.nio.ByteBuffer;

/**
 * Cached lobby/menu frame probe (was LobbyScreenProbe): tries marker detection, then learned
 * templates, then a cheap 96x54 thumbnail diff against the previous frame to skip
 * expensive recognition when nothing changed for the same detector/frame size.
 */
public final class LobbyScreenProbe {
    private static final int COLS = 96;
    private static final int ROWS = 54;
    private static final int[] thumbnail = new int[COLS * ROWS];
    private static WeakReference<OcrSession> lastDetector = new WeakReference<>(null);
    private static LobbyScanResult lastResult;
    private static long lastTime;
    private static int lastWidth;
    private static int lastHeight;

    public static synchronized LobbyScanResult a(OcrSession h6, Image image) {
        ImageFrame frame = new ImageFrame(image);
        long now = SystemClock.uptimeMillis();
        LobbyScanResult result = ImageFrame.markers(frame);
        if (result == null) {
            result = TemplateTracker.find(frame, now);
        }
        if (result != null) {
            lastResult = null;
            return result;
        }
        int width = image.getWidth();
        int height = image.getHeight();
        Image.Plane p = image.getPlanes()[0];
        ByteBuffer buffer = p.getBuffer();
        int base = buffer.position();
        int rowStride = p.getRowStride();
        int pixelStride = p.getPixelStride();

        boolean same = lastResult != null && h6 == lastDetector.get() && width == lastWidth && height == lastHeight && now - lastTime < 425;
        if (same) {
            int diffs = 0;
            int k = 0;
            int rowBase = 0;
            for (int row = 0; row < ROWS && same; row++) {
                rowBase = base + ((((row * 2) + 1) * height) / 108) * rowStride;
                for (int col = 0; col < COLS; col++) {
                    int idx = rowBase + ((((col * 2) + 1) * width) / 192) * pixelStride;
                    int r = buffer.get(idx) & 255;
                    int g = buffer.get(idx + 1) & 255;
                    int b = buffer.get(idx + 2) & 255;
                    int prev = thumbnail[k++];
                    int d = Math.abs((prev >>> 16) - r) + Math.abs(((prev >> 8) & 255) - g) + Math.abs((prev & 255) - b);
                    if (d > 48) {
                        diffs++;
                        if (diffs > 8) {
                            same = false;
                            break;
                        }
                    }
                }
            }
        }
        if (same) {
            return lastResult;
        }
        lastResult = null;
        LobbyScanResult original = h6.original(image);
        TemplateTracker.remember(frame, original, now);
        int k = 0;
        for (int row = 0; row < ROWS; row++) {
            int rowBase = base + ((((row * 2) + 1) * height) / 108) * rowStride;
            for (int col = 0; col < COLS; col++) {
                int idx = rowBase + ((((col * 2) + 1) * width) / 192) * pixelStride;
                thumbnail[k++] = (buffer.get(idx + 2) & 255) | ((buffer.get(idx + 1) & 255) << 8) | ((buffer.get(idx) & 255) << 16);
            }
        }
        lastDetector = new WeakReference<>(h6);
        lastWidth = width;
        lastHeight = height;
        lastTime = now;
        lastResult = original;
        return original;
    }
}
