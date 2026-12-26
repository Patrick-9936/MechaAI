package com.projectvoid.botsim;

/**
 * Callback for an asynchronous Shizuku permission request (replaces the synthetic
 * LobbyScanResult case-14 holder): receives the final status text and whether permission was granted.
 */
public interface ShizukuPermissionCallback {
    void p(String state, boolean ok);
}
