package com.projectvoid.botsim;

import android.content.Context;
import android.graphics.PointF;
import android.media.Image;
import android.os.SystemClock;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import org.json.JSONObject;

/**
 * Central per-frame bot engine.
 *
 * Flow of one frame ({@link #a(Image)}):
 *   1. orientation / capture-rate checks (140 ms throttle);
 *   2. autoplay mode (BotState.p): OCR lobby button search + tap on remembered PLAY button;
 *   3. lobby-vs-match state machine: LobbyController.c()/b() runs the quick template
 *      recognizer; when no player is seen for 1 s the engine drops back to lobby logic;
 *   4. match path: optional reload-watchdog OCR every 3.2 s and "not a match anymore"
 *      check via LobbyController.a(), then FrameBudget.skip(), frame-shift estimation
 *      (FrameShiftTracker) and YOLO detection (YoloDetector.d());
 *   5. {@link #b(Image, List, int, int, float)} turns detections into joystick/ability
 *      actions: target pick, Navigator tactics, aim/fire, super/gadget/hyper presses,
 *      status text for the overlay.
 */
public final class BotEngine implements AutoCloseable {
    /** OCR words that trigger the reload watchdog tap. */
    public static final HashSet F = new HashSet(Arrays.asList("RELOAD", L10n.c("ПЕРЕЗАГРУЗИТЬ"), L10n.c("ПЕРЕЗАПУСК"), L10n.c("ПЕРЕЗАПУСТИТЬ"), "RECONNECT", L10n.c("ПОДКЛЮЧИТЬСЯ"), L10n.c("ЗАНОВО"), L10n.c("ПОВТОРИТЬ")));

    /** App context. */
    public final Context a;
    /** Calibrated control zone layout. */
    public final ControlZones b;
    /** ONNX detector; null if model init failed. */
    public final YoloDetector c;
    /** Lobby / menu recognizer and tap controller (external callers read this). */
    public final LobbyController d;
    /** Movement planner (read by CampDetector). */
    public final Navigator g;

    /** True while a match is considered running. */
    public boolean r;
    /** Reload-watchdog cooldown deadline (epoch ms). */
    public volatile long z;

    private final StrafeState strafe;
    private final FrameShiftTracker shiftTracker;
    private final AbilityDetector abilityDetector;
    private final MoveState moveState;
    private final TextOcr textOcr;

    private long createdNanos;
    private long fpsWindowStartNanos;
    private long lastFrameNanos;
    private long lastCombatNanos;
    private volatile long lobbyBackoffUntilNanos;
    private int frameCount;
    private int selfSeenStreak;
    private int selfLostSinceSec;
    private float cachedSensitivity = -1.0f;
    private long sensitivityAtNanos;
    private String cachedBrawlerName;
    private long brawlerAtNanos;
    private boolean enemyOrMateSeen;
    private long lastLobbyCheckNanos;
    private long lastReloadCheckNanos;
    private long lastUltraMs;
    private long lastGadgetMs;
    private long lastHyperMs;
    private long lastAutoClickMs;

