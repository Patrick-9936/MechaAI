package com.projectvoid.botsim;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.media.Image;
import android.util.Log;
import android.view.View;
import java.lang.ref.WeakReference;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Debug overlay box tracker (was OverlayTracker): collects per-frame detection boxes and
 * extra terrain/pass-shot rects, smooths them across frames and draws labeled
 * rectangles on the overlay view; also runs the optional bush-detector preview.
 */
public final class OverlayTracker implements Runnable {
    static final int BUSH_INPUT = 320;
    static final OverlayTrack[] tracks = new OverlayTrack[640];
    static final float[] labelRects = new float[640 * 4];
    static int trackCount;
    static long hudGeneration;
    static long extraGeneration;
    static long lastFrameTime;
    static Paint boxPaint;
    static Paint textPaint;
    static Paint labelPaint;
    static int labelRectCount;
    static final OverlayBatch hudBatch = new OverlayBatch();
    static final OverlayBatch extraBatch = new OverlayBatch();
    static volatile WeakReference<View> trackedView = new WeakReference<>(null);
    static final OverlayTracker singleton = new OverlayTracker();
    static final String[] LABELS = {"Player", "Teammate", "Enemy", "Wall", "Bush"};
    static final int[] COLORS = {-11927661, -11154689, -44439, -10623, -11998275};

    final ExecutorService executor = Executors.newSingleThreadExecutor();
    volatile boolean busy;
    volatile long cooldownUntil;
    long frameTime;
    int frameWidth;
    int frameHeight;
    Context context;
    FloatBuffer bushInput;
    BushDetector bushDetector;

    public static void a(View view, Canvas canvas) {
        if (trackedView.get() != view) {
            trackedView = new WeakReference<>(view);
            labelRectCount = 0;
            extraGeneration = 0L;
            hudGeneration = 0L;
        }
        if (boxPaint == null) {
            boxPaint = new Paint(1);
            boxPaint.setStyle(Paint.Style.STROKE);
            textPaint = new Paint(1);
            textPaint.setFakeBoldText(true);
            labelPaint = new Paint(1);
        }
        long now = System.nanoTime();
        float dt = Math.max(1.0f, Math.min(50.0f, (now - lastFrameTime) / 1000000.0f));
        lastFrameTime = now;
        d(hudBatch, false, now);
        d(extraBatch, true, now);
        int width = view.getWidth();
        int height = view.getHeight();
        labelRectCount = 0;
        for (int idx = trackCount - 1; idx >= 0; idx--) {
            OverlayTrack track = tracks[idx];
            long lifetime = track.type == 4 ? 650000000L : 210000000L;
            if (track.removeAt == 0) {
                long updated = track.lastUpdate;
                if (now - updated > lifetime) {
                    track.removeAt = updated + lifetime;
                }
            }
            if (track.b(now) <= 0.0f) {
                int last = trackCount - 1;
                trackCount = last;
                tracks[idx] = tracks[last];
                tracks[last] = track;
            } else {
                track.a(dt);
            }
        }
        for (int pass = 0; pass < 4; pass++) {
            for (int i = 0; i < trackCount; i++) {
                OverlayTrack track = tracks[i];
                if ((track.type < 3) == (pass == 1 || pass == 2)) {
                    h(canvas, track, width, height, track.b(now), pass);
                }
            }
        }
        if (trackCount > 0) {
            view.postInvalidateOnAnimation();
        }
    }

    public static void c(List list, int i, int i2) {
        f(list, i, i2, System.nanoTime());
    }

