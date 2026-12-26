package com.projectvoid.botsim;

/**
 * Brawler stat block loaded from assets/brawlers_info.json (see BrawlerData).
 * Original jadx name {@code X1} kept (shared with the SegmentDetector target picker).
 */
public final class X1 {
    /** safe_range: preferred engagement distance in 1920-wide pixels. */
    public final float a;
    /** attack_range: max attack distance in 1920-wide pixels. */
    public final float b;
    /** super_range. */
    public final float c;
    /** super_type: "damage", "charge", "spawnable", "other", ... */
    public final String d;
    /** ignore_walls_for_attacks. */
    public final boolean e;
    /** ignore_walls_for_supers. */
    public final boolean f;
    /** hold_attack: attack hold duration in seconds (0 = default). */
    public final float g;

    public X1(float safeRange, float attackRange, float superRange, String superType, boolean ignoreWallsForAttacks, boolean ignoreWallsForSupers, float holdAttack) {
        this.a = safeRange;
        this.b = attackRange;
        this.c = superRange;
        this.d = superType;
        this.e = ignoreWallsForAttacks;
        this.f = ignoreWallsForSupers;
        this.g = holdAttack;
    }
}
