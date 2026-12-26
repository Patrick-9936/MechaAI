package com.projectvoid.botsim;

import android.media.Image;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * CampDetector-free (showdown bush camping) decision loop (was CampDetector).
 * Tracks terrain boxes, learns a safe hiding spot, taps/drags the hero there and
 * periodically jumps or repositions when a target appears.
 */
public final class CampDetector {
    static int jumpCount;
    static float targetHalfW;
    static float targetHalfH;
    static float lockedX;
    static float lockedY;
    static boolean locked;
    static boolean hasTarget;
    static boolean hasRef;
    static BushDetector bushDetector;
    static BotEngine activeSession;
    static long nextAnalyzeTime;
    static long nextHpProbeTime;
    static long slowAnalyzeUntil;
    static float[] hpVector;
    static long lastFrameTime;
    static long nextDecisionTime;
    static long suppressTouchUntil;
    static long lockUntil;
    static long lastTargetSeen;
    static long nextMoveTime;
    static float centerX;
    static float centerY;
    static float targetX;
    static float targetY;
    static float refX;
    static float refY;
    static float lastHpMetric;
    static int frameWidth;
    static int frameHeight;
    static int lostCount;
    static int insideCount;
    static final Handler handler = new Handler(Looper.getMainLooper());
    static final Random random = new Random();
    static final Object TOKEN = new Object();
    static List<Detection> prevBoxes = new ArrayList<>();

    static void d(final float dx, final float dy) {
        stop();
        post(new Runnable() {
            @Override
            public void run() {
                CampDetector.tapMove(dx, dy);
            }
        }, 0L);
    }

    static void stop() {
        handler.removeCallbacksAndMessages(TOKEN);
        releaseTouch();
    }

    static boolean processDetections(List<float[]> list, long now, float px, float py) {
        double bestDist = Double.MAX_VALUE;
        float bestInside = -3.4028235E38f;
        boolean inside = false;
        float[] containing = null;
        float[] nearest = null;
        for (float[] box : list) {
            float x1 = box[0];
            float x2 = box[2];
            float cx = (x1 + x2) / 2.0f;
            float y1 = box[1];
            float y2 = box[3];
            float cy = (y1 + y2) / 2.0f;
            if (hasRef && now < lockUntil) {
                float margin = frameHeight * 0.05f;
                if (refX >= x1 - margin && refX <= x2 + margin && refY >= y1 - margin && refY <= y2 + margin) {
                    continue;
                }
            }
            double dist = Math.hypot(Math.max(x1, Math.min(px, x2)) - px, Math.max(y1, Math.min(py, y2)) - py);
            float minEdge = Math.min(Math.min(px - x1, x2 - px), Math.min(py - y1, y2 - py));
            if (minEdge >= 0.0f) {
                inside = true;
            }
            if (minEdge > bestInside) {
                bestInside = minEdge;
                containing = box;
            }
            double score = dist + (Math.hypot(cx - px, cy - py) * 0.12d);
            if (hasTarget) {
                score += Math.hypot(cx - targetX, cy - targetY) * 0.6d;
            }
            if (score < bestDist) {
                nearest = box;
                bestDist = score;
            }
        }
        if (!locked) {
            if (inside) {
                lockTarget(now, px, py, containing);
                return true;
            }
            double distToTracked = Math.hypot(targetX - px, targetY - py);
            boolean hadTarget = hasTarget;
            if (hadTarget && now - lastTargetSeen < 1100) {
                int h = frameHeight;
                if (distToTracked < ((double) h) * 0.115d && (nearest == null || bestDist > ((double) h) * 0.17d)) {
                    lockTarget(now, px, py, null);
                    return true;
                }
            }
            if (nearest != null) {
                targetX = (nearest[0] + nearest[2]) / 2.0f;
                targetY = (nearest[1] + nearest[3]) / 2.0f;
                hasTarget = true;
                lastTargetSeen = now;
                lostCount = 0;
            } else if (!hadTarget || now - lastTargetSeen > 800) {
                hasTarget = false;
                int lost = lostCount + 1;
                lostCount = lost;
                if (lost < 3) {
                    releaseTouch();
                } else {
                    moveBy(0.0f, -2.0f, frameWidth * 0.05f);
                }
                return true;
            }
            double dist = Math.hypot(targetX - px, targetY - py);
            int h2 = frameHeight;
            if (dist < ((double) h2) * 0.033d) {
                lockTarget(now, px, py, null);
                return true;
            }
            if (dist >= ((double) h2) * 0.16d) {
                moveBy(targetX - px, targetY - py, frameWidth * 0.065f);
            } else if (now >= nextMoveTime) {
                d(targetX - px, targetY - py);
                nextMoveTime = 140 + now;
            }
            return true;
        }
        if (now < nextMoveTime) {
            return true;
        }
        if (inside) {
            setBoxCenter(containing);
            jumpCount = 0;
            insideCount = 0;
        } else {
            double best = ((double) frameHeight) * 0.1d;
            float[] found = null;
            for (float[] box : list) {
                float cx = (box[0] + box[2]) * 0.5f;
                float cy = (box[1] + box[3]) * 0.5f;
                double dLocked = Math.hypot(cx - lockedX, cy - lockedY);
                double dEdge = Math.hypot(Math.max(0.0f, Math.abs(px - cx) - ((box[2] - box[0]) * 0.5f)), Math.max(0.0f, Math.abs(py - cy) - ((box[3] - box[1]) * 0.5f)));
                if (dLocked < best && dEdge < frameHeight * 0.065d) {
                    found = box;
                    best = dLocked;
                }
            }
            if (found == null) {
                insideCount = 0;
            } else {
                int count = insideCount + 1;
                insideCount = count;
                if (count >= 2 && jumpCount < 5) {
                    setBoxCenter(found);
                    moveVector(lockedX - px, lockedY - py, false);
                    nextMoveTime = 240 + now;
                    insideCount = 0;
                    jumpCount++;
                    return true;
                }
            }
        }
        if (now >= nextDecisionTime) {
            randomJump(px, py);
            slowAnalyzeUntil = 1500 + now;
            nextDecisionTime = 5000 + now;
            nextMoveTime = 120 + now;
            insideCount = 0;
            jumpCount = 0;
        }
        return true;
    }

