package com.projectvoid.botsim;

import android.graphics.Rect;

/**
 * One OCR token (old jadx name {@code OcrToken}): recognized text, bounding box and
 * confidence. Produced by TextOcr (line + element entries) and consumed by
 * AutoGrindController and OcrReloadWatcher. Field names kept (a/b/c).
 */
public final class OcrToken {
    /** Recognized text. */
    public final String a;
    /** Bounding box in frame pixels. */
    public final Rect b;
    /** Recognition confidence (0..1). */
    public final float c;

    public OcrToken(String text, Rect box, float confidence) {
        this.a = text;
        this.b = box;
        this.c = confidence;
    }
}
