package com.projectvoid.botsim;

import android.content.Intent;
import android.view.View;

/**
 * Overlay pad buttons:
 * 0 = "▶" start bot / check accessibility service,
 * 1 = "×" hide the pad (stop overlay service).
 * (was OverlayStartButtonListener)
 */
public final class OverlayStartButtonListener implements View.OnClickListener {
    public final int a;
    public final OverlayService b;

    public OverlayStartButtonListener(OverlayService overlayService, int action) {
        this.a = action;
        this.b = overlayService;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        if (this.a == 0) {
            OverlayService overlayService = this.b;
            if (!BotAccessibilityService.d()) {
                overlayService.g(UiKit.h, L10n.c("ДОСТУП?"));
                overlayService.startActivity(new Intent(overlayService, MainActivity.class).addFlags(805306368));
            } else {
                BotState.b = true;
                BotState.c = L10n.c("АНАЛИЗ КАДРА");
                BotState.b(overlayService);
                overlayService.m(false);
                overlayService.q();
            }
            return;
        }
        this.b.stopSelf();
    }
}
