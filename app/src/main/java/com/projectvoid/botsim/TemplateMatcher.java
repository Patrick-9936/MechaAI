package com.projectvoid.botsim;

import java.util.Base64;

/**
 * Downscaled template matcher (was TemplateMatcher): a patch pattern with optional
 * 3x-subsampled normalized cross-correlation over the 960x540 luma grid
 * ({@link LobbyDetector#LUMA}) or an exact sub-pixel correlation search.
 */
class TemplateMatcher {
    static final int[] LUMA = new int[172800];
    final String a;
    final int b;
    final int c;
    final int d;
    final int e;
    final int f;
    final int g;
    final int h;
    final float i;
    final float j;
    final int[] k;
    double l;
    double m;

    TemplateMatcher(String name, int type, int x, int y, int w, int h, int boxW, int boxH, int patW, int patH, String base64) {
        this.a = name;
        this.b = type;
        this.c = x / 6;
        this.d = y / 6;
        this.e = w / 6;
        this.f = h / 6;
        this.i = boxW;
        this.j = boxH;
        this.g = patW;
        this.h = patH;
        byte[] decoded = Base64.getDecoder().decode(base64);
        this.k = new int[decoded.length];
        int sum = 0;
        for (byte value : decoded) {
            sum += value & 255;
        }
        int mean = sum / decoded.length;
        for (int idx = 0; idx < decoded.length; idx++) {
            int centered = (decoded[idx] & 255) - mean;
            this.k[idx] = centered;
            this.l += (double) (centered * centered);
        }
    }

    OcrBox a(ImageFrame frame) {
        if (this.g > this.i / 3.0f) {
            if (this.m == 0.0d) {
                int sum = 0;
                int count = 0;
                for (int y = 0; y < this.h; y += 2) {
                    for (int x = 0; x < this.g; x += 2) {
                        int value = this.k[(this.g * y) + x];
                        this.m += (double) (value * value);
                        sum += value;
                        count++;
                    }
                }
                double s = sum;
                this.m -= (s * s) / ((double) count);
            }
            return b(frame);
        }
        double best = this.a.startsWith("tree") ? 0.44d : this.g * this.h >= 450 ? 0.46d : 0.59d;
        int maxY = Math.min(180 - this.h, ((this.d + this.f) - this.h) + 1);
        int maxX = Math.min(320 - this.g, ((this.c + this.e) - this.g) + 1);
        int step = this.g * this.h >= 700 ? 2 : 1;
        int bestX = -1;
        int bestY = -1;
        for (int y = this.d; y <= maxY; y += step) {
            for (int x = this.c; x <= maxX; x += step) {
                int k = 0;
                int sumI = 0;
                int sumII = 0;
                int sumIB = 0;
                int sumB = 0;
                int count = 0;
                for (int py = 0; py < this.h; py++) {
                    int rowBase = ((y + py) * 320) + x;
                    for (int px = 0; px < this.g; px++) {
                        int iVal = LobbyDetector.b[rowBase + px];
                        int kVal = this.k[k++];
                        sumI += iVal;
                        sumII += iVal * iVal;
                        sumIB += iVal * kVal;
                        sumB += kVal;
                        count++;
                    }
                }
                double sI = sumI;
                double varI = ((double) sumII) - ((sI * sI) / count);
                if (varI < count * 120) {
                    continue;
                }
                double corr = (((double) sumIB) - ((((double) sumB) * sI) / count)) / Math.sqrt(varI * this.l);
                if (corr > best) {
                    best = corr;
                    bestX = x;
                    bestY = y;
                }
            }
        }
        if (bestX < 0) {
            return null;
        }
        float fx = frame.width / 1920.0f;
        float fy = frame.height / 1080.0f;
        int i32 = -6;
        double refined = 0.0d;
        while (i32 <= 6) {
            int i33 = -6;
            while (i33 <= 6) {
                double sumI = 0.0d;
                double sumII = 0.0d;
                double sumIB = 0.0d;
                double sumB = 0.0d;
                int k = 0;
                int count = 0;
                for (int py = 0; py < this.h; py++) {
                    for (int px = 0; px < this.g; px++) {
                        int sample = 0;
                        for (int sy = 1; sy < 4; sy += 2) {
                            for (int sx = 1; sx < 4; sx += 2) {
                                int sxPos = Math.max(0, Math.min(frame.width - 1, (int) (((bestX * 6) + i33 + (((px + (sx * 0.25f)) * this.i) / this.g)) * fx)));
                                int syPos = Math.max(0, Math.min(frame.height - 1, (int) (((bestY * 6) + i32 + (((py + (sy * 0.25f)) * this.j) / this.h)) * fy)));
                                int idx = frame.offset(sxPos, syPos);
                                sample += (frame.buffer.get(idx) & 255) + ((frame.buffer.get(idx + 1) & 255) * 2) + (frame.buffer.get(idx + 2) & 255);
                            }
                        }
                        int avg = sample / 16;
                        int kVal = this.k[k++];
                        sumI += avg;
                        sumII += avg * avg;
                        sumIB += avg * kVal;
                        sumB += kVal;
                        count++;
                    }
                }
                double sI = sumI;
                double varI = sumII - ((sI * sI) / count);
                if (varI > ((double) (count * 100))) {
                    double corr = (sumIB - ((sumB * sI) / count)) / Math.sqrt(varI * this.l);
                    refined = Math.max(refined, corr);
                }
                i33 += 2;
            }
            i32 += 2;
        }
        if (refined < (this.a.startsWith("tree") ? 0.71d : 0.75d)) {
            return null;
        }
        float x = bestX * 6;
        float y = bestY * 6;
        return new OcrBox(this.b, (float) refined, x * fx, y * fy, (x + this.i) * fx, (y + this.j) * fy);
    }

