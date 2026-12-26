package com.projectvoid.botsim;

import android.media.Image;
import java.nio.ByteBuffer;

/**
 * Camera-shift estimator for on-screen joystick movement compensation.
 *
 * Downsamples the game HUD strip into a 54x120 luma grid (every frame) and searches
 * the best-matching +/-2 pixel offset against the previous grid. Returns the shift
 * magnitude (pixels on the small grid) when the frame moved by at least ~6% more
 * than the zero-shift match, else 0.
 */
public final class FrameShiftTracker {
    /** True once the previous grid has been captured. */
    public boolean a;
    /** Current (this frame) 6480-byte luma grid. */
    public final byte[] b;
    /** Previous frame grid. */
    public final byte[] c;

    public FrameShiftTracker() {
        this.b = new byte[6480];
        this.c = new byte[6480];
    }

    /** Mean absolute difference between current grid and previous grid offset by (dx,dy). */
    public long a(int dx, int dy) {
        long sum = 0;
        int count = 0;
        byte[] cur = this.b;
        byte[] prev = this.c;
        for (int row = 4; row < 50; row += 2) {
            int curRow = (row + dy) * 120;
            int prevRow = row * 120;
            for (int col = 4; col < 116; col += 2) {
                sum += (long) Math.abs((cur[curRow + col] & 255) - (prev[(prevRow + col) + dx] & 255));
                count++;
            }
        }
        if (count == 0) {
            return Long.MAX_VALUE;
        }
        return (sum * 1000) / ((long) count);
    }

    /**
     * Samples the 54x120 grid from plane 0 (luma = (R*3 + G*6 + B) / 10) and returns the
     * dominant frame shift magnitude, or 0 when stable. First call initialises the buffer.
     */
    public float b(Image image) {
        Image.Plane plane = image.getPlanes()[0];
        ByteBuffer buffer = plane.getBuffer();
        int position = buffer.position();
        int rowStride = plane.getRowStride();
        int pixelStride = plane.getPixelStride();
        int width = image.getWidth();
        int height = image.getHeight();
        byte[] cur = this.b;
        for (int i = 0; i < 54; i++) {
            int rowBase = ((((i + 2) * height) / 59) * rowStride) + position;
            for (int j = 0; j < 120; j++) {
                int j2 = j + 1;
                int idx = (((width * j2) / 122) * pixelStride) + rowBase;
                int idx2 = idx + 2;
                cur[(i * 120) + j] = (byte) (idx2 < buffer.limit()
                    ? ((((buffer.get(idx + 1) & 255) * 6) + ((buffer.get(idx) & 255) * 3)) + (buffer.get(idx2) & 255)) / 10
                    : 114);
            }
        }
        boolean initialized = this.a;
        byte[] prev = this.c;
        if (!initialized) {
            System.arraycopy(cur, 0, prev, 0, cur.length);
            this.a = true;
            return 0.0f;
        }
        long base = a(0, 0);
        int bestX = 0;
        int bestY = 0;
        long best = base;
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                if (dx != 0 || dy != 0) {
                    long d = a(dx, dy);
                    if (d < best) {
                        bestY = dy;
                        bestX = dx;
                        best = d;
                    }
                }
            }
        }
        if (best * 100 >= base * 94) {
            return 0.0f;
        }
        System.arraycopy(cur, 0, prev, 0, cur.length);
        return (float) Math.hypot(bestX, bestY);
    }
}
