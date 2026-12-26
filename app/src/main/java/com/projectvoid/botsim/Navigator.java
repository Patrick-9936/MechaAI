package com.projectvoid.botsim;

import android.media.Image;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;

/**
 * Movement planner / combat steering for BotEngine.
 *
 * Responsibilities:
 *  - obstacle avoidance: pick a free direction among candidate vectors (g/e/k) and
 *    ask the bush/obstacle module SegmentDetector.i() for a detour when the desired line is blocked;
 *  - "gas" (strafe away) direction: l() samples enemy-highlight yellow pixels around the
 *    player (1.5x bounding box) and counts them in four quadrants; b() turns the counts
 *    into a normalised escape vector when one side dominates;
 *  - super/gadget/hyper decision: c() sets MoveState flags from brawler stats + ability
 *    flags (C0273a) + line-of-sight (f);
 *  - debug snapshot j() into BotState.A..K for the overlay.
 *
 * Public method names (a..l, static f/g/h/i) are referenced by external classes
 * (SegmentDetector, BotEngine, CampDetector) — keep them.
 */
public final class Navigator {
    final Random random = new Random();
    /** Current strafe rotation sign, flips every 2 s. */
    public float b = 1.0f;
    /** Last strafe period bucket (ms / 2000). */
    public long c = -1;
    /** Last super trigger time (ms). */
    public long d;
    /** Last "super condition checked" time (ms). */
    public long e;
    /** Quadrant accumulators: [0]=above, [1]=below, [2]=left, [3]=right. */
    public final float[] f = new float[4];
    /** Threshold (scaled by resolution^2) above which a quadrant counts as "enemy present". */
    public float g = 7000.0f;
    /** Last pixel-scan time (ms). */
    public long h;

    /** Picks a tactical class for a brawler from its stats: LOBS, ASSASSIN, TANK, SNIPER, RANGED. */
    public static String a(X1 x1) {
        if (x1.e) {
            return "LOBS";
        }
        float attackRange = x1.b;
        if (attackRange <= 256.0f) {
            return "ASSASSIN";
        }
        if (x1.a != 0.0f || attackRange > 350.0f) {
            return attackRange >= 600.0f ? "SNIPER" : "RANGED";
        }
        return "TANK";
    }

