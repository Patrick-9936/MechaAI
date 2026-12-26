package com.projectvoid.botsim;

import android.content.Context;
import android.media.Image;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.util.ArrayList;
import java.util.Locale;

/**
 * Auto-grind / brawler-select controller (old jadx name {@code AutoGrindController}).
 *
 * Owns the "grind list" of brawlers with per-brawler trophy goals, picks the next brawler
 * to play, drives the brawler-select screen (OCR name matching + tapping the brawler card,
 * vertical swipe + scroll fallback via InGameFinder), and stores trophy progress back into the
 * shared preferences (ProfileStore / Profile).
 *
 * State machine in {@link #f}: 1 = idle, 2 = waiting for brawler-select (InGameFinder flow),
 * 3 = OCR searching the brawler name on the select screen, 4 = InGameFinder result/confirm,
 * 6 = all brawlers finished.
 *
 * Field/method names are kept from the original because external classes read them directly:
 *   InGameFinder: e(), i, k, l, f, e, f(), b(Image) via step()
 *   LobbyTapCallback (LobbyTapCallback) / InGameFinder: k, h, i, j, f, e, e(), f()
 *   BotEngine / LobbyController: c, d, e, f, g, h, k, g(), c(), a(), f(), e(), b(Image), close()
 */
public final class AutoGrindController implements AutoCloseable {
    /** App context. */
    public final Context a;
    /** OCR engine used for brawler name matching. */
    public final TextOcr b = new TextOcr();
    /** Trophy / rank tables for the active brawler. */
    public final RankTables c = new RankTables();
    /** Grind list: List of BrawlerPick (brawler name, current trophies, target trophies). */
    public ArrayList d = new ArrayList();
    /** Index of the active brawler in {@link #d} (-1 = none). */
    public int e = -1;
    /** State machine: 1 idle, 2 pick brawler, 3 OCR on select screen, 4 InGameFinder, 6 finished. */
    public int f = 1;
    /** Scroll attempts while searching the brawler (limit 40). */
    public int g;
    /** Last brawler-card tap time (ms). */
    public volatile long h;
    /** Last swipe/scroll time (ms). */
    public volatile long i;
    /** Last timestamp set by InGameFinder. */
    public volatile long j;
    /** Tap/scroll lock (true while a gesture is in flight). */
    public volatile boolean k;
    /** OCR request in flight. */
    public volatile boolean l;
    /** Consecutive frames the same brawler name was seen at the same place. */
    public int m;
    /** Last matched brawler name. */
    public String n = null;
    /** Last matched box center X / Y (pixels). */
    public float o;
    public float p;

    public AutoGrindController(Context context) {
        this.a = context.getApplicationContext();
    }

