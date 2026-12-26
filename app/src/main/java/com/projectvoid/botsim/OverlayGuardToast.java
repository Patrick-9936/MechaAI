package com.projectvoid.botsim;

import android.view.View;
import android.widget.Toast;
import java.util.Locale;

/** Posted to the UI thread when the debug HUD was detected in the capture (was OverlayGuardToast). */
class OverlayGuardToast implements Runnable {
    final /* synthetic */ View view;
    final /* synthetic */ boolean showToast;

    OverlayGuardToast(View view, boolean z) {
        this.view = view;
        this.showToast = z;
    }

    @Override // java.lang.Runnable
    public void run() {
        this.view.invalidate();
        if (this.showToast && OverlayCaptureGuard.state == 2) {
            Toast.makeText(this.view.getContext(), Locale.getDefault().getLanguage().equals("ru") ? "Рамки попали в захват. Debug Vision временно скрыт." : "Debug Vision paused: overlays detected in capture.", 1).show();
        }
    }
}
