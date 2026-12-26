package com.projectvoid.botsim;

/**
 * Brawler catalogue entry: id, English/Russian names, rarity label and colour.
 * (was BrawlerMeta)
 */
public final class BrawlerMeta {
    /** Internal id, e.g. "shelly" (also icon match key). */
    public final String a;
    /** English display name, e.g. "Shelly". */
    public final String b;
    /** Russian display name, e.g. "Шелли". */
    public final String c;
    /** Localized rarity label. */
    public final String d;
    /** Rarity colour (ARGB). */
    public final int e;

    public BrawlerMeta(String id, String nameEn, String nameRu, String rarity, int color) {
        this.a = id;
        this.b = nameEn;
        this.c = nameRu;
        this.d = rarity;
        this.e = color;
    }
}
