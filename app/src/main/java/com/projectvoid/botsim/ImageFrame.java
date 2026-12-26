package com.projectvoid.botsim;

import android.media.Image;
import java.nio.ByteBuffer;
import java.util.ArrayList;

/**
 * YUV-plane (first plane, RGBA_8888 capture) pixel access helper with template
 * correlation and the lobby "PLAY" menu marker detector.
 * Merged from ImageFrame and ImageFrame (identical copies).
 */
public final class ImageFrame {
    final ByteBuffer buffer;
    final int base;
    final int rowStride;
    final int pixelStride;
    final int width;
    final int height;
    private float foundScaleX;
    private float foundScaleY;

    ImageFrame(Image image) {
        this.width = image.getWidth();
        this.height = image.getHeight();
        Image.Plane plane = image.getPlanes()[0];
        ByteBuffer buf = plane.getBuffer();
        this.buffer = buf;
        this.base = buf.position();
        this.rowStride = plane.getRowStride();
        this.pixelStride = plane.getPixelStride();
    }

    /**
     * Detect the lobby/result "PLAY" screen markers. Returns two OcrBox markers
     * (4 = big PLAY panel, 25 = small team/left icon) or null.
     */
    static LobbyScanResult markers(ImageFrame frame) {
        int w = frame.width;
        int h = frame.height;
        if (w < 400 || h < 220 || w < ((double) h) * 1.5d || frame.pixelStride < 3) {
            return null;
        }
        float fy = h / 576.0f;
        if (!frame.detectMenu(w / 1280.0f, fy) && !frame.detectMenu(fy, fy)) {
            return null;
        }
        float sx = frame.foundScaleX;
        float sy = frame.foundScaleY;
        ArrayList<OcrBox> list = new ArrayList<>(2);
        list.add(new OcrBox(4, 0.94f, w - (269.0f * sx), h - (97.0f * sy), w - (13.0f * sx), h - (21.0f * sy)));
        list.add(new OcrBox(25, 0.9f, sx * 62.0f, sy * 233.0f, sx * 145.0f, sy * 304.0f));
        return new LobbyScanResult(list);
    }

    static LobbyScanResult markers(Image image) {
        return markers(new ImageFrame(image));
    }

    /** Byte offset of pixel (x, y) inside {@link #buffer}. */
    int offset(int x, int y) {
        return this.base + (y * this.rowStride) + (x * this.pixelStride);
    }

    /** See {@link #markers(ImageFrame)}. */
    boolean detectMenu(float fx, float fy) {
        int hits = 0;
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 8; c++) {
                int idx = offset(this.width - ((int) (((c * 28) + 40) * fx)), this.height - ((int) (((r * 15) + 35) * fy)));
                if ((this.buffer.get(idx) & 255) > 195 && (this.buffer.get(idx + 1) & 255) > 137 && (this.buffer.get(idx + 2) & 255) < 125) {
                    hits++;
                }
            }
        }
        if (hits < 19
                || correlate(MarkerTemplates.B, 32, 12, this.width - (275.0f * fx), this.height - (104.0f * fy), fx * 266.0f, fy * 90.0f) < 0.66d
                || correlate(MarkerTemplates.C, 16, 12, fx * 67.0f, fy * 218.0f, fx * 74.0f, fy * 60.0f) < 0.62d) {
            return false;
        }
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                if (correlate(MarkerTemplates.A, 12, 10, this.width - ((dx + 62) * fx), (dy + 13) * fy, fx * 32.0f, fy * 26.0f) > 0.73d) {
                    this.foundScaleX = fx;
                    this.foundScaleY = fy;
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Normalized cross-correlation between the sampled luma of a screen rect and
     * a template patch (signed bytes). Returns -1 when out of bounds or flat.
     */
    double correlate(byte[] tpl, int cols, int rows, float fx, float fy, float fw, float fh) {
        if (fx < 0.0f || fy < 0.0f || fx + fw > this.width || fy + fh > this.height) {
            return -1.0d;
        }
        long sumII = 0;
        long sumBB = 0;
        long sumIB = 0;
        long sumI = 0;
        long sumB = 0;
        int k = 0;
        for (int r = 0; r < rows; r++) {
            int rowBase = this.base + (((int) (fy + (((r + 0.5f) * fh) / rows))) * this.rowStride);
            for (int c = 0; c < cols; c++) {
                int idx = rowBase + (((int) (fx + (((c + 0.5f) * fw) / cols))) * this.pixelStride);
                int gray = (((this.buffer.get(idx) & 255) + ((this.buffer.get(idx + 1) & 255) * 2)) + (this.buffer.get(idx + 2) & 255)) >> 2;
                int b = tpl[k++];
                sumIB += (long) (gray * b);
                sumI += gray;
                sumII += (long) (gray * gray);
                sumBB += (long) (b * b);
                sumB += b;
            }
        }
        double n = cols * rows;
        double si = sumI;
        double sb = sumB;
        double varI = sumII - ((si * si) / n);
        if (varI < n * 320.0d) {
            return -1.0d;
        }
        double varB = sumBB - ((sb * sb) / n);
        return (sumIB - ((si * sb) / n)) / Math.sqrt(varI * varB);
    }
}
