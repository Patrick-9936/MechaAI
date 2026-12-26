package com.projectvoid.botsim;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Result of one detector pass: detection list (unmodifiable) plus total inference time
 * in milliseconds.
 */
public final class DetectionFrame {
    public final List a;
    public final float b;

    public DetectionFrame(ArrayList arrayList, float inferenceMs) {
        this.a = Collections.unmodifiableList(arrayList);
        this.b = inferenceMs;
    }
}
