package com.projectvoid.botsim;

import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

/**
 * Floating overlay service: draggable pad with bot start/stop, brawler queue editor,
 * menu size sliders, status/FPS lines and the debug drawing canvas.
 */
public final class OverlayService extends Service {
    public static volatile boolean N;
    public int B;
    public int C;
    public int D;
    public int E;
    public int F;
    public float H;
    public float I;
    public int J;
    public int K;
    public boolean L;
    public WindowManager a;
    public WindowManager.LayoutParams b;
    public FrameLayout c;
    public OverlayCanvas d;
    public WindowManager.LayoutParams e;
    public boolean f;
    public ImageView g;
    public TextView h;
    public TextView i;
    public LinearLayout j;
    public TextView k;
    public TextView l;
    public LinearLayout m;
    public LinearLayout n;
    public TextView o;
    public TextView p;
    public int q;
    public int r;
    public boolean s;
    public boolean t;
    public boolean x;
    public boolean z;
    public int u = 0;
    public float v = 1.0f;
    public final TextView[] w = new TextView[3];
    public String y = "";
    public String A = "";
    public final LinkedHashSet G = new LinkedHashSet();
    public final OverlayRefreshRunnable M = new OverlayRefreshRunnable(this, 1);

    /** Round button with rounded coloured background. */
    public final TextView a(String str, int color, String description) {
        TextView textView = UiKit.l(this, str, 15.0f, UiKit.j, true);
        textView.setGravity(17);
        textView.setBackground(UiKit.a(color, 14.0f, this));
        textView.setClickable(true);
        textView.setFocusable(true);
        textView.setPadding(UiKit.d(this, 18.0f), UiKit.d(this, 13.0f), UiKit.d(this, 18.0f), UiKit.d(this, 13.0f));
        textView.setTextSize(this.v * 15.0f);
        textView.setPadding(0, 0, 0, 0);
        textView.setGravity(17);
        textView.setContentDescription(description);
        return textView;
    }

    /** Adds one page tab button (0 bot, 1 queue, 2 size) to the tab row. */
    public final void b(LinearLayout parent, int index, String label) {
        TextView tab = UiKit.l(this, label, this.v * 10.0f, index == this.u ? UiKit.a : UiKit.k, true);
        tab.setShadowLayer(0.0f, 0.0f, 0.0f, 0);
        tab.setGravity(17);
        tab.setPadding(k(8), k(7), k(8), k(7));
        tab.setBackground(UiKit.i(index == this.u ? UiKit.d : UiKit.c, UiKit.l, 9.0f, this));
        tab.setOnClickListener(new TabClickActions(this, index));
        if (index >= 0) {
            TextView[] tabs = this.w;
            if (index < tabs.length) {
                tabs[index] = tab;
            }
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1.0f);
        params.leftMargin = k(3);
        params.rightMargin = k(3);
        parent.addView(tab, params);
    }

    /** Applies selected/unselected highlight to a brawler icon. */
    public final void c(View view, String id) {
        boolean selected = id != null && this.G.contains(id);
        view.setBackground(UiKit.i(selected ? 1428593407 : UiKit.c, selected ? UiKit.d : UiKit.l, 8.0f, this));
        int pad = k(2);
        view.setPadding(pad, pad, pad, pad);
    }

