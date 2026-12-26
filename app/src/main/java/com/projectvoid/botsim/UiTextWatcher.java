package com.projectvoid.botsim;

import android.text.Editable;
import android.text.TextWatcher;

/**
 * TextWatcher for:
 * - brawler search box (MainActivity picker): re-filters rows via Rows.search;
 * - overlay queue trophy fields: saves the edited values.
 * (was UiTextWatcher)
 */
public final class UiTextWatcher implements TextWatcher {
    public final int a;
    public final Object b;

    public UiTextWatcher(BrawlerPickerController controller) {
        this.a = 0;
        this.b = controller;
    }

    public UiTextWatcher(OverlayService overlayService) {
        this.a = 1;
        this.b = overlayService;
    }

    @Override // android.text.TextWatcher
    public final void afterTextChanged(Editable editable) {
        if (this.a == 1) {
            ((OverlayService) this.b).l();
        }
    }

    @Override // android.text.TextWatcher
    public final void beforeTextChanged(CharSequence s, int start, int count, int after) {
    }

    @Override // android.text.TextWatcher
    public final void onTextChanged(CharSequence s, int start, int before, int count) {
        if (this.a == 0) {
            Rows.search((BrawlerPickerController) this.b);
        }
    }
}