    /** True if the straight line from (f,f2) to (f3,f4) passes through no non-passable obstacle box. */
    public static boolean f(float f, float f2, float f3, float f4, ArrayList obstacles) {
        if (obstacles.isEmpty()) {
            return true;
        }
        Iterator it = obstacles.iterator();
        while (it.hasNext()) {
            Detection d = (Detection) it.next();
            if (!d.passShot) {
                for (int i = 1; i < 16; i++) {
                    float t = i / 16.0f;
                    float x = ((f3 - f) * t) + f;
                    float y = ((f4 - f2) * t) + f2;
                    if (x >= d.c && x <= d.e && y >= d.d && y <= d.f) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /**
     * True if moving from (f,f2) along unit direction (f3,f4) for step*f6 (4 samples)
     * lands inside any obstacle box padded by f5.
     */
    public static boolean g(float f, float f2, float f3, float f4, ArrayList obstacles, float pad, float step) {
        if (obstacles.isEmpty()) {
            return false;
        }
        float reach = 1.1f * step;
        Iterator it = obstacles.iterator();
        while (it.hasNext()) {
            Detection d = (Detection) it.next();
            float left = d.c - pad;
            float top = d.d - pad;
            float right = d.e + pad;
            float bottom = d.f + pad;
            for (int i = 1; i <= 4; i++) {
                float t = i / 4.0f;
                float x = (f3 * reach * t) + f;
                float y = (f4 * reach * t) + f2;
                if (x >= left && x <= right && y >= top && y <= bottom) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Nearest detection to (f,f2). */
    public static Detection h(ArrayList detections, float f, float f2) {
        Iterator it = detections.iterator();
        Detection best = null;
        float bestDist = Float.MAX_VALUE;
        while (it.hasNext()) {
            Detection d = (Detection) it.next();
            float dx = d.a() - f;
            float dy = d.b() - f2;
            float dist = (dy * dy) + (dx * dx);
            if (dist < bestDist) {
                best = d;
                bestDist = dist;
            }
        }
        return best;
    }

    /** Normalises a 2D vector; returns {0,0} for (near-)zero input. */
    public static float[] i(float x, float y) {
        float h = (float) Math.hypot(x, y);
        return h < 1.0E-6f ? new float[]{0.0f, 0.0f} : new float[]{x / h, y / h};
    }

    /**
     * Turns the yellow-pixel quadrant counters into an escape direction.
     * f[0]/f[1] drive the Y component (above/below), f[2]/f[3] the X component (left/right).
     * Returns null when no quadrant is above the threshold.
     */
    public final float[] b() {
        float[] q = this.f;
        float th = this.g;
        boolean above = q[0] > th;
        boolean below = q[1] > th;
        boolean left = q[2] > th;
        boolean right = q[3] > th;
        float dx;
        if (above || below) {
            dx = (above == below || !above) ? -1.0f : 1.0f;
        } else {
            dx = 0.0f;
        }
        float dy;
        if (!left && !right) {
            dy = 0.0f;
        } else if (left == right || !left) {
            dy = -1.0f;
        } else {
            dy = 1.0f;
        }
        if (above && below) {
            dx = -1.0f;
        }
        if (left && right) {
            dy = -1.0f;
        }
        if (dy == 0.0f && dx == 0.0f) {
            return null;
        }
        return i(dy, dx);
    }

    /**
     * Decides super / gadget / hyper presses for the current target.
     * Sets MoveState flags: f = press super, g = press gadget, h = press hyper,
     * d = hold attack (fire), e = attack hold duration (ms).
     */
    public final void c(MoveState state, X1 stats, String brawlerName, float px, float py, Detection target, ArrayList obstacles, C0273a abilities, long nowMs) {
        float tx = target.a();
        float ty = target.b();
        float dist = (float) Math.hypot(tx - px, ty - py);
        float hold = stats.g;
        state.holdMs = hold > 0.0f ? (long) (hold * 1000.0f) : 0L;
        if (abilities.superReady && nowMs - this.e > 2500) {
            boolean clearLine = stats.f || f(px, py, tx, ty, obstacles);
            boolean chargeGap = ("stu".equals(brawlerName) || "surge".equals(brawlerName)) && "charge".equals(stats.d) && dist <= stats.c + stats.b;
            if (clearLine && (dist <= stats.c || "spawnable".equals(stats.d) || "other".equals(stats.d) || chargeGap)) {
                state.useSuper = true;
                if (abilities.hyperReady) {
                    state.useHyper = true;
                }
                this.e = nowMs;
            }
        }
        if (dist > stats.b) {
            return;
        }
        if (stats.e || f(px, py, tx, ty, obstacles)) {
            if (abilities.gadgetReady && hold <= 0.0f && nowMs - this.d > 3000) {
                state.useGadget = true;
                this.d = nowMs;
            }
            state.attack = true;
        }
    }

    /**
     * Chooses a movement direction toward the target: scales the heading by how the
     * current distance compares to the brawler's safe range, then avoids obstacles.
     * z = true orders the vertical axis first (default_up styles).
     */
    public final float[] d(X1 stats, float dirX, float dirY, float dist, ArrayList obstacles, float pad, float step, float px, float py, boolean z) {
        float sign = dist > stats.a ? 1.0f : -1.0f;
        float dx = dirX * sign;
        float dy = sign * dirY;
        float[] toward = i(dx, dy);
        float[] horizontal = i(dx, 0.0f);
        float[] vertical = i(0.0f, dy);
        return e(px, py, obstacles, pad, step, z ? new float[][]{toward, vertical, horizontal} : new float[][]{toward, horizontal, vertical}, toward);
    }

    /** Returns the first candidate direction that is not blocked, else a border detour, else the fallback. */
    public final float[] e(float px, float py, ArrayList obstacles, float pad, float step, float[][] candidates, float[] fallback) {
        for (float[] cand : candidates) {
            if ((cand[0] != 0.0f || cand[1] != 0.0f) && !g(px, py, cand[0], cand[1], obstacles, pad, step)) {
                return cand;
            }
        }
        float[] detour = k(px, py, pad, step, obstacles);
        return detour != null ? detour : fallback;
    }

    /** Publishes the last pixel-scan debug values to BotState.A..K. */
    public final void j(int x0, int y0, int x1, int y1, float px, float py, int frameW, int frameH) {
        float w = frameW;
        float h = frameH;
        BotState.A = x0 / w;
        BotState.B = y0 / h;
        BotState.C = x1 / w;
        BotState.D = y1 / h;
        BotState.E = px / w;
        BotState.F = py / h;
        BotState.G = this.f[0] > this.g;
        BotState.H = this.f[1] > this.g;
        BotState.I = this.f[2] > this.g;
        BotState.J = this.f[3] > this.g;
        BotState.K = System.currentTimeMillis();
    }

    /** Tries the 8 compass directions in random order and returns the first unblocked one. */
    public final float[] k(float px, float py, float pad, float step, ArrayList obstacles) {
        float[][] dirs = new float[8][];
        dirs[0] = new float[]{0.0f, -1.0f};
        dirs[1] = new float[]{0.0f, 1.0f};
        dirs[2] = new float[]{-1.0f, 0.0f};
        dirs[3] = new float[]{1.0f, 0.0f};
        dirs[4] = i(1.0f, -1.0f);
        dirs[5] = i(-1.0f, -1.0f);
        dirs[6] = i(1.0f, 1.0f);
        dirs[7] = i(-1.0f, 1.0f);
        for (int i = 7; i > 0; i--) {
            int j = this.random.nextInt(i + 1);
            float[] tmp = dirs[i];
            dirs[i] = dirs[j];
            dirs[j] = tmp;
        }
        for (int i = 0; i < 8; i++) {
            float[] cand = dirs[i];
            if (!g(px, py, cand[0], cand[1], obstacles, pad, step)) {
                return cand;
            }
        }
        return dirs[0];
    }

    /**
     * Scans pixels in a 1.5x-expanded box around the player for enemy-highlight yellow
     * (max channel 221..235, saturation 90..114 / 255, hue 60..114 deg) and accumulates
     * quadrant weights in this.f (each hit adds 9). Degrades gracefully with resolution.
     */
    public final void l(Image image, Detection me, int frameW, int frameH) {
        float right = me.e;
        float left = me.c;
        float boxW = Math.max(1.0f, right - left);
        float bottom = me.f;
        float top = me.d;
        float boxH = Math.max(1.0f, bottom - top);
        float padX = boxW * 1.5f;
        float padY = boxH * 1.5f;
        int x0 = (int) Math.max(0.0f, left - padX);
        int x1 = (int) Math.min(frameW - 1, right + padX);
        int y0 = (int) Math.max(0.0f, top - padY);
        int y1 = (int) Math.min(frameH - 1, bottom + padY);
        float[] q = this.f;
        q[0] = 0.0f;
        q[1] = 0.0f;
        q[2] = 0.0f;
        q[3] = 0.0f;
        float scale = frameW / 1920.0f;
        this.g = 7000.0f * scale * scale;
        float px = me.a();
        float py = me.b();
        if (x0 >= x1 || y0 >= y1) {
            j(x0, y0, x1, y1, px, py, frameW, frameH);
            return;
        }
        Image.Plane plane = image.getPlanes()[0];
        ByteBuffer buffer = plane.getBuffer();
        int base = buffer.position();
        int pixelStride = plane.getPixelStride();
        int rowStride = plane.getRowStride();
        int limit = buffer.limit();
        for (int y = y0; y <= y1; y += 3) {
            int rowBase = (y * rowStride) + base;
            boolean abovePlayer = ((float) y) < py;
            for (int x = x0; x <= x1; x += 3) {
                int idx = (x * pixelStride) + rowBase;
                int idx2 = idx + 2;
                if (idx2 >= limit) {
                    continue;
                }
                int r = buffer.get(idx) & 255;
                int g = buffer.get(idx + 1) & 255;
                int b = buffer.get(idx2) & 255;
                int mx = Math.max(r, Math.max(g, b));
                int mn = Math.min(r, Math.min(g, b));
                if (mx < 221 || mx > 235 || mx == mn) {
                    continue;
                }
                int delta = mx - mn;
                int sat = (delta * 255) / mx;
                if (sat < 90 || sat > 114) {
                    continue;
                }
                float fdelta = delta;
                float huePart;
                if (mx == r) {
                    huePart = ((g - b) / fdelta) % 6.0f;
                } else if (mx == g) {
                    huePart = ((b - r) / fdelta) + 2.0f;
                } else {
                    huePart = ((r - g) / fdelta) + 4.0f;
                }
                float hue = huePart * 60.0f;
                if (hue < 0.0f) {
                    hue += 360.0f;
                }
                float halfHue = hue * 0.5f;
                if (halfHue < 30.0f || halfHue > 57.0f) {
                    continue;
                }
                if (abovePlayer) {
                    q[0] += 9.0f;
                } else {
                    q[1] += 9.0f;
                }
                if (x < px) {
                    q[2] += 9.0f;
                } else {
                    q[3] += 9.0f;
                }
            }
        }
        j(x0, y0, x1, y1, px, py, frameW, frameH);
    }
}
