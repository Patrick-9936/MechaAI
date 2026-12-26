package com.projectvoid.botsim;

import android.content.Context;
import android.media.Image;
import android.os.SystemClock;
import com.google.mlkit.common.MlKitException;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * Lobby / menu controller.
 *
 * Runs the fast template-based lobby recognizer (OcrSession over LobbyDetector) on every frame
 * to find buttons and result banners (play, claim, close, victory/defeat, ...), taps
 * them through BotAccessibilityService, records match results in the auto-brawler
 * controller (AutoGrindController / ProfileStore) and exposes the remembered PLAY button position for the
 * autoplay mode.
 *
 * Field names are kept from the original because synthetic classes outside this
 * cluster (OcrReloadWatcher) read them directly:
 *   a Context, b OcrSession, c AutoGrindController, d box class, e box streak, f/g box center,
 *   h class streak id, i streak count, j/k result-banner streak, l/m/n tap debounce,
 *   o/p/q/r/s match-state and remembered PLAY coordinates.
 */
public final class LobbyController implements AutoCloseable {
    public final Context a;
    public final OcrSession b;
    public final AutoGrindController c;
    public int d = -1;
    public int e;
    public float f;
    public float g;
    public int h = -1;
    public int i;
    public int j = -1;
    public int k;
    public int l = -1;
    public volatile long m;
    public volatile boolean n;
    public volatile boolean o;
    public volatile boolean p;
    public long q;
    public volatile float r = -1.0f;
    public volatile float s = -1.0f;

    public LobbyController(Context context) {
        Context applicationContext = context.getApplicationContext();
        this.a = applicationContext;
        this.b = new OcrSession(applicationContext);
        AutoGrindController c0324b2 = new AutoGrindController(applicationContext);
        this.c = c0324b2;
        c0324b2.d();
        BotAccessibilityService.t();
    }

    /**
     * Picks the highest-priority lobby box (bigger weight wins, ties broken by
     * confidence). Result banners (6/7/30) are ignored here. Weights depend on the
     * brawler-grind state (which buttons are wanted right now).
     */
    public final OcrBox a(List list) {
        byte b;
        Iterator it = list.iterator();
        OcrBox best = null;
        byte bestWeight = -128;
        while (it.hasNext()) {
            OcrBox box = (OcrBox) it.next();
            int i = box.a;
            if (i != 6 && i != 7 && i != 30) {
                byte weight = 70;
                AutoGrindController c0324b2 = this.c;
                switch (i) {
                    case 0:
                        weight = 90;
                        break;
                    case 1:
                        weight = 100;
                        break;
                    case 2:
                        weight = 95;
                        break;
                    case 3:
                        weight = 80;
                        break;
                    case 4:
                        b = c0324b2.g() ? (byte) 50 : (byte) 75;
                        weight = b;
                        break;
                    case 5:
                    case 8:
                        b = c0324b2.c() ? (byte) 0 : (byte) 85;
                        weight = b;
                        break;
                    case 6:
                    case 7:
                        weight = 65;
                        break;
                    case 9:
                        b = c0324b2.c() ? (byte) 92 : (byte) 68;
                        weight = b;
                        break;
                    case 10:
                    case MlKitException.UNIMPLEMENTED /* 12 */:
                    case MlKitException.UNAVAILABLE /* 14 */:
                        weight = 67;
                        break;
                    case 11:
                    case 13:
                    case 26:
                    case 27:
                        break;
                    case MlKitException.DATA_LOSS /* 15 */:
                    case MlKitException.UNAUTHENTICATED /* 16 */:
                    case 17:
                    case MlKitException.UNSUPPORTED /* 18 */:
                    case 19:
                    case 20:
                    case 21:
                    case 22:
                    case 24:
                        weight = 60;
                        break;
                    case 23:
                        weight = 78;
                        break;
                    case 25:
                        b = c0324b2.g() ? (byte) 88 : (byte) 66;
                        weight = b;
                        break;
                    case 28:
                        weight = 79;
                        break;
                    case 29:
                        b = c0324b2.c() ? (byte) 91 : (byte) 69;
                        weight = b;
                        break;
                    default:
                        weight = 10;
                        break;
                }
                if (best == null || weight > bestWeight || (weight == bestWeight && box.b > best.b)) {
                    best = box;
                    bestWeight = weight;
                }
            }
        }
        return best;
    }

