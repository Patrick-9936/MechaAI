package com.projectvoid.botsim;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.media.Image;
import java.nio.ByteBuffer;
import java.util.Iterator;
import java.util.List;

/**
 * In-game "ultimate ready / fired" round-icon detector + debug overlay (was UltimateDetector).
 * Scans the frame for a white/yellow radial badge, tracks its center/radius and
 * reports when it is visible (g) or pressed while an enemy is near (c).
 */
public final class UltimateDetector {
    private static final int[] RING = {100, 0, 92, 38, 71, 71, 38, 92, 0, 100, -38, 92, -71, 71, -92, 38, -100, 0, -92, -38, -71, -71, -38, -92, 0, -100, 38, -92, 71, -71, 92, -38};
    private static final int[] BODY = {-14, -33, 0, -33, 14, -33, -29, -20, 29, -20, 0, -20, 0, -5, -34, -6, 34, -6, -16, 26, 16, 26, 0, 28};
    private static final int[] LEGS = {-22, 0, -15, 0, -19, 7, 22, 0, 15, 0, 19, 7};

    private static Object activeSession;
    private static long lastTime;
    static int detections;
    static int misses;
    private static boolean consumed;
    private static boolean targetNear;
    public static volatile float g;
    public static volatile float h;
    static float i;
    static int j;
    static int k;
    private static Paint paint;

    static int a(ByteBuffer buffer, int off) {
        int r = buffer.get(off) & 255;
        int gr = buffer.get(off + 1) & 255;
        int b = buffer.get(off + 2) & 255;
        if (r > 175 && gr > 175 && b > 175) {
            return 1;
        }
        if (d(r, gr, b)) {
            return 2;
        }
        return (gr >= 135 || b >= 145) ? 0 : 3;
    }

