package com.projectvoid.botsim;

/**
 * Trophy/rank progression tables used by the auto-grind controller.
 *
 * WIN_TABLE / LOSS_TABLE are {@code {trophyUpperBound, delta}} lookups:
 *  - WIN_TABLE (original field {@code d}): added on a victory (larger reward at lower trophies;
 *    extra win-streak bonus is computed by LobbyController);
 *  - LOSS_TABLE (original field {@code c}): subtracted on a defeat.
 *
 * NOTE: R8 merged a second, unrelated use into this class: androidx
 * NestedScrollView / ActionBarOverlayLayout instantiate it as a two-int state holder and touch
 * {@code a} / {@code b} directly. Those field names are kept unchanged for that reason.
 */
public final class RankTables {
    public static final int[][] LOSS_TABLE = {
        new int[]{49, 0}, new int[]{299, 1}, new int[]{599, 2}, new int[]{799, 3},
        new int[]{999, 4}, new int[]{1099, 5}, new int[]{1199, 6}, new int[]{1299, 7},
        new int[]{1499, 8}, new int[]{1799, 9}, new int[]{3999, 10}, new int[]{Integer.MAX_VALUE, 15}
    };
    public static final int[][] WIN_TABLE = {
        new int[]{1999, 10}, new int[]{2499, 8}, new int[]{2799, 6}, new int[]{2999, 4},
        new int[]{3099, 2}, new int[]{Integer.MAX_VALUE, 1}
    };
    /** Current trophies for the active brawler (app use); nested-scroll state in androidx use. */
    public int a;
    /** Current win streak (app use); nested-scroll state in androidx use. */
    public int b;
}
