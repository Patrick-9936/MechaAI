# Engine cluster — cleaned sources (`~/mecha-reverse/work/engine/`)

All files are `package com.projectvoid.botsim;` (flat), Java 8 source level, no `defpackage`
imports. They compile cleanly with `javac -source 8 -target 8` against `android.jar` (API 35)
plus stubbed external classes (`~/mecha-reverse/work/engine` has no binaries).

## 1. Class mapping (also in `mapping.json`)

| old jadx | new name | file | role |
|---|---|---|---|
| `C0613h5` | **BotEngine** | `BotEngine.java` | central per-frame engine: capture hand-off, match/lobby state machine, detection → decision → input |
| `E6` | **LobbyController** | `LobbyController.java` | lobby/menu template recognition (via OcrSession/zQ10), button priority picker, tap automation, match-result handling, PLAY-button coordinate memory |
| `W1` | **TextOcr** | `TextOcr.java` | MLKit TextRecognizer wrapper + Image→Bitmap + fuzzy text match helpers (Levenshtein, OCR digit→letter map, normalisation, similarity) |
| `H6` | **OcrSession** | `OcrSession.java` | thin session wrapper around `zQ10` (open/close reset, per-frame `zQ10.f(Image)` handle) |
| `G6` | **OcrBox** | `OcrBox.java` | data: template/OCR box (class id, confidence, left/top/right/bottom) |
| `C0535fc` | **Detection** | `Detection.java` | data: YOLO/segmentation detection box (class id 0=player,1=mate,2=enemy,3=obstacle, conf, box, gx/gy override, passShot, spawn) |
| `C0583gc` | **Letterbox** | `Letterbox.java` | data: YOLO letterbox transform (scale, padX, padY) |
| `C0631hc` | **DetectionFrame** | `DetectionFrame.java` | data: unmodifiable detection list + inference ms |
| `C1285v8` | **Navigator** | `Navigator.java` | movement/combat steering: obstacle checks, detour selection, yellow-enemy pixel quadrants → escape vector ("gas"), super/gadget/hyper decisions, debug snapshot to Z0 |
| `C1237u8` | **MoveState** | `MoveState.java` | per-frame movement decision (dx,dy,moving,attack,holdMs,useSuper,useGadget,useHyper,label) — fields renamed from a..i |
| `C0661i5` | **FrameShiftTracker** | `FrameShiftTracker.java` | 54×120 luma grid frame-shift estimator (joystick movement compensation). Also keeps the R8-merged listener-queue half used by `IK` (mode 1, `c()`/`d()`) |
| `C0321b` | **AbilityDetector** | `AbilityDetector.java` | counts bright/saturated pixels in circles at the gadget and hyper buttons; debounced ability flags in `C0273a`; static `a(Image,float,float,float)` sampler |
| `J9` | **StrafeState** | `StrafeState.java` | wall-avoid patrol state (`DIRS` 5 vectors, timers) |
| `Y1` | **BrawlerData** | `BrawlerData.java` | brawlers_info.json holder (`b`), default stats (`a`), loaded latch (`c`) + CAM16 colour helpers used by overlay/theme code |
| `C0324b2` | **AutoGrindController** | `AutoGrindController.java` | auto-grind / brawler-select controller: grind list (J8), next-brawler picker, OCR brawler-name matching + tap, swipe/scroll fallback, state machine (1 idle / 2 pick / 3 OCR / 4 Find13 / 6 done), trophy accounting via RankTables |
| `C0391cb` | **RankTables** | `RankTables.java` | static `WIN_TABLE`/`LOSS_TABLE` `{trophyUpperBound, delta}` lookups + instance `a` (trophies), `b` (win streak). R8-merged with androidx nested-scroll two-int state (keep field names a/b!) |
| `T1` | **BrawlerRequestCallback** | `BrawlerRequestCallback.java` | OCR result callback `void a(ArrayList)` (method name kept so C0565g5/C0276a2/S1 only need the class rename) |
| `U1` | **BrawlerRequest** | `BrawlerRequest.java` | brawler-name match result: catalog entry `a` (C1087r2), best score `b`, second score `c`, exact flag `d` |
| `Z1` | *(inlined)* | — | R8 lambda class for the AutoGrindController OCR callback; no jadx source file, rewritten as an anonymous `BrawlerRequestCallback` inside `AutoGrindController.b(Image)` |