    public static synchronized boolean frame(BotEngine session, Image image, List<Detection> list, int width, int height, float f) {
        try {
            Detection self = null;
            if (!"camp_free".equals(session.e())) {
                if (activeSession != null) {
                    resetState();
                    activeSession = null;
                }
                return false;
            }
            long now = SystemClock.uptimeMillis();
            if (activeSession != session || now - lastFrameTime > 2500 || !session.r) {
                resetState();
                activeSession = session;
            }
            lastFrameTime = now;
            if (!session.r) {
                return true;
            }
            frameWidth = width;
            frameHeight = height;
            ControlZones anchor = session.b;
            centerX = anchor.a * width;
            centerY = anchor.b * height;
            ArrayList<Detection> terrain = new ArrayList<>();
            for (Detection box : list) {
                int type = box.a;
                if (type == 0 && (self == null || box.b > self.b)) {
                    self = box;
                }
                if (type == 3 && (!locked || hasRef)) {
                    terrain.add(box);
                }
            }
            if (self == null) {
                nextHpProbeTime = 0L;
                nextAnalyzeTime = 0L;
                stop();
                return true;
            }
            float selfX = self.a();
            float selfBottom = self.f;
            float selfFootY = selfBottom - ((selfBottom - self.d) * 0.16f);
            if (!locked || hasRef) {
                updatePrevBoxes(terrain);
            }
            double nearestEnemy = Double.MAX_VALUE;
            for (Detection box : list) {
                if (box.a == 2) {
                    nearestEnemy = Math.min(nearestEnemy, Math.hypot(box.a() - selfX, box.b() - self.b()));
                }
            }
            long probeNow = now;
            float metric = hpMetric(image);
            float prevHp = lastHpMetric;
            boolean hpDrop = prevHp >= 0.0f && metric - prevHp > 24.0f;
            lastHpMetric = metric;
            if (hpDrop || nearestEnemy < ((double) frameHeight) * 0.3d) {
                if (locked) {
                    hasRef = true;
                    refX = selfX;
                    refY = selfFootY;
                }
                if (probeNow >= suppressTouchUntil) {
                    stop();
                }
                hasTarget = false;
                locked = false;
                suppressTouchUntil = probeNow + 1500;
                lockUntil = probeNow + 10000;
            }
            if (probeNow < suppressTouchUntil) {
                if (nearestEnemy < Double.MAX_VALUE) {
                    return false;
                }
                boolean z3 = hasRef;
                moveBy(z3 ? selfX - refX : 0.0f, z3 ? (selfFootY - refY) - (frameHeight * 0.06f) : -2.0f, frameWidth * 0.06f);
                return true;
            }
            if (probeNow >= nextHpProbeTime) {
                session.g.l(image, self, frameWidth, frameHeight);
                hpVector = session.g.b();
                nextHpProbeTime = probeNow + 85;
            }
            float[] vec = hpVector;
            if (vec == null || Math.hypot(vec[0], vec[1]) <= 0.1d) {
                if (!canAnalyze(probeNow)) {
                    return true;
                }
                if (bushDetector == null) {
                    bushDetector = new BushDetector(session.a);
                }
                processDetections(bushDetector.detect(HybridDetector.d(session.c, image), frameWidth, frameHeight), probeNow, selfX, selfFootY);
                nextAnalyzeTime = probeNow + ((!locked || probeNow < slowAnalyzeUntil || insideCount > 0) ? 90 : 450);
                return true;
            }
            if (locked) {
                stop();
            }
            nextAnalyzeTime = 0L;
            hasTarget = false;
            locked = false;
            float[] v = hpVector;
            moveBy(v[0] * frameHeight, v[1] * frameHeight, frameWidth * 0.07f);
            return true;
        } catch (Exception e2) {
            stop();
            Log.e("FreeCamp", "frame", e2);
            return true;
        }
    }