    /** Index of the first brawler that is not finished or has not reached its target yet. */
    public final int a() {
        for (int i = 0; i < this.d.size(); i++) {
            BrawlerPick j8 = (BrawlerPick) this.d.get(i);
            if (!j8.a() || j8.b < j8.c) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Brawler-select screen processing. Only active in states 3/4.
     * Runs the InGameFinder helper first; if that does not consume the frame, starts an
     * asynchronous OCR pass (throttled to one every 350 ms) that taps the brawler card once
     * the name matches for 2 consecutive frames, or swipes the list when nothing matched.
     */
    public final boolean b(Image image) {
        int state = this.f;
        if (state != 3 && state != 4) {
            return false;
        }
        if (state == 4 || InGameFinder.step(this, image)) {
            return true;
        }
        long now = System.currentTimeMillis();
        if (!this.k && !this.l && now - this.j >= 350) {
            this.j = now;
            this.l = true;
            final int frameWidth = image.getWidth();
            final int frameHeight = image.getHeight();
            try {
                this.b.d(image, new BrawlerRequestCallback() {
                    @Override
                    public final void a(ArrayList arrayList) {
                        AutoGrindController self = AutoGrindController.this;
                        self.l = false;
                        if (self.f != 3) {
                            return;
                        }
                        ArrayList<String> wanted = new ArrayList<>();
                        int idx = self.e;
                        if (idx >= 0 && idx < self.d.size()) {
                            String brawler = ((BrawlerPick) self.d.get(idx)).a;
                            if (brawler != null && !brawler.isEmpty()) {
                                wanted.add(TextOcr.c(brawler));
                            }
                            BrawlerMeta info = BrawlerCatalog.b(brawler);
                            if (info != null) {
                                if (info.b != null) {
                                    wanted.add(TextOcr.c(info.b));
                                }
                                if (info.c != null) {
                                    wanted.add(TextOcr.c(info.c));
                                }
                            }
                        }
                        if (wanted.isEmpty()) {
                            return;
                        }
                        BrawlerMeta target = self.f();
                        OcrToken matchedBox = null;
                        String matchedName = null;
                        for (Object o : arrayList) {
                            OcrToken box = (OcrToken) o;
                            if (box.c < 0.3f) {
                                continue;
                            }
                            if (target == null) {
                                // No known current brawler: exact/almost-exact name match only.
                                String ocr = TextOcr.b(TextOcr.c(box.a));
                                for (String candidate : wanted) {
                                    String cand = TextOcr.b(TextOcr.c(candidate));
                                    if (ocr.length() >= 2 && cand.length() >= 2 && (ocr.equals(cand) || (Math.max(ocr.length(), cand.length()) >= 7 && TextOcr.a(ocr, cand) <= 1))) {
                                        matchedName = candidate;
                                        matchedBox = box;
                                        break;
                                    }
                                }
                                if (matchedBox != null) {
                                    break;
                                }
                            } else {
                                // Known target: fuzzy-match against the whole brawler catalog,
                                // accept the best entry only if it beats the runner-up clearly.
                                String ocr = TextOcr.b(TextOcr.c(box.a));
                                BrawlerRequest request;
                                if (ocr.length() < 2) {
                                    request = new BrawlerRequest(null, 0.0f, 0.0f, false);
                                } else {
                                    BrawlerMeta bestEntry = null;
                                    boolean bestExact = false;
                                    float bestScore = -1.0f;
                                    float secondScore = -1.0f;
                                    for (Object entryObj : BrawlerCatalog.a) {
                                        BrawlerMeta entry = (BrawlerMeta) entryObj;
                                        String name1 = TextOcr.b(TextOcr.c(entry.b));
                                        String name2 = TextOcr.b(TextOcr.c(entry.c));
                                        float score;
                                        boolean exact;
                                        if (name1.equals(ocr) || name2.equals(ocr)) {
                                            score = 1.0f;
                                            exact = true;
                                        } else {
                                            score = Math.max(TextOcr.e(ocr, name1), TextOcr.e(ocr, name2));
                                            exact = false;
                                        }
                                        if (score > bestScore) {
                                            bestEntry = entry;
                                            bestExact = exact;
                                            secondScore = bestScore;
                                            bestScore = score;
                                        } else if (score > secondScore) {
                                            secondScore = score;
                                        }
                                    }
                                    request = new BrawlerRequest(bestEntry, bestScore, secondScore, bestExact);
                                }
                                BrawlerMeta match = request.a;
                                if (match != null && (request.d || request.b >= 0.8f) && (request.c < 0.0f || request.b - request.c >= 0.15f)) {
                                    if (match.a.equals(target.a)) {
                                        matchedName = target.a;
                                        matchedBox = box;
                                        break;
                                    }
                                    L10n.c(" (не цель ");
                                    L10n.c(") — пропуск");
                                }
                            }
                        }
                        if (matchedBox != null) {
                            float centerX = matchedBox.b.centerX();
                            float centerY = matchedBox.b.centerY();
                            float tolerance = (Math.max(1, frameWidth) * 30.0f) / 1920.0f;
                            if (!matchedName.equals(self.n) || Math.abs(centerX - self.o) >= tolerance || Math.abs(centerY - self.p) >= tolerance) {
                                self.m = 1;
                            } else {
                                self.m++;
                            }
                            self.n = matchedName;
                            self.o = centerX;
                            self.p = centerY;
                            Locale locale = Locale.US;
                            String fmt = L10n.c("ВЫБОР: %s (%d/%d) OCR");
                            BrawlerMeta current = self.f();
                            BotState.c = String.format(locale, fmt, current == null ? "—" : current.b, Integer.valueOf(self.m), 2);
                            if (self.m >= 2) {
                                long tapNow = System.currentTimeMillis();
                                if (self.k || tapNow - self.h < 1800) {
                                    return;
                                }
                                float nx = centerX / Math.max(1.0f, frameWidth);
                                float ny = centerY / Math.max(1.0f, frameHeight);
                                if (nx <= 0.005f || nx >= 0.995f || ny <= 0.005f || ny >= 0.995f) {
                                    return;
                                }
                                self.k = true;
                                self.h = tapNow;
                                BrawlerMeta current2 = self.f();
                                final String matchedLabel = current2 != null ? current2.b : "—";
                                BotAccessibilityService.o(nx, ny, new TapResultCallback() {
                                    @Override
                                    public final void b(float tapX, float tapY, boolean ok) {
                                        AutoGrindController controller = AutoGrindController.this;
                                        controller.k = false;
                                        if (!ok) {
                                            controller.h = 0L;
                                        } else {
                                            controller.f = 4;
                                            L10n.c("ВЫБРАЛ ");
                                            matchedLabel.toUpperCase(Locale.ROOT);
                                            boolean z2 = BotState.a;
                                            System.currentTimeMillis();
                                        }
                                    }
                                });
                                return;
                            }
                            return;
                        }
                        // No matching name on screen -> swipe the brawler list down.
                        self.e();
                        long scrollNow = System.currentTimeMillis();
                        if (self.k || scrollNow - self.i < 2200) {
                            return;
                        }
                        if (self.g >= 40) {
                            L10n.c("БОЕЦ НЕ НАЙДЕН (ПРОКРУТКА)");
                            boolean z = BotState.a;
                            System.currentTimeMillis();
                            self.f = 2;
                            self.g = 0;
                            return;
                        }
                        self.k = true;
                        self.i = scrollNow;
                        self.g++;
                        final LobbyTapCallback done = new LobbyTapCallback(1, self);
                        String status = BotAccessibilityService.l;
                        final AdbInput overlay = AdbInput.c();
                        if (overlay != null) {
                            // ADB/Shizuku input: animated 25-step swipe of the brawler list,
                            // then a tap-result callback on the same handler.
                            overlay.o.post(new Runnable() {
                                @Override
                                public final void run() {
                                    AdbInput adb = overlay;
                                    final LobbyTapCallback doneCallback = done;
                                    adb.t();
                                    adb.v();
                                    int w = adb.e;
                                    final float fromX = adb.n(w, AdbInput.f(w, 0.573f * w));
                                    int h = adb.f;
                                    final float fromY = adb.n(h, AdbInput.f(h, 0.963f * h));
                                    int w2 = adb.e;
                                    final float toX = AdbInput.f(w2, 0.208f * w2);
                                    int h2 = adb.f;
                                    final float toY = AdbInput.f(h2, 0.963f * h2);
                                    adb.q(adb.l, fromX, fromY);
                                    final long steps = Math.max(2L, 25L);
                                    for (long step = 1L; step <= steps; step++) {
                                        final float t = (float) step / (float) steps;
                                        adb.o.postDelayed(new Runnable() {
                                            @Override
                                            public final void run() {
                                                PointerSlot slot = adb.l;
                                                slot.c = fromX + ((toX - fromX) * t);
                                                slot.d = fromY + ((toY - fromY) * t);
                                                adb.k();
                                            }
                                        }, (400L * step) / steps);
                                    }
                                    adb.o.postDelayed(new JitterTapRunnable(adb, doneCallback, toX, toY), 420L);
                                }
                            });
                            return;
                        }
                        final BotAccessibilityService service = BotAccessibilityService.m;
                        if (service == null) {
                            return;
                        }
                        final float startX = 0.573f;
                        final float startY = 0.963f;
                        final float endX = 0.39f;
                        final float endY = 0.963f;
                        service.a.post(new Runnable() {
                            @Override
                            public final void run() {
                                BotAccessibilityService svc = service;
                                float sx = startX;
                                float sy = startY;
                                float ex = endX;
                                float ey = endY;
                                LobbyTapCallback callback = done;
                                WindowManager wm = (WindowManager) svc.getSystemService("window");
                                DisplayMetrics dm = new DisplayMetrics();
                                wm.getDefaultDisplay().getRealMetrics(dm);
                                float jitter = Math.min(dm.widthPixels, dm.heightPixels) * 0.009f;
                                float x1 = BotAccessibilityService.e(dm.widthPixels, Jitter.b(jitter) + (dm.widthPixels * sx));
                                float y1 = BotAccessibilityService.e(dm.heightPixels, Jitter.b(jitter) + (dm.heightPixels * sy));
                                int w = dm.widthPixels;
                                float x2 = BotAccessibilityService.e(w, ex * w);
                                int h = dm.heightPixels;
                                float y2 = BotAccessibilityService.e(h, ey * h);
                                BotState.c(sx, sy, BotAccessibilityService.l.isEmpty() ? "СВАЙП" : BotAccessibilityService.l);
                                BotAccessibilityService.l = "";
                                if (BotState.a(x1, y1) || BotState.a(x2, y2)) {
                                    BotAccessibilityService.j(callback, false, "OVERLAY_BLOCKED", x1, y1);
                                    return;
                                }
                                int strokeId = svc.i + 1;
                                svc.i = strokeId;
                                svc.k();
                                svc.b(strokeId, x1, y1, x2, y2, 1500 + System.currentTimeMillis(), callback);
                            }
                        });
                    }
                });
            } catch (Exception e) {
                this.l = false;
                e.getMessage();
            }
        }
        return true;
    }

    /** True while the grind controller is selecting a brawler (states 3 or 4). */
    public final boolean c() {
        int state = this.f;
        return state == 3 || state == 4;
    }

    @Override
    public final void close() {
        this.b.close();
    }

    /** Reloads the grind list from prefs and selects the next brawler to play. */
    public final void d() {
        this.d = new ArrayList(ProfileStore.a(this.a).c);
        int next = a();
        this.e = next;
        if (next >= 0) {
            BrawlerPick brawler = (BrawlerPick) this.d.get(next);
            if (brawler.a()) {
                RankTables tables = this.c;
                int trophies = brawler.b;
                if (trophies >= 0) {
                    tables.a = trophies;
                }
                tables.b = 0;
            }
            this.f = 2;
            BrawlerMeta current = f();
            BotState.q = current != null ? current.a : "";
        } else {
            this.f = 1;
        }
        this.g = 0;
        e();
    }

    /** Resets the brawler-card streak (called when no box matched). */
    public final void e() {
        this.m = 0;
        this.n = null;
        this.p = 0.0f;
        this.o = 0.0f;
    }

    /** Catalog entry (BrawlerMeta) of the active brawler, or null. */
    public final BrawlerMeta f() {
        int idx = this.e;
        if (idx < 0 || idx >= this.d.size()) {
            return null;
        }
        return BrawlerCatalog.c(((BrawlerPick) this.d.get(idx)).a);
    }

    /** True when waiting for brawler selection (state 2). */
    public final boolean g() {
        return this.f == 2;
    }
}
