package com.projectvoid.botsim;

/**
 * Result of matching one OCR text against the catalog of brawler names
 * (old jadx name {@code BrawlerRequest}).
 */
public final class BrawlerRequest {
    /** Best matching catalog entry (has internal id {@code a}, English name {@code b}, alt name {@code c}). */
    public final BrawlerMeta a;
    /** Best similarity score (0..1). */
    public final float b;
    /** Second-best similarity score (used to reject ambiguous matches). */
    public final float c;
    /** True when the OCR string exactly equals one of the entry's names. */
    public final boolean d;

    public BrawlerRequest(BrawlerMeta entry, float bestScore, float secondScore, boolean exact) {
        this.a = entry;
        this.b = bestScore;
        this.c = secondScore;
        this.d = exact;
    }
}