    static void updatePrevBoxes(List<Detection> list) {
        float[] dxs = new float[prevBoxes.size()];
        float[] dys = new float[prevBoxes.size()];
        int n = 0;
        for (Detection prev : prevBoxes) {
            double best = ((double) frameHeight) * 0.16d;
            Detection match = null;
            for (Detection cur : list) {
                double d = Math.hypot(prev.a() - cur.a(), prev.b() - cur.b())
                        + ((double) Math.abs((prev.e - prev.c) - (cur.e - cur.c)))
                        + ((double) Math.abs((prev.f - prev.d) - (cur.f - cur.d)));
                if (d < best) {
                    match = cur;
                    best = d;
                }
            }
            if (match != null) {
                dxs[n] = match.a() - prev.a();
                dys[n] = match.b() - prev.b();
                n++;
            }
        }
        prevBoxes = list;
        if (n >= 2) {
            Arrays.sort(dxs, 0, n);
            Arrays.sort(dys, 0, n);
            int mid1 = (n - 1) / 2;
            int mid2 = n / 2;
            float dx = (dxs[mid1] + dxs[mid2]) * 0.5f;
            float dy = (dys[mid1] + dys[mid2]) * 0.5f;
            if (hasTarget && !locked) {
                targetX += dx;
                targetY += dy;
            }
            if (hasRef) {
                refX += dx;
                refY += dy;
            }
        }
    }

    static void lockTarget(long now, float px, float py, float[] box) {
        if (box != null) {
            setBoxCenter(box);
        } else {
            boolean z2 = hasTarget;
            lockedX = z2 ? targetX : px;
            lockedY = z2 ? targetY : py;
            float half = frameHeight * 0.04f;
            targetHalfH = half;
            targetHalfW = half;
        }
        hasTarget = true;
        locked = true;
        targetX = px;
        targetY = py;
        nextDecisionTime = now + 5000;
        jumpCount = 0;
        insideCount = 0;
        nextMoveTime = 0L;
        stop();
    }

    private static void tapMove(final float dx, final float dy) {
        moveBy(dx, dy, frameHeight * 0.032f);
        post(new Runnable() {
            @Override
            public void run() {
                CampDetector.releaseTouch();
            }
        }, 48L);
    }

    private static void dragStep(final boolean hold, final float ux, final float uy, final float step) {
        if (!hold) {
            releaseTouch();
        } else {
            moveBy((-ux) * 10.0f, (-uy) * 10.0f, step);
            post(new Runnable() {
                @Override
                public void run() {
                    CampDetector.releaseTouch();
                }
            }, 1L);
        }
    }

    private static void drag(final float ux, final float uy, final float step, final boolean hold) {
        BotAccessibilityService service = BotAccessibilityService.m;
        if (AdbInput.c() == null && service != null) {
            SwipeGesture.swipe(service, centerX, centerY, ux * step, step * uy, hold);
        } else {
            moveBy(ux * 10.0f, 10.0f * uy, step);
            post(new Runnable() {
                @Override
                public void run() {
                    CampDetector.dragStep(hold, ux, uy, step);
                }
            }, hold ? 1L : 2L);
        }
    }

