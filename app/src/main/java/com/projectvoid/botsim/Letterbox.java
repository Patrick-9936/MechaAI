package com.projectvoid.botsim;

/**
 * Letterbox transform of the main YOLO input: scale factor and x/y padding
 * in network-input pixels. Consumed by YoloDetector.
 */
public final class Letterbox {
    public final float a;
    public final int b;
    public final int c;

    public Letterbox(float scale, int padX, int padY) {
        this.a = scale;
        this.b = padX;
        this.c = padY;
    }
}
