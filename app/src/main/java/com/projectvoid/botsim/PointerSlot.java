package com.projectvoid.botsim;

/**
 * One pointer slot tracked by {@link AdbInput} (id, active flag, position, down time).
 * (was PointerSlot)
 */
public final class PointerSlot {
    /** Pointer id (0..3). */
    public final int a;
    public boolean b;
    public float c;
    public float d;
    public long e;

    public PointerSlot(int id) {
        this.a = id;
    }
}