    /** Processes one frame in lobby/menu mode. Returns true when a lobby action was taken. */
    public final boolean b(Image image) {
        int i;
        if (BotState.l) {
            BotState.l = false;
            this.c.d();
        }
        LobbyDetector.a = this.c.f;
        LobbyScanResult frame = this.b.a(image);
        if (LobbyDetector.h(frame, SystemClock.uptimeMillis())) {
            return true;
        }
        OcrBox banner = null;
        for (OcrBox box : (List<OcrBox>) frame.b) {
            int cls = box.a;
            if (cls == 6 || cls == 30 || cls == 7) {
                float conf = box.b;
                if (conf >= 0.48f && (banner == null || conf > banner.b)) {
                    banner = box;
                }
            }
        }
        if (banner == null) {
            this.j = -1;
            this.k = 0;
        } else {
            int i3 = this.j;
            int i4 = banner.a;
            if (i4 == i3) {
                this.k++;
            } else {
                this.j = i4;
                this.k = 1;
            }
        }
        final OcrBox g6A = a((List) frame.b);
        if (g6A == null) {
            this.d = -1;
            this.e = 0;
            this.g = 0.0f;
            this.f = 0.0f;
            if (this.k >= 3) {
                BotAccessibilityService.i();
                c(this.j);
                return true;
            }
            if (this.c.c()) {
                return this.c.b(image);
            }
            return false;
        }
        float centerX = (g6A.c + g6A.e) * 0.5f;
        float centerY = (g6A.d + g6A.f) * 0.5f;
        float ddx = Math.abs(centerX - this.f) / Math.max(1.0f, BotState.j);
        float ddy = Math.abs(centerY - this.g) / Math.max(1.0f, BotState.k);
        int clsId = g6A.a;
        if (clsId != this.d || ddx > 0.08f || ddy > 0.08f) {
            this.d = clsId;
            this.e = 1;
            this.f = centerX;
            this.g = centerY;
        } else {
            this.e++;
            this.f = (this.f + centerX) * 0.5f;
            this.g = (this.g + centerY) * 0.5f;
        }
        final String label = (clsId < 0 || clsId >= 30)
            ? "class_" + clsId
            : new String[]{"claim", "close", "reload", "try_again", "play", "exit_to_lobby", "victory", "defeat", "back_to_lobby", "select_brawler", "game_highlight", "stardrop", "powerpoint", "stardrop_demon", "coins", "item_drop", "xp", "credits", "you_got", "item_stardrop", "bling", "gadget", "star_power", "continue", "gems", "brawlers", "title", "prime", "gun", "choose_brawler"}[clsId];
        Locale locale = Locale.US;
        String fmt = L10n.c("ЛОББИ: %s %.0f%% (%d)");
        Locale locale2 = Locale.ROOT;
        BotState.c = String.format(locale, fmt, label.toUpperCase(locale2), Float.valueOf(g6A.b * 100.0f), Integer.valueOf(this.e));
        if (this.e < 3) {
            BotAccessibilityService.i();
            return true;
        }
        BotAccessibilityService.i();
        if (this.k >= 3) {
            c(this.j);
        }
        int i6 = this.c.f;
        if (i6 == 3) {
            L10n.c("ВЫБОР БОЙЦА · БЛОК ТАПОВ ЛОББИ (OCR)");
            System.currentTimeMillis();
            this.c.b(image);
            return true;
        }
        int i7 = g6A.a;
        if (i7 != 6 && i7 != 7) {
            if (i6 == 3) {
                L10n.c("ВЫБОР БОЙЦА · БЛОК ТАПОВ ЛОББИ (OCR)");
                boolean z = BotState.a;
                System.currentTimeMillis();
            } else if (i7 == 4 && BotState.p) {
                this.r = ((g6A.c + g6A.e) * 0.5f) / Math.max(1.0f, BotState.j);
                this.s = ((g6A.d + g6A.f) * 0.5f) / Math.max(1.0f, BotState.k);
                L10n.c("АВТОКЛИКЕР · КООРДИНАТЫ PLAY ЗАПОМНЕНЫ");
                System.currentTimeMillis();
            } else {
                long now = System.currentTimeMillis();
                long debounce = g6A.a == this.l ? 3500L : 1600L;
                if (!this.n && now - this.m >= debounce) {
                    float nx = ((g6A.c + g6A.e) * 0.5f) / Math.max(1.0f, BotState.j);
                    float ny = ((g6A.d + g6A.f) * 0.5f) / Math.max(1.0f, BotState.k);
                    if (nx <= 0.005f || nx >= 0.995f || ny <= 0.005f || ny >= 0.995f) {
                        label.toUpperCase(locale2);
                        System.currentTimeMillis();
                    } else {
                        int i8 = g6A.a;
                        if (i8 == 25) {
                            if (this.c.g()) {
                                AutoGrindController c0324b2 = this.c;
                                if (c0324b2.f == 2) {
                                    long t = System.currentTimeMillis();
                                    if (!c0324b2.k && t - c0324b2.h >= 1800) {
                                        c0324b2.k = true;
                                        c0324b2.h = t;
                                        if (!BotAccessibilityService.q(nx, ny)) {
                                            BotAccessibilityService.o(nx, ny, new LobbyTapCallback(0, c0324b2));
                                        }
                                    }
                                }
                            }
                        } else if (i8 == 4 && this.c.g()) {
                            L10n.c("ЖДУ КНОПКУ BRAWLERS");
                            System.currentTimeMillis();
                        } else if (this.c.c() && ((i = g6A.a) == 8 || i == 5)) {
                            L10n.c("ВЫБОР БОЙЦА · НЕ ЗАКРЫВАЕМ");
                            System.currentTimeMillis();
                        } else if (g6A.a == 9) {
                            this.n = true;
                            this.m = now;
                            this.l = g6A.a;
                            BotAccessibilityService.l = String.format(locale, L10n.c("ЛОББИ: %s %.0f%%"), label, Float.valueOf(g6A.b * 100.0f));
                            if (BotAccessibilityService.q(nx, ny) || !BotAccessibilityService.o(nx, ny, new TapResultCallback() {
                                @Override
                                public final void b(float tapX, float tapY, boolean ok) {
                                    LobbyController controller = LobbyController.this;
                                    controller.n = false;
                                    if (!ok) {
                                        controller.m = 0L;
                                    }
                                    if (ok && controller.c.c()) {
                                        AutoGrindController grind = controller.c;
                                        if (grind.f == 4) {
                                            grind.f = 5;
                                            L10n.c("БОЕЦ ВЫБРАН · ИДЁМ В КАТКУ");
                                            boolean z3 = BotState.a;
                                            System.currentTimeMillis();
                                        }
                                    }
                                    label.toUpperCase(Locale.ROOT);
                                    Math.round(tapX);
                                    Math.round(tapY);
                                    boolean z4 = BotState.a;
                                    System.currentTimeMillis();
                                    BotState.b(controller.a);
                                }
                            })) {
                                this.n = false;
                                this.m = 0L;
                                label.toUpperCase(locale2);
                                L10n.c(" · НЕТ ACCESSIBILITY");
                                System.currentTimeMillis();
                            }
                        } else {
                            this.n = true;
                            this.m = now;
                            this.l = g6A.a;
                            BotAccessibilityService.l = String.format(locale, L10n.c("ЛОББИ: %s %.0f%%"), label, Float.valueOf(g6A.b * 100.0f));
                            TapResultCallback callback = new TapResultCallback() {
                                @Override
                                public final void b(float tapX, float tapY, boolean ok) {
                                    int i9;
                                    LobbyController e6 = LobbyController.this;
                                    OcrBox g8 = g6A;
                                    String str = label;
                                    e6.n = false;
                                    if (!ok) {
                                        e6.m = 0L;
                                    }
                                    if (ok && ((i9 = g8.a) == 4 || i9 == 3)) {
                                        e6.o = false;
                                        e6.p = false;
                                    }
                                    str.toUpperCase(Locale.ROOT);
                                    Math.round(tapX);
                                    Math.round(tapY);
                                    boolean z3 = BotState.a;
                                    System.currentTimeMillis();
                                    BotState.b(e6.a);
                                }
                            };
                            if (BotAccessibilityService.q(nx, ny) || !BotAccessibilityService.o(nx, ny, callback)) {
                                this.n = false;
                                this.m = 0L;
                                label.toUpperCase(locale2);
                                L10n.c(" · НЕТ ACCESSIBILITY");
                                System.currentTimeMillis();
                            }
                        }
                    }
                }
            }
        }
        if (this.c.c()) {
            this.c.b(image);
        }
        return true;
    }