Helper classes kept under their original jadx names (not in the rename list, files included so
the cluster is self-contained):

* `X1.java` — brawler stat block (safe_range, attack_range, super_range, super_type, ignore_walls_for_attacks/supers, hold_attack). Shared with `zQ5`.
* `C0273a.java` — ability flags; fields renamed `a,b,c` → `superReady,gadgetReady,hyperReady`.
* `I9.java` — movement command (dir x,y + label).

External names kept untouched (for the global mapping pass): `C0325b3` (control layout),
`C0565g5`, `K1`, `Q1`, `C0276a2`, `S1`, `V1`, `R1`, `C0798l0`, `IK`, `AbstractC1490za`,
`ExecutorC1478z9`, `AbstractC0011Ba`, `C0855m9`, `Z0`, `AbstractC0280a6`, `AbstractC0723ja`, `Rn`,
`K8`, `J8`, `C1087r2`, `AbstractC1135s2`, `Find13`, `RunnableC0656i0`, `AbstractC1442ya`, `E2`,
`CaptureService`, `YoloDetector`, `BotAccessibilityService`, `Camp`, `Budget`, `zQ5`, `zQ6`,
`zQ10`, `zQ17`, `InterfaceC1055qH`, `InterfaceC0854m8`, `InterfaceC0758k8`.

Follow-up additions (integration review):
* `AutoGrindController` keeps all original member names because external classes touch them
  directly: `Find13` uses `e(), i, k, l, f, e, f(), step(...)`; `S1`/`C0276a2` use `k,h,i,j,f`
  and `e(), f()`; `LobbyController`/`BotEngine` use `c,d,e,f,g,h,k` and `a(), b(Image), c(), d(),
  e(), f(), g(), close()`. `b` is a `TextOcr` (`new TextOcr()`), `c` is `RankTables`.
* `AutoGrindController.b(Image)` lambda (`Z1`) rewritten as an anonymous `BrawlerRequestCallback`:
  target-known branch fuzzy-matches OCR against `AbstractC1135s2.a` (catalog List<C1087r2>),
  computes best/second score + exact flag, accepts when `exact || best >= 0.8` and
  `second < 0 || best - second >= 0.15`, and requires the entry id to equal the current target;
  target-unknown branch does exact/near-exact (Levenshtein <= 1, len >= 7) string match.
  Tap when same name+position (±30·w/1920 px) seen twice in a row (1.8 s tap cooldown), else
  swipe (2200 ms cooldown, max 40 attempts -> state 2). The `M1` swipe Runnable is inlined
  (overlay path still uses `RunnableC0656i0(overlay, done, 0)`; service path posts the anonymous
  Runnable that computes swipe start/end from real display metrics, checks overlay bounds and
  calls `BotAccessibilityService.k()/b(...)`).
* `RankTables`: fields `a`/`b` kept because androidx `NestedScrollView` and
  `ActionBarOverlayLayout` instantiate `new C0391cb()` as a two-int scroll state holder; the
  static app tables were renamed `c -> LOSS_TABLE`, `d -> WIN_TABLE` (only LobbyController used
  them). After the global rename pass those androidx files will reference `RankTables` and still
  compile (fields a/b unchanged) — cosmetic only.
* `T1` renamed to `BrawlerRequestCallback`; `TextOcr.d(Image, BrawlerRequestCallback)` updated;
  external implementers/callers (`C0565g5 implements T1`, `C0276a2`/`S1` casts) need only the
  global class rename (method `a(ArrayList)` unchanged).

## 2. Classes from the assignment list that are NOT engine (skipped, ownership confirmed by reading code)

* `C0514f2` — `CalibrationActivity` custom View (drag handles, onDraw/onTouchEvent) → UI agent.
* `C0855m9` — R8-synthetic multi-interface holder used across the whole app (protobuf adapters,
  SQLite, Menu callbacks, ProfileInstallReceiver, Shizuku, `MainActivity`). Not engine. Engine
  only consumes its `b` field as `List<OcrBox>` returned by `zQ10.f(Image)` (`OcrSession`).
