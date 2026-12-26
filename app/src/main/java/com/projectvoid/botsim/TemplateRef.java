package com.projectvoid.botsim;

import java.util.Base64;

/** Reference RGB sample patch for the coarse 9x16 grid match (was TemplateRef). */
final class TemplateRef {
    final byte[] a;
    final int b;
    final int c;
    final float d;
    final float e;

    TemplateRef(int i, int i2, float f, float f2, String str) {
        this.b = i;
        this.c = i2;
        this.d = f;
        this.e = f2;
        this.a = Base64.getDecoder().decode(str);
    }
}