    /** Handles a finished match result (6 = victory, 30 = draw, other = defeat) once per match. */
    public final void c(int i) {
        int i2;
        int iMin;
        int i3;
        if (this.p) {
            return;
        }
        String str = i == 6 ? "victory" : i == 30 ? "draw" : "defeat";
        long jMax = this.q == 0 ? 0L : Math.max(0L, (System.currentTimeMillis() - this.q) / 1000);
        if (this.o) {
            Context context = this.a;
            Profile k8A = ProfileStore.a(context);
            if (k8A.h) {
                k8A.v++;
                if ("victory".equals(str)) {
                    k8A.w++;
                } else if ("defeat".equals(str)) {
                    k8A.x++;
                }
                k8A.y = Math.max(0L, jMax) + k8A.y;
                ProfileStore.b(context, k8A);
            }
            AutoGrindController c0324b2 = this.c;
            int i4 = c0324b2.e;
            if (i4 >= 0 && i4 < c0324b2.d.size()) {
                BrawlerPick j8 = (BrawlerPick) c0324b2.d.get(c0324b2.e);
                if (j8.a()) {
                    RankTables tables = c0324b2.c;
                    if ("victory".equals(str)) {
                        tables.b++;
                        int i5 = tables.a;
                        int[][] iArr = RankTables.WIN_TABLE;
                        int i6 = 0;
                        while (true) {
                            if (i6 >= 6) {
                                iMin = 1;
                                break;
                            }
                            int[] iArr2 = iArr[i6];
                            int i7 = tables.a;
                            if (i7 <= iArr2[0]) {
                                iMin = iArr2[1] + ((i7 >= 2000 || (i3 = tables.b) <= 1) ? 0 : Math.min(i3 - 1, 10));
                                break;
                            }
                            i6++;
                        }
                        tables.a = i5 + iMin;
                    } else if ("defeat".equals(str)) {
                        tables.b = 0;
                        int i8 = tables.a;
                        int[][] iArr3 = RankTables.LOSS_TABLE;
                        int i9 = 0;
                        while (true) {
                            if (i9 >= 12) {
                                i2 = 15;
                                break;
                            }
                            int[] iArr4 = iArr3[i9];
                            if (tables.a <= iArr4[0]) {
                                i2 = iArr4[1];
                                break;
                            }
                            i9++;
                        }
                        tables.a = Math.max(0, i8 - i2);
                    }
                    j8.b = tables.a;
                    Profile k8A2 = ProfileStore.a(c0324b2.a);
                    for (int i10 = 0; i10 < k8A2.c.size() && i10 < c0324b2.d.size(); i10++) {
                        ((BrawlerPick) k8A2.c.get(i10)).b = ((BrawlerPick) c0324b2.d.get(i10)).b;
                    }
                    ProfileStore.b(c0324b2.a, k8A2);
                    if (j8.a() && j8.b >= j8.c) {
                        j8.a.toUpperCase(Locale.ROOT);
                        L10n.c(" ЦЕЛЬ ДОСТИГНУТА");
                        boolean z = BotState.a;
                        System.currentTimeMillis();
                        int iA = c0324b2.a();
                        c0324b2.e = iA;
                        if (iA >= 0) {
                            BrawlerPick j9 = (BrawlerPick) c0324b2.d.get(iA);
                            RankTables tables2 = c0324b2.c;
                            int i11 = j9.b;
                            if (i11 >= 0) {
                                tables2.a = i11;
                            }
                            tables2.b = 0;
                            c0324b2.f = 2;
                            c0324b2.g = 0;
                            BrawlerMeta c1087r2F = c0324b2.f();
                            BotState.q = c1087r2F != null ? c1087r2F.a : "";
                            c0324b2.e();
                        } else {
                            c0324b2.f = 6;
                            L10n.c("ВСЕ БОЙЦЫ ЗАВЕРШЕНЫ");
                            System.currentTimeMillis();
                        }
                    }
                }
            }
        }
        this.p = true;
        this.o = false;
        BotState.c = L10n.c("РЕЗУЛЬТАТ: ") + str.toUpperCase(Locale.ROOT);
    }

    @Override
    public final void close() {
        this.b.close();
        this.c.close();
    }
}
