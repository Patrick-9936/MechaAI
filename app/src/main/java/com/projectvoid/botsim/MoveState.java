package com.projectvoid.botsim;

/**
 * Per-frame movement/combat decision produced by Navigator and consumed by BotEngine.
 * Field names were renamed from the obfuscated single letters (a..i) because only
 * Navigator and BotEngine touch this object.
 */
public final class MoveState {
    /** Movement joystick direction (unit-ish vector). */
    public float dx;
    public float dy;
    /** True when the movement joystick should be held. */
    public boolean moving;
    /** True when the attack joystick should be held (fire). */
    public boolean attack;
    /** Attack hold duration in milliseconds (0 = tap/default). */
    public long holdMs;
    /** True when super should be pressed. */
    public boolean useSuper;
    /** True when gadget should be pressed. */
    public boolean useGadget;
    /** True when hypercharge should be pressed. */
    public boolean useHyper;
    /** Human-readable label of the current tactic (shown in the status line). */
    public String label = "";

    public void reset() {
        this.dx = 0.0f;
        this.dy = 0.0f;
        this.moving = false;
        this.attack = false;
        this.holdMs = 0L;
        this.useSuper = false;
        this.useGadget = false;
        this.useHyper = false;
        this.label = "";
    }
}