    static void post(Runnable runnable, long delay) {
        handler.postAtTime(runnable, TOKEN, SystemClock.uptimeMillis() + delay);
    }

    static void moveVector(float dx, float dy, final boolean hold) {
        double ddx = dx;
        double ddy = dy;
        double len = Math.hypot(ddx, ddy);
        if (len < 0.5d) {
            return;
        }
        final float ux = (float) (ddx / len);
        final float uy = (float) (ddy / len);
        float h = frameHeight;
        float step;
        float minStep;
        if (hold) {
            step = Math.round(h * 0.004f);
            minStep = 1.0f;
        } else {
            step = h * 0.008f;
            minStep = 2.0f;
        }
        final float maxStep = Math.max(minStep, step);
        stop();
        post(new Runnable() {
            @Override
            public void run() {
                CampDetector.drag(ux, maxStep, uy, hold);
            }
        }, 0L);
    }

    static void moveBy(float dx, float dy, float maxDistance) {
        double len = Math.hypot(dx, dy);
        if (len < 1.0d) {
            releaseTouch();
            return;
        }
        float x0 = centerX;
        float y0 = centerY;
        BotAccessibilityService.p(x0, y0, x0 + ((float) (((double) (dx * maxDistance)) / len)), y0 + ((float) (((double) (maxDistance * dy)) / len)), frameWidth, frameHeight);
    }

    static void randomJump(float px, float py) {
        float dx = lockedX - px;
        float dy = lockedY - py;
        float diffX = targetHalfW - Math.abs(dx);
        float diffY = targetHalfH - Math.abs(dy);
        boolean useX;
        if (Math.min(diffX, diffY) >= frameHeight * 0.023f || Math.abs(diffX - diffY) <= 1.0f) {
            useX = random.nextBoolean();
        } else {
            useX = diffX < diffY;
        }
        if (!useX) {
            dx = dy;
        }
        float sign;
        if (dx == 0.0f) {
            sign = random.nextBoolean() ? 1 : -1;
        } else {
            sign = Math.signum(dx);
        }
        moveVector(useX ? sign : 0.0f, useX ? 0.0f : sign, true);
    }

    static void setBoxCenter(float[] box) {
        float x1 = box[0];
        float x2 = box[2];
        lockedX = (x1 + x2) * 0.5f;
        float y1 = box[1];
        float y2 = box[3];
        lockedY = (y1 + y2) * 0.5f;
        targetHalfW = (x2 - x1) * 0.5f;
        targetHalfH = (y2 - y1) * 0.5f;
    }

    static void resetState() {
        stop();
        slowAnalyzeUntil = 0L;
        nextHpProbeTime = 0L;
        nextAnalyzeTime = 0L;
        hpVector = null;
        hasRef = false;
        hasTarget = false;
        locked = false;
        nextMoveTime = 0L;
        lastTargetSeen = 0L;
        lockUntil = 0L;
        suppressTouchUntil = 0L;
        nextDecisionTime = 0L;
        jumpCount = 0;
        insideCount = 0;
        lostCount = 0;
        prevBoxes.clear();
        lastHpMetric = -1.0f;
    }

    static boolean canAnalyze(long now) {
        return now >= nextMoveTime && (now >= nextAnalyzeTime || (locked && now >= nextDecisionTime));
    }

    static void releaseTouch() {
        BotAccessibilityService.m();
    }

    public static String style(String str) {
        return "camp_free".equals(str) ? "universal_smart_v5" : str;
    }

    static float hpMetric(Image image) {
        Image.Plane plane = image.getPlanes()[0];
        ByteBuffer buffer = plane.getBuffer();
        int sum = 0;
        for (int i2 = 1; i2 <= 12; i2++) {
            for (int side = 0; side < 2; side++) {
                int rowBase = buffer.position() + (((frameHeight * i2) / 13) * plane.getRowStride());
                int col = side == 0 ? frameWidth / 35 : (frameWidth - 1) - (frameWidth / 35);
                int idx = rowBase + (col * plane.getPixelStride());
                sum += Math.max(0, (buffer.get(idx) & 255) - Math.max(buffer.get(idx + 1) & 255, buffer.get(idx + 2) & 255));
            }
        }
        return sum / 24.0f;
    }
}
