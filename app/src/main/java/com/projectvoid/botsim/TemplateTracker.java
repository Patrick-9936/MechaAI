package com.projectvoid.botsim;

import java.util.ArrayList;
import java.util.List;

/**
 * Learned UI template memory for the lobby/camp screen: stores small RGB patches
 * around detected menu markers (type 4 big panel + type 25 corner icon + top-right
 * header strip) and re-matches them on later frames.
 */
final class TemplateTracker {
    private static final ArrayList<TemplateTracker> history = new ArrayList<>();
    private static TemplateTracker pending = null;
    private static final int SAMPLE_COLS = 24;
    private static final int SAMPLE_ROWS = 12;
    private static final int SAMPLE_BYTES = SAMPLE_COLS * SAMPLE_ROWS * 3;

    final int width;
    final int height;
    final OcrBox first;
    final OcrBox second;
    final byte[] firstPatch;
    final byte[] secondPatch;
    final byte[] headerPatch;
    final long time;

    private TemplateTracker(ImageFrame frame, OcrBox first, OcrBox second, long j2) {
        int w = frame.width;
        int h = frame.height;
        this.width = w;
        this.height = h;
        this.first = first;
        this.second = second;
        this.time = j2;
        this.firstPatch = sample(frame, first.c, first.d, first.e, first.f);
        this.secondPatch = sample(frame, second.c, second.d, second.e, second.f);
        this.headerPatch = sample(frame, w - (h * 0.16f), 0.0f, w, h * 0.088f);
    }

    static LobbyScanResult find(ImageFrame frame, long j2) {
        for (int size = history.size() - 1; size >= 0; size--) {
            TemplateTracker t = history.get(size);
            if (j2 - t.time > 300000) {
                history.remove(size);
            } else if (t.matches(frame)) {
                ArrayList<OcrBox> list = new ArrayList<>(2);
                list.add(t.first);
                list.add(t.second);
                return new LobbyScanResult(list);
            }
        }
        return null;
    }

    static void remember(ImageFrame frame, LobbyScanResult result, long j2) {
        if (result == null) {
            return;
        }
        Object obj = result.b;
        if (!(obj instanceof List) || frame.width < ((double) frame.height) * 1.5d || frame.pixelStride < 3) {
            return;
        }
        OcrBox panel = null;
        OcrBox corner = null;
        for (OcrBox g : (List<OcrBox>) obj) {
            int type = g.a;
            if (type != 4 && type != 25) {
                pending = null;
                return;
            }
            float x1 = g.c;
            if (x1 < 0.0f) {
                return;
            }
            float y1 = g.d;
            if (y1 < 0.0f) {
                return;
            }
            float x2 = g.e;
            int w = frame.width;
            if (x2 > w) {
                return;
            }
            float y2 = g.f;
            int h = frame.height;
            if (y2 > h || x2 - x1 < 24.0f || y2 - y1 < 12.0f) {
                return;
            }
            if (type == 4 && g.b >= 0.85f && x1 > w * 0.53f && y1 > h * 0.65f) {
                panel = g;
            }
            if (type == 25 && g.b >= 0.7f && x2 < w * 0.35f && y1 < h * 0.72f) {
                corner = g;
            }
        }
        if (panel == null || corner == null) {
            pending = null;
            return;
        }
        TemplateTracker last = pending;
        if (last == null || j2 - last.time >= 30000 || !last.matches(frame)
                || Math.abs(last.first.c - panel.c) >= frame.width * 0.025f
                || Math.abs(last.second.d - corner.d) >= frame.height * 0.035f) {
            pending = new TemplateTracker(frame, panel, corner, j2);
            return;
        }
        if (history.size() >= 4) {
            history.remove(0);
        }
        history.add(pending);
        pending = null;
    }

    private boolean matches(ImageFrame frame) {
        if (this.width != frame.width || this.height != frame.height) {
            return false;
        }
        OcrBox p = this.first;
        if (!compare(frame, p.c, p.d, p.e, p.f, this.firstPatch, false)) {
            return false;
        }
        OcrBox c = this.second;
        if (!compare(frame, c.c, c.d, c.e, c.f, this.secondPatch, false)) {
            return false;
        }
        int w = this.width;
        int h = this.height;
        return compare(frame, w - (h * 0.16f), 0.0f, w, h * 0.088f, this.headerPatch, false);
    }

    private static boolean compare(ImageFrame frame, float x1, float y1, float x2, float y2, byte[] patch, boolean write) {
        int total = 0;
        int bad = 0;
        int k = 0;
        for (int row = 0; row < SAMPLE_ROWS; row++) {
            int py = (int) (y1 + (((row + 0.5f) * (y2 - y1)) / SAMPLE_ROWS));
            for (int col = 0; col < SAMPLE_COLS; col++) {
                int px = (int) ((((col + 0.5f) * (x2 - x1)) / SAMPLE_COLS) + x1);
                int idx = frame.offset(px, py);
                int diff = 0;
                for (int ch = 0; ch < 3; ch++) {
                    byte b = frame.buffer.get(idx + ch);
                    if (write) {
                        patch[k] = b;
                    } else {
                        diff += Math.abs((b & 255) - (patch[k] & 255));
                    }
                    k++;
                }
                total += diff;
                if (diff > 80 && ++bad > 22) {
                    return false;
                }
            }
        }
        return total < 9216;
    }

    private static byte[] sample(ImageFrame frame, float x1, float y1, float x2, float y2) {
        byte[] patch = new byte[SAMPLE_BYTES];
        compare(frame, x1, y1, x2, y2, patch, true);
        return patch;
    }
}
