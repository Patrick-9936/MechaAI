package com.projectvoid.botsim;

import java.util.ArrayList;

/**
 * Tap result callback used by the lobby/auto-grind controller:
 * mode 0 = lobby tap that opened the brawler picker (resets InGameFinder, advances state);
 * mode 1 = generic lobby button tap (records click time);
 * also implements the OCR failure callback (case 2, feeds an empty list to BrawlerRequestCallback).
 * (was LobbyTapCallback)
 */
public final class LobbyTapCallback implements TapResultCallback, com.google.android.gms.tasks.OnFailureListener {
    public final int a;
    public final Object b;

    public LobbyTapCallback(int mode, Object target) {
        this.a = mode;
        this.b = target;
    }

    @Override // com.projectvoid.botsim.TapResultCallback
    public void b(float f, float f2, boolean z) {
        switch (this.a) {
            case 0: {
                AutoGrindController controller = (AutoGrindController) this.b;
                controller.k = false;
                if (!z) {
                    controller.h = 0L;
                } else {
                    InGameFinder.reset();
                    controller.f = 3;
                    controller.g = 0;
                    controller.e();
                    L10n.c("ОТКРЫЛ ВЫБОР БОЙЦА");
                }
                break;
            }
            default: {
                AutoGrindController controller = (AutoGrindController) this.b;
                controller.k = false;
                if (!z) {
                    controller.i = 0L;
                } else {
                    controller.j = System.currentTimeMillis();
                    controller.e();
                }
                break;
            }
        }
    }

    @Override // com.google.android.gms.tasks.OnFailureListener
    public void onFailure(Exception exc) {
        exc.getMessage();
        ((BrawlerRequestCallback) this.b).a(new ArrayList());
    }
}
