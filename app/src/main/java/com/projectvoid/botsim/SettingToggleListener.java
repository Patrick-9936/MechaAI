package com.projectvoid.botsim;

/**
 * Settings toggle listeners (MainActivity settings page):
 * 0 = show AI taps, 1 = smooth movement, 2 = autoclicker, 3 = show bot state, 4 = show fps.
 * (was SettingToggleListener)
 */
public final class SettingToggleListener implements BooleanSettingListener {
    public final int a;
    public final Profile b;
    public final MainActivity c;

    public SettingToggleListener(MainActivity mainActivity, Profile profile, int setting) {
        this.a = setting;
        this.c = mainActivity;
        this.b = profile;
    }

    @Override // com.projectvoid.botsim.BooleanSettingListener
    public final void c(boolean z) {
        switch (this.a) {
            case 0:
                BotState.n = z;
                this.b.s = z;
                ProfileStore.b(this.c, this.b);
                BotState.l = true;
                BotState.b(this.c);
                break;
            case 1:
                this.b.r = z;
                ProfileStore.b(this.c, this.b);
                break;
            case 2:
                BotState.p = z;
                this.b.u = z;
                ProfileStore.b(this.c, this.b);
                BotState.l = true;
                BotState.b(this.c);
                break;
            case 3:
                BotState.o = z;
                this.b.t = z;
                ProfileStore.b(this.c, this.b);
                BotState.l = true;
                BotState.b(this.c);
                break;
            default:
                this.b.g = z;
                ProfileStore.b(this.c, this.b);
                break;
        }
    }
}