    public static synchronized void b(Canvas canvas) {
        try {
            if (System.nanoTime() - lastTime > 750000000L) {
                return;
            }
            if (paint == null) {
                paint = new Paint(1);
            }
            float height = canvas.getHeight();
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1.0f, 0.002f * height));
            paint.setColor(-2007509761);
            canvas.drawRect(2.0f, 2.0f, canvas.getWidth() - 2, height - 2.0f, paint);
            int det = detections;
            if (det > 0) {
                paint.setColor(det >= 2 ? -12386382 : -12988);
                canvas.drawCircle(g * canvas.getWidth(), h * height, (i * height) / k, paint);
            }
        } catch (Throwable th) {
            throw th;
        }
    }

    public static synchronized boolean c() {
        return detections >= 2 && targetNear && !consumed && System.nanoTime() - lastTime < 500000000L;
    }

    static boolean d(int r, int gr, int b) {
        int max = Math.max(r, Math.max(gr, b));
        int min = Math.min(r, Math.min(gr, b));
        int delta = max - min;
        if (max < 180 || delta * 255 < max * 150 || min != b) {
            return false;
        }
        int hue = Math.round(max == r ? ((gr - b) * 30.0f) / delta : (((b - r) * 30.0f) / delta) + 60.0f);
        return hue >= 8 && hue <= 32;
    }

    static int e(Image image) {
        Image.Plane plane = image.getPlanes()[0];
        ByteBuffer buffer = plane.getBuffer();
        int pixelStride = plane.getPixelStride();
        int rowStride = plane.getRowStride();
        int width = image.getWidth();
        int height = image.getHeight();
        if (width < height || height < 150 || pixelStride < 3) {
            return -1;
        }
        long rs = rowStride;
        long ps = pixelStride;
        if (rs < ((long) width) * ps || (((long) (height - 1)) * rs) + (((long) (width - 1)) * ps) + 3 > buffer.limit()) {
            return -1;
        }
        if (width != j || height != k) {
            j = width;
            k = height;
            i = 0.0f;
            detections = 0;
        }
        float fw = width;
        int cx = Math.round(g * fw);
        int cy = Math.round(h * height);
        int radius = (int) i;
        if (radius > 0 && i(buffer, rowStride, pixelStride, cx, cy, radius) >= 53) {
            return 1;
        }
        int step = Math.max(1, height / 180);
        int bestScore = 0;
        int bestX = cx;
        int bestY = cy;
        int bestR = radius;
        for (int y = step; y < height; y += step) {
            for (int x = step; x < width; x += step) {
                int off = (y * rowStride) + (x * pixelStride);
                if ((buffer.get(off) & 255) < 176 || a(buffer, off) != 1) {
                    continue;
                }
                int rStep = Math.max(6, height / 30);
                while (rStep <= height / 9) {
                    int yy = y + ((rStep * 28) / 100);
                    if (yy + rStep < height && x >= rStep && x + rStep < width && yy >= rStep) {
                        int q = (rStep * 3) / 4;
                        int yyBase = yy * rowStride;
                        if (a(buffer, ((x + q) * pixelStride) + yyBase) == 2 && a(buffer, yyBase + ((x - q) * pixelStride)) == 2) {
                            int score = i(buffer, rowStride, pixelStride, x, yy, rStep);
                            if (score > bestScore) {
                                bestX = x;
                                bestY = yy;
                                bestR = rStep;
                                bestScore = score;
                            }
                        }
                    }
                    rStep += Math.max(1, rStep / 8);
                }
            }
        }
        if (bestScore == 0) {
            return 0;
        }
        int baseX = bestX;
        int baseY = bestY;
        int baseR = bestR;
        int stepY = Math.max(1, step / 3);
        int stepR = Math.max(1, baseR / 20);
        int yStart = baseY - step;
        while (yStart <= baseY + step) {
            for (int xStart = baseX - step; xStart <= baseX + step; xStart += stepY) {
                int r = baseR - (baseR / 6);
                int rEnd = baseR + (baseR / 6);
                while (r <= rEnd) {
                    int score = i(buffer, rowStride, pixelStride, xStart, yStart, r);
                    if (score > bestScore) {
                        bestScore = score;
                        bestX = xStart;
                        bestY = yStart;
                        bestR = r;
                    }
                    r += stepR;
                }
            }
            yStart += stepY;
        }
        if (bestScore < 56) {
            return 0;
        }
        float tolerance = bestR / 3.0f;
        if (Math.abs((g * fw) - bestX) > tolerance || Math.abs((h * height) - bestY) > tolerance) {
            detections = 0;
        }
        g = bestX / fw;
        h = bestY / height;
        i = bestR;
        return 1;
    }

    static int f(ByteBuffer buffer, int rowStride, int pixelStride, int cx, int cy, int radius, int[] pattern, int target) {
        int count = 0;
        for (int k = 0; k < pattern.length; k += 2) {
            int off = ((((pattern[k + 1] * radius) / 100) + cy) * rowStride) + ((((pattern[k] * radius) / 100) + cx) * pixelStride);
            if (a(buffer, off) == target) {
                count++;
            }
        }
        return count;
    }

    public static synchronized boolean g() {
        return detections >= 2 && !consumed;
    }

    public static synchronized void h(BotEngine session, Image image, List list) {
        try {
            long now = System.nanoTime();
            if (session != activeSession || now - lastTime > 1500000000L) {
                consumed = false;
                misses = 0;
                detections = 0;
                activeSession = session;
                i = 0.0f;
            }
            lastTime = now;
            targetNear = false;
            int result;
            try {
                result = e(image);
            } catch (RuntimeException unused) {
                result = -1;
            }
            if (result < 0) {
                misses = 0;
                detections = 0;
                return;
            }
            if (result == 0) {
                detections = 0;
                int m = misses + 1;
                misses = m;
                if (m >= 2) {
                    consumed = false;
                }
                return;
            }
            misses = 0;
            detections = Math.min(2, detections + 1);
            Iterator it = list.iterator();
            Detection self = null;
            while (it.hasNext()) {
                Detection box = (Detection) it.next();
                if (box.a == 0 && (self == null || self.b < box.b)) {
                    self = box;
                }
            }
            if (self == null) {
                return;
            }
            Iterator it2 = list.iterator();
            while (it2.hasNext()) {
                Detection box = (Detection) it2.next();
                if (box.a == 2 && Math.hypot(self.a() - box.a(), self.b() - box.b()) <= ((double) image.getHeight()) * 0.45d) {
                    targetNear = true;
                    break;
                }
            }
        } catch (Throwable th) {
            throw th;
        }
    }

    static int i(ByteBuffer buffer, int rowStride, int pixelStride, int cx, int cy, int radius) {
        if (cx < radius || cy < radius || cx + radius >= j || cy + radius >= k) {
            return 0;
        }
        int ring = f(buffer, rowStride, pixelStride, cx, cy, (radius * 74) / 100, RING, 2);
        if (ring < 11) {
            return 0;
        }
        int legs = f(buffer, rowStride, pixelStride, cx, cy, radius, LEGS, 3);
        if (legs < 4) {
            return 0;
        }
        int body = f(buffer, rowStride, pixelStride, cx, cy, radius, BODY, 1);
        if (body < 8) {
            return 0;
        }
        return (((ring * 2) + (legs * 3)) + (body * 2)) - f(buffer, rowStride, pixelStride, cx, cy, radius, RING, 2);
    }

    public static synchronized void j() {
        consumed = true;
    }
}
