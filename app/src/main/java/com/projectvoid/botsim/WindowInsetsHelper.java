package com.projectvoid.botsim;

import android.app.Activity;
import android.graphics.Insets;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.ScrollView;

/** Edge-to-edge window insets helper (was WindowInsetsHelper). */
public final class WindowInsetsHelper implements View.OnApplyWindowInsetsListener, View.OnLayoutChangeListener {
    private final int scroll;

    private WindowInsetsHelper(int i) {
        this.scroll = i;
    }

    public static void attach(Activity activity, View view) {
        if (Build.VERSION.SDK_INT >= 30) {
            activity.getWindow().setDecorFitsSystemWindows(false);
            view.setOnApplyWindowInsetsListener(new WindowInsetsHelper(0));
            WindowInsets rootWindowInsets = activity.getWindow().getDecorView().getRootWindowInsets();
            if (rootWindowInsets != null) {
                view.dispatchApplyWindowInsets(rootWindowInsets);
                return;
            }
            return;
        }
        view.setFitsSystemWindows(true);
    }

    @Override // android.view.View.OnApplyWindowInsetsListener
    public WindowInsets onApplyWindowInsets(View view, WindowInsets windowInsets) {
        if (Build.VERSION.SDK_INT >= 30) {
            Insets insets = windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            view.setPadding(insets.left, insets.top, insets.right, Math.max(insets.bottom, windowInsets.getInsets(WindowInsets.Type.ime()).bottom));
        }
        return windowInsets;
    }

    public static int offset(ViewGroup viewGroup) {
        View childAt = viewGroup.getChildAt(0);
        if (childAt instanceof ScrollView) {
            return childAt.getScrollY();
        }
        return 0;
    }

    public static void restore(ViewGroup viewGroup, int i) {
        View childAt = viewGroup.getChildAt(0);
        if (i <= 0 || !(childAt instanceof ScrollView)) {
            return;
        }
        childAt.addOnLayoutChangeListener(new WindowInsetsHelper(i));
    }

    @Override // android.view.View.OnLayoutChangeListener
    public void onLayoutChange(View view, int i, int i2, int i3, int i4, int i5, int i6, int i7, int i8) {
        view.removeOnLayoutChangeListener(this);
        view.scrollTo(0, this.scroll);
    }
}
