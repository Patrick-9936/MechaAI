package com.projectvoid.botsim;

/**
 * Two (or one) stroke gesture request for the accessibility service: primary stroke plus
 * an optional second stroke (multi-touch) with its own duration.
 * (was GestureStrokeSpec)
 */
public final class GestureStrokeSpec {
    public final float a;
    public final float b;
    public final float c;
    public final float d;
    public final float e;
    public final float f;
    public final float g;
    public final float h;
    public final long i;
    public final boolean j;

    /** Dual-stroke gesture: primary (a,b)->(c,d), secondary (e,f)->(g,h) with duration j ms. */
    public GestureStrokeSpec(float f, float f2, float f3, float f4, float f5, float f6, float f7, float f8, long j) {
        this.a = f;
        this.b = f2;
        this.c = f3;
        this.d = f4;
        this.e = f5;
        this.f = f6;
        this.g = f7;
        this.h = f8;
        this.i = j;
        this.j = true;
    }

    /** Single-stroke gesture (a,b)->(c,d). */
    public GestureStrokeSpec(float f, float f2, float f3, float f4) {
        this.a = f;
        this.b = f2;
        this.c = f3;
        this.d = f4;
        this.e = f;
        this.f = f2;
        this.g = f;
        this.h = f2;
        this.i = 0L;
        this.j = false;
    }
}
