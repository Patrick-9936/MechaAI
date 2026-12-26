package com.projectvoid.botsim;

import android.content.Context;
import android.media.Image;

/**
 * Lobby template-matcher session facade over the lobby detector module (LobbyDetector).
 * The module keeps static state per session; this class owns the lifecycle reset
 * (session reset on open/close) and returns the per-frame {@link LobbyScanResult}
 * whose {@code b} list holds the matched OcrBox entries consumed by LobbyController.
 */
public final class OcrSession implements AutoCloseable {
    public final Context a;

    public OcrSession(Context context) {
        this.a = context;
        LobbyDetector.g();
    }

    public final LobbyScanResult a(Image image) {
        return LobbyDetector.f(image);
    }

    @Override
    public final void close() {
        LobbyDetector.g();
    }

    public final LobbyScanResult original(Image image) {
        return a(image);
    }
}
