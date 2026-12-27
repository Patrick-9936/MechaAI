package com.projectvoid.botsim;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;
import android.widget.Toast;
import com.projectvoid.botsim.protection.ProtectionConfig;
import com.projectvoid.botsim.protection.ProtectionManager;
import java.util.ArrayList;
import java.util.Locale;

/**
 * Main screen: HOME / STATS / SETTINGS tabs plus the brawler picker page, all built
 * programmatically. Starts CaptureService + OverlayService after MediaProjection consent.
 */
public final class MainActivity extends Activity {
    private static final boolean SHOW_AUTOCLICKER = false;
    public LinearLayout a;
    public BrawlerPickerController b;
    public FrameLayout c;
    public int d;
    public ArrayList e;
    public Profile f;
    private Profile rowProfile;
    public boolean updatingLanguage;

    /** Debug status line shown in the ADB test dialog. */
    public static String a() {
        String controller;
        StringBuilder sb = new StringBuilder("SHIZUKU: ");
        sb.append(ShizukuState.c);
        sb.append(AdbInput.l() ? L10n.c("\nADB-ВВОД АКТИВЕН · ") : "\nADB: ");
        AdbInput adb = AdbInput.K;
        if (adb == null) {
            controller = L10n.c("нет контроллера");
        } else {
            controller = adb.a != null ? "UserService" : L10n.c("прямой binder");
        }
        StringBuilder sb2 = new StringBuilder();
        sb2.append(AdbInput.N);
        sb2.append(" [");
        sb2.append(controller);
        String extra = "";
        if (adb != null) {
            StringBuilder sb3 = new StringBuilder(", fails=");
            sb3.append(adb.g);
            sb3.append(adb.h ? ", DEGRADED" : "");
            extra = sb3.toString();
        }
        sb2.append(extra);
        sb2.append("] · bind: ");
        sb2.append(AdbInput.O);
        sb.append(sb2.toString());
        return sb.toString();
    }

    public final LinearLayout.LayoutParams b() {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = UiKit.d(this, 10.0f);
        layoutParams.bottomMargin = UiKit.d(this, 12.0f);
        return layoutParams;
    }

    public final LinearLayout c() {
        LinearLayout layout = p();
        layout.setPadding(UiKit.d(this, 16.0f), UiKit.d(this, 15.0f), UiKit.d(this, 16.0f), UiKit.d(this, 15.0f));
        layout.setBackground(UiKit.b(UiKit.b, UiKit.l, 16.0f, 1, this));
        return layout;
    }

    /** Generic "title + subtitle + action chip" row (input mode selector). */
    public final LinearLayout d(String str, String str2, String str3) {
        boolean selected = str3.equals(ProfileStore.a(this).n);
        LinearLayout row = j();
        row.setGravity(16);
        row.setPadding(0, UiKit.d(this, 7.0f), 0, UiKit.d(this, 7.0f));
        LinearLayout texts = p();
        texts.addView(UiKit.k(this, str, 13.0f, selected ? UiKit.d : UiKit.j, 3, true));
        int secondary = UiKit.k;
        texts.addView(UiKit.k(this, str2, 10.0f, secondary, 3, false), o(2));
        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
        String chipText = L10n.c(selected ? "ВЫБРАНО" : "ВЫБРАТЬ");
        int chipColor = selected ? UiKit.a : secondary;
        TextView chip = UiKit.k(this, chipText, 9.0f, chipColor, 17, true);
        chip.setBackground(UiKit.a(selected ? UiKit.d : UiKit.c, 11.0f, this));
        chip.setPadding(UiKit.d(this, 12.0f), UiKit.d(this, 8.0f), UiKit.d(this, 12.0f), UiKit.d(this, 8.0f));
        chip.setOnClickListener(new UiClickActions(this, str3));
        row.addView(chip);
        return row;
    }