* `C1378x5` (`IRemoteProcess` proxy), `D5` (`IShizukuService` proxy), `H5`, `B5` (AIDL stubs),
  `W9`, `X9`, `Y9`, `Z9` (Shizuku binder listeners) → Shizuku library / UI service layer.
* `H1` — synthetic `Parcelable.Creator` multiplexer (BinderContainer, GMS, versionedparcelable).
* `F3` — `OrtProviderOptions.OrtProviderSupplier` lambda (CUDA/TensorRT).
* `P4`, `S1` — synthetic `Runnable` / listener multiplexers (androidx emoji, lifecycle, Shizuku,
  MLKit OCR callback).
* `I4` — MLKit model-info reader/protobuf parser (used by `F4`), not engine.
* `Tm` — androidx `ProfileInstaller` helper (its jadx errors are in library code; not touched).
* `AbstractC1287vA` (the "C1287?" candidate) — empty abstract stub class, no engine logic.

## 3. Protection / anti-tamper

No signature checks, NativeShield calls, `Rm`, `vXBridge11`, `vX9`, anti-debug or encrypted asset
loading exist in these engine classes. `BotEngine` only reads plain `assets/brawlers_info.json`
(kept as-is; final asset stays `brawlers_info.json`) and constructs `YoloDetector` (which the
native/UI agent cleans). Nothing had to be neutralized here.

## 4. BotEngine algorithm

### Constructor
1. Initialise state objects, context, control layout (`C0325b3.a`), `LobbyController`, `TextOcr`.
2. One-time load of `assets/brawlers_info.json` into `BrawlerData.b` (synchronized on `BrawlerData.class`,
   latch `BrawlerData.c`); on failure `BrawlerData.b = null` and default stats `BrawlerData.a` are used.
3. `new YoloDetector(context)` guarded by try/catch (failure leaves `c == null` → "ОШИБКА ONNX").

### `a(Image)` — per-frame entry
* If status is still the initial "waiting" text, publish landscape/portrait hint and broadcast.
* If paused (`!Z0.b`) or portrait frame → stop input, status "ГОТОВ" / "ПОВЕРНИТЕ ИГРУ".
* Frame throttle: skip if `< 140 ms` unless in a match or autoplay (`Z0.p`).
* **Autoplay mode (`Z0.p`)**: run lobby recognizer `c()`, if not in brawler-select (`C0324b2` state)
  and PLAY coordinates were remembered (`d.r/d.s`), tap PLAY every 3 s via
  `BotAccessibilityService.o(...)`.
* **Normal mode**:
  * If in match or lobby pass didn't handle the frame: every 800 ms call `LobbyController.a()`
    on `OcrSession` matches to detect that we are NOT in a match (e.g. lobby box like "play"
    seen twice / "close" once); every 3.2 s if no lobby box, run `TextOcr.d()` with the reload
    watchdog callback (`C0565g5` mode 0) checking the `F` keyword set ("RELOAD", "ПЕРЕЗАГРУЗИТЬ",
    "RECONNECT", …). On "left the match": reset `r`, counters, strafe/shift state, mute input,
    call lobby pass.
  * `Budget.skip(this, image)` (crop/budget module).
  * `shift = FrameShiftTracker.b(image)`; `frame = YoloDetector.d(image)`; `f(frame, now)` updates
    overlay status/inference ms/FPS; `b(image, frame.a, w, h, shift)` runs the decision pass.
  * If we were in a match and `b()` dropped `r` to false → lobby pass `c(image, now)`.

### `b(image, detections, w, h, shift)` — decision pass
1. Optional module hooks: `zQ17.g()` (if `Z0.m`), `zQ6.h()`.
2. Filter out class `-1`; publish up to 256 normalised boxes/classes into `Z0.x/y/z` for the
   overlay debug view.
3. `self` = highest-confidence class-0 box. `nowNanos/nowMs`.
4. If any class 2/1/3 seen → sticky flag `enemyOrMateSeen = true`.
5. Match latch `r`:
   * self missing → reset self streak, `enemyOrMateSeen=false`, start 1 s lost timer when `r`.
   * self present → `selfLostSinceSec=0`; if not in match, count self frames; after 3 frames
     with `enemyOrMateSeen` → `r = true`, mark LobbyController match start (`o=true`, clear box
     streaks, set `q` timestamp if not set).
