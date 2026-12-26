package com.projectvoid.botsim;

import android.media.projection.MediaProjection;

/**
 * MediaProjection.Callback: stops capture when the projection is revoked.
 * (was ProjectionStopCallback)
 */
public final class ProjectionStopCallback extends MediaProjection.Callback {
    public final CaptureService a;

    public ProjectionStopCallback(CaptureService captureService) {
        this.a = captureService;
    }

    @Override // android.media.projection.MediaProjection.Callback
    public final void onStop() {
        CaptureService captureService = this.a;
        captureService.b();
        captureService.stopSelf();
    }
}