    /** Language row ("Русский" / "English"). */
    public final LinearLayout e(String str, final String str2) {
        boolean selected = str2.equals(ProfileStore.a(this).z);
        LinearLayout row = j();
        row.setGravity(16);
        row.setPadding(0, UiKit.d(this, 7.0f), 0, UiKit.d(this, 7.0f));
        row.addView(UiKit.k(this, str, 13.0f, selected ? UiKit.d : UiKit.j, 3, true),
                new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView chip = UiKit.k(this, L10n.c(selected ? "ВЫБРАНО" : "ВЫБРАТЬ"), 9.0f,
                selected ? UiKit.a : UiKit.k, 17, true);
        chip.setBackground(UiKit.a(selected ? UiKit.d : UiKit.c, 11.0f, this));
        chip.setPadding(UiKit.d(this, 12.0f), UiKit.d(this, 8.0f), UiKit.d(this, 12.0f), UiKit.d(this, 8.0f));
        chip.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                if (str2.equals(L10n.a)) {
                    return;
                }
                Profile profile = ProfileStore.a(MainActivity.this);
                profile.z = str2;
                ProfileStore.b(MainActivity.this, profile);
                L10n.a = str2;
                MainActivity.this.f = profile;
                int offset = WindowInsetsHelper.offset(MainActivity.this.c);
                MainActivity.this.updatingLanguage = true;
                MainActivity.this.m(MainActivity.this.d);
                MainActivity.this.updatingLanguage = false;
                WindowInsetsHelper.restore(MainActivity.this.c, offset);
            }
        });
        row.addView(chip);
        return row;
    }

    /** Stat card. */
    public final LinearLayout f(String str, int color, String value) {
        LinearLayout card = c();
        card.setGravity(17);
        card.addView(UiKit.k(this, value, 25.0f, color, 17, true));
        card.addView(UiKit.k(this, str, 9.0f, UiKit.k, 17, true), o(7));
        return card;
    }

    /** Bottom navigation tab. */
    public final TextView g(int page, String label) {
        int current = this.d;
        boolean selected = true;
        if (current != page && (page != 0 || current != 1)) {
            selected = false;
        }
        TextView tab = UiKit.k(this, label, 10.0f, selected ? UiKit.d : UiKit.k, 17, true);
        if (selected) {
            tab.setBackground(UiKit.a(572707781, 13.0f, this));
        }
        tab.setOnClickListener(new TabClickActions(this, page));
        return tab;
    }

    /** Opens the calibration screen, requesting overlay permission first if needed. */
    public final void h() {
        if (Settings.canDrawOverlays(this)) {
            startActivity(new Intent(this, CalibrationActivity.class));
            return;
        }
        Toast.makeText(this, L10n.c("Разрешите отображение поверх окон"), 1).show();
        startActivity(new Intent("android.settings.action.MANAGE_OVERLAY_PERMISSION",
                Uri.parse("package:" + getPackageName())));
    }

    public final LinearLayout i() {
        LinearLayout layout = p();
        layout.setPadding(UiKit.d(this, 16.0f), UiKit.d(this, 14.0f), UiKit.d(this, 16.0f), UiKit.d(this, 86.0f));
        return layout;
    }

    public final LinearLayout j() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(0);
        return layout;
    }

    public final ScrollView k() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setClipToPadding(false);
        scrollView.setVerticalScrollBarEnabled(false);
        return scrollView;
    }

    public final LinearLayout l(String str, String str2) {
        LinearLayout section = p();
        section.setPadding(0, UiKit.d(this, 18.0f), 0, UiKit.d(this, 9.0f));
        section.addView(UiKit.k(this, str, 11.0f, UiKit.j, 3, true));
        if (!TextUtils.isEmpty(str2)) {
            section.addView(UiKit.k(this, str2, 10.0f, UiKit.k, 3, false), o(3));
        }
        return section;
    }

    public void lambda$brawlerPage$6(View view) {
        this.f.c.clear();
        this.f.c.addAll(this.e);
        ProfileStore.b(this, this.f);
        this.e = null;
        m(0);
    }

    public void lambda$homePage$2(View view) {
        h();
    }

    public void lambda$homePage$3(View view) {
        String state;
        if (!AdbInput.l() && !AccessibilityUtils.a(this)) {
            StringBuilder sb = new StringBuilder();
            sb.append(L10n.c("Служба жестов не обнаружена системой (состояние: "));
            if (BotAccessibilityService.d()) {
                state = "подключена";
            } else {
                state = AccessibilityUtils.a(this) ? "включена, ожидается подключение Android" : "не включена";
            }
            sb.append(state);
            sb.append(")");
            Toast.makeText(this, sb.toString(), 1).show();
            startActivity(new Intent("android.settings.ACCESSIBILITY_SETTINGS"));
            return;
        }
        if (!AdbInput.l() && !BotAccessibilityService.d()) {
            Toast.makeText(this, L10n.c("Служба включена — Android завершает подключение"), 0).show();
        }
        if (Settings.canDrawOverlays(this)) {
            startActivityForResult(((MediaProjectionManager) getSystemService("media_projection"))
                    .createScreenCaptureIntent(), 4201);
            return;
        }
        startActivity(new Intent("android.settings.action.MANAGE_OVERLAY_PERMISSION",
                Uri.parse("package:" + getPackageName())));
    }

    public void lambda$settingsPage$14(View view) {
        h();
    }

    public void lambda$settingsPage$15(View view) {
        startActivity(new Intent("android.settings.ACCESSIBILITY_SETTINGS"));
    }

    public void lambda$settingsPage$16(View view) {
        startActivity(new Intent("android.settings.action.MANAGE_OVERLAY_PERMISSION",
                Uri.parse("package:" + getPackageName())));
    }

    /** Renders page {@code i}: 0 home, 1 brawler picker, 3 stats, 4 settings. */
    public final void m(int i) {
        View pageView;
        if (this.d == 1 && i != 1) {
            this.e = null;
        }
        this.d = i;
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(UiKit.a);
        FrameLayout content = new FrameLayout(this);
        this.c = content;
        root.addView(content, UiKit.g(-1, -1, new int[0]));
        LinearLayout nav = j();
        nav.setPadding(UiKit.d(this, 4.0f), UiKit.d(this, 4.0f), UiKit.d(this, 4.0f), UiKit.d(this, 4.0f));
        int navBg = UiKit.b;
        nav.setBackground(UiKit.a(navBg, 17.0f, this));
        nav.addView(g(0, L10n.c("ГЛАВНАЯ")), new LinearLayout.LayoutParams(-1, -1, 1.0f));
        nav.addView(g(3, L10n.c("СТАТИСТИКА")), new LinearLayout.LayoutParams(-1, -1, 1.0f));
        nav.addView(g(4, L10n.c("НАСТРОЙКИ")), new LinearLayout.LayoutParams(-1, -1, 1.0f));
        this.a = nav;
        FrameLayout.LayoutParams navParams = new FrameLayout.LayoutParams(-1, UiKit.d(this, 62.0f), 80);
        navParams.setMargins(UiKit.d(this, 14.0f), 0, UiKit.d(this, 14.0f), UiKit.d(this, 12.0f));
        root.addView(this.a, navParams);
        WindowInsetsHelper.attach(this, root);
        setContentView(root);
        Motion.window(this);

        if (i == 0) {
            ScrollView scroll = k();
            LinearLayout container = i();
            scroll.addView(container);
            LinearLayout header = j();
            header.setGravity(16);
            ImageView icon = new ImageView(this);
            icon.setImageResource(R.drawable.app_icon_without_background);
            ImageView.ScaleType scaleType = ImageView.ScaleType.FIT_CENTER;
            icon.setScaleType(scaleType);
            header.addView(icon, UiKit.g(UiKit.d(this, 44.0f), UiKit.d(this, 44.0f), new int[0]));
            int titleColor = UiKit.j;
            TextView title = UiKit.k(this, "Mecha AI Free", 22.0f, titleColor, 3, true);
            title.setPadding(UiKit.d(this, 12.0f), 0, 0, 0);
            header.addView(title);
            container.addView(header, o(6));
            GradientTextView creator = new GradientTextView(this);
            creator.setText("real creator tg @mechabrawl_ai");
            creator.setTextSize(12.0f);
            creator.setGravity(17);
            container.addView(creator, o(8));
            BrawlerMeta meta = BrawlerCatalog.b(this.f.c.isEmpty() ? null : ((BrawlerPick) this.f.c.get(0)).a);
            LinearLayout cardWrap = p();
            String cardTitle = L10n.c("БОЕЦ");
            String name = meta.b;
            String sub = this.f.c.size() > 1
                    ? String.format(L10n.c("+ ещё %d"), Integer.valueOf(this.f.c.size() - 1))
                    : meta.d;
            UiRunnable openPicker = new UiRunnable(UiRunnable.ACTION_OPEN_BRAWLER_PAGE, this);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(1);
            card.setGravity(17);
            card.setPadding(UiKit.d(this, 12.0f), UiKit.d(this, 12.0f), UiKit.d(this, 12.0f), UiKit.d(this, 12.0f));
            int rarityColor = meta.e;
            card.setBackground(UiKit.b(navBg, rarityColor, 16.0f, 1, this));
            String iconPath = UiKit.c(this, meta);
            if (iconPath != null) {
                ImageView brawlerIcon = UiKit.f(this, iconPath, scaleType);
                brawlerIcon.setBackground(UiKit.a(rarityColor, 13.0f, this));
                int pad = UiKit.d(this, 4.0f);
                brawlerIcon.setPadding(pad, pad, pad, pad);
                card.addView(brawlerIcon, UiKit.g(UiKit.d(this, 44.0f), UiKit.d(this, 44.0f), new int[0]));
            } else {
                String letter = meta.b;
                card.addView(UiKit.k(this, letter.isEmpty() ? "?" : letter.substring(0, 1), 30.0f, rarityColor, 17, true),
                        UiKit.g(-1, UiKit.d(this, 38.0f), new int[0]));
            }
            card.addView(UiKit.k(this, cardTitle, 10.0f, UiKit.k, 17, true));
            TextView nameView = UiKit.k(this, name, 16.0f, titleColor, 17, true);
            nameView.setMaxLines(1);
            card.addView(nameView, o(4));
            TextView subView = UiKit.k(this, sub, 9.0f, rarityColor, 17, true);
            subView.setMaxLines(1);
            card.addView(subView, o(5));
            card.setOnClickListener(new RunnableOnClickListener(openPicker));
            cardWrap.addView(card, UiKit.g(-1, UiKit.d(this, 126.0f), new int[0]));
            String startText = L10n.c("▶  ЗАПУСТИТЬ");
            Button startButton = new Button(this);
            UiKit.j(startButton, startText, UiKit.e, UiKit.d, this);
            startButton.setOnClickListener(new MainClickActions(this, 5));
            cardWrap.addView(startButton, o(12));
            container.addView(cardWrap, o(14));
            container.addView(new Space(this), b());
            pageView = scroll;
        } else if (i == 1) {
            if (this.e == null) {
                this.e = new ArrayList();
                for (Object item : this.f.c) {
                    BrawlerPick pick = (BrawlerPick) item;
                    this.e.add(new BrawlerPick(pick.a, pick.b, pick.c));
                }
            }
            LinearLayout page = p();
            page.setPadding(UiKit.d(this, 16.0f), UiKit.d(this, 14.0f), UiKit.d(this, 16.0f), UiKit.d(this, 82.0f));
            String pageTitle = L10n.c("ВЫБОР БОЙЦА");
            String pageSub = BrawlerCatalog.a.size() + L10n.c(" бойца · можно выбрать несколько");
            LinearLayout header = j();
            header.setGravity(16);
            int white = UiKit.j;
            View back = UiKit.k(this, "‹", 32.0f, white, 17, false);
            int inputBg = UiKit.c;
            back.setBackground(UiKit.a(inputBg, 13.0f, this));
            back.setOnClickListener(new MainClickActions(this, 4));
            header.addView(back, UiKit.g(UiKit.d(this, 46.0f), UiKit.d(this, 46.0f), new int[0]));
            LinearLayout titleWrap = p();
            titleWrap.setPadding(UiKit.d(this, 12.0f), 0, 0, 0);
            titleWrap.addView(UiKit.k(this, pageTitle, 19.0f, white, 3, true));
            int secondary = UiKit.k;
            titleWrap.addView(UiKit.k(this, pageSub, 10.0f, secondary, 3, false), o(3));
            header.addView(titleWrap, new LinearLayout.LayoutParams(0, -2, 1.0f));
            page.addView(header);
            String searchHint = L10n.c("Поиск бойца или редкости...");
            EditText search = new EditText(this);
            search.setSingleLine(true);
            search.setHint(searchHint);
            search.setHintTextColor(secondary);
            search.setTextColor(white);
            search.setTextSize(13.0f);
            search.setPadding(UiKit.d(this, 14.0f), 0, UiKit.d(this, 14.0f), 0);
            search.setBackground(UiKit.b(inputBg, UiKit.l, 13.0f, 1, this));
            search.setImeOptions(6);
            page.addView(search, o(12));
            View listContainer = p();
            page.addView(listContainer, new LinearLayout.LayoutParams(-1, 0, 1.0f));
            BrawlerPickerController controller = new BrawlerPickerController(this, (LinearLayout) listContainer, search);
            this.b = controller;
            controller.run();
            search.addTextChangedListener(new UiTextWatcher(this.b));
            LinearLayout confirmRow = j();
            confirmRow.setGravity(8388627);
            String confirmText = L10n.c("✓  ПОДТВЕРДИТЬ");
            Button confirm = new Button(this);
            UiKit.j(confirm, confirmText, UiKit.e, UiKit.d, this);
            confirm.setOnClickListener(new MainClickActions(this, 6));
            confirmRow.addView(confirm, UiKit.g(UiKit.d(this, 184.0f), UiKit.d(this, 48.0f), new int[0]));
            page.addView(confirmRow, o(10));
            pageView = page;
        } else if (i == 3) {
            ScrollView scroll = k();
            LinearLayout container = i();
            scroll.addView(container);
            container.addView(UiKit.k(this, L10n.c("СТАТИСТИКА"), 19.0f, UiKit.j, 3, true), o(6));
            LinearLayout row1 = j();
            row1.addView(f(L10n.c("МАТЧЕЙ"), UiKit.f, String.valueOf(this.f.v)),
                    new LinearLayout.LayoutParams(0, UiKit.d(this, 104.0f), 1.0f));
            row1.addView(new Space(this), UiKit.g(UiKit.d(this, 8.0f), 1, new int[0]));
            row1.addView(f(L10n.c("ПОБЕД"), UiKit.g, String.valueOf(this.f.w)),
                    new LinearLayout.LayoutParams(0, UiKit.d(this, 104.0f), 1.0f));
            container.addView(row1);
            LinearLayout row2 = j();
            Profile profile = this.f;
            int matches = profile.v;
            String winrate = String.format("%d%%", matches == 0 ? 0 : Math.round((profile.w * 100.0f) / matches));
            row2.addView(f(L10n.c("ВИНРЕЙТ"), UiKit.d, winrate),
                    new LinearLayout.LayoutParams(0, UiKit.d(this, 104.0f), 1.0f));
            row2.addView(new Space(this), UiKit.g(UiKit.d(this, 8.0f), 1, new int[0]));
            Profile profile2 = this.f;
            String time = String.format(new Locale("ru", "RU"), "%.1f ч", Double.valueOf(profile2.y / 3600.0d));
            row2.addView(f(L10n.c("ВРЕМЯ"), UiKit.h, time),
                    new LinearLayout.LayoutParams(0, UiKit.d(this, 104.0f), 1.0f));
            container.addView(row2, o(8));
            LinearLayout emptyCard = c();
            emptyCard.setGravity(17);
            emptyCard.addView(UiKit.k(this, L10n.c("Пока нет завершённых матчей"), 12.0f, UiKit.k, 17, false),
                    UiKit.g(-1, UiKit.d(this, 100.0f), new int[0]));
            container.addView(emptyCard, b());
            GradientTextView powered = new GradientTextView(this);
            powered.setText("stats powered by tg @mechabrawl_ai");
            powered.setTextSize(11.0f);
            powered.setGravity(17);
            container.addView(powered, o(10));
            pageView = scroll;
        } else {
            ScrollView scroll = k();
            LinearLayout container = i();
            scroll.addView(container);
            container.addView(UiKit.k(this, L10n.c("НАСТРОЙКИ"), 19.0f, UiKit.j, 3, true), o(6));
            container.addView(l(L10n.c("ОТЛАДКА"), ""));
            LinearLayout debugCard = c();
            debugCard.addView(n("DEBUG VISION", "", BotState.m, new DebugVisionToggle()));
            Profile profile = ProfileStore.a(this);
            debugCard.addView(n(L10n.c("ПОКАЗЫВАТЬ НАЖАТИЯ ИИ"), "", profile.s, new SettingToggleListener(this, profile, 0)));
            if (ProfileStore.SHOW_SMOOTH_MOVEMENT) {
                debugCard.addView(n(L10n.c("ПЛАВНОЕ ПЕРЕДВИЖЕНИЕ"), "", profile.r, new SettingToggleListener(this, profile, 1)));
            }
            if (SHOW_AUTOCLICKER) {
                debugCard.addView(n(L10n.c("АВТОКЛИКЕР"), L10n.c("Режим для слабых устройств"), profile.u,
                        new SettingToggleListener(this, profile, 2)));
            }
            debugCard.addView(n(L10n.c("ПИСАТЬ СОСТОЯНИЕ БОТА"), "", profile.t, new SettingToggleListener(this, profile, 3)));
            debugCard.addView(n(L10n.c("ПРОИЗВОДИТЕЛЬНОСТЬ НЕЙРОСЕТИ"), "", profile.g, new SettingToggleListener(this, profile, 4)));
            container.addView(debugCard, b());
            this.rowProfile = ProfileStore.a(this);
            container.addView(l(L10n.c("ЯЗЫК"), ""));
            LinearLayout languageCard = c();
            languageCard.addView(e("Русский", "ru"));
            languageCard.addView(e("English", "en"));
            container.addView(languageCard, b());
            container.addView(l(L10n.c("РАЗРЕШЕНИЯ"), ""));
            LinearLayout permissionsCard = c();
            View accessibilityButton = UiKit.h(this, L10n.c("СЛУЖБА ДОСТУПНОСТИ"));
            accessibilityButton.setOnClickListener(new MainClickActions(this, 2));
            View overlayButton = UiKit.h(this, L10n.c("ПОВЕРХ ДРУГИХ ОКОН"));
            overlayButton.setOnClickListener(new MainClickActions(this, 3));
            permissionsCard.addView(accessibilityButton);
            permissionsCard.addView(overlayButton, o(9));
            container.addView(permissionsCard, b());
            GradientTextView credits = new GradientTextView(this);
            credits.setText("developed by tg @mechabrawl_ai · support tg @mechabrawl_ai");
            credits.setTextSize(11.0f);
            credits.setGravity(17);
            container.addView(credits, o(10));
            pageView = scroll;
        }
        this.c.addView(pageView, UiKit.g(-1, -1, new int[0]));
        if (this.updatingLanguage) {
            return;
        }
        Motion.page(pageView);
    }

    /** Toggle settings row. */
    public final LinearLayout n(String str, String str2, boolean z, BooleanSettingListener listener) {
        LinearLayout row = j();
        row.setGravity(16);
        row.setPadding(0, UiKit.d(this, 7.0f), 0, UiKit.d(this, 7.0f));
        LinearLayout texts = p();
        texts.addView(UiKit.k(this, str, 13.0f, UiKit.j, 3, true));
        int secondary = UiKit.k;
        if (!TextUtils.isEmpty(str2)) {
            texts.addView(UiKit.k(this, str2, 10.0f, secondary, 3, false), o(2));
        }
        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView chip = UiKit.k(this, L10n.c(z ? "ВКЛ" : "ВЫКЛ"), 9.0f, z ? UiKit.a : secondary, 17, true);
        boolean[] state = {z};
        BrawlerPickerController styleUpdater = new BrawlerPickerController(this, chip, state);
        styleUpdater.run();
        chip.setPadding(UiKit.d(this, 12.0f), UiKit.d(this, 8.0f), UiKit.d(this, 12.0f), UiKit.d(this, 8.0f));
        chip.setOnClickListener(new ToggleClickAction(state, chip, listener, styleUpdater));
        row.addView(chip);
        return row;
    }

    public final LinearLayout.LayoutParams o(int marginDp) {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = UiKit.d(this, marginDp);
        return layoutParams;
    }

    @Override // android.app.Activity
    public final void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 4201 && resultCode == -1 && data != null) {
            Intent capture = new Intent(this, CaptureService.class);
            capture.setAction("capture.start");
            capture.putExtra("resultCode", resultCode);
            capture.putExtra("data", data);
            startForegroundService(capture);
            startService(new Intent(this, OverlayService.class));
            Toast.makeText(this, "tg @mechabrawl_ai", 0).show();
            moveTaskToBack(true);
        }
    }

    @Override // android.app.Activity
    public final void onCreate(Bundle bundle) {
        CrashLog.install(this);
        super.onCreate(bundle);
        // Original protection hook: Rm.b(this) + anti-debug (vXBridge11 / Rm / libvoidshield)
        if (ProtectionConfig.ENABLED && !ProtectionManager.checkIntegrity(this)) {
            TextView fail = new TextView(this);
            fail.setBackgroundColor(UiKit.a);
            fail.setTextColor(-3355444);
            fail.setTextSize(16.0f);
            fail.setPadding(UiKit.d(this, 24.0f), UiKit.d(this, 48.0f), UiKit.d(this, 24.0f), 0);
            fail.setText("Integrity check failed");
            setContentView(fail);
            return;
        }
        requestWindowFeature(1);
        Window window = getWindow();
        int background = UiKit.a;
        window.setStatusBarColor(background);
        getWindow().setNavigationBarColor(background);
        this.f = ProfileStore.a(this);
        L10n.a(this);
        String language = this.f.z;
        if (language == null || language.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle("Выберите язык приложения / Choose app language")
                    .setSingleChoiceItems(new String[]{"Русский", "English"}, -1, new DialogInterface.OnClickListener() {
                        @Override // android.content.DialogInterface.OnClickListener
                        public final void onClick(DialogInterface dialogInterface, int which) {
                            String code = which == 1 ? "en" : "ru";
                            Profile profile = ProfileStore.a(MainActivity.this);
                            profile.z = code;
                            ProfileStore.b(MainActivity.this, profile);
                            L10n.a = code;
                            dialogInterface.dismiss();
                            MainActivity.this.recreate();
                        }
                    })
                    .setCancelable(false)
                    .show();
        } else {
            L10n.a = this.f.z;
        }
        AdbInput.J = getApplicationContext();
        this.f.c.clear();
        ProfileStore.b(this, this.f);
        m(0);
    }

    @Override // android.app.Activity
    public final void onDestroy() {
        ShizukuState.e = null;
        super.onDestroy();
    }

    @Override // android.app.Activity
    public final void onResume() {
        super.onResume();
        this.f = ProfileStore.a(this);
    }

    public final LinearLayout p() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(1);
        return layout;
    }
}
