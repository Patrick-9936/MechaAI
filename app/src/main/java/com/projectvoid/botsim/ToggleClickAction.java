package com.projectvoid.botsim;

import android.view.View;
import android.widget.TextView;

/**
 * Toggles a boolean setting when its value chip is clicked; updates the chip text/colour,
 * notifies the {@link BooleanSettingListener} and refreshes the chip background.
 * (was ToggleClickAction)
 */
public final class ToggleClickAction implements View.OnClickListener {
    public final boolean[] a;
    public final TextView b;
    public final BooleanSettingListener c;
    public final Runnable d;

    public ToggleClickAction(boolean[] state, TextView chip, BooleanSettingListener listener, Runnable styleUpdater) {
        this.a = state;
        this.b = chip;
        this.c = listener;
        this.d = styleUpdater;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        boolean[] state = this.a;
        boolean previous = state[0];
        state[0] = !previous;
        TextView chip = this.b;
        chip.setText(L10n.c(!previous ? "ВКЛ" : "ВЫКЛ"));
        chip.setTextColor(state[0] ? UiKit.a : UiKit.k);
        this.c.c(state[0]);
        this.d.run();
    }
}