    OcrBox b(ImageFrame frame) {
        int x0 = this.c * 3;
        int y0 = this.d * 3;
        int maxW = Math.min((this.e * 3) + 4, 960 - x0);
        int maxH = Math.min((this.f * 3) + 4, 540 - y0);
        for (int y = 0; y < maxH; y++) {
            for (int x = 0; x < maxW; x++) {
                int idx = frame.offset(((((x0 + x) * 2) + 1) * frame.width) / 1920, ((((y0 + y) * 2) + 1) * frame.height) / 1080);
                LUMA[(y * maxW) + x] = (((frame.buffer.get(idx) & 255) + ((frame.buffer.get(idx + 1) & 255) * 2)) + (frame.buffer.get(idx + 2) & 255)) / 4;
            }
        }
        double best = this.a.contains("corner") ? 0.92d : 0.89d;
        int bestX = -1;
        int bestY = -1;
        for (int y = 0; y <= maxH - this.h; y++) {
            for (int x = 0; x <= maxW - this.g; x++) {
                int k = 0;
                int sumI = 0;
                int sumII = 0;
                int sumIB = 0;
                int sumB = 0;
                int count = 0;
                for (int py = 0; py < this.h; py += 2) {
                    for (int px = 0; px < this.g; px += 2) {
                        int iVal = LUMA[((y + py) * maxW) + x + px];
                        int kVal = this.k[(this.g * py) + px];
                        sumI += iVal;
                        sumII += iVal * iVal;
                        sumIB += iVal * kVal;
                        sumB += kVal;
                        count++;
                    }
                }
                double sI = sumI;
                double varI = ((double) sumII) - ((sI * sI) / count);
                if (varI < count * 120) {
                    continue;
                }
                double corr = (((double) sumIB) - ((((double) sumB) * sI) / count)) / Math.sqrt(varI * this.m);
                if (corr > best) {
                    best = corr;
                    bestX = x;
                    bestY = y;
                }
            }
        }
        if (bestX < 0) {
            return null;
        }
        float fx = frame.width / 960.0f;
        float fy = frame.height / 540.0f;
        float x = (x0 + bestX) * fx;
        float y = (y0 + bestY) * fy;
        return new OcrBox(this.b, (float) best, x, y, (x0 + bestX + this.g) * fx, (y0 + bestY + this.h) * fy);
    }
}
