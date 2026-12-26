package com.projectvoid.botsim;

/** Snapshot of overlay boxes collected for one frame (was OverlayBatch). */
final class OverlayBatch {
    int width;
    int height;
    int count;
    long timestamp;
    long generation;
    final float[] coords = new float[1280];
    final int[] types = new int[320];

    OverlayBatch() {
    }

    void add(int type, float x, float y, float x2, float y2) {
        int n = this.count;
        if (n >= 320 || type < 0 || type > 4 || x2 <= x || y2 <= y) {
            return;
        }
        int base = n * 4;
        this.types[n] = type;
        this.coords[base] = x;
        this.coords[base + 1] = y;
        this.coords[base + 2] = x2;
        this.coords[base + 3] = y2;
        this.count = n + 1;
    }
}