    static void d(OverlayBatch batch, boolean isExtra, long now) {
        synchronized (batch) {
            long generation = batch.generation;
            if (generation == (isExtra ? extraGeneration : hudGeneration) || batch.width == 0) {
                return;
            }
            if (isExtra) {
                extraGeneration = generation;
            } else {
                hudGeneration = generation;
            }
            for (int idx = 0; idx < batch.count; idx++) {
                int base = idx * 4;
                int type = batch.types[idx];
                float[] fArr = batch.coords;
                float x2 = fArr[base + 2];
                float x1 = fArr[base];
                int w = batch.width;
                float halfW = (x2 - x1) / (w * 2);
                float y2 = fArr[base + 3];
                float y1 = fArr[base + 1];
                int h = batch.height;
                float halfH = (y2 - y1) / (h * 2);
                float cx = (x1 / w) + halfW;
                float cy = (y1 / h) + halfH;
                OverlayTrack found = null;
                float best = Float.MAX_VALUE;
                for (int t = 0; t < trackCount; t++) {
                    OverlayTrack tr = tracks[t];
                    if (tr.type == type && tr.generation != batch.generation) {
                        float dx = Math.abs(cx - tr.targetX);
                        float dy = Math.abs(cy - tr.targetY);
                        if (type == 0 || (dx <= Math.max(0.024f, (tr.targetHalfW + halfW) * 0.9f) && dy <= Math.max(0.04f, (tr.targetHalfH + halfH) * 0.9f))) {
                            float cost = dx + (dy * 0.55f) + ((Math.abs(halfW - tr.targetHalfW) + Math.abs(halfH - tr.targetHalfH)) * 0.4f);
                            if (cost < best) {
                                best = cost;
                                found = tr;
                            }
                        }
                    }
                }
                boolean fresh = found == null;
                OverlayTrack target = found;
                if (fresh) {
                    if (trackCount >= tracks.length) {
                        continue;
                    }
                    int slot = trackCount;
                    if (tracks[slot] == null) {
                        tracks[slot] = new OverlayTrack();
                    }
                    trackCount = slot + 1;
                    target = tracks[slot];
                }
                target.update(type, cx, cy, halfW, halfH, now, batch.generation, fresh);
            }
            for (int t = 0; t < trackCount; t++) {
                OverlayTrack tr = tracks[t];
                if ((tr.type == 4) == isExtra && tr.generation != batch.generation && tr.removeAt == 0) {
                    tr.removeAt = now;
                }
            }
        }
    }

    static boolean e(float x, float y, float w, float h) {
        int n = labelRectCount;
        int i = 0;
        while (true) {
            if (i >= n) {
                float[] fArr = labelRects;
                fArr[n] = x;
                fArr[n + 1] = y;
                fArr[n + 2] = x + w;
                labelRectCount = n + 4;
                fArr[n + 3] = y + h;
                return true;
            }
            float[] fArr2 = labelRects;
            if (x < fArr2[i + 2] && x + w > fArr2[i] && y < fArr2[i + 3] && y + h > fArr2[i + 1]) {
                return false;
            }
            i += 4;
        }
    }

    static void f(List list, int width, int height, long timestamp) {
        OverlayBatch batch = extraBatch;
        synchronized (batch) {
            if (timestamp < batch.timestamp) {
                return;
            }
            batch.count = 0;
            batch.width = width;
            batch.height = height;
            batch.timestamp = timestamp;
            batch.generation++;
            if (list != null) {
                Iterator it = list.iterator();
                while (it.hasNext()) {
                    float[] rect = (float[]) it.next();
                    if (rect != null && rect.length >= 4) {
                        extraBatch.add(4, rect[0], rect[1], rect[2], rect[3]);
                    }
                }
            }
            invalidate();
        }
    }

    public static void g(BotEngine session, Image image, List list) {
        int width = image.getWidth();
        int height = image.getHeight();
        long now = System.nanoTime();
        OverlayBatch batch = hudBatch;
        synchronized (batch) {
            batch.width = width;
            batch.height = height;
            batch.count = 0;
            batch.timestamp = now;
            batch.generation++;
            for (int i = 0; i < list.size(); i++) {
                Detection box = (Detection) list.get(i);
                hudBatch.add(box.a, box.c, box.d, box.e, box.f);
            }
        }
        invalidate();
        if ("camp_free".equals(session.e())) {
            return;
        }
        SegmentRegions regions = SegmentDetector.lastRegions;
        if (regions != null) {
            long regionTime = regions.timestamp;
            if (regionTime > extraBatch.timestamp) {
                f(regions.terrain, width, height, regionTime);
                return;
            }
        }
        if (SegmentDetector.failed) {
            singleton.i(session.a, image, width, height, now);
        }
    }

