package com.projectvoid.botsim;

import java.nio.FloatBuffer;

/**
 * Validation/memory filter for segmentation candidates (was SegmentFilter; letter f from classes5.dex).
 * Checks a dark/colored pillar signature behind each candidate and tracks up to
 * 48 accepted positions across frames to debounce detections.
 */
final class SegmentFilter {
    final float[] prevX = new float[48];
    final float[] prevY = new float[48];
    final float[] curX = new float[48];
    final float[] curY = new float[48];
    final boolean[] prevSpawn = new boolean[48];
    final boolean[] curSpawn = new boolean[48];
    int prevCount;
    int curCount;
    int lastWidth;
    int lastHeight;
    long lastTime;

    SegmentFilter() {
    }

    static boolean d(FloatBuffer rgb, float cx, float cy, float halfW, float halfH) {
        int half = Math.max(4, Math.min(10, Math.round(halfW * 0.95f)));
        int x = (int) cx;
        int xMin = Math.max(0, x - half);
        int xMax = Math.min(319, x + half);
        int yMax = Math.min(191, (int) (cy - (halfH * 0.12f)));
        for (int y = Math.max(0, (int) (cy - (1.25f * halfH))); y <= yMax; y++) {
            int run = 0;
            for (int xx = xMin; xx <= xMax; xx++) {
                int idx = (y * 320) + xx;
                float r = rgb.get(idx);
                float g = rgb.get(61440 + idx);
                float b = rgb.get(idx + 122880);
                if (r <= 0.65f || g >= 0.33f || b >= 0.385f || r - g <= 0.48f || b <= g - 0.1f) {
                    run = 0;
                } else {
                    run++;
                    if (run >= 3) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    static boolean f(FloatBuffer terrain, int x, int y) {
        if (x < 0 || y < 0 || x >= 80 || y >= 48) {
            return false;
        }
        int idx = (y * 80) + x;
        float ch1 = terrain.get(idx + 3840);
        return ch1 > terrain.get(idx) && ch1 > terrain.get(idx + 7680) && ch1 > terrain.get(idx + 11520);
    }

    boolean a(Detection box, SegmentPreprocessor pre, FloatBuffer terrain) {
        float cx = box.c;
        float x2 = box.e;
        float scale = pre.scale;
        int padX = pre.padX;
        float px = ((cx + x2) * 0.5f * scale) + padX;
        float y1 = box.d;
        float y2 = box.f;
        int padY = pre.padY;
        float py = ((y1 + y2) * 0.5f * scale) + padY;
        float halfW = (x2 - cx) * scale * 0.5f;
        float halfH = (y2 - y1) * scale * 0.5f;
        float gx = box.gx;
        float probeX = gx > 0.0f ? (gx * scale) + padX : px;
        float gy = box.gy;
        boolean pillar = f(terrain, (int) (probeX / 4.0f), (int) ((gy > 0.0f ? (gy * scale) + padY : py + (0.8f * halfH)) / 4.0f));
        boolean terrainHit = d(pre.input, px, py, halfW, halfH);
        boolean edge;
        if (py - pre.padY >= 13.0f) {
            int pad = pre.padX;
            edge = px - pad < 11.0f || (320 - pad) - px < 11.0f;
        } else {
            edge = true;
        }
        if (pillar) {
            float conf = box.b;
            if (conf < 0.7f && (!terrainHit || conf < 0.56f)) {
                return false;
            }
        }
        if (edge && !terrainHit && box.b < 0.74f) {
            return false;
        }
        boolean spawn = box.spawn;
        if (spawn && !terrainHit && box.b < 0.65f) {
            return false;
        }
        if (!terrainHit && box.b < 0.55f) {
            return false;
        }
        int n = this.curCount;
        if (n < 48) {
            this.curX[n] = px;
            this.curY[n] = py;
            this.curSpawn[n] = spawn;
            this.curCount = n + 1;
        }
        if (box.b >= (spawn ? 0.65f : terrainHit ? 0.52f : 0.57f)) {
            return true;
        }
        for (int i = 0; i < this.prevCount; i++) {
            if (this.prevSpawn[i] == spawn
                    && Math.abs(this.prevX[i] - px) <= Math.min(9.0f, 2.0f + halfW)
                    && Math.abs(this.prevY[i] - py) <= Math.min(10.0f, 1.0f + halfH)) {
                return true;
            }
        }
        return false;
    }

    void b(long now, int width, int height) {
        long last = this.lastTime;
        if (now <= last || now - last > 180000000L || this.lastWidth != width || this.lastHeight != height) {
            this.prevCount = 0;
        }
        this.curCount = 0;
        this.lastTime = now;
        this.lastWidth = width;
        this.lastHeight = height;
    }

    void c() {
        int n = this.curCount;
        this.prevCount = n;
        System.arraycopy(this.curX, 0, this.prevX, 0, n);
        System.arraycopy(this.curY, 0, this.prevY, 0, this.prevCount);
        System.arraycopy(this.curSpawn, 0, this.prevSpawn, 0, this.prevCount);
    }

    void e() {
        this.curCount = 0;
        this.prevCount = 0;
        this.lastTime = 0L;
    }
}
