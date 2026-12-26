package com.projectvoid.botsim;

/**
 * Wall-avoidance patrol state for the "no enemy visible" fallback in BotEngine.
 * When the player is stuck / not moving for a while it walks through the five
 * escape directions in {@link #DIRS} one by one.
 */
public final class StrafeState {
    /** Five escape vectors: up-left, up-right, left, right, up. */
    public static final float[][] DIRS = {
        new float[]{-0.72f, -0.7f},
        new float[]{0.72f, -0.7f},
        new float[]{-1.0f, 0.0f},
        new float[]{1.0f, 0.0f},
        new float[]{0.0f, -1.0f}
    };

    public float lastX;
    public float lastY;
    /** Time (ms) when the player last moved more than the dead-zone. */
    public long moveMs;
    /** Time (ms) of the last direction step. */
    public long stepMs;
    /** Current index into {@link #DIRS}, -1 = not patrolling. */
    public int stepIndex;
    /** True after the first sample. */
    public boolean initialized;

    public void reset(long nowMs) {
        this.lastX = Float.NaN;
        this.lastY = Float.NaN;
        this.moveMs = nowMs;
        this.stepMs = 0L;
        this.stepIndex = -1;
        this.initialized = false;
    }
}
