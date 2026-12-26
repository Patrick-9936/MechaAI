package com.projectvoid.botsim;

import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

/**
 * Touch listener for the floating overlay icon: drags the pad across the screen and
 * toggles the bot on a plain tap.
 * (was OverlayDragTouchListener; the original also had a library popup branch)
 */
public final class OverlayDragTouchListener implements View.OnTouchListener {
    public final OverlayService b;

    public OverlayDragTouchListener(OverlayService overlayService) {
        this.b = overlayService;
    }

    @Override // android.view.View.OnTouchListener
    public final boolean onTouch(View view, MotionEvent event) {
        OverlayService overlayService = this.b;
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            overlayService.H = event.getRawX();
            overlayService.I = event.getRawY();
            WindowManager.LayoutParams params = overlayService.b;
            overlayService.J = params.x;
            overlayService.K = params.y;
            overlayService.L = false;
        } else if (action == MotionEvent.ACTION_MOVE) {
            float dx = event.getRawX() - overlayService.H;
            float dy = event.getRawY() - overlayService.I;
            if (!overlayService.L && Math.hypot(dx, dy) > UiKit.d(overlayService, 10.0f)) {
                overlayService.L = true;
            }
            if (overlayService.L) {
                overlayService.b.x = Math.round(dx) + overlayService.J;
                overlayService.b.y = Math.round(dy) + overlayService.K;
                overlayService.f();
                overlayService.a.updateViewLayout(overlayService.c, overlayService.b);
            }
        } else if (action == MotionEvent.ACTION_UP && !overlayService.L) {
            if (BotState.b) {
                BotState.b = false;
                BotState.c = L10n.c(BotState.a ? "ГОТОВ" : "ОЖИДАНИЕ");
                BotAccessibilityService.m();
                BotState.b(overlayService);
                overlayService.q();
                overlayService.m(true);
            } else {
                overlayService.m(!overlayService.t);
            }
        }
        return true;
    }
}