    /** Builds one brawler row of the queue editor. */
    public final LinearLayout d(String str, int cur, int tgt) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(0);
        row.setGravity(16);
        row.setTag(str);
        BrawlerMeta meta = BrawlerCatalog.b(str);
        String id = meta != null ? meta.a : null;
        String iconPath = meta != null ? UiKit.c(this, meta) : null;
        View icon;
        if (meta == null || iconPath == null) {
            TextView letter = UiKit.l(this, str.isEmpty() ? "?" : str.substring(0, 1), this.v * 13.0f, UiKit.j, true);
            letter.setGravity(17);
            letter.setBackground(UiKit.i(UiKit.c, UiKit.l, 9.0f, this));
            icon = letter;
        } else {
            ImageView image = UiKit.f(this, iconPath, ImageView.ScaleType.FIT_CENTER);
            image.setBackground(UiKit.i(meta.e, UiKit.l, 9.0f, this));
            int pad = k(2);
            image.setPadding(pad, pad, pad, pad);
            icon = image;
        }
        row.addView(icon, new LinearLayout.LayoutParams(k(30), k(30)));
        UiTextWatcher watcher = new UiTextWatcher(this);
        EditText curEdit = p(L10n.c("сейчас"));
        if (cur >= 0) {
            curEdit.setText(String.valueOf(cur));
        }
        curEdit.addTextChangedListener(watcher);
        LinearLayout.LayoutParams curParams = new LinearLayout.LayoutParams(0, k(32), 1.0f);
        curParams.leftMargin = k(5);
        row.addView(curEdit, curParams);
        TextView arrow = UiKit.l(this, "→", this.v * 10.0f, UiKit.k, false);
        arrow.setGravity(17);
        LinearLayout.LayoutParams arrowParams = new LinearLayout.LayoutParams(-2, -2);
        arrowParams.leftMargin = k(3);
        arrowParams.rightMargin = k(3);
        row.addView(arrow, arrowParams);
        EditText tgtEdit = p(L10n.c("цель"));
        if (tgt >= 0) {
            tgtEdit.setText(String.valueOf(tgt));
        }
        tgtEdit.addTextChangedListener(watcher);
        row.addView(tgtEdit, new LinearLayout.LayoutParams(0, k(32), 1.0f));
        TextView remove = a("×", UiKit.i, L10n.c("Убрать бойца"));
        remove.setOnClickListener(new OverlayQueueRemoveListener(this, row, id));
        LinearLayout.LayoutParams removeParams = new LinearLayout.LayoutParams(k(30), k(30));
        removeParams.leftMargin = k(4);
        row.addView(remove, removeParams);
        curEdit.setTag("cur");
        tgtEdit.setTag("tgt");
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
        rowParams.topMargin = k(4);
        row.setLayoutParams(rowParams);
        return row;
    }

    /** Builds the whole floating pad UI and attaches it to the WindowManager. */
    public final void e() {
        this.c = new FrameLayout(this);
        this.j = new LinearLayout(this);
        this.j.setOrientation(1);
        this.j.setBackground(UiKit.i(UiKit.b, UiKit.l, 18.0f, this));
        this.j.setPadding(UiKit.d(this, 16.0f), UiKit.d(this, 16.0f), UiKit.d(this, 16.0f), UiKit.d(this, 16.0f));
        this.j.setVisibility(8);
        int pad = k(10);
        this.j.setPadding(pad, pad, pad, pad);
        this.c.addView(this.j, new FrameLayout.LayoutParams(this.E, this.F));

        // Floating icon
        ImageView icon = new ImageView(this);
        this.g = icon;
        icon.setImageResource(R.drawable.app_icon_without_background);
        this.g.setScaleType(ImageView.ScaleType.FIT_CENTER);
        this.g.setContentDescription(L10n.c("Меню бота"));
        boolean running = BotState.b;
        this.x = running;
        this.g.setBackground(h(running));
        int iconPad = Math.round(UiKit.d(this, 4.0f) * 1.1f);
        this.g.setPadding(iconPad, iconPad, iconPad, iconPad);
        this.g.setOnTouchListener(new OverlayDragTouchListener(this));
        this.c.addView(this.g, new FrameLayout.LayoutParams(this.D, this.D, 8388659));

        // Status and FPS lines
        LinearLayout statusColumn = new LinearLayout(this);
        statusColumn.setOrientation(1);
        TextView status = new TextView(this);
        this.h = status;
        status.setTextSize(11.0f);
        this.h.setTextColor(UiKit.j);
        this.h.setShadowLayer(3.0f, 0.0f, 0.0f, -16777216);
        this.h.setMaxLines(2);
        this.h.setText(BotState.c);
        this.y = BotState.c == null ? "" : BotState.c;
        this.z = BotState.o;
        this.h.setVisibility(BotState.o ? 0 : 8);
        statusColumn.addView(this.h);
        TextView fps = new TextView(this);
        this.i = fps;
        fps.setTextSize(11.0f);
        this.i.setTextColor(UiKit.g);
        this.i.setShadowLayer(3.0f, 0.0f, 0.0f, -16777216);
        this.i.setMaxLines(2);
        this.i.setVisibility(8);
        statusColumn.addView(this.i);
        FrameLayout.LayoutParams statusParams = new FrameLayout.LayoutParams(-2, -2, 8388659);
        statusParams.leftMargin = UiKit.d(this, 4.0f) + this.D;
        statusParams.topMargin = UiKit.d(this, 10.0f);
        this.c.addView(statusColumn, statusParams);

        // Tabs
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(0);
        tabs.setGravity(17);
        b(tabs, 0, L10n.c("БОТ"));
        b(tabs, 1, L10n.c("ОЧЕРЕДЬ"));
        b(tabs, 2, L10n.c("РАЗМЕР"));
        LinearLayout.LayoutParams tabsParams = new LinearLayout.LayoutParams(-1, -2);
        tabsParams.leftMargin = k(4) + this.D;
        tabsParams.bottomMargin = k(6);
        this.j.addView(tabs, tabsParams);

        // Page 0: bot controls
        LinearLayout pageBot = new LinearLayout(this);
        pageBot.setOrientation(1);
        pageBot.setTag(0);
        pageBot.setGravity(17);
        LinearLayout startRow = new LinearLayout(this);
        startRow.setOrientation(0);
        startRow.setGravity(17);
        this.l = a("▶", UiKit.e, L10n.c("Запустить бота"));
        TextView hide = a("×", UiKit.c, L10n.c("Скрыть пульт"));
        LinearLayout.LayoutParams startParams = new LinearLayout.LayoutParams(k(44), k(44));
        startParams.leftMargin = k(6);
        startRow.addView(this.l, startParams);
        LinearLayout.LayoutParams hideParams = new LinearLayout.LayoutParams(k(44), k(44));
        hideParams.leftMargin = k(6);
        startRow.addView(hide, hideParams);
        this.l.setOnClickListener(new OverlayStartButtonListener(this, 0));
        hide.setOnClickListener(new OverlayStartButtonListener(this, 1));
        pageBot.addView(startRow, UiKit.g(-1, -2, 0, k(4), 0, 0));
        this.j.addView(pageBot, new LinearLayout.LayoutParams(-1, 0, 1.0f));

        // Page 1: brawler grid + queue editor
        LinearLayout pageQueue = new LinearLayout(this);
        pageQueue.setTag(1);
        pageQueue.setOrientation(0);
        LinearLayout leftCol = new LinearLayout(this);
        leftCol.setOrientation(1);
        LinearLayout rightCol = new LinearLayout(this);
        rightCol.setOrientation(1);
        TextView pickTitle = UiKit.l(this, L10n.c("ВЫБОР БОЙЦОВ"), this.v * 10.0f, UiKit.k, true);
        pickTitle.setGravity(17);
        leftCol.addView(pickTitle, UiKit.g(-1, -2, 0, 0, 0, k(4)));
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(1);
        int cell = Math.max(UiKit.d(this, 26.0f), ((this.E / 2) - UiKit.d(this, 34.0f)) / 7);
        LinearLayout currentRow = null;
        List catalog = BrawlerCatalog.a;
        for (int idx = 0; idx < catalog.size(); idx++) {
            if (idx % 7 == 0) {
                LinearLayout newRow = new LinearLayout(this);
                newRow.setOrientation(0);
                newRow.setGravity(1);
                grid.addView(newRow, UiKit.g(-1, -2, 0, k(2), 0, 0));
                currentRow = newRow;
            }
            BrawlerMeta meta = (BrawlerMeta) catalog.get(idx);
            String iconPath = UiKit.c(this, meta);
            View brawlerView;
            if (iconPath != null) {
                brawlerView = UiKit.f(this, iconPath, ImageView.ScaleType.FIT_CENTER);
            } else {
                TextView letter = UiKit.l(this, meta.c.isEmpty() ? "?" : meta.c.substring(0, 1),
                        this.v * 12.0f, UiKit.j, true);
                letter.setGravity(17);
                brawlerView = letter;
            }
            String id = meta.a;
            brawlerView.setTag(id);
            brawlerView.setOnClickListener(UiClickActions.forOverlayQueue(this, meta));
            c(brawlerView, id);
            LinearLayout.LayoutParams cellParams = new LinearLayout.LayoutParams(cell, cell);
            cellParams.leftMargin = k(2);
            cellParams.rightMargin = k(2);
            currentRow.addView(brawlerView, cellParams);
        }
        this.m = grid;
        ScrollView gridScroll = new ScrollView(this);
        gridScroll.setFillViewport(true);
        gridScroll.addView(this.m, new FrameLayout.LayoutParams(-1, -2));
        leftCol.addView(gridScroll, new LinearLayout.LayoutParams(-1, 0, 1.0f));

        TextView queueTitle = UiKit.l(this, L10n.c("ОЧЕРЕДЬ · КУБКИ"), this.v * 10.0f, UiKit.k, true);
        queueTitle.setGravity(17);
        rightCol.addView(queueTitle, UiKit.g(-1, -2, 0, 0, 0, k(4)));
        this.n = new LinearLayout(this);
        this.n.setOrientation(1);
        ScrollView queueScroll = new ScrollView(this);
        queueScroll.setFillViewport(true);
        queueScroll.addView(this.n, new FrameLayout.LayoutParams(-1, -2));
        rightCol.addView(queueScroll, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        TextView toast = UiKit.l(this, "", this.v * 10.0f, UiKit.g, true);
        this.k = toast;
        toast.setGravity(17);
        this.k.setVisibility(8);
        LinearLayout.LayoutParams toastParams = new LinearLayout.LayoutParams(-1, -2);
        toastParams.topMargin = k(4);
        rightCol.addView(this.k, toastParams);
        LinearLayout.LayoutParams leftParams = new LinearLayout.LayoutParams(0, -1, 1.0f);
        leftParams.rightMargin = k(6);
        pageQueue.addView(leftCol, leftParams);
        pageQueue.addView(rightCol, new LinearLayout.LayoutParams(0, -1, 1.0f));
        this.j.addView(pageQueue, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        i();

        // Page 2: size sliders
        LinearLayout pageSize = new LinearLayout(this);
        pageSize.setOrientation(1);
        pageSize.setTag(2);
        pageSize.setGravity(1);
        TextView sizeTitle = UiKit.l(this, L10n.c("РАЗМЕР МЕНЮ (dp)"), this.v * 11.0f, UiKit.j, true);
        sizeTitle.setGravity(17);
        pageSize.addView(sizeTitle, UiKit.g(-1, -2, 0, 0, 0, k(8)));
        Profile profile = ProfileStore.a(this);
        int widthDp = profile.p;
        if (widthDp <= 0) {
            widthDp = 560;
        }
        int heightDp = profile.q;
        if (heightDp <= 0) {
            heightDp = 320;
        }
        this.q = Math.max(240, Math.min(2000, widthDp));
        this.r = Math.max(160, Math.min(1400, heightDp));
        int labelColor = UiKit.k;
        int valueColor = UiKit.j;
        LinearLayout widthRow = new LinearLayout(this);
        widthRow.setOrientation(0);
        widthRow.setGravity(16);
        widthRow.addView(UiKit.l(this, L10n.c("ШИРИНА"), this.v * 10.0f, labelColor, true),
                new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView widthValue = UiKit.l(this, this.q + " dp", this.v * 10.0f, valueColor, true);
        this.o = widthValue;
        widthRow.addView(widthValue, new LinearLayout.LayoutParams(-2, -2));
        pageSize.addView(widthRow, UiKit.g(-1, -2, 0, 0, 0, k(4)));
        pageSize.addView(o(240, 2000, this.q, true), UiKit.g(-1, -2, 0, 0, 0, k(10)));
        LinearLayout heightRow = new LinearLayout(this);
        heightRow.setOrientation(0);
        heightRow.setGravity(16);
        heightRow.addView(UiKit.l(this, L10n.c("ВЫСОТА"), this.v * 10.0f, labelColor, true),
                new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView heightValue = UiKit.l(this, this.r + " dp", this.v * 10.0f, valueColor, true);
        this.p = heightValue;
        heightRow.addView(heightValue, new LinearLayout.LayoutParams(-2, -2));
        pageSize.addView(heightRow, UiKit.g(-1, -2, 0, 0, 0, k(4)));
        pageSize.addView(o(160, 1400, this.r, false), UiKit.g(-1, -2, 0, 0, 0, k(10)));
        TextView hint = UiKit.l(this, L10n.c("размер меняется сразу"), this.v * 9.0f, labelColor, false);
        hint.setGravity(17);
        pageSize.addView(hint, UiKit.g(-1, -2, 0, k(6), 0, 0));
        this.j.addView(pageSize, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        n(this.u);

        GradientTextView credits = new GradientTextView(this);
        credits.setText("made by tg @mechabrawl_ai");
        credits.setTextSize(this.v * 11.0f);
        credits.setGravity(17);
        LinearLayout.LayoutParams creditParams = new LinearLayout.LayoutParams(-1, -2);
        creditParams.topMargin = k(4);
        this.j.addView(credits, creditParams);

        WindowManager.LayoutParams padParams = new WindowManager.LayoutParams(-2, -2, 2038, 264, -3);
        this.b = padParams;
        padParams.gravity = 8388659;
        padParams.x = UiKit.d(this, 16.0f);
        this.b.y = UiKit.d(this, 54.0f);
        int sdk = Build.VERSION.SDK_INT;
        if (sdk >= 28) {
            this.b.layoutInDisplayCutoutMode = 1;
        }
        f();
        this.a.addView(this.c, this.b);
        this.d = new OverlayCanvas(this);
        WindowManager.LayoutParams canvasParams = new WindowManager.LayoutParams(-1, -1, 2038, 16777496, -3);
        this.e = canvasParams;
        canvasParams.gravity = 8388659;
        if (sdk >= 28) {
            canvasParams.layoutInDisplayCutoutMode = 1;
        }
        this.f = false;
        this.c.postDelayed(this.M, 300L);
    }

    /** Keeps the pad window inside the screen bounds. */
    public final void f() {
        if (this.b == null) {
            return;
        }
        int min = UiKit.d(this, 4.0f);
        int margin = this.D;
        int maxX = (this.B - margin) - min;
        int maxY = (this.C - margin) - min;
        WindowManager.LayoutParams params = this.b;
        if (params.x < min) {
            params.x = min;
        }
        if (params.x > maxX) {
            params.x = Math.max(maxX, min);
        }
        WindowManager.LayoutParams params2 = this.b;
        if (params2.y < min) {
            params2.y = min;
        }
        if (params2.y > maxY) {
            params2.y = Math.max(maxY, min);
        }
    }

    /** Shows a transient toast line inside the pad. */
    public final void g(int color, String text) {
        TextView toast = this.k;
        if (toast == null) {
            return;
        }
        toast.setText(text);
        this.k.setTextColor(color);
        this.k.setVisibility(0);
        this.c.postDelayed(new OverlayRefreshRunnable(this, 0), 2000L);
    }

    public final GradientDrawable h(boolean running) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(1);
        drawable.setColor(running ? 1728009847 : -1727589856);
        drawable.setStroke(UiKit.d(this, running ? 3.0f : 1.0f), running ? UiKit.i : UiKit.l);
        return drawable;
    }

    /** Reloads the brawler queue rows from the saved profile. */
    public final void i() {
        LinearLayout queue = this.n;
        if (queue == null) {
            return;
        }
        this.s = true;
        try {
            queue.removeAllViews();
            this.G.clear();
            for (Object item : ProfileStore.a(this).c) {
                BrawlerPick pick = (BrawlerPick) item;
                this.n.addView(d(pick.a, pick.b, pick.c));
                BrawlerMeta meta = BrawlerCatalog.b(pick.a);
                if (meta != null) {
                    this.G.add(meta.a);
                }
            }
            this.s = false;
        } catch (Throwable th) {
            this.s = false;
            throw th;
        }
    }

    /** Refreshes the selection highlight of the brawler grid. */
    public final void j() {
        if (this.m == null) {
            return;
        }
        for (int i = 0; i < this.m.getChildCount(); i++) {
            LinearLayout row = (LinearLayout) this.m.getChildAt(i);
            for (int j = 0; j < row.getChildCount(); j++) {
                View child = row.getChildAt(j);
                c(child, (String) child.getTag());
            }
        }
    }

    public final int k(int dp) {
        return Math.round(UiKit.d(this, dp) * this.v);
    }

    /** Collects edited trophy values from the queue rows and saves the profile. */
    public final void l() {
        if (this.s || this.n == null) {
            return;
        }
        ArrayList picks = new ArrayList();
        for (int i = 0; i < this.n.getChildCount(); i++) {
            LinearLayout row = (LinearLayout) this.n.getChildAt(i);
            String id = (String) row.getTag();
            if (id == null || id.isEmpty()) {
                continue;
            }
            int cur = -1;
            int tgt = -1;
            for (int j = 0; j < row.getChildCount(); j++) {
                View child = row.getChildAt(j);
                if (child instanceof EditText) {
                    EditText edit = (EditText) child;
                    int value;
                    try {
                        value = Integer.parseInt(edit.getText().toString().trim());
                    } catch (NumberFormatException unused) {
                        value = -1;
                    }
                    if ("cur".equals(edit.getTag())) {
                        cur = value;
                    } else if ("tgt".equals(edit.getTag())) {
                        tgt = value;
                    }
                }
            }
            picks.add(new BrawlerPick(id, cur, tgt));
        }
        Profile profile = ProfileStore.a(this);
        String mode = profile.a;
        String map = profile.b;
        Profile toSave = ProfileStore.a(this);
        toSave.a = mode;
        toSave.b = map;
        ArrayList list = toSave.c;
        list.clear();
        list.addAll(picks);
        ProfileStore.b(this, toSave);
        BotState.l = true;
    }

    /** Opens/closes the pad panel. */
    public final void m(boolean open) {
        this.t = open;
        LinearLayout panel = this.j;
        panel.setVisibility(open ? 0 : 8);
        Motion.panel(panel, open);
        this.b.flags = open ? 288 : 264;
        f();
        this.a.updateViewLayout(this.c, this.b);
        if (open) {
            n(this.u);
            i();
            j();
            this.c.post(new OverlayRefreshRunnable(this, 2));
        }
    }

    /** Shows only the page with the given tag. */
    public final void n(int page) {
        for (int i = 0; i < this.j.getChildCount(); i++) {
            View child = this.j.getChildAt(i);
            Object tag = child.getTag();
            if (tag instanceof Integer) {
                child.setVisibility(((Integer) tag).intValue() == page ? 0 : 8);
            }
        }
    }

    public final SeekBar o(int min, int max, int value, boolean isWidth) {
        SeekBar seekBar = new SeekBar(this);
        seekBar.setMax(max - min);
        seekBar.setProgress(Math.max(min, Math.min(max, value)) - min);
        seekBar.setOnSeekBarChangeListener(new MenuSizeSeekListener(this, min, isWidth));
        return seekBar;
    }

    @Override // android.app.Service
    public final IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public final void onCreate() {
        super.onCreate();
        if (N) {
            stopSelf();
            return;
        }
        N = true;
        L10n.a(this);
        this.a = (WindowManager) getSystemService(WindowManager.class);
        DisplayMetrics displayMetrics = getResources().getDisplayMetrics();
        this.B = displayMetrics.widthPixels;
        this.C = displayMetrics.heightPixels;
        this.D = Math.round(UiKit.d(this, 48.0f) * 1.1f);
        Profile profile = ProfileStore.a(this);
        if (profile.o <= 0) {
            profile.o = 100;
            ProfileStore.b(this, profile);
        }
        this.v = Math.max(60, Math.min(160, profile.o)) / 100.0f;
        int widthDp = profile.p;
        if (widthDp <= 0) {
            widthDp = 560;
        }
        int heightDp = profile.q;
        if (heightDp <= 0) {
            heightDp = 320;
        }
        this.E = UiKit.d(this, widthDp);
        this.F = UiKit.d(this, heightDp);
        e();
    }

    @Override // android.app.Service
    public final void onDestroy() {
        FrameLayout root = this.c;
        if (root != null) {
            root.removeCallbacks(this.M);
            try {
                this.a.removeView(this.c);
            } catch (RuntimeException unused) {
            }
            this.c = null;
        }
        OverlayCanvas canvas = this.d;
        if (canvas != null) {
            if (this.f) {
                try {
                    this.a.removeView(canvas);
                } catch (RuntimeException unused2) {
                }
                this.f = false;
            }
            this.d = null;
        }
        BotState.L = 0;
        BotState.M = 0;
        BotState.N = 0;
        BotState.O = 0;
        N = false;
        super.onDestroy();
    }

    @Override // android.app.Service
    public final int onStartCommand(Intent intent, int flags, int startId) {
        return 1;
    }

    public final EditText p(String hint) {
        EditText edit = new EditText(this);
        edit.setHint(hint);
        edit.setTextColor(UiKit.j);
        edit.setHintTextColor(UiKit.k);
        edit.setTextSize(this.v * 11.0f);
        edit.setSingleLine(true);
        edit.setBackground(UiKit.i(UiKit.c, UiKit.l, 10.0f, this));
        int pad = k(8);
        edit.setPadding(pad, pad, pad, pad);
        edit.setInputType(4098);
        return edit;
    }

    /** Periodic 500 ms refresh: bounds, icon state, prefs toggles, status/FPS, debug canvas. */
    public final void q() {
        FrameLayout root = this.c;
        if (root == null) {
            return;
        }
        int[] location = new int[2];
        root.getLocationOnScreen(location);
        int x = location[0];
        int y = location[1];
        int right = this.c.getWidth() + x;
        int bottom = this.c.getHeight() + location[1];
        BotState.L = x;
        BotState.M = y;
        BotState.N = right;
        BotState.O = bottom;
        if (this.x != BotState.b) {
            boolean running = BotState.b;
            this.x = running;
            this.g.setBackground(h(running));
        }
        SharedPreferences prefs = getSharedPreferences("botsim_profile", 0);
        BotState.n = prefs.getBoolean("showTapDebug", false);
        BotState.o = prefs.getBoolean("showBotState", false);
        BotState.p = prefs.getBoolean("autoClicker", false);
        if (this.h != null) {
            String status = BotState.c == null ? "" : BotState.c;
            if (!status.equals(this.y) || BotState.o != this.z) {
                this.y = status;
                this.z = BotState.o;
                this.h.setText(status);
                this.h.setVisibility(BotState.o ? 0 : 8);
            }
        }
        if (this.i != null) {
            if (prefs.getBoolean("showFps", true)) {
                String text = String.format(Locale.US, "%.1f FPS · %.0f ms",
                        Float.valueOf(BotState.g), Float.valueOf(BotState.h + BotState.f + BotState.i));
                if (!text.equals(this.A)) {
                    this.A = text;
                    this.i.setText(text);
                }
                if (this.i.getVisibility() != 0) {
                    this.i.setVisibility(0);
                }
            } else if (this.i.getVisibility() != 8) {
                this.i.setVisibility(8);
            }
        }
        TextView start = this.l;
        if (start != null) {
            start.setEnabled(!BotState.b);
            this.l.setAlpha(BotState.b ? 0.45f : 1.0f);
        }
        if (this.d != null) {
            boolean showCanvas = BotState.m || BotState.n;
            try {
                if (!showCanvas) {
                    if (this.f) {
                        this.a.removeView(this.d);
                        this.f = false;
                    }
                } else if (!this.f) {
                    this.a.addView(this.d, this.e);
                    this.f = true;
                }
                this.d.invalidate();
            } catch (RuntimeException unused) {
            }
        }
    }
}
