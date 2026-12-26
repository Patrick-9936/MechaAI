package com.projectvoid.botsim;

/**
 * One template/OCR box: class id, confidence and pixel box (left, top, right, bottom).
 * Produced by LobbyDetector (lobby template matcher) and consumed by LobbyController and the
 * module detectors (ScreenChecks, TemplateTracker, ImageFrame, ImageFrame, TemplateMatcher).
 */
public final class OcrBox {
    public final int a;
    public final float b;
    public final float c;
    public final float d;
    public final float e;
    public final float f;

    public OcrBox(int classId, float confidence, float left, float top, float right, float bottom) {
        this.a = classId;
        this.b = confidence;
        this.c = left;
        this.d = top;
        this.e = right;
        this.f = bottom;
    }
}
