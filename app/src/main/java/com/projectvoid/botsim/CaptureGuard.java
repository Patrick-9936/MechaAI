package com.projectvoid.botsim;

import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.os.Handler;
import android.os.SystemClock;
import android.util.Log;
import android.view.Display;
import java.nio.ByteBuffer;

/**
 * CaptureService guard (was CaptureGuard): detects the "clipped mirror" pattern (letterboxed
 * / partial content) in captured frames and periodically detaches/re-attaches the
 * VirtualDisplay surface; also resets on rotation.
 */
public final class CaptureGuard implements Runnable {
    private final CaptureService a;
    private int b = -1;
    private int c;
    private int d;
    private long e;
    private long f;
    private boolean g;
    private VirtualDisplay h;
    private ImageReader i;

    public CaptureGuard(CaptureService captureService) {
        this.a = captureService;
        OverlayCaptureGuard.f();
    }

    /**
     * Returns true when the frame looks like a clipped/letterboxed mirror:
     * a small bright content blob surrounded by a dark background, not a full frame.
     */
    static boolean c(Image image) {
        int width = image.getWidth();
        int height = image.getHeight();
        if (width < 64 || height < 64) {
            return false;
        }
        Image.Plane plane = image.getPlanes()[0];
        ByteBuffer buffer = plane.getBuffer();
        int rowStride = plane.getRowStride();
        int pixelStride = plane.getPixelStride();
        if (pixelStride < 3 || (((long) (height - 1)) * ((long) rowStride)) + (((long) (width - 1)) * ((long) pixelStride)) + 3 > buffer.limit()) {
            return false;
        }
        int minRow = 24;
        int maxRow = -1;
        int minCol = 40;
        int maxCol = -1;
        int lit = 0;
        int bright = 0;
        int centerLit = 0;
        for (int row = 0; row < 24; row++) {
            for (int col = 0; col < 40; col++) {
                int off = ((((row * 2) + 1) * height) / 48) * rowStride + ((((col * 2) + 1) * width) / 80) * pixelStride;
                int r = buffer.get(off) & 255;
                int gr = buffer.get(off + 1) & 255;
                int bl = buffer.get(off + 2) & 255;
                int max = Math.max(r, Math.max(gr, bl));
                if (max > 8) {
                    bright++;
                }
                if (max >= 45) {
                    lit++;
                    if (col >= 10 && col < 30 && row >= 6 && row < 18) {
                        centerLit++;
                    }
                    minCol = Math.min(col, minCol);
                    maxCol = Math.max(col, maxCol);
                    minRow = Math.min(row, minRow);
                    maxRow = Math.max(row, maxRow);
                }
            }
        }
        if (lit < 8 || bright >= 320 || centerLit != 0) {
            return false;
        }
        int rowSpan = maxRow - minRow;
        int colSpan = maxCol - minCol;
        if (rowSpan <= 6 && (minRow <= 1 || maxRow >= 22) && colSpan >= 6) {
            return true;
        }
        return colSpan <= 10 && minCol <= 1 && maxCol >= 38 && rowSpan >= 4;
    }

    private int d() {
        DisplayManager displayManager = this.a.g;
        Display display = displayManager == null ? null : displayManager.getDisplay(0);
        if (display == null) {
            return -1;
        }
        return display.getRotation();
    }

    private void e() {
        CaptureService captureService = this.a;
        VirtualDisplay virtualDisplay = captureService.b;
        ImageReader imageReader = captureService.c;
        if (virtualDisplay == null || imageReader == null || captureService.e == null || captureService.m) {
            return;
        }
        captureService.e.removeCallbacks(this);
        try {
            Log.w("MechaCapture", "Resetting clipped mirror " + this.a.i + "x" + this.a.j + " rotation=" + this.b + " attempt=" + this.d);
            virtualDisplay.setSurface(null);
            this.h = virtualDisplay;
            this.i = imageReader;
            this.a.e.postDelayed(this, 220L);
        } catch (RuntimeException e) {
            Log.w("MechaCapture", "Detach failed", e);
        }
    }

    public boolean a(Image image) {
        int attempt;
        if (!this.a.m && this.h == null && OverlayCaptureGuard.a(image)) {
            long now = SystemClock.uptimeMillis();
            if (now < this.e) {
                return !this.g;
            }
            this.e = 120 + now;
            if (this.b < 0) {
                this.b = d();
            }
            if (!c(image)) {
                if (this.g || this.d > 0) {
                    Log.i("MechaCapture", "Full frame " + image.getWidth() + "x" + image.getHeight());
                }
                this.g = false;
                this.d = 0;
                this.c = 0;
                this.f = 0L;
                return true;
            }
            this.g = true;
            int count = this.c + 1;
            this.c = count;
            if (count >= 4 && now >= this.f && (attempt = this.d) < 3) {
                int next = attempt + 1;
                this.d = next;
                this.f = now + (((long) next) * 2500);
                e();
            }
        }
        return false;
    }

    public void b() {
        CaptureService captureService = this.a;
        Handler handler = captureService.e;
        if (handler == null || captureService.m || captureService.a == null || this.h != null) {
            return;
        }
        handler.removeCallbacks(this);
        this.a.e.postDelayed(this, 240L);
    }

    public void f() {
        OverlayCaptureGuard.f();
        Handler handler = this.a.e;
        if (handler != null) {
            handler.removeCallbacks(this);
        }
        this.h = null;
        this.i = null;
        this.d = 0;
        this.c = 0;
        this.b = -1;
        this.e = 0L;
        this.f = 0L;
        this.g = false;
    }

    @Override // java.lang.Runnable
    public void run() {
        VirtualDisplay virtualDisplay = this.h;
        ImageReader imageReader = this.i;
        this.h = null;
        this.i = null;
        CaptureService captureService = this.a;
        if (captureService.a == null || captureService.m || captureService.e == null) {
            return;
        }
        if (virtualDisplay == null || (virtualDisplay == captureService.b && imageReader == captureService.c)) {
            int rotation = d();
            boolean rotated = rotation >= 0 && this.b >= 0 && rotation != this.b;
            int oldRotation = this.b;
            if (rotation != oldRotation) {
                if (oldRotation >= 0) {
                    OverlayCaptureGuard.f();
                }
                this.c = 0;
                this.d = 0;
                this.f = 0L;
                this.b = rotation;
                this.g = false;
            }
            this.e = 0L;
            if (virtualDisplay != null || rotated) {
                try {
                    this.a.i = 0;
                } catch (RuntimeException e) {
                    Log.w("MechaCapture", "Resize failed", e);
                    if (virtualDisplay != null) {
                        CaptureService service = this.a;
                        if (virtualDisplay == service.b && imageReader == service.c) {
                            try {
                                virtualDisplay.setSurface(imageReader.getSurface());
                                return;
                            } catch (RuntimeException unused) {
                                return;
                            }
                        }
                        return;
                    }
                    return;
                }
            }
            this.a.a();
        }
    }
}
