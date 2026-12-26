package com.projectvoid.botsim;

import android.view.View;
import android.widget.LinearLayout;

/**
 * Removes a brawler row from the overlay queue when its "×" button is clicked.
 * (was OverlayQueueRemoveListener)
 */
public final class OverlayQueueRemoveListener implements View.OnClickListener {
    public final OverlayService d;
    public final View b;
    public final String c;

    public OverlayQueueRemoveListener(OverlayService overlayService, View row, String brawlerId) {
        this.d = overlayService;
        this.b = row;
        this.c = brawlerId;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        OverlayService overlayService = this.d;
        overlayService.n.removeView((LinearLayout) this.b);
        if (this.c != null) {
            overlayService.G.remove(this.c);
        }
        overlayService.j();
        overlayService.l();
    }
}
