package com.projectvoid.botsim;

import rikka.shizuku.Shizuku;

/**
 * Shizuku OnBinderDeadListener: clears state and unbinds the ADB input UserService.
 * (was ShizukuDeadListener)
 */
public final class ShizukuDeadListener implements Shizuku.OnBinderDeadListener {
    @Override // rikka.shizuku.Shizuku.OnBinderDeadListener
    public final void onBinderDead() {
        ShizukuState.a = false;
        ShizukuState.b = false;
        ShizukuState.c = L10n.c("Shizuku остановлен");
        AdbInput.z();
        ShizukuState.b();
    }
}
