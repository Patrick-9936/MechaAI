package com.projectvoid.botsim;

/**
 * Control zone centre (normalized 0..1 screen coordinates) for the 7 overlay buttons.
 * (was ControlZones)
 */
public final class ControlZones {
    public static final String[] o = {"ДВИЖЕНИЕ", "АТАКА", "СУПЕР", "ГАДЖЕТ", "ГИПЕРЗАРЯД", "ЭМОЦИЯ", "СПРЕЙ"};
    public float a;
    public float b;
    public float c;
    public float d;
    public float e;
    public float f;
    public float g;
    public float h;
    public float i;
    public float j;
    public float k;
    public float l;
    public float m;
    public float n;

    public static ControlZones a(android.content.Context context) {
        android.content.SharedPreferences prefs = context.getSharedPreferences("control_profile", 0);
        ControlZones z = new ControlZones();
        z.a = 0.16f;
        z.b = 0.76f;
        z.c = 0.84f;
        z.d = 0.73f;
        z.e = 0.91f;
        z.f = 0.57f;
        z.g = 0.74f;
        z.h = 0.52f;
        z.i = 0.82f;
        z.j = 0.47f;
        z.k = 0.94f;
        z.l = 0.3f;
        z.m = 0.88f;
        z.n = 0.3f;
        z.a = prefs.getFloat("moveX", 0.16f);
        z.b = prefs.getFloat("moveY", z.b);
        z.c = prefs.getFloat("attackX", z.c);
        z.d = prefs.getFloat("attackY", z.d);
        z.e = prefs.getFloat("superX", z.e);
        z.f = prefs.getFloat("superY", z.f);
        z.g = prefs.getFloat("gadgetX", z.g);
        z.h = prefs.getFloat("gadgetY", z.h);
        z.i = prefs.getFloat("hyperX", z.i);
        z.j = prefs.getFloat("hyperY", z.j);
        z.k = prefs.getFloat("emoteX", z.k);
        z.l = prefs.getFloat("emoteY", z.l);
        z.m = prefs.getFloat("sprayX", z.m);
        z.n = prefs.getFloat("sprayY", z.n);
        return z;
    }

    /** X centre of zone i. */
    public final float b(int i) {
        switch (i) {
            case 0: return this.a;
            case 1: return this.c;
            case 2: return this.e;
            case 3: return this.g;
            case 4: return this.i;
            case 5: return this.k;
            case 6: return this.m;
            default: throw new IllegalArgumentException("Unknown control zone: " + i);
        }
    }

    /** Y centre of zone i. */
    public final float c(int i) {
        switch (i) {
            case 0: return this.b;
            case 1: return this.d;
            case 2: return this.f;
            case 3: return this.h;
            case 4: return this.j;
            case 5: return this.l;
            case 6: return this.n;
            default: throw new IllegalArgumentException("Unknown control zone: " + i);
        }
    }
}
