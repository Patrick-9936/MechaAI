package com.projectvoid.botsim;

/**
 * Result callback for an injected tap (ADB or accessibility gesture).
 * Called with the tap coordinates and whether the injection succeeded.
 * (was TapResultCallback)
 */
public interface TapResultCallback {
    void b(float f, float f2, boolean z);
}
