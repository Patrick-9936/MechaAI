package com.projectvoid.botsim;

import rikka.shizuku.Shizuku;

/**
 * Shizuku OnBinderReceivedListener: marks the binder alive, refreshes permission state
 * and starts the ADB input service when permission is already granted.
 * (was ShizukuBinderListener)
 */
public final class ShizukuBinderListener implements Shizuku.OnBinderReceivedListener {
    @Override // rikka.shizuku.Shizuku.OnBinderReceivedListener
    public final void onBinderReceived() {
        ShizukuState.a = true;
        ShizukuState.c();
        try {
            Shizuku.getVersion();
        } catch (Throwable unused) {
        }
        if (ShizukuState.b) {
            AdbInput.p();
        }
        ShizukuState.b();
    }
}
