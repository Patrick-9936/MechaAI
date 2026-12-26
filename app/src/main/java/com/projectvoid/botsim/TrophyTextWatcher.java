package com.projectvoid.botsim;

import android.text.Editable;
import android.text.TextWatcher;

/**
 * TextWatcher updating one trophy field (0 = current, 1 = target) of a {@link BrawlerPick}.
 * (was TrophyTextWatcher)
 */
public final class TrophyTextWatcher implements TextWatcher {
    public final int a;
    public final BrawlerPick b;

    public TrophyTextWatcher(BrawlerPick pick, int field) {
        this.a = field;
        this.b = pick;
    }

    @Override // android.text.TextWatcher
    public final void afterTextChanged(Editable editable) {
        if (this.a == 0) {
            try {
                this.b.b = Integer.parseInt(editable.toString().trim());
            } catch (NumberFormatException unused) {
                this.b.b = -1;
            }
        } else {
            try {
                this.b.c = Integer.parseInt(editable.toString().trim());
            } catch (NumberFormatException unused2) {
                this.b.c = -1;
            }
        }
    }

    @Override // android.text.TextWatcher
    public final void beforeTextChanged(CharSequence s, int start, int count, int after) {
    }

    @Override // android.text.TextWatcher
    public final void onTextChanged(CharSequence s, int start, int before, int count) {
    }
}