6. `Camp.frame(...)` (bush/camp module) can consume the frame → return.
7. `enemy` = nearest class-2 to self; `enemies` = all class-3 obstacle boxes ("bush" class).
8. **Fallback (self == null or enemy == null)**:
   * Recent combat memory (≤ 1.05 s since last combat frame) → keep firing (`BotAccessibilityService.g()`),
     status "ЦЕЛЬ ПО ПАМЯТИ".
   * self == null → reset strafe state, stop input, status "НЕ ВИЖУ СЕБЯ — СТОИМ".
   * Smart styles (`universal_smart_v5`, `showdown_survivor`, `team_showdown`): every 220 ms
     `Navigator.l()` yellow-enemy pixel scan around self; if `Navigator.b()` yields an escape
     vector → refine with `Navigator.e()` (padding 53·w/1920, step 54·w/1920) and drive the
     movement joystick; status "ГАЗ — УХОД (БЕЗ ВРАГА)".
   * Otherwise patrol: wall-avoid state machine (`StrafeState.DIRS`, 1.65 s / 1.05 s timers,
     reset when player moved < 10·(w/1920) px or `shift ≥ 1`): if a teammate (class 1) is
     farther than 40·(w/1920) px head toward it, else straight up; drive movement joystick.
9. **Combat branch**:
   * Reset strafe state; split detections into class-2 enemy list and class-1 mate list.
   * Ability detection: `zQ6.g()` for super, pixel counts (`AbilityDetector.a`) at calibrated
     gadget (ctrl.g,h) and hyper (ctrl.i,j) circles; thresholds 1800/1300/1800 × (w·h/2073600),
     radius 0.05·min(w,h); streaks increment to max 6, reset to 0; flags set at streak ≥ 2.
   * Reset `MoveState`; `pad = 18·w/1920`, `step = 54·w/1920`; `stats = resolveStats(Z0.q, w)`
     from brawlers_info.json (lowercase key, fallback alnum-normalised key match; defaults
     safe 301 / attack 490 / super 490 / "damage" / false / true / 0.0; ranges scaled by w/1920).
   * Strafe sign flips every 2 s period bucket (`Navigator.b`).
   * Smart styles: pixel scan every 220 ms, `gas = Navigator.b()`.
   * `target = zQ5.j(enemyList, px, py, stats)` (module target picker).
   * Movement choice:
     * `gas != null` → state moving along gas, label "ГАЗ — УХОД"; if `target != null` also run
       `Navigator.c()` (super/gadget/attack flags).
     * `target == null` → if style is `follower`/`team_showdown`/`showdown_survivor`: chase
       nearest teammate via `Navigator.e()` (pad/step) when farther than `step`, label "К ТИММЕЙТУ";
       in smart styles also walk to screen centre (`w/2, h/2`) with random jitter when near,
       label "К ЦЕНТРУ".
     * `target != null` and distance ≥ 1 px: `Navigator.c()`; direction:
       `universal_smart_v5` → RUSH tactic (SNIPER/LOBS/TANK/ASSASSIN/RANGED range bands, strafe
       every 2 s, and if the chosen vector is blocked: `zQ5.i()` detour, else back/strafe/perp or
       fwd/strafe/perp candidates in turn, else `Navigator.k()` random 8-way free direction),
       label "RUSH · CLASS"; `default_up` → `Navigator.d(..., true)` "DEFAULT UP"; else
       `Navigator.d(..., false)` "DEFAULT RIGHT". Smart styles prepend "SHOWDOWN · ".
   * Apply movement: joystick base = (ctrl.a·w, ctrl.b·h), travel = dir · 0.07·w·sensitivity
     (`sensitivity()` = prefs sens/100 cached 1 s), via `BotAccessibilityService.p(...)`.
   * Apply attack (`state.attack`): aim joystick base = (ctrl.c·w, ctrl.d·h), pull toward
     **nearest enemy** (`enemy`) by `max(0.045w, min(0.09w, 0.12·dist))`; hold duration
     `state.holdMs`; if overlay debug (`C0798l0.c()`) exists post a Runnable updating its
     aim fields (g/y/x/y/z/A/B/w/u, kick H), else post
     `K1(service, Q1(moveXY, aimXY, attackXY, targetXY, hold), 1)` on the service handler.
     If not attacking but moving → `BotAccessibilityService.g()`.
   * Abilities (2.5 s cooldown each):
     * hyper (`state.useHyper`): press at ctrl.i,j via `BotAccessibilityService.n`; if overlay
       not active AND `zQ6.c()` → reset `Navigator.e = 0` and skip ultra/gadget this frame
       (bytecode-faithful quirk).
     * ultra: if `zQ6.c()` → press `zQ6.g,h`, `zQ6.j()`.
     * gadget (`state.useGadget`): press at ctrl.g,h.
   * Status `Z0.c = "БОЙ · " + label (+ " · ОГОНЬ" if attacking)`, `lastCombatNanos = now`.

