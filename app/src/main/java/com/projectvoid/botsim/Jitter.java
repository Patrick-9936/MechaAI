package com.projectvoid.botsim;

import java.util.Random;

/**
 * Small random jitter helper for human-like touch timing/coordinates.
 * (was Jitter)
 */
public abstract class Jitter {
    public static final Random a = new Random();

    /** Returns value jittered by +/- jitter2 (ms), at least 1. */
    public static synchronized long a(long base, long jitter) {
        if (jitter <= 0) {
            return Math.max(1L, base);
        }
        return Math.max(1L, base + (long) (((a.nextDouble() * 2.0d) - 1.0d) * jitter));
    }

    /** Returns a random offset in [-range, +range]. */
    public static synchronized float b(float range) {
        if (range <= 0.0f) {
            return 0.0f;
        }
        return ((a.nextFloat() * 2.0f) - 1.0f) * range;
    }
}
