package com.projectvoid.botsim;

import java.util.ArrayList;

/**
 * Result callback of the OCR pass (matches the old jadx signature {@code void a(ArrayList)}).
 * Receives the list of OcrToken items (text + bounding box + confidence). Method name kept as
 * {@code a} so callback implementations (OcrReloadWatcher, AutoGrindController) stay compatible.
 */
public interface BrawlerRequestCallback {
    void a(ArrayList arrayList);
}
