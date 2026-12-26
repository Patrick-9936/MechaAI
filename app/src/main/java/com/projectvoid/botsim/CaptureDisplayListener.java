package com.projectvoid.botsim;

import android.hardware.display.DisplayManager;

/**
 * DisplayListener for CaptureService: on display 0 change re-checks capture geometry.
 * (was CaptureDisplayListener)
 */
public final class CaptureDisplayListener implements DisplayManager.DisplayListener {
    public final CaptureService a;

    public CaptureDisplayListener(CaptureService captureService) {
        this.a = captureService;
    }

    @Override // android.hardware.display.DisplayManager.DisplayListener
    public final void onDisplayAdded(int displayId) {
    }

    @Override // android.hardware.display.DisplayManager.DisplayListener
    public final void onDisplayChanged(int displayId) {
        if (displayId == 0) {
            this.a.guard.b();
        }
    }

    @Override // android.hardware.display.DisplayManager.DisplayListener
    public final void onDisplayRemoved(int displayId) {
    }
}