### `c/d/e/f/g/close`
* `c(Image,long)` — lobby recognition with 5 s backoff on exception; on success clears combat timer,
  self streak, resets strafe and shift-initialised flag.
* `d(list, ref, classId)` — nearest box of class `classId` (squared pixel distance).
* `e()` — brawler name cached 2 s from `Rn.a(context).m` (picked brawler).
* `f(frame, now)` — `Z0.d=true`, `Z0.f=frame.b`, rolling FPS → `Z0.g`.
* `g()` — aim sensitivity cached 1 s (`Rn.a(context).j / 100`).
* `close()` — closes LobbyController, TextOcr, YoloDetector (if non-null).

## 5. External API kept compatible

* **BotEngine** public members used by other clusters: fields `a` Context, `b` C0325b3, `c` YoloDetector,
  `d` LobbyController, `g` Navigator, `r` boolean, `z` volatile long; static `F`; methods
  `a(Image)`, `b(Image,List,int,int,float)`, `c(Image,long)`, `d(ArrayList,Detection,int)`,
  `e()`, `f(DetectionFrame,long)`, `g()`, `close()`. (Used by `CaptureService`, `Camp`, `Budget`,
  `zQ6`, `zQ17`, `C0565g5`.)
* **LobbyController** fields `a`..`s` names kept (S1 reads `n,m,c,a`; C0565g5 reads `o,q,p,d,e,g,f`;
  BotEngine reads `c,r,s,h,i` and calls `a(List)`, `b(Image)`, `close()`).
* **Detection** `a,b,c,d,e,f,gx,gy,passShot,spawn` + `a()`, `b()` kept (YoloDetector, Camp, zQ5,
  zQ6, zQ17, Hybrid, zQ1, zQ4).
* **OcrBox** `a..f`, **DetectionFrame** `a,b`, **Letterbox** `a,b,c` kept.
* **TextOcr** `a`, static `a,b,c,e,f`, instance `d(Image,T1)`, `close()` kept (C0565g5, S1, C0324b2).
* **OcrSession** `a`, `a(Image)`, `original(Image)`, `close()` kept (E6, vXa).
* **Navigator** static `a`(X1), `f,g,h,i`; instance `b()`(float[]),`c`,`d`,`e`,`j`,`k`,`l` kept
  (`zQ5` calls static `g`; BotEngine/Camp call the rest). Instance fields renamed to
  `random,strafeSign,strafePeriod,lastSuperMs,lastSuperCheckMs,quadrants,threshold,lastScanMs`.
* **MoveState** / **C0273a** fields renamed (only BotEngine/Navigator/AbilityDetector use them).
* **FrameShiftTracker** `a` (initialised flag), `b(Image)`, constructor(int), `c(InterfaceC1055qH)`,
  `d(AbstractC1490za)` kept (BotEngine uses `a=false`, `b(image)`; `IK` uses mode 1 + `c`/`d`).

## 6. Rewrites / risks / open issues

* **`BotEngine.b()` recovered from raw dex**: the shipped jadx output threw
  `NullPointerException: Switch insn not found in header` and duplicated ~half the method.
  Reconstruction used:
  1. fresh jadx 1.5.7 single-class decompile with `--no-restore-switch-over-string`
     (0 errors, raw string-switch form),
  2. r2ghidra `decomp` on `h5.method.b` (classes.dex @ 0x12fb9c) for the true control flow,
  3. baksmali (via `apktool d -r` on a 2-entry apk zip) to verify the hyper/ultra/gadget
     skip-flow, the smart-style boolean, the follower condition and the RUSH candidate loop.
  Preserved quirks: hyper press skips ultra/gadget on that frame when `!overlay && zQ6.c()`;
  `enemyOrMateSeen` stays true until self is lost; attack aiming uses nearest class-2 (`enemy`)
  while `zQ5.j` target drives strategy; fallback gas refinement uses pad 53·w/1920 (vs 18·w/1920
  in combat).
