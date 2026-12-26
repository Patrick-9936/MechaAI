package com.projectvoid.botsim;

import android.os.Handler;
import android.os.Looper;
import rikka.shizuku.Shizuku;

/**
 * Shizuku connection state (binder alive, permission granted, status text) and its
 * listeners. Shared by AdbInput, MainActivity and the Shizuku UI callbacks.
 * (was ShizukuState)
 */
public abstract class ShizukuState {
    /** Binder received. */
    public static volatile boolean a;
    /** Permission granted. */
    public static volatile boolean b;
    public static volatile boolean d;
    /** Pending UI callback. */
    public static volatile Runnable e;
    /** Pending permission-result callback (was LobbyScanResult case 14). */
    public static volatile ShizukuPermissionCallback f;
    /** Human readable status text. */
    public static volatile String c = L10n.c("не инициализирован");
    public static final Handler g = new Handler(Looper.getMainLooper());
    public static final ShizukuBinderListener h = new ShizukuBinderListener();
    public static final ShizukuDeadListener i = new ShizukuDeadListener();
    public static final ShizukuPermissionListener j = new ShizukuPermissionListener();

    /** Binder alive AND permission granted. */
    public static boolean a() {
        return a && b;
    }

    /** Notifies the pending UI callback on the main thread. */
    public static void b() {
        Runnable callback = e;
        if (callback != null) {
            g.post(callback);
        }
    }

    /** Refreshes permission state from Shizuku. */
    public static void c() {
        try {
            b = Shizuku.checkSelfPermission() == 0;
            c = b ? L10n.c("подключён (разрешение выдано)") : L10n.c("подключён, нужно разрешение");
        } catch (Throwable unused) {
            b = false;
            c = L10n.c("Shizuku не запущен");
        }
    }
}
