package com.projectvoid.botsim;

/**
 * Settings row toggle for DEBUG VISION (detection overlay) — sets {@link BotState#m}.
 * (was DebugVisionToggle; the original class also carried merged GMS/Proto library methods that are
 * not part of the app)
 */
public final class DebugVisionToggle implements BooleanSettingListener {
    @Override // com.projectvoid.botsim.BooleanSettingListener
    public void c(boolean z) {
        BotState.m = z;
    }
}
