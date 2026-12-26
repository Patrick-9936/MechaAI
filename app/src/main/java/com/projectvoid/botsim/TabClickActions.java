package com.projectvoid.botsim;

import android.view.View;
import android.widget.TextView;

/**
 * Tab click handler for both the main window bottom navigation
 * ({@link MainActivity#m(int)}) and the floating overlay pages.
 * (was TabClickActions)
 */
public final class TabClickActions implements View.OnClickListener {
    public final int a;
    public final int b;
    public final Object c;

    /** MainActivity bottom navigation tab. */
    public TabClickActions(MainActivity mainActivity, int page) {
        this.a = 0;
        this.c = mainActivity;
        this.b = page;
    }

    /** Overlay page tab (0 = bot, 1 = queue, 2 = size). */
    public TabClickActions(OverlayService overlayService, int page) {
        this.a = 1;
        this.c = overlayService;
        this.b = page;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        if (this.a == 0) {
            MainActivity mainActivity = (MainActivity) this.c;
            int page = this.b;
            if (mainActivity.d != page) {
                mainActivity.m(page);
            }
            return;
        }
        OverlayService overlayService = (OverlayService) this.c;
        int page = this.b;
        if (overlayService.u == page) {
            return;
        }
        overlayService.u = page;
        TextView[] tabs = overlayService.w;
        for (int i = 0; i < tabs.length; i++) {
            TextView tab = tabs[i];
            if (tab == null) {
                continue;
            }
            boolean selected = i == page;
            tab.setTextColor(selected ? UiKit.a : UiKit.k);
            tab.setBackground(UiKit.i(selected ? UiKit.d : UiKit.c, UiKit.l, 9.0f, overlayService));
        }
        overlayService.n(page);
        if (page == 1) {
            overlayService.i();
            overlayService.j();
        }
    }
}
