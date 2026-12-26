package com.projectvoid.botsim;

/** Smoothed on-screen debug box track (was OverlayTrack): normalized center + half sizes. */
final class OverlayTrack {
    int type;
    long bornAt;
    long lastUpdate;
    long removeAt;
    long generation;
    float x;
    float y;
    float halfW;
    float halfH;
    float targetX;
    float targetY;
    float targetHalfW;
    float targetHalfH;

    OverlayTrack() {
    }

    /** Smooth current geometry towards target geometry with dt in ms. */
    void a(float dt) {
        float diff = Math.max(Math.abs(this.x - this.targetX), Math.abs(this.y - this.targetY));
        float centerAlpha = diff > 0.025f ? 1.0f : dt / ((diff > 0.006f ? 6 : 15) + dt);
        this.x += (this.targetX - this.x) * centerAlpha;
        this.y += (this.targetY - this.y) * centerAlpha;
        float sizeAlpha = dt / (20.0f + dt);
        this.halfW += (this.targetHalfW - this.halfW) * sizeAlpha;
        this.halfH += (this.targetHalfH - this.halfH) * sizeAlpha;
    }

    /** Fade-out factor 0..1 at time now (nanoseconds). */
    float b(long now) {
        float fadeIn = Math.min(1.0f, (now - this.bornAt) / 6.0E7f);
        long removed = this.removeAt;
        float fadeOut = removed != 0 ? Math.min(1.0f, Math.max(0.0f, ((now - removed) - 35000000) / 7.5E7f)) : 0.0f;
        float f = 1.0f - fadeIn;
        return (1.0f - ((0.55f * f) * f)) * (1.0f - (fadeOut * fadeOut));
    }

    void update(int type, float x, float y, float halfW, float halfH, long now, long generation, boolean fresh) {
        this.type = type;
        this.targetX = x;
        this.targetY = y;
        this.targetHalfW = halfW;
        this.targetHalfH = halfH;
        this.lastUpdate = now;
        this.generation = generation;
        this.removeAt = 0L;
        if (fresh) {
            this.bornAt = now;
            this.x = x;
            this.y = y;
            this.halfW = halfW;
            this.halfH = halfH;
        }
    }
}
