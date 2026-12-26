package com.projectvoid.botsim;

import android.graphics.Color;
import org.json.JSONObject;

/**
 * Brawler catalog + colour helpers (R8 had this in one class).
 *
 * Engine side:
 *   - {@link #b} : parsed assets/brawlers_info.json (keyed by lowercase brawler name;
 *     values hold safe_range / attack_range / super_range / super_type /
 *     ignore_walls_for_attacks / ignore_walls_for_supers / hold_attack);
 *   - {@link #a} : default stat block (damage super, range 490);
 *   - {@link #c} : "loaded" latch.
 *
 * The colour-space helpers (a(float), b(int), c(), matrices d/e/f/g) are used by the
 * overlay/theme code (D2, C0562g2, C0164Pb) and are kept unchanged.
 */
public abstract class BrawlerData {
    public static volatile JSONObject b;
    public static volatile boolean c;
    public static final X1 a = new X1(301.0f, 490.0f, 490.0f, "damage", false, true, 0.0f);
    public static final float[][] d = {new float[]{0.401288f, 0.650173f, -0.051461f}, new float[]{-0.250268f, 1.204414f, 0.045854f}, new float[]{-0.002079f, 0.048952f, 0.953127f}};
    public static final float[][] e = {new float[]{1.8620678f, -1.0112547f, 0.14918678f}, new float[]{0.38752654f, 0.62144744f, -0.00897398f}, new float[]{-0.0158415f, -0.03412294f, 1.0499644f}};
    public static final float[] f = {95.047f, 100.0f, 108.883f};
    public static final float[][] g = {new float[]{0.41233894f, 0.35762063f, 0.18051042f}, new float[]{0.2126f, 0.7152f, 0.0722f}, new float[]{0.01932141f, 0.11916382f, 0.9503448f}};

    public static int a(float f2) {
        if (f2 < 1.0f) {
            return -16777216;
        }
        if (f2 > 99.0f) {
            return -1;
        }
        float f3 = (f2 + 16.0f) / 116.0f;
        float f4 = f2 > 8.0f ? f3 * f3 * f3 : f2 / 903.2963f;
        float f5 = f3 * f3 * f3;
        boolean z = f5 > 0.008856452f;
        float f6 = z ? f5 : ((f3 * 116.0f) - 16.0f) / 903.2963f;
        if (!z) {
            f5 = ((f3 * 116.0f) - 16.0f) / 903.2963f;
        }
        float[] fArr = f;
        return xyzToArgb(f6 * fArr[0], f4 * fArr[1], f5 * fArr[2]);
    }

    public static float b(int i) {
        float f2 = i / 255.0f;
        return (f2 <= 0.04045f ? f2 / 12.92f : (float) Math.pow((f2 + 0.055f) / 1.055f, 2.4000000953674316d)) * 100.0f;
    }

    public static float c() {
        return ((float) Math.pow((((double) 50.0f) + 16.0d) / 116.0d, 3.0d)) * 100.0f;
    }

    /** CIE XYZ (0..100) to sRGB colour, inlined from the R8-repackaged colour helper (was E2.a). */
    private static int xyzToArgb(double x, double y, double z) {
        double d4 = (((-0.4986d) * z) + (((-1.5372d) * y) + (3.2406d * x))) / 100.0d;
        double d5 = ((0.0415d * z) + ((1.8758d * y) + ((-0.9689d) * x))) / 100.0d;
        double d6 = ((1.057d * z) + (((-0.204d) * y) + (0.0557d * x))) / 100.0d;
        double dPow = d4 > 0.0031308d ? (Math.pow(d4, 0.4166666666666667d) * 1.055d) - 0.055d : d4 * 12.92d;
        double dPow2 = d5 > 0.0031308d ? (Math.pow(d5, 0.4166666666666667d) * 1.055d) - 0.055d : d5 * 12.92d;
        double dPow3 = d6 > 0.0031308d ? (Math.pow(d6, 0.4166666666666667d) * 1.055d) - 0.055d : d6 * 12.92d;
        int iRound = (int) Math.round(dPow * 255.0d);
        int iMin = iRound < 0 ? 0 : Math.min(iRound, 255);
        int iRound2 = (int) Math.round(dPow2 * 255.0d);
        int iMin2 = iRound2 < 0 ? 0 : Math.min(iRound2, 255);
        int iRound3 = (int) Math.round(dPow3 * 255.0d);
        return Color.rgb(iMin, iMin2, iRound3 >= 0 ? Math.min(iRound3, 255) : 0);
    }
}