* **`Navigator.l()`** pixel loop was duplicated/tangled by jadx; rewritten from r2ghidra
  (`v8.method.l` @ 0x169c08). Hue math kept: `max in [221,235]`, `sat in [90,114]`, `hue*0.5 in [30,57]`,
  +9 per hit per quadrant.
* **`BotEngine` constructor** asset-read loop (jadx duplicated close/`throw th`) rewritten as a
  normal try-with-resources.
* **LobbyController (E6)**: the anonymous `R1` callback (originally synthetic class `D6`) is
  inlined; `S1`/`C0276a2` synthetic callbacks kept by name.
* **FrameShiftTracker** is an R8-merged class: the second half (`mode == 1`, `c`/`d` queue) belongs
  to MLKit task class `IK` (`defpackage.IK`, not mine). If integration splits it, `IK` must be
  updated; if a global rename pass rewrites `C0661i5` → `FrameShiftTracker` in `IK`, it compiles
  as-is.
* **`C0855m9`** is the R8-synthetic holder; `OcrSession.a(Image)` returns it and LobbyController
  reads `.b` as `List<OcrBox>`. Keep `C0855m9` in the final tree (do not rename).
* **`Y1` → `BrawlerData`**: also contains CAM16 colour helpers used by `D2`, `C0562g2`, `C0164Pb`
  (UI/overlay). Global rename pass must apply the mapping there.
* **`S1`** is referenced in `LobbyController` with `(AutoCloseable, Object, int)` constructor —
  matches current jadx signature; if the UI/other agent rewrites synthetic wrappers, update calls.
* Integer constants from `com.google.mlkit.common.MlKitException` are used as switch labels in
  `LobbyController.a()` (12/14/15/16/18); they are compile-time constants and stay valid.
* No behavior tests were run on-device; validation was javac (Java 8, android.jar) + manual
  bytecode cross-check of the rewritten methods.

## 7. Integration fixes (default-package removal, relocated MLKit Task API)

Default-package references cannot be used from `package com.projectvoid.botsim`. Changes:

* **`V1` → `OcrToken`** (`OcrToken.java`): app OCR token (`String a`, `Rect b`, `float c`);
  used by `TextOcr`, `AutoGrindController`, `OcrReloadWatcher`.
* **`TextOcr.d(Image, BrawlerRequestCallback)`** rewritten against the relocated MLKit Task API
  (`thirdparty.jar`): `TextRecognizer.process(InputImage)` → `com.google.android.gms.tasks.Task`,
  `addOnSuccessListener(Executor, OnSuccessListener)` / `addOnFailureListener(Executor, OnFailureListener)`
  with `OnSuccessListener.c(Object)`. Emits the same `ArrayList<OcrToken>` as old `S1.c`
  (lines: box != null && text non-blank; then elements with box != null; confidence from
  `getConfidence()`), `Text` cast from the listener object; failure delivers an empty list.
  Executor = main thread (`Handler(Looper.getMainLooper())` posting Runnables) like the original
  Task default. No `AbstractC1490za` / `IK` / `ExecutorC1478z9` / `AbstractC0011Ba` / `S1` /
  `C0276a2` references remain in TextOcr.
* **`C0565g5` → `OcrReloadWatcher`** (`OcrReloadWatcher.java`): mode 1 = autoplay PLAY tap result
  (arms `LobbyController` match state `o/q/p/d/e/g/f`, logs, `Z0.b`); other modes = OCR reload
  watchdog (`a(ArrayList)` scans `OcrToken`s, conf >= 0.4, keyword set `BotEngine.F`,
  normalized box in x 0.15..0.85 / y 0.25..0.85, 8 s cooldown `engine.z`, taps via
  `BotAccessibilityService.o`, status "RELOAD-ВОТЧДОГ"). `BotEngine` uses it for both callbacks.
