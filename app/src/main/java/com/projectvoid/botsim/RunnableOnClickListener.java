package com.projectvoid.botsim;

import android.view.View;

/**
 * OnClickListener that simply runs a Runnable.
 * (was RunnableOnClickListener; the original synthetic class also handled library Toolbar/menu clicks)
 */
public final class RunnableOnClickListener implements View.OnClickListener {
    public final Runnable a;

    public RunnableOnClickListener(Runnable runnable) {
        this.a = runnable;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        this.a.run();
    }
}
