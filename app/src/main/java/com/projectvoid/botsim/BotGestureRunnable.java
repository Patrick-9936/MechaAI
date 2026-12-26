package com.projectvoid.botsim;

/**
 * Posts a bot state transition to {@link BotAccessibilityService}:
 * 0 = stop/cancel current tap, 1 = continue current tap, 2 = cancel.
 * (was BotGestureRunnable)
 */
public final class BotGestureRunnable implements Runnable {
    public final int a;
    public final BotAccessibilityService b;

    public BotGestureRunnable(BotAccessibilityService service, int action) {
        this.a = action;
        this.b = service;
    }

    @Override // java.lang.Runnable
    public final void run() {
        switch (this.a) {
            case 0:
            case 2: {
                BotAccessibilityService service = this.b;
                service.i++;
                service.k();
                break;
            }
            case 1: {
                BotAccessibilityService service = this.b;
                if (service.b != null && BotState.b) {
                    service.f = System.currentTimeMillis();
                    service.d = false;
                    if (!service.c && !service.e) {
                        service.l();
                    }
                }
                break;
            }
            default:
                break;
        }
    }
}
