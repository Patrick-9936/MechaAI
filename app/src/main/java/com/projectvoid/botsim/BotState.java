package com.projectvoid.botsim;

import android.content.Context;
import android.content.Intent;

/**
 * Global bot runtime state shared between the engine, services and the overlay UI.
 * (was BotState)
 */
public abstract class BotState {
    public static volatile float A;
    public static volatile float B;
    public static volatile float C;
    public static volatile float D;
    public static volatile float E;
    public static volatile float F;
    public static volatile boolean G;
    public static volatile boolean H;
    public static volatile boolean I;
    public static volatile boolean J;
    public static volatile long K;
    public static volatile int L;
    public static volatile int M;
    public static volatile int N;
    public static volatile int O;
    /** MediaProjection capture active. */
    public static volatile boolean a;
    /** Bot running. */
    public static volatile boolean b;
    /** Frame is landscape (valid game frame). */
    public static volatile boolean d;
    /** Timings (ms) published by the engine. */
    public static volatile float f;
    public static volatile float g;
    public static volatile float h;
    public static volatile float i;
    public static volatile int j;
    public static volatile int k;
    /** Overlay queue changed -> refresh. */
    public static volatile boolean l;
    /** Timestamp of last lobby detection (for tap throttling). */
    public static volatile long lastLobbySeen;
    /** Show detection overlay. */
    public static volatile boolean m;
    /** Show AI tap markers. */
    public static volatile boolean n;
    /** Show bot state line. */
    public static volatile boolean o;
    /** Autoclicker enabled. */
    public static volatile boolean p;
    /** Ring buffer of recent taps (for overlay visualization). */
    public static volatile int v;
    public static volatile int w;
    public static volatile int z;
    /** Current status line (e.g. "АНАЛИЗ КАДРА"). */
    public static volatile String c = L10n.c("ОЖИДАНИЕ");
    /** Secondary status line. */
    public static volatile String e = L10n.c("ОЖИДАНИЕ КАДРА");
    /** Current brawler name for the fight status. */
    public static volatile String q = "";
    public static final float[] r = new float[16];
    public static final float[] s = new float[16];
    public static final String[] t = new String[16];
    public static final long[] u = new long[16];
    public static final float[] x = new float[1024];
    public static final int[] y = new int[256];

    /** True when the point lies inside the floating overlay panel rectangle. */
    public static boolean a(float x, float y) {
        return x >= ((float) L) && x <= ((float) N) && y >= ((float) M) && y <= ((float) O);
    }

    /** Broadcasts a state refresh to the app (overlay listens). */
    public static void b(Context context) {
        context.sendBroadcast(new Intent("com.projectvoid.botsim.STATE").setPackage(context.getPackageName()));
    }

    /** Records a tap in the ring buffer for the debug overlay. */
    public static void c(float x, float y, String label) {
        int idx = v % 16;
        r[idx] = x;
        s[idx] = y;
        t[idx] = label == null ? "" : label;
        u[idx] = System.currentTimeMillis();
        v++;
        if (w < 16) {
            w++;
        }
    }

    public static void d(String status) {
        if (status.equals(e)) {
            return;
        }
        e = status;
        System.currentTimeMillis();
    }
}
