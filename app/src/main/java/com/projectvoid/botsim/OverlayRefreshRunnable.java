package com.projectvoid.botsim;

import android.widget.FrameLayout;
import android.widget.TextView;

/**
 * Deferred overlay UI tasks:
 * 0 = hide the queue toast after 2 s,
 * 1 = 500 ms periodic tick (q() refreshes status/fps and toggles the debug canvas),
 * 2 = re-anchor the pad window after the panel opens.
 * (was OverlayRefreshRunnable)
 */
public final class OverlayRefreshRunnable implements Runnable {
    public final int a;
    public final OverlayService b;

    public OverlayRefreshRunnable(OverlayService overlayService, int action) {
        this.a = action;
        this.b = overlayService;
    }

    @Override // java.lang.Runnable
    public final void run() {
        switch (this.a) {
            case 0: {
                OverlayService service = this.b;
                TextView toast = service.k;
                if (toast != null) {
                    toast.setText("");
                    service.k.setVisibility(8);
                }
                break;
            }
            case 1: {
                OverlayService service = this.b;
                service.q();
                FrameLayout root = service.c;
                if (root != null) {
                    root.postDelayed(this, 500L);
                }
                break;
            }
            default: {
                OverlayService service = this.b;
                if (service.c != null && service.b != null) {
                    service.f();
                    try {
                        service.a.updateViewLayout(service.c, service.b);
                    } catch (RuntimeException unused) {
                    }
                }
                break;
            }
        }
    }
}
