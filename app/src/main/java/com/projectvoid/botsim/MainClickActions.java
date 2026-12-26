package com.projectvoid.botsim;

import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.Toast;
import rikka.shizuku.Shizuku;
import rikka.shizuku.ShizukuProvider;

/**
 * Click actions on the main screen:
 * 0 = connect Shizuku, 1 = install/open Shizuku, 2 = accessibility settings,
 * 3 = overlay permission, 4 = back to home tab, 5 = launch bot, 6 = confirm brawlers.
 * (was MainClickActions)
 */
public final class MainClickActions implements View.OnClickListener, ShizukuPermissionCallback {
    public final int a;
    public final MainActivity b;

    public MainClickActions(MainActivity mainActivity, int action) {
        this.a = action;
        this.b = mainActivity;
    }

    /** Result of the Shizuku permission request (was LobbyScanResult.p for the MainClickActions case-0 callback). */
    @Override // com.projectvoid.botsim.ShizukuPermissionCallback
    public final void p(String state, boolean ok) {
        MainActivity activity = this.b;
        if (ok) {
            Profile profile = ProfileStore.a(activity);
            profile.n = "shizuku";
            ProfileStore.b(activity, profile);
            AdbInput.a(activity);
            Toast.makeText(activity, L10n.c("Разрешение получено — подключаю ADB-ввод…"), 1).show();
        } else {
            Toast.makeText(activity, state, 1).show();
        }
        activity.m(4);
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        switch (this.a) {
            case 0: {
                ShizukuState.f = this;
                if (!ShizukuState.a) {
                    this.p(L10n.c("Shizuku не запущен — откройте приложение Shizuku"), false);
                } else {
                    try {
                        if (Shizuku.checkSelfPermission() == 0) {
                            ShizukuState.b = true;
                            ShizukuState.c = L10n.c("подключён (разрешение выдано)");
                            AdbInput.p();
                            this.p(ShizukuState.c, true);
                        } else if (Shizuku.shouldShowRequestPermissionRationale()) {
                            ShizukuState.c = L10n.c("разрешение отклонено ранее — выдайте его в Shizuku вручную");
                            this.p(ShizukuState.c, false);
                        } else {
                            Shizuku.requestPermission(77);
                            ShizukuState.c = L10n.c("ожидание подтверждения в Shizuku…");
                        }
                    } catch (Throwable th) {
                        ShizukuState.c = L10n.c("ошибка запроса: ") + th.getClass().getSimpleName();
                        this.p(ShizukuState.c, false);
                        return;
                    }
                }
                break;
            }
            case 1: {
                MainActivity mainActivity = this.b;
                Intent launchIntent = mainActivity.getPackageManager()
                        .getLaunchIntentForPackage(ShizukuProvider.MANAGER_APPLICATION_ID);
                if (launchIntent != null) {
                    mainActivity.startActivity(launchIntent);
                } else {
                    try {
                        try {
                            mainActivity.startActivity(new Intent(Intent.ACTION_VIEW,
                                    Uri.parse("market://details?id=moe.shizuku.privileged.api"))
                                    .setPackage("com.android.vending"));
                        } catch (RuntimeException unused) {
                            mainActivity.startActivity(new Intent(Intent.ACTION_VIEW,
                                    Uri.parse("https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api")));
                            return;
                        }
                    } catch (RuntimeException unused2) {
                        Toast.makeText(mainActivity,
                                L10n.c("Не удалось открыть Play Market. Найдите «Shizuku» в поиске магазина"), 1).show();
                        return;
                    }
                }
                break;
            }
            case 2:
                this.b.lambda$settingsPage$15(view);
                break;
            case 3:
                this.b.lambda$settingsPage$16(view);
                break;
            case 4:
                this.b.m(0);
                break;
            case 5:
                this.b.lambda$homePage$3(view);
                break;
            default:
                this.b.lambda$brawlerPage$6(view);
                break;
        }
    }
}
