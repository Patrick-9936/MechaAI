package com.projectvoid.botsim;

import rikka.shizuku.Shizuku;

/**
 * Shizuku OnRequestPermissionResultListener for request code 77: updates the permission
 * state, connects/disconnects AdbInput and notifies the pending UI callback.
 * (was ShizukuPermissionListener; the LobbyScanResult case-14 callback is now {@link ShizukuPermissionCallback})
 */
public final class ShizukuPermissionListener implements Shizuku.OnRequestPermissionResultListener {
    @Override // rikka.shizuku.Shizuku.OnRequestPermissionResultListener
    public final void onRequestPermissionResult(int requestCode, int grantResult) {
        if (requestCode != 77) {
            return;
        }
        ShizukuState.b = grantResult == 0;
        ShizukuState.c = L10n.c(ShizukuState.b ? "подключён (разрешение выдано)" : "разрешение НЕ выдано");
        if (ShizukuState.b) {
            AdbInput.p();
        } else {
            AdbInput.z();
        }
        ShizukuState.b();
        ShizukuPermissionCallback callback = ShizukuState.f;
        ShizukuState.f = null;
        if (callback != null) {
            callback.p(ShizukuState.c, ShizukuState.b);
        }
    }
}