* **`C0855m9` → `LobbyScanResult`** (`LobbyScanResult.java`): list-holder variant only
  (`List b` = unmodifiable list, ctor `(ArrayList)`) used by `OcrSession`/`LobbyController`
  and by the modules cluster (`LobbyDetector`, `ImageFrame`, `TemplateTracker`,
  `LobbyScreenProbe` — global rename of `C0855m9` covers those files; they only use
  `new C0855m9(ArrayList)` and `.b`). The other R8-merged uses of `C0855m9` were already
  replaced by the UI cluster with dedicated classes.
* **`S1` inlined**: tap-result callbacks for the brawler-card tap in `AutoGrindController`
  (old case 1: `k=false`, `h=0` on failure, `f=4` + log on success) and the lobby button tap in
  `LobbyController` (old case 2: `n=false`, `m=0` on failure, grind state 4→5 "БОЕЦ ВЫБРАН · ИДЁМ
  В КАТКУ", rebroadcast) are anonymous `R1` implementations. The OCR-success role of S1 is
  replaced by the new `TextOcr.d`.
* **`RunnableC0656i0` case 0 inlined** in `AutoGrindController.b()`: the ADB/Shizuku brawler-list
  swipe is a posted Runnable on `C0798l0.o` (fields `e/f`, `l` slot, methods `t/v/n/q/k/f`,
  `C0750k0` slot `c/d`, 25-step linear interpolation over 400 ms, then `RunnableC0369c0`
  (UI `JitterTapRunnable` ADB ctor) after 420 ms). Uses only UI-mapped names
  (`C0798l0`→AdbInput, `C0750k0`→PointerSlot, `RunnableC0369c0`→JitterTapRunnable,
  `C0276a2`→LobbyTapCallback).
* **`AbstractC0723ja.c(clsId, "class_")`** inlined as `"class_" + clsId`.
* **`E2.a`** (XYZ→sRGB colour helper) inlined as private `BrawlerData.xyzToArgb(...)`.
* **`FrameShiftTracker`** cleaned: removed the R8-merged listener-queue half (`mode == 1`,
  `c(InterfaceC1055qH)`, `d(AbstractC1490za)`, `ArrayDeque`) — that belonged to MLKit's old
  `IK` task class, which no longer exists after relocation. Now plain no-arg ctor with
  `boolean a`, `byte[] b`, `byte[] c`.
* `BotEngine` constructor uses `new FrameShiftTracker()`; callback sites use `OcrReloadWatcher`.
* Mapping additions: `"V1": "OcrToken"`, `"C0565g5": "OcrReloadWatcher"`,
  `"C0855m9": "LobbyScanResult"` (21 entries total).

Remaining external names in engine files are all covered by the ui/modules mapping pass
(`Z0`→BotState, `AbstractC0280a6`→L10n, `C0325b3`→ControlZones, `Rn`→ProfileStore, `K8`→Profile,
`J8`→BrawlerPick, `C1087r2`→BrawlerMeta, `AbstractC1135s2`→BrawlerCatalog, `AbstractC1442ya`→Jitter,
`C0798l0`→AdbInput, `C0750k0`→PointerSlot, `RunnableC0369c0`→JitterTapRunnable, `C0276a2`→LobbyTapCallback,
`R1`→TapResultCallback, `K1`→GestureCommandRunnable, `Q1`→GestureStrokeSpec, `Find13`→InGameFinder,
`Budget`→FrameBudget, `Camp`→CampDetector, `zQ5`→SegmentDetector, `zQ6`→UltimateDetector,
`zQ10`→LobbyDetector, `zQ17`→OverlayTracker, `BotAccessibilityService`/`CaptureService`/`YoloDetector`
already in `com.projectvoid.botsim`).

Verification: all engine files compile with
`javac -source 8 -target 8 -cp android.jar:thirdparty.jar` plus stubs for external app classes
(`Z0`, `AbstractC0280a6`, etc.) — exit 0. No `AbstractC1490za`, `IK`, `ExecutorC1478z9`,
`AbstractC0011Ba`, `S1`, `C0276a2`, `V1`, `C0855m9`, `AbstractC0723ja`, `RunnableC0656i0`,
`InterfaceC1055qH`, `E2` references remain in code (only comments mention old names).
