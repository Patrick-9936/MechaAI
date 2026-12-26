package com.projectvoid.botsim;

import android.content.Context;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Space;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Brawler picker page logic:
 * - static {@link #bind} builds one row of the brawler list (used by Rows adapter),
 * - run(): MODE_SEARCH filters/renders the list from the search box;
 *           MODE_TOGGLE_STYLE updates the toggle background according to its boolean state.
 * (was BrawlerPickerController)
 */
public final class BrawlerPickerController implements Runnable {
    public static final int MODE_SEARCH = 3;
    public static final int MODE_TOGGLE_STYLE = 2;

    public final int a;
    public final MainActivity d;
    public final Object b;
    public final Object c;

    /** Search-list controller (MODE_SEARCH). */
    public BrawlerPickerController(MainActivity activity, LinearLayout list, EditText search) {
        this.a = MODE_SEARCH;
        this.d = activity;
        this.b = list;
        this.c = search;
    }

    /** Toggle-style controller (MODE_TOGGLE_STYLE). */
    public BrawlerPickerController(MainActivity activity, TextView toggle, boolean[] state) {
        this.a = MODE_TOGGLE_STYLE;
        this.d = activity;
        this.b = toggle;
        this.c = state;
    }

    /**
     * Builds one brawler row inside {@code linearLayout}.
     * The rarity header is shown only when the rarity differs from the previous item.
     */
    public static void bind(Context context, LinearLayout linearLayout, Object obj, Object obj2) {
        MainActivity mainActivity = (MainActivity) context;
        BrawlerMeta meta = (BrawlerMeta) obj;
        Object prevD = obj2 != null ? ((BrawlerMeta) obj2).d : null;
        boolean sameRarity = meta.d.equals(prevD);
        String rarity = meta.d;
        if (!sameRarity) {
            TextView header = UiKit.k(mainActivity, rarity, 10.0f, meta.e, 3, true);
            header.setPadding(UiKit.d(mainActivity, 3.0f), UiKit.d(mainActivity, 15.0f), 0, UiKit.d(mainActivity, 7.0f));
            linearLayout.addView(header);
        }
        BrawlerPick pick = null;
        for (Object item : mainActivity.e) {
            BrawlerPick candidate = (BrawlerPick) item;
            if (candidate.a.equals(meta.b)) {
                pick = candidate;
                break;
            }
        }
        boolean selected = pick != null;
        LinearLayout rowContainer = mainActivity.p();
        LinearLayout row = mainActivity.j();
        row.setGravity(16);
        row.setPadding(UiKit.d(mainActivity, 10.0f), UiKit.d(mainActivity, 8.0f),
                UiKit.d(mainActivity, 12.0f), UiKit.d(mainActivity, 8.0f));
        int bg = selected ? -15387830 : UiKit.b;
        int strokeDp = selected ? 2 : 1;
        int color = meta.e;
        row.setBackground(UiKit.b(bg, color, 14.0f, strokeDp, mainActivity));
        String iconPath = UiKit.c(mainActivity, meta);
        View iconView;
        if (iconPath != null) {
            ImageView icon = Rows.icon(mainActivity, iconPath, ImageView.ScaleType.FIT_CENTER);
            icon.setBackground(UiKit.a(color, 13.0f, mainActivity));
            int pad = UiKit.d(mainActivity, 3.0f);
            icon.setPadding(pad, pad, pad, pad);
            iconView = icon;
        } else {
            TextView letter = UiKit.k(mainActivity, meta.b.substring(0, 1), 22.0f, UiKit.j, 17, true);
            letter.setBackground(UiKit.a(color, 13.0f, mainActivity));
            iconView = letter;
        }
        row.addView(iconView, UiKit.g(UiKit.d(mainActivity, 48.0f), UiKit.d(mainActivity, 48.0f), new int[0]));
        LinearLayout texts = mainActivity.p();
        texts.setPadding(UiKit.d(mainActivity, 12.0f), 0, 0, 0);
        int white = UiKit.j;
        texts.addView(UiKit.k(mainActivity, meta.b, 15.0f, white, 3, true));
        texts.addView(UiKit.k(mainActivity, rarity, 9.0f, color, 3, true), mainActivity.o(3));
        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
        row.addView(UiKit.k(mainActivity, selected ? "✓" : "+", 18.0f,
                selected ? UiKit.d : UiKit.k, 17, true),
                UiKit.g(UiKit.d(mainActivity, 36.0f), UiKit.d(mainActivity, 36.0f), new int[0]));
        row.setOnClickListener(new UiClickActions(mainActivity, meta));
        rowContainer.addView(row);
        if (selected && mainActivity.e.size() > 1) {
            LinearLayout trophyRow = mainActivity.j();
            trophyRow.setPadding(UiKit.d(mainActivity, 10.0f), UiKit.d(mainActivity, 6.0f),
                    UiKit.d(mainActivity, 10.0f), UiKit.d(mainActivity, 2.0f));
            int hint = UiKit.k;
            int inputBg = UiKit.c;
            int inputStroke = UiKit.l;
            EditText cur = new EditText(mainActivity);
            cur.setHint(L10n.c("Кубки сейчас"));
            cur.setHintTextColor(hint);
            cur.setTextColor(white);
            cur.setTextSize(12.0f);
            cur.setInputType(2);
            cur.setSingleLine(true);
            cur.setPadding(UiKit.d(mainActivity, 10.0f), UiKit.d(mainActivity, 6.0f),
                    UiKit.d(mainActivity, 10.0f), UiKit.d(mainActivity, 6.0f));
            cur.setBackground(UiKit.b(inputBg, inputStroke, 10.0f, 1, mainActivity));
            if (pick.b >= 0) {
                cur.setText(String.valueOf(pick.b));
            }
            cur.addTextChangedListener(new TrophyTextWatcher(pick, 0));
            trophyRow.addView(cur, new LinearLayout.LayoutParams(0, UiKit.d(mainActivity, 40.0f), 1.0f));
            trophyRow.addView(new Space(mainActivity), UiKit.g(UiKit.d(mainActivity, 8.0f), 1, new int[0]));
            EditText tgt = new EditText(mainActivity);
            tgt.setHint(L10n.c("Кубки цель"));
            tgt.setHintTextColor(hint);
            tgt.setTextColor(white);
            tgt.setTextSize(12.0f);
            tgt.setInputType(2);
            tgt.setSingleLine(true);
            tgt.setPadding(UiKit.d(mainActivity, 10.0f), UiKit.d(mainActivity, 6.0f),
                    UiKit.d(mainActivity, 10.0f), UiKit.d(mainActivity, 6.0f));
            tgt.setBackground(UiKit.b(inputBg, inputStroke, 10.0f, 1, mainActivity));
            if (pick.c >= 0) {
                tgt.setText(String.valueOf(pick.c));
            }
            tgt.addTextChangedListener(new TrophyTextWatcher(pick, 1));
            trophyRow.addView(tgt, new LinearLayout.LayoutParams(0, UiKit.d(mainActivity, 40.0f), 1.0f));
            rowContainer.addView(trophyRow, mainActivity.o(4));
        }
        linearLayout.addView(rowContainer, new LinearLayout.LayoutParams(-1, -2));
        linearLayout.addView(new Space(mainActivity),
                UiKit.g(1, UiKit.d(mainActivity, 7.0f), new int[0]));
    }

    @Override // java.lang.Runnable
    public final void run() {
        switch (this.a) {
            case MODE_SEARCH: {
                MainActivity activity = this.d;
                String query = ((EditText) this.c).getText().toString();
                LinearLayout listView = (LinearLayout) this.b;
                String lower = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
                List items = BrawlerCatalog.a;
                if (!lower.isEmpty()) {
                    ArrayList filtered = new ArrayList();
                    for (Object item : items) {
                        BrawlerMeta meta = (BrawlerMeta) item;
                        if (meta.b.toLowerCase(Locale.ROOT).contains(lower)
                                || meta.a.contains(lower)
                                || meta.d.toLowerCase(Locale.ROOT).contains(lower)) {
                            filtered.add(meta);
                        }
                    }
                    items = filtered;
                }
                if (items.isEmpty()) {
                    listView.removeAllViews();
                    if (listView.getChildCount() == 0) {
                        listView.addView(UiKit.k(activity, L10n.c("Бойцы не найдены"), 12.0f,
                                UiKit.k, 17, false), activity.o(26));
                    }
                } else {
                    Rows.display(listView, items);
                }
                break;
            }
            case MODE_TOGGLE_STYLE: {
                TextView toggle = (TextView) this.b;
                boolean[] state = (boolean[]) this.c;
                toggle.setBackground(UiKit.a(state[0] ? UiKit.d : UiKit.c, 11.0f, this.d));
                break;
            }
            default:
                break;
        }
    }
}
