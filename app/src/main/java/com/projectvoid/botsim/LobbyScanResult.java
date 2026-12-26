package com.projectvoid.botsim;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Result of one lobby template-matching pass (old jadx name {@code LobbyScanResult} in its
 * "tag 13" list-holder form). Holds the unmodifiable list of OcrBox matches produced by
 * the lobby template detector (LobbyDetector) and the marker helpers.
 *
 * Field name {@code b} and constructor {@code (ArrayList)} match the usages in the
 * modules cluster (LobbyDetector, ImageFrame, TemplateTracker, LobbyScreenProbe).
 */
public final class LobbyScanResult {
    /** List of OcrBox matches (unmodifiable). */
    public final List b;

    public LobbyScanResult(ArrayList list) {
        this.b = Collections.unmodifiableList(list);
    }
}
