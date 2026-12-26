package com.projectvoid.botsim;

/**
 * One selected brawler in the queue: brawler name/id and optional trophy range.
 * (was BrawlerPick)
 */
public final class BrawlerPick {
    public final String a;
    public int b;
    public int c;

    public BrawlerPick(String name) {
        this.a = name;
        this.b = -1;
        this.c = -1;
    }

    public final boolean a() {
        return this.b >= 0 && this.c >= 0;
    }

    public BrawlerPick(String name, int cur, int target) {
        this.a = name;
        this.b = cur;
        this.c = target;
    }
}
