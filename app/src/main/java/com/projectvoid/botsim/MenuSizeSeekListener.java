package com.projectvoid.botsim;

import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * SeekBar listener for the overlay menu width/height sliders (dp). Applies live during
 * drag; on release saves the new size to the profile and rebuilds the overlay.
 * (was MenuSizeSeekListener)
 */
public final class MenuSizeSeekListener implements SeekBar.OnSeekBarChangeListener {
    public final int a;
    public final boolean b;
    public final OverlayService c;

    public MenuSizeSeekListener(OverlayService overlayService, int min, boolean isWidth) {
        this.c = overlayService;
        this.a = min;
        this.b = isWidth;
    }

    @Override // android.widget.SeekBar.OnSeekBarChangeListener
    public final void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
        int value = this.a + progress;
        boolean isWidth = this.b;
        OverlayService overlayService = this.c;
        if (isWidth) {
            overlayService.q = value;
            TextView label = overlayService.o;
            if (label != null) {
                label.setText(value + " dp");
            }
        } else {
            overlayService.r = value;
            TextView label2 = overlayService.p;
            if (label2 != null) {
                label2.setText(value + " dp");
            }
        }
        if (!fromUser) {
            return;
        }
        int widthDp = overlayService.q;
        int heightDp = overlayService.r;
        overlayService.E = UiKit.d(overlayService, widthDp);
        overlayService.F = UiKit.d(overlayService, heightDp);
        LinearLayout panel = overlayService.j;
        if (panel != null) {
            panel.setLayoutParams(new FrameLayout.LayoutParams(overlayService.E, overlayService.F));
        }
        overlayService.f();
        WindowManager wm = overlayService.a;
        FrameLayout root = overlayService.c;
        if (wm == null || root == null) {
            return;
        }
        try {
            wm.updateViewLayout(root, overlayService.b);
        } catch (RuntimeException unused) {
        }
    }

    @Override // android.widget.SeekBar.OnSeekBarChangeListener
    public final void onStartTrackingTouch(SeekBar seekBar) {
    }

    @Override // android.widget.SeekBar.OnSeekBarChangeListener
    public final void onStopTrackingTouch(SeekBar seekBar) {
        OverlayService overlayService = this.c;
        Profile profile = ProfileStore.a(overlayService);
        profile.p = overlayService.q;
        profile.q = overlayService.r;
        ProfileStore.b(overlayService, profile);
        if (overlayService.c == null) {
            return;
        }
        boolean wasOpen = overlayService.t;
        OverlayCanvas canvas = overlayService.d;
        if (canvas != null && overlayService.f) {
            try {
                overlayService.a.removeView(canvas);
            } catch (RuntimeException unused) {
            }
            overlayService.f = false;
        }
        try {
            overlayService.a.removeView(overlayService.c);
        } catch (RuntimeException unused2) {
        }
        overlayService.e();
        overlayService.m(wasOpen);
    }
}