    static void h(Canvas canvas, OverlayTrack track, int width, int height, float alpha, int pass) {
        int type = track.type;
        boolean friendly = type < 3;
        float scale = 1.0f - ((1.0f - alpha) * 0.055f);
        float w = width;
        float cx = track.x * w;
        float h = height;
        float cy = track.y * h;
        float halfW = track.halfW * w * scale;
        float halfH = track.halfH * h * scale;
        float x1 = cx - halfW;
        float x2 = halfW + cx;
        float y1 = cy - halfH;
        float y2 = cy + halfH;
        int color = COLORS[type];
        int alphaInt = (int) ((friendly ? 255 : 204) * alpha);
        float density = Math.max(0.65f, h / 1080.0f);
        float stroke = (friendly ? 5.8f : 4.2f) * density;
        if (pass < 2) {
            boxPaint.setColor(-16379616);
            boxPaint.setAlpha((int) (alphaInt * 0.72f));
            boxPaint.setStrokeWidth((density * 2.6f) + stroke);
            canvas.drawRect(x1, y1, x2, y2, boxPaint);
            boxPaint.setColor(color);
            boxPaint.setAlpha(alphaInt);
            boxPaint.setStrokeWidth(stroke);
            canvas.drawRect(x1, y1, x2, y2, boxPaint);
            return;
        }
        String label = LABELS[track.type];
        float textSize = (friendly ? 26 : 21) * density;
        textPaint.setTextSize(textSize);
        float labelW = textPaint.measureText(label) + (0.56f * textSize);
        float labelH = 1.28f * textSize;
        float lx = Math.max(0.0f, Math.min(w - labelW, cx - (0.5f * labelW)));
        float maxY = h - labelH;
        float ly = Math.max(0.0f, Math.min(maxY, (y1 - labelH) - (stroke * 0.55f)));
        if (!e(lx, ly, labelW, labelH)) {
            ly = Math.max(0.0f, Math.min(maxY, y1 + stroke));
            if (!e(lx, ly, labelW, labelH)) {
                ly = Math.max(0.0f, Math.min(maxY, y2 + stroke));
                if (!e(lx, ly, labelW, labelH) && !friendly) {
                    return;
                }
            }
        }
        labelPaint.setColor(-16313566);
        labelPaint.setAlpha((int) (alphaInt * 0.9f));
        float radius = density * 4.0f;
        canvas.drawRoundRect(lx, ly, lx + labelW, ly + labelH, radius, radius, labelPaint);
        textPaint.setColor(color);
        textPaint.setAlpha((int) (255.0f * alpha));
        canvas.drawText(label, lx + (0.28f * textSize), ly + (textSize * 0.97f), textPaint);
    }

    static void invalidate() {
        View view = trackedView.get();
        if (view != null) {
            view.postInvalidateOnAnimation();
        }
    }

    void b(Throwable th) {
        this.cooldownUntil = System.nanoTime() + 5000000000L;
        Log.w("Mecha", "Bush preview", th);
    }

    void i(Context context, Image image, int width, int height, long now) {
        if (this.busy || now < this.cooldownUntil) {
            return;
        }
        this.busy = true;
        this.cooldownUntil = 180000000L + now;
        try {
            if (this.bushInput == null) {
                this.bushInput = ByteBuffer.allocateDirect(1228800).order(ByteOrder.nativeOrder()).asFloatBuffer();
            }
            if (image.getPlanes()[0].getBuffer().position() != 0) {
                this.busy = false;
                return;
            }
            HybridDetector.prepare(image, this.bushInput, BUSH_INPUT);
            this.bushInput.rewind();
            this.frameWidth = width;
            this.frameHeight = height;
            this.frameTime = now;
            this.context = context.getApplicationContext();
            this.executor.execute(this);
        } catch (LinkageError e) {
            b(e);
            this.busy = false;
        } catch (RuntimeException e2) {
            b(e2);
            this.busy = false;
        }
    }

    @Override // java.lang.Runnable
    public void run() {
        try {
            try {
                if (this.bushDetector == null) {
                    this.bushDetector = new BushDetector(this.context);
                }
                List raw = this.bushDetector.raw(this.bushInput, this.frameWidth, this.frameHeight);
                long now = System.nanoTime();
                long frameTime = this.frameTime;
                if (now - frameTime < 450000000L) {
                    f(raw, this.frameWidth, this.frameHeight, frameTime);
                }
            } finally {
                this.busy = false;
            }
        } catch (LinkageError e) {
            b(e);
        } catch (RuntimeException e2) {
            b(e2);
        }
    }
}
