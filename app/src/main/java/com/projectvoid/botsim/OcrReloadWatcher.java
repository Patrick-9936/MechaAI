package com.projectvoid.botsim;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.Locale;

/**
 * Callbacks owned by BotEngine (cleaned from R8-synthetic class {@code OcrReloadWatcher}).
 *
 * Mode 1: tap result of the autoplay PLAY-button tap — arms the lobby match-start state
 *         in LobbyController and re-broadcasts the state.
 * Other modes (0 / 2): OCR reload-watchdog callback {@link #a(ArrayList)} scans OCR tokens
 *         for reload keywords inside the central screen area and taps the text; its tap
 *         result is handled by {@link #b(float, float, boolean)} (logs and re-broadcasts).
 *
 * Member names `a` (int mode), `b` (BotEngine), and the two interface methods are kept
 * for compatibility with the callback interfaces (BrawlerRequestCallback / TapResultCallback).
 */
public final class OcrReloadWatcher implements BrawlerRequestCallback, TapResultCallback {
    /** 1 = autoplay PLAY tap result; 0/2 = reload-watchdog OCR / tap result. */
    public final int a;
    public final BotEngine b;

    public OcrReloadWatcher(BotEngine engine, int mode) {
        this.a = mode;
        this.b = engine;
    }

    /** OCR result callback: look for a reload keyword and tap it (8 s cooldown). */
    @Override
    public void a(ArrayList arrayList) {
        BotEngine engine = this.b;
        engine.getClass();
        long now = System.currentTimeMillis();
        if (now < engine.z) {
            return;
        }
        int width = BotState.j;
        int height = BotState.k;
        if (width <= 0 || height <= 0) {
            return;
        }
        Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            OcrToken token = (OcrToken) it.next();
            if (token.c >= 0.4f) {
                if (BotEngine.F.contains(TextOcr.c(token.a))) {
                    float normX = token.b.centerX() / width;
                    float normY = token.b.centerY() / height;
                    if (normX >= 0.15f && normX <= 0.85f && normY >= 0.25f && normY <= 0.85f) {
                        engine.z = now + 8000;
                        BotAccessibilityService.i();
                        String status = L10n.c("RELOAD-ВОТЧДОГ");
                        if (status == null) {
                            status = "";
                        }
                        BotAccessibilityService.l = status;
                        if (BotAccessibilityService.s()) {
                            BotAccessibilityService.o(normX, normY, new OcrReloadWatcher(engine, 2));
                            return;
                        }
                        return;
                    }
                } else {
                    continue;
                }
            }
        }
    }

    /** Tap result callback (TapResultCallback): mode 1 = autoplay PLAY tap, otherwise reload-watchdog tap. */
    @Override
    public void b(float f, float f2, boolean z) {
        if (this.a == 1) {
            BotEngine engine = this.b;
            if (z) {
                LobbyController lobby = engine.d;
                if (!lobby.o) {
                    lobby.q = System.currentTimeMillis();
                }
                lobby.o = true;
                lobby.p = false;
                lobby.d = -1;
                lobby.e = 0;
                lobby.g = 0.0f;
                lobby.f = 0.0f;
            } else {
                engine.getClass();
            }
            L10n.c("АВТОКЛИКЕР ");
            Math.round(f);
            Math.round(f2);
            boolean z2 = BotState.a;
            System.currentTimeMillis();
            BotState.b(engine.a);
        } else {
            BotEngine engine = this.b;
            engine.getClass();
            L10n.c("RELOAD-ВОТЧДОГ ");
            Math.round(f);
            Math.round(f2);
            boolean z3 = BotState.a;
            System.currentTimeMillis();
            BotState.b(engine.a);
        }
    }
}