    public BotEngine(CaptureService captureService) {
        this.strafe = new StrafeState();
        this.strafe.lastX = Float.NaN;
        this.strafe.lastY = Float.NaN;
        this.strafe.stepIndex = -1;
        this.shiftTracker = new FrameShiftTracker();
        this.g = new Navigator();
        this.abilityDetector = new AbilityDetector();
        this.moveState = new MoveState();
        this.createdNanos = System.nanoTime();
        this.fpsWindowStartNanos = System.nanoTime();
        this.cachedSensitivity = -1.0f;
        YoloDetector yoloDetector = null;
        this.cachedBrawlerName = null;
        this.textOcr = new TextOcr();
        Context applicationContext = captureService.getApplicationContext();
        this.a = applicationContext;
        BotState.d(L10n.c("ОЖИДАНИЕ КАДРА"));
        this.b = ControlZones.a(applicationContext);
        this.d = new LobbyController(applicationContext);
        synchronized (BrawlerData.class) {
            if (!BrawlerData.c) {
                BrawlerData.c = true;
                try (InputStream inputStreamOpen = applicationContext.getAssets().open("brawlers_info.json")) {
                    ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = inputStreamOpen.read(buffer)) > 0) {
                        byteArrayOutputStream.write(buffer, 0, read);
                    }
                    BrawlerData.b = new JSONObject(new String(byteArrayOutputStream.toByteArray(), "UTF-8"));
                } catch (Throwable unused) {
                    BrawlerData.b = null;
                }
            }
        }
        try {
            yoloDetector = new YoloDetector(this.a);
        } catch (RuntimeException e) {
            BotState.d = false;
            e.getMessage();
            boolean z = BotState.a;
        }
        this.c = yoloDetector;
    }

    /** Nearest detection of the given class to the reference detection (pixel distance). */
    public static Detection d(ArrayList arrayList, Detection reference, int classId) {
        Iterator it = arrayList.iterator();
        Detection best = null;
        float bestDist = Float.MAX_VALUE;
        while (it.hasNext()) {
            Detection candidate = (Detection) it.next();
            if (candidate.a == classId) {
                float dx = candidate.a() - reference.a();
                float dy = candidate.b() - reference.b();
                float dist = (dy * dy) + (dx * dx);
                if (dist < bestDist) {
                    best = candidate;
                    bestDist = dist;
                }
            }
        }
        return best;
    }

    /** Entry point: process one camera frame. */
    public final void a(Image image) {
        int reloadMode = 0;
        int autoClickMode = 1;
        if (!BotState.d && (BotState.e.startsWith("ОЖИДАНИЕ КАДРА") || "ОЖИДАНИЕ ПОВОРОТА В ИГРУ".equals(BotState.e))) {
            BotState.d(image.getWidth() >= image.getHeight() ? L10n.c("ПОЛУЧЕН LANDSCAPE-КАДР") : L10n.c("КАДР ПОРТРЕТНЫЙ — ОТКРОЙТЕ ИГРУ"));
            BotState.b(this.a);
        }
        if (!BotState.b) {
            this.lastCombatNanos = 0L;
            BotAccessibilityService.m();
            BotState.c = L10n.c("ГОТОВ");
            return;
        }
        if (image.getWidth() < image.getHeight()) {
            this.lastCombatNanos = 0L;
            BotState.c = L10n.c("ПОВЕРНИТЕ ИГРУ");
            BotState.d(L10n.c("КАДР ПОРТРЕТНЫЙ — ОТКРОЙТЕ ИГРУ"));
            BotAccessibilityService.m();
            return;
        }
        long nowNanos = System.nanoTime();
        long sinceLastFrame = nowNanos - this.lastFrameNanos;
        if ((!this.r || BotState.p) && sinceLastFrame < 140000000L) {
            return;
        }
        this.lastFrameNanos = nowNanos;
        if (BotState.p) {
            // Autoplay: template-match lobby and tap the remembered PLAY button.
            BotState.j = image.getWidth();
            BotState.k = image.getHeight();
            c(image, nowNanos);
            AutoGrindController c0324b2 = this.d.c;
            if (c0324b2.g() || c0324b2.c() || c0324b2.f == 3) {
                BotState.c = L10n.c("АВТОКЛИКЕР · ВЫБОР БОЙЦА");
                return;
            }
            LobbyController lobby = this.d;
            if (lobby.r < 0.0f || lobby.s < 0.0f) {
                BotState.c = L10n.c("АВТОКЛИКЕР · ЖДУ КНОПКУ PLAY");
                return;
            }
            long nowMs = nowNanos / 1000000L;
            if (nowMs - this.lastAutoClickMs < 3000) {
                return;
            }
            this.lastAutoClickMs = nowMs;
            BotAccessibilityService.i();
            String status = L10n.c("АВТОКЛИКЕР: ТАП ПО PLAY");
            if (status == null) {
                status = "";
            }
            BotAccessibilityService.l = status;
            float px = this.d.r;
            float py = this.d.s;
            if (BotAccessibilityService.q(px, py)) {
                return;
            }
            BotAccessibilityService.o(px, py, new OcrReloadWatcher(this, autoClickMode));
            BotState.c = L10n.c("АВТОКЛИКЕР · ТАП ПО PLAY");
            return;
        }
        if (this.c == null) {
            BotState.c = L10n.c("ОШИБКА ONNX");
            BotAccessibilityService.m();
            return;
        }
        try {
            BotState.j = image.getWidth();
            BotState.k = image.getHeight();
            BotState.c = L10n.c(BotState.d ? "ONNX-ДЕТЕКЦИЯ" : "ЗАГРУЗКА ONNX");
            boolean wasInMatch = this.r;
            if (wasInMatch || !c(image, nowNanos)) {
                if (this.r && nowNanos - this.lastLobbyCheckNanos > 800000000L) {
                    // Every 800 ms during a match, check whether we actually left the match.
                    this.lastLobbyCheckNanos = nowNanos;
                    int nonMatchClass = -1;
                    try {
                        LobbyController lobby = this.d;
                        OcrBox box = lobby.a((List) lobby.b.a(image).b);
                        if (box == null) {
                            lobby.h = -1;
                            lobby.i = 0;
                        } else {
                            BotAccessibilityService.t();
                            int i4 = lobby.h;
                            int i5 = box.a;
                            if (i5 == i4) {
                                lobby.i++;
                            } else {
                                lobby.h = i5;
                                lobby.i = 1;
                            }
                            if (lobby.i >= (i5 == 2 ? 1 : 2)) {
                                nonMatchClass = i5;
                            }
                        }
                    } catch (Exception unused) {
                    }
                    if (nonMatchClass < 0 && nowNanos - this.lastReloadCheckNanos > 3200000000L) {
                        this.lastReloadCheckNanos = nowNanos;
                        try {
                            this.textOcr.d(image, new OcrReloadWatcher(this, reloadMode));
                        } catch (RuntimeException unused2) {
                        }
                    }
                    if (nonMatchClass >= 0) {
                        this.r = false;
                        this.selfSeenStreak = 0;
                        this.enemyOrMateSeen = false;
                        this.selfLostSinceSec = 0;
                        this.strafe.reset(nowNanos / 1000000L);
                        this.shiftTracker.a = false;
                        BotAccessibilityService.m();
                        BotState.c = L10n.c("ЭТО НЕ КАТКА — ВОЗВРАТ В ЛОББИ-ЛОГИКУ");
                        c(image, nowNanos);
                        return;
                    }
                }
                if (FrameBudget.skip(this, image)) {
                    return;
                }
                float shift = this.shiftTracker.b(image);
                DetectionFrame frame = this.c.d(image);
                f(frame, nowNanos);
                b(image, frame.a, image.getWidth(), image.getHeight(), shift);
                if (!wasInMatch || this.r) {
                    return;
                }
                c(image, nowNanos);
            }
        } catch (Exception e) {
            BotState.d = false;
            e.getMessage();
            boolean z2 = BotState.a;
            BotState.c = L10n.c("ОШИБКА ONNX");
            BotAccessibilityService.m();
        }
    }

    /**
     * Per-frame decision pass over the detections.
     *
     * @param image   current frame
     * @param list    raw detections (Detection)
     * @param frameW  frame width in pixels
     * @param frameH  frame height in pixels
     * @param shift   camera shift magnitude from FrameShiftTracker
     */
    public final void b(Image image, List list, int frameW, int frameH, float shift) {
        if (BotState.m) {
            OverlayTracker.g(this, image, list);
        }
        UltimateDetector.h(this, image, list);

        ArrayList<Detection> detections = new ArrayList<>();
        for (Object o : list) {
            Detection detection = (Detection) o;
            if (detection.a != -1) {
                detections.add(detection);
            }
        }
        if (!BotState.m || frameW <= 0 || frameH <= 0) {
            BotState.z = 0;
        } else {
            int count = Math.min(detections.size(), 256);
            float invW = 1.0f / frameW;
            float invH = 1.0f / frameH;
            for (int i = 0; i < count; i++) {
                Detection detection = detections.get(i);
                float[] boxes = BotState.x;
                int base = i * 4;
                boxes[base] = detection.c * invW;
                boxes[base + 1] = detection.d * invH;
                boxes[base + 2] = detection.e * invW;
                boxes[base + 3] = detection.f * invH;
                BotState.y[i] = detection.a;
            }
            BotState.z = count;
        }

        Detection self = null;
        for (Detection detection : detections) {
            if (detection.a == 0 && (self == null || detection.b > self.b)) {
                self = detection;
            }
        }
        long nowNanos = System.nanoTime();
        long nowMs = nowNanos / 1000000L;
        for (Detection detection : detections) {
            int classId = detection.a;
            if (classId == 2 || classId == 1 || classId == 3) {
                this.enemyOrMateSeen = true;
                break;
            }
        }
        if (self == null) {
            this.selfSeenStreak = 0;
            this.enemyOrMateSeen = false;
            if (this.r) {
                int lostAt = this.selfLostSinceSec;
                int nowSec = (int) nowMs;
                if (lostAt == 0) {
                    this.selfLostSinceSec = nowSec;
                } else if (nowSec - lostAt >= 1000) {
                    this.r = false;
                }
            }
        } else {
            this.selfLostSinceSec = 0;
            if (!this.r) {
                int streak = this.selfSeenStreak + 1;
                this.selfSeenStreak = streak;
                if (streak >= 3 && this.enemyOrMateSeen) {
                    this.r = true;
                    LobbyController lobby = this.d;
                    if (!lobby.o) {
                        lobby.q = System.currentTimeMillis();
                    }
                    lobby.o = true;
                    lobby.p = false;
                    lobby.d = -1;
                    lobby.e = 0;
                    lobby.g = 0.0f;
                    lobby.f = 0.0f;
                }
            }
        }
        if (CampDetector.frame(this, image, list, frameW, frameH, shift)) {
            return;
        }

        Detection enemy = self == null ? null : d(detections, self, 2);
        ArrayList<Detection> enemies = new ArrayList<>();
        for (Detection detection : detections) {
            if (detection.a == 3) {
                enemies.add(detection);
            }
        }
        String mateLabel = "К ТИММЕЙТУ";
        if (self == null || enemy == null) {
            // ---- fallback: keep firing briefly, otherwise go to lobby logic / patrol ----
            long lastCombat = this.lastCombatNanos;
            if (lastCombat != 0 && nowNanos - lastCombat <= 1050000000L) {
                BotAccessibilityService.g();
                BotState.c = L10n.c("ЦЕЛЬ ПО ПАМЯТИ");
                return;
            }
            if (self == null) {
                this.strafe.reset(nowMs);
                BotAccessibilityService.m();
                BotState.c = L10n.c("НЕ ВИЖУ СЕБЯ — СТОИМ");
                return;
            }
            String style = CampDetector.style(e());
            float[] gas = null;
            if (isSmartStyle(style)) {
                Navigator nav = this.g;
                if (nowMs - nav.h > 220) {
                    nav.h = nowMs;
                    nav.l(image, self, frameW, frameH);
                }
                gas = nav.b();
                if (gas != null) {
                    float w = frameW;
                    gas = nav.e(self.a(), self.b(), enemies, (w * 53.0f) / 1920.0f, (w * 54.0f) / 1920.0f,
                        new float[][]{gas, Navigator.i(gas[0], 0.0f), Navigator.i(0.0f, gas[1])}, gas);
                }
            }
            if (gas != null) {
                float w = frameW;
                PointF origin = new PointF(this.b.a * w, this.b.b * frameH);
                float reach = g() * w * 0.07f;
                BotAccessibilityService.p(origin.x, origin.y, (gas[0] * reach) + origin.x, (gas[1] * reach) + origin.y, frameW, frameH);
                BotState.c = L10n.c("ГАЗ — УХОД (БЕЗ ВРАГА)");
                this.lastCombatNanos = System.nanoTime();
                return;
            }
            Detection mate = d(detections, self, 1);
            StrafeState st = this.strafe;
            float sx = self.a();
            float sy = self.b();
            float scale = frameW > 0 ? frameW / 1920.0f : 1.0f;
            float deadzone = 10.0f * scale;
            if (!st.initialized) {
                st.initialized = true;
                st.moveMs = nowMs;
                st.lastX = sx;
                st.lastY = sy;
            }
            if (((float) Math.hypot(sx - st.lastX, sy - st.lastY)) < deadzone || shift >= 1.0f) {
                st.moveMs = nowMs;
                st.stepIndex = -1;
                st.lastX = sx;
                st.lastY = sy;
            }
            int idx = st.stepIndex;
            I9 cmd;
            if (idx < 0 || nowMs - st.moveMs >= 1650) {
                if (idx < 0) {
                    st.stepIndex = 0;
                    st.stepMs = nowMs;
                } else if (nowMs - st.stepMs >= 1050) {
                    st.stepIndex = (idx + 1) % 5;
                    st.stepMs = nowMs;
                }
                float[] dir = StrafeState.DIRS[st.stepIndex];
                cmd = new I9(dir[0], dir[1], "ОБХОД СТЕНЫ " + (st.stepIndex + 1));
            } else if (mate != null) {
                float dx = mate.a() - sx;
                float dy = mate.b() - sy;
                if (dy > 0.0f) {
                    dy = 0.0f;
                }
                float dist = (float) Math.hypot(dx, dy);
                if (dist > scale * 40.0f) {
                    cmd = new I9(dx / dist, dy / dist, mateLabel);
                } else {
                    cmd = new I9(0.0f, -1.0f, "ВПЕРЁД");
                }
            } else {
                cmd = new I9(0.0f, -1.0f, "ВПЕРЁД");
            }
            float w = frameW;
            PointF origin = new PointF(this.b.a * w, this.b.b * frameH);
            float sens = g();
            BotAccessibilityService.p(origin.x, origin.y, (cmd.a * w * 0.07f * sens) + origin.x, (cmd.b * w * 0.07f * sens) + origin.y, frameW, frameH);
            BotState.c = cmd.c;
            return;
        }

        // ---- in combat: plan movement and abilities ----
        this.strafe.reset(nowMs);
        ArrayList<Detection> enemyList = new ArrayList<>();
        ArrayList<Detection> mateList = new ArrayList<>();
        for (Detection detection : detections) {
            int classId = detection.a;
            if (classId == 2) {
                enemyList.add(detection);
            } else if (classId == 1) {
                mateList.add(detection);
            }
        }

        // Ability availability from button pixels (+ UltimateDetector super detection).
        ControlZones ctrl = this.b;
        AbilityDetector abilities = this.abilityDetector;
        int width = image.getWidth();
        int height = image.getHeight();
        if (width > 0 && height > 0) {
            float areaScale = (width * height) / 2073600.0f;
            int superThreshold = Math.round(1800.0f * areaScale);
            int gadgetThreshold = Math.round(1300.0f * areaScale);
            int hyperThreshold = Math.round(1800.0f * areaScale);
            float radius = Math.min(width, height) * 0.05f;
            float fw = width;
            float fh = height;
            int superCount = UltimateDetector.g() ? superThreshold : 0;
            int gadgetCount = AbilityDetector.a(image, ctrl.g * fw, ctrl.h * fh, radius);
            int hyperCount = AbilityDetector.a(image, ctrl.i * fw, ctrl.j * fh, radius);
            abilities.superStreak = superCount >= superThreshold ? Math.min(abilities.superStreak + 1, 6) : 0;
            abilities.gadgetStreak = gadgetCount >= gadgetThreshold ? Math.min(abilities.gadgetStreak + 1, 6) : 0;
            abilities.hyperStreak = hyperCount >= hyperThreshold ? Math.min(abilities.hyperStreak + 1, 6) : 0;
            abilities.flags.superReady = abilities.superStreak >= 2;
            abilities.flags.gadgetReady = abilities.gadgetStreak >= 2;
            abilities.flags.hyperReady = abilities.hyperStreak >= 2;
        }

        Navigator nav = this.g;
        String style = CampDetector.style(e());
        String brawlerName = BotState.q;
        C0273a flags = this.abilityDetector.flags;
        MoveState state = this.moveState;
        state.reset();
        float w = frameW;
        float pad = (18.0f * w) / 1920.0f;
        float step = (54.0f * w) / 1920.0f;
        X1 stats = resolveStats(brawlerName, frameW);
        float px = self.a();
        float py = self.b();
        long period = nowMs / 2000L;
        if (period != nav.c) {
            nav.c = period;
            nav.b = (period % 2 == 0) ? 1.0f : -1.0f;
        }
        boolean smart = isSmartStyle(style);
        if (smart && nowMs - nav.h > 220) {
            nav.h = nowMs;
            nav.l(image, self, frameW, frameH);
        }
        float[] gas = smart ? nav.b() : null;
        Detection target = SegmentDetector.j(enemyList, px, py, stats);
        if (gas != null) {
            state.moving = true;
            state.dx = gas[0];
            state.dy = gas[1];
            state.label = L10n.c("ГАЗ — УХОД");
            if (target != null) {
                nav.c(state, stats, brawlerName, px, py, target, enemies, flags, nowMs);
            }
        } else if (target == null) {
            if ("follower".equals(style) || "team_showdown".equals(style) || "showdown_survivor".equals(style)) {
                Detection mate = Navigator.h(mateList, px, py);
                if (mate != null) {
                    float dx = mate.a() - px;
                    float dy = mate.b() - py;
                    float dist = (float) Math.hypot(dx, dy);
                    if (dist > step) {
                        float nx = dx / dist;
                        float ny = dy / dist;
                        float[] dir = nav.e(px, py, enemies, pad, step, new float[][]{{nx, ny}, {nx, 0.0f}, {0.0f, ny}}, new float[]{0.0f, -1.0f});
                        state.moving = true;
                        state.dx = dir[0];
                        state.dy = dir[1];
                        state.label = L10n.c(mateLabel);
                    }
                }
                if (smart) {
                    float cx = w * 0.5f;
                    float cy = frameH * 0.5f;
                    if (Math.hypot(cx - px, cy - py) < step * 2.0f) {
                        cx += ((nav.random.nextFloat() * 2.0f) - 1.0f) * step;
                        cy += ((nav.random.nextFloat() * 2.0f) - 1.0f) * step;
                    }
                    float dx = cx - px;
                    float dy = cy - py;
                    float dist = (float) Math.hypot(dx, dy);
                    if (dist > 4.0f) {
                        float nx = dx / dist;
                        float ny = dy / dist;
                        float[] dir = nav.e(px, py, enemies, pad, step, new float[][]{{nx, ny}, {nx, 0.0f}, {0.0f, ny}}, new float[]{0.0f, -1.0f});
                        state.moving = true;
                        state.dx = dir[0];
                        state.dy = dir[1];
                        state.label = L10n.c("К ЦЕНТРУ");
                    }
                }
            }
        } else {
            float dx = target.a() - px;
            float dy = target.b() - py;
            float dist = (float) Math.hypot(dx, dy);
            if (dist >= 1.0f) {
                float nx = dx / dist;
                float ny = dy / dist;
                nav.c(state, stats, brawlerName, px, py, target, enemies, flags, nowMs);
                float[] dir;
                if ("universal_smart_v5".equals(style)) {
                    dir = rushDirection(nav, stats, nx, ny, dist, px, py, enemies, pad, step);
                    state.label = "RUSH · ".concat(Navigator.a(stats));
                } else if ("default_up".equals(style)) {
                    dir = nav.d(stats, nx, ny, dist, enemies, pad, step, px, py, true);
                    state.label = "DEFAULT UP";
                } else {
                    dir = nav.d(stats, nx, ny, dist, enemies, pad, step, px, py, false);
                    state.label = "DEFAULT RIGHT";
                }
                if (smart) {
                    state.label = "SHOWDOWN · " + state.label;
                }
                state.moving = true;
                state.dx = dir[0];
                state.dy = dir[1];
            }
        }

        // ---- apply movement joystick ----
        PointF moveOrigin = new PointF(ctrl.a * w, ctrl.b * frameH);
        PointF attackOrigin = new PointF(ctrl.c * w, ctrl.d * frameH);
        float reach = 0.07f * w * g();
        if (state.moving) {
            BotAccessibilityService.p(moveOrigin.x, moveOrigin.y, (state.dx * reach) + moveOrigin.x, (state.dy * reach) + moveOrigin.y, frameW, frameH);
        }
        // ---- apply attack joystick (aim at target with small pull toward its direction) ----
        if (state.attack) {
            float tx = enemy.a() - self.a();
            float ty = enemy.b() - self.b();
            float dist = (float) Math.hypot(tx, ty);
            float maxStep = Math.max(0.045f * w, Math.min(0.09f * w, 0.12f * dist));
            float ax = attackOrigin.x + (dist > 1.0f ? (tx / dist) * maxStep : 0.0f);
            float ay = attackOrigin.y + (dist > 1.0f ? maxStep * (ty / dist) : 0.0f);
            float mx = moveOrigin.x + (state.dx * reach);
            float my = moveOrigin.y + (state.dy * reach);
            long hold = state.holdMs;
            AdbInput overlay = AdbInput.c();
            if (overlay != null) {
                final float moveX = BotAccessibilityService.e(frameW, moveOrigin.x);
                final float moveY = BotAccessibilityService.e(frameH, moveOrigin.y);
                final float aimX = BotAccessibilityService.e(frameW, mx);
                final float aimY = BotAccessibilityService.e(frameH, my);
                final float attackX = BotAccessibilityService.e(frameW, attackOrigin.x);
                final float attackY = BotAccessibilityService.e(frameH, attackOrigin.y);
                final float targetX = BotAccessibilityService.e(frameW, ax);
                final float targetY = BotAccessibilityService.e(frameH, ay);
                overlay.o.post(new Runnable() {
                    @Override
                    public final void run() {
                        AdbInput o = overlay;
                        o.u();
                        o.g(moveX, moveY);
                        o.y(aimX, aimY);
                        o.x = attackX;
                        o.y = attackY;
                        o.z = targetX;
                        o.A = targetY;
                        o.B = hold;
                        o.w = true;
                        o.u = SystemClock.uptimeMillis();
                        if (o.G) {
                            return;
                        }
                        o.G = true;
                        o.o.post(o.H);
                    }
                });
            } else {
                BotAccessibilityService service = BotAccessibilityService.m;
                if (service != null) {
                    service.a.post(new GestureCommandRunnable(service, new GestureStrokeSpec(
                        BotAccessibilityService.e(frameW, moveOrigin.x),
                        BotAccessibilityService.e(frameH, moveOrigin.y),
                        BotAccessibilityService.e(frameW, mx),
                        BotAccessibilityService.e(frameH, my),
                        BotAccessibilityService.e(frameW, attackOrigin.x),
                        BotAccessibilityService.e(frameH, attackOrigin.y),
                        BotAccessibilityService.e(frameW, ax),
                        BotAccessibilityService.e(frameH, ay),
                        hold), 1));
                }
            }
        } else if (state.moving) {
            BotAccessibilityService.g();
        }

        // ---- hypercharge / ultra / gadget presses (cooldown 2.5 s each) ----
        boolean overlayActive = AdbInput.l();
        MoveState st = this.moveState;
        boolean skipAbilities = false;
        if (st.useHyper && nowMs - this.lastHyperMs > 2500) {
            this.lastHyperMs = nowMs;
            PointF p = new PointF(ctrl.i * w, ctrl.j * frameH);
            BotAccessibilityService.n(p.x / w, p.y / frameH);
            L10n.c("ГИПЕРЗАРЯД НАЖАТ");
            System.currentTimeMillis();
            if (!overlayActive && UltimateDetector.c()) {
                this.g.e = 0L;
                skipAbilities = true;
            }
        }
        if (!skipAbilities) {
            if (UltimateDetector.c() && nowMs - this.lastUltraMs > 2500) {
                this.lastUltraMs = nowMs;
                BotAccessibilityService.n(UltimateDetector.g, UltimateDetector.h);
                UltimateDetector.j();
                L10n.c("УЛЬТА НАЖАТА");
                System.currentTimeMillis();
            }
            if (st.useGadget && nowMs - this.lastGadgetMs > 2500) {
                this.lastGadgetMs = nowMs;
                PointF p = new PointF(ctrl.g * w, ctrl.h * frameH);
                BotAccessibilityService.n(p.x / w, p.y / frameH);
                L10n.c("ГАДЖЕТ НАЖАТ");
                System.currentTimeMillis();
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append(L10n.c("БОЙ · "));
        sb.append(this.moveState.label);
        if (this.moveState.attack) {
            sb.append(L10n.c(" · ОГОНЬ"));
        }
        BotState.c = sb.toString();
        this.lastCombatNanos = System.nanoTime();
    }

    private static boolean isSmartStyle(String style) {
        return "universal_smart_v5".equals(style) || "showdown_survivor".equals(style) || "team_showdown".equals(style);
    }

    /**
     * "RUSH" tactic for universal_smart_v5: keeps the brawler at its preferred range
     * depending on its tactical class (SNIPER / LOBS / TANK / ASSASSIN / RANGED),
     * strafes sideways every 2 s and falls back to a detour when the path is blocked.
     */
    private static float[] rushDirection(Navigator nav, X1 stats, float nx, float ny, float dist, float px, float py, ArrayList obstacles, float pad, float step) {
        String heroClass = Navigator.a(stats);
        float[] fwd = new float[]{nx, ny};
        float[] back = new float[]{-nx, -ny};
        float sign = nav.b;
        float[] strafe = Navigator.i((-ny) * sign, nx * sign);
        float attackRange = stats.b;
        float safeRange = stats.a;
        float[] dir;
        switch (heroClass) {
            case "SNIPER":
                if (dist < 0.35f * attackRange) {
                    dir = back;
                } else if (dist <= attackRange * 0.75f) {
                    dir = strafe;
                } else {
                    dir = fwd;
                }
                break;
            case "LOBS":
                if (dist < 0.45f * attackRange) {
                    dir = back;
                } else if (dist > attackRange * 0.55f) {
                    dir = fwd;
                } else {
                    dir = strafe;
                }
                break;
            case "TANK":
                dir = dist > attackRange * 0.25f ? fwd : strafe;
                break;
            case "ASSASSIN":
                dir = dist > attackRange * 0.4f ? fwd : strafe;
                break;
            default:
                float maxRange = Math.max(0.5f * safeRange, 0.3f * attackRange);
                float midRange = attackRange * 0.6f;
                if (dist < maxRange) {
                    dir = back;
                } else if (dist <= midRange) {
                    dir = strafe;
                } else {
                    dir = fwd;
                }
                break;
        }
        if (Navigator.g(px, py, dir[0], dir[1], obstacles, pad, step)) {
            float[] detour = SegmentDetector.i(px, py, dir[0], dir[1], obstacles, pad, step);
            if (detour != null) {
                dir = detour;
            } else {
                float[] perp = Navigator.i(-dir[1], dir[0]);
                float[][] candidates = dist < safeRange
                    ? new float[][]{back, strafe, perp}
                    : new float[][]{fwd, strafe, perp};
                boolean found = false;
                for (float[] cand : candidates) {
                    if (!Navigator.g(px, py, cand[0], cand[1], obstacles, pad, step)) {
                        dir = cand;
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    dir = nav.k(px, py, pad, step, obstacles);
                }
            }
        }
        return dir;
    }

    /** Loads the stat block for a brawler from assets/brawlers_info.json and scales ranges to frameW. */
    private static X1 resolveStats(String name, int frameW) {
        X1 stats = BrawlerData.a;
        JSONObject catalog = BrawlerData.b;
        if (catalog != null && name != null) {
            try {
                String key = name.toLowerCase(Locale.ROOT);
                JSONObject entry = catalog.optJSONObject(key);
                if (entry == null) {
                    String normalized = key.replaceAll("[^a-z0-9]", "");
                    Iterator<String> it = catalog.keys();
                    while (it.hasNext()) {
                        String candidate = it.next();
                        if (candidate.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "").equals(normalized)) {
                            entry = catalog.optJSONObject(candidate);
                            break;
                        }
                    }
                }
                if (entry != null) {
                    try {
                        stats = new X1(
                            (float) entry.optDouble("safe_range", 301.0f),
                            (float) entry.optDouble("attack_range", 490.0f),
                            (float) entry.optDouble("super_range", 490.0f),
                            entry.optString("super_type", "damage"),
                            entry.optBoolean("ignore_walls_for_attacks", false),
                            entry.optBoolean("ignore_walls_for_supers", true),
                            (float) entry.optDouble("hold_attack", 0.0f));
                    } catch (Throwable unused) {
                        // keep default stats
                    }
                }
            } catch (Throwable unused2) {
                // keep default stats
            }
        }
        if (frameW > 0 && Math.abs((float) frameW - 1920.0f) >= 1.0f) {
            float scale = frameW / 1920.0f;
            stats = new X1(stats.a * scale, stats.b * scale, stats.c * scale, stats.d, stats.e, stats.f, stats.g);
        }
        return stats;
    }

    /** Lobby / menu recognition pass; returns true when lobby flow handled something. */
    public final boolean c(Image image, long nowNanos) {
        if (nowNanos < this.lobbyBackoffUntilNanos) {
            return false;
        }
        try {
            if (!this.d.b(image)) {
                return false;
            }
            this.lastCombatNanos = 0L;
            this.selfSeenStreak = 0;
            this.strafe.reset(nowNanos / 1000000L);
            this.shiftTracker.a = false;
            return true;
        } catch (Exception unused) {
            this.lobbyBackoffUntilNanos = nowNanos + 5000000000L;
            boolean z = BotState.a;
            System.currentTimeMillis();
            BotState.b(this.a);
            return false;
        }
    }

    @Override
    public final void close() {
        this.d.close();
        this.textOcr.close();
        YoloDetector yoloDetector = this.c;
        if (yoloDetector != null) {
            yoloDetector.close();
        }
    }

    /** Current brawler name (cached for 2 s, read from ProfileStore prefs). */
    public final String e() {
        long nowNanos = System.nanoTime();
        if (this.cachedBrawlerName == null || nowNanos - this.brawlerAtNanos > 2000000000L) {
            this.cachedBrawlerName = ProfileStore.a(this.a).m;
            this.brawlerAtNanos = nowNanos;
        }
        return this.cachedBrawlerName;
    }

    /** Records detection success, inference time and rolling engine FPS for the overlay. */
    public final void f(DetectionFrame frame, long nowNanos) {
        BotState.d = true;
        boolean z = BotState.a;
        BotState.f = frame.b;
        int count = this.frameCount + 1;
        this.frameCount = count;
        float seconds = (nowNanos - this.fpsWindowStartNanos) / 1.0E9f;
        if (seconds >= 1.0f) {
            BotState.g = count / seconds;
            this.frameCount = 0;
            this.fpsWindowStartNanos = nowNanos;
        }
    }

    /** Aim sensitivity (prefs "sens" / 100), cached for 1 s. */
    public final float g() {
        long nowNanos = System.nanoTime();
        if (this.cachedSensitivity < 0.0f || nowNanos - this.sensitivityAtNanos > 1000000000L) {
            this.cachedSensitivity = ProfileStore.a(this.a).j / 100.0f;
            this.sensitivityAtNanos = nowNanos;
        }
        return this.cachedSensitivity;
    }
}
