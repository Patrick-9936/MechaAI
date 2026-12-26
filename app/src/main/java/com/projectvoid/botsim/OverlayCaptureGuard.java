package com.projectvoid.botsim;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.media.Image;
import android.util.Log;
import android.view.View;
import java.lang.ref.WeakReference;
import java.nio.ByteBuffer;

/**
 * Detects whether the app's own debug HUD is visible in the MediaProjection
 * capture (was OverlayCaptureGuard). Draws the 4-color probe bar and reports state:
 * 0 = probing, 1 = debug layer visible, 2 = overlay leaked into capture.
 */
public final class OverlayCaptureGuard {
    static final int[] COLORS = {-522025, -16451890, -358895, -8903949};
    static final int[] location = new int[2];
    static volatile int state;
    static volatile int probeCount;
    static Paint paint;
    static long hideUntil;
    static boolean hidden;
    static volatile HudProbeState probe = null;
    static volatile WeakReference<View> trackedView = new WeakReference<>(null);

    static synchronized boolean a(Image image) {
        HudProbeState p = probe;
        if (p == null) {
            return true;
        }
        if (state == 2) {
            g(System.nanoTime());
            return !c(image, p);
        }
        if (c(image, p)) {
            if (state != 2) {
                state = 2;
                hideUntil = System.nanoTime() + (hidden ? 10000000000L : 2500000000L);
                Log.w("MechaHUD", "Overlay in projection: hiding debug layer");
                View view = trackedView.get();
                boolean showToast = !hidden;
                hidden = true;
                if (view != null) {
                    view.post(new OverlayGuardToast(view, showToast));
                }
            }
            return false;
        }
        if (state == 0) {
            int count = probeCount + 1;
            probeCount = count;
            if (count >= 8 && System.nanoTime() - p.f > 350000000L && image.getWidth() >= image.getHeight()) {
                state = 1;
                Log.i("MechaHUD", "Probe clear: debug layer enabled");
                View view2 = trackedView.get();
                if (view2 != null) {
                    view2.postInvalidateOnAnimation();
                }
            }
        }
        return true;
    }

    public static synchronized boolean b(View view, Canvas canvas) {
        try {
            int width = view.getWidth();
            int height = view.getHeight();
            if (trackedView.get() != view) {
                trackedView = new WeakReference<>(view);
                f();
            }
            if (state == 2 && !g(System.nanoTime())) {
                return false;
            }
            HudProbeState p = probe;
            if (p == null || width != p.d || height != p.e) {
                int[] loc = location;
                view.getLocationOnScreen(loc);
                float f2 = height;
                int bar = Math.max(5, Math.round(0.005f * f2));
                HudProbeState created = new HudProbeState((loc[0] + (width / 2)) - (bar * 2), loc[1] + (height / 2) + Math.round(f2 * 0.465f), bar, width, height, System.nanoTime());
                state = 0;
                probeCount = 0;
                probe = created;
                p = created;
            }
            if (paint == null) {
                paint = new Paint();
            }
            for (int i2 = 0; i2 < 4; i2++) {
                paint.setColor(COLORS[i2]);
                int[] loc2 = location;
                int x = (p.a - loc2[0]) + (i2 * p.c);
                int y = p.b - loc2[1];
                canvas.drawRect(x, y, x + p.c, y + p.c, paint);
            }
            if (state == 0) {
                view.postInvalidateOnAnimation();
            }
            return state == 1;
        } catch (Throwable th) {
            throw th;
        }
    }

    static boolean c(Image image, HudProbeState p) {
        int width = image.getWidth();
        int height = image.getHeight();
        Image.Plane plane = image.getPlanes()[0];
        ByteBuffer buffer = plane.getBuffer();
        int pixelStride = plane.getPixelStride();
        int rowStride = plane.getRowStride();
        if (pixelStride < 3 || rowStride <= 0 || width < 32 || height < 32) {
            return false;
        }
        int x0 = p.a + (p.c * 2);
        int y0 = p.b + (p.c / 2);
        int cell = Math.max(1, p.c / 2);
        for (int gy = -1; gy <= 1; gy++) {
            for (int gx = -1; gx <= 1; gx++) {
                int bar = p.c;
                int x = (((gx * cell) + x0) - (bar * 2)) + (bar / 2);
                int y = y0 + (gy * cell);
                if (x < 0 || y < 0 || (bar * 3) + x >= width || y >= height) {
                    continue;
                }
                int pos = buffer.position() + (y * rowStride) + (x * pixelStride);
                if (pos < 0 || (pixelStride * 3 * p.c) + pos + 2 >= buffer.limit()) {
                    continue;
                }
                int k = 0;
                while (k < 4 && d(buffer, pos + (k * pixelStride * p.c), COLORS[k])) {
                    k++;
                }
                if (k == 4) {
                    return true;
                }
            }
        }
        return false;
    }

    static boolean d(ByteBuffer buffer, int off, int color) {
        return Math.abs((buffer.get(off) & 255) - ((color >> 16) & 255)) < 46
                && Math.abs((buffer.get(off + 1) & 255) - ((color >> 8) & 255)) < 46
                && Math.abs((buffer.get(off + 2) & 255) - (color & 255)) < 46;
    }

    public static synchronized void e() {
        hidden = false;
        f();
        Log.i("MechaHUD", "New capture: checking debug layer");
    }

    static synchronized void f() {
        state = 0;
        probeCount = 0;
        probe = null;
        hideUntil = 0L;
        View view = trackedView.get();
        if (view != null) {
            view.postInvalidateOnAnimation();
        }
    }

    static boolean g(long now) {
        if (state != 2 || now < hideUntil) {
            return false;
        }
        f();
        return true;
    }
}
