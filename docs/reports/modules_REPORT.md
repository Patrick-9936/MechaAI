# Modules cluster report — classes3..classes7.dex

Owner work dir: `~/mecha-reverse/work/modules/`
Sources: `~/mecha-reverse/jadx/sources/defpackage/*` (original jadx), cross-checked with
`~/.local/bin/decomp` (r2ghidra on `apktool/classes{3,4,5,6}.dex`) and raw dalvik
disassembly for methods jadx mis-decompiled.

**Totals:** 51 old class names (3 + 22 + 24 + 1 + 1 from `inv/classes3..7.dex.txt`),
34 cleaned `.java` files, 3 classes deleted (protection), 8 synthetic/duplicate classes
folded into their host.

## Output files (all `package com.projectvoid.botsim;`)

| Old name(s) | New file / class | Notes |
|---|---|---|
| `BushDetector` (+ `$1`, `$Letterbox`) | `BushDetector.java` | nested `Letterbox`, anonymous comparator |
| `Budget` | `FrameBudget.java` | skip unchanged frames in `camp_free` |
| `Camp` (+ `vX0..vX3`) | `CampDetector.java` | anonymous Runnables replace synthetic lambdas |
| `Hybrid` (+ `vX4`, `vX5`) | `HybridDetector.java` | comparator nested, fallback buffer merged |
| `Motion` | `Motion.java` | unchanged name |
| `Rows` (+ `vXc`, `vXd`, `vXe`) | `Rows.java` | nested `BitmapCache`, anonymous Runnables |
| `vX6` | `HybridModel.java` | plain `models/hybrid_v*.onnx` loader |
| `vX7` | `TemplateTracker.java` | learned marker templates |
| `vX8` + `zQc` | `ImageFrame.java` | identical duplicate pair merged |
| `vXf` + `zQd` | `MarkerTemplates.java` | identical template byte arrays merged |
| `vXa` | `LobbyScreenProbe.java` | thumbnail probe (currently unreferenced dead path) |
| `vXb` | `SwipeGesture.java` | accessibility swipe |
| `vX9`, `vXBridge11` | — | **deleted** (AES key table, signature check, AES-GCM decrypt) |
| `zQ0` | folded into `SegmentDetector` | comparator |
| `zQ1` | `SegmentRegions.java` | mask connected components |
| `zQ2` | `SegmentPreprocessor.java` | letterbox 320x192 |
| `zQ3` | `SegmentModel.java` | ONNX session wrapper |
| `zQ4` | `SegmentFilter.java` | candidate filter/history |
| `zQ5` | `SegmentDetector.java` | plain `models/segment.onnx` |
| `zQ6` | `UltimateDetector.java` | ultimate badge tracker |
| `zQ7` | `CaptureGuard.java` | clipped mirror guard |
| `zQ8` | `OverlayGuardToast.java` | |
| `zQ9` | `HudProbeState.java` | |
| `zQ10` | `LobbyDetector.java` | template bank + screen recognizer |
| `zQ11` | `TemplateRef.java` | reference RGB patch |
| `zQ12` | `ScreenChecks.java` | end-screen/offer/prestige checks |
| `zQ13` | `AccessibilitySwipeAction.java` | |
| `zQ14` | `HoldGestureController.java` | |
| `zQ15` | `OverlayBatch.java` | |
| `zQ16` | `OverlayTrack.java` | |
| `zQ17` | `OverlayTracker.java` | |
| `zQa` | `OverlayCaptureGuard.java` | |
| `zQb` | — | **deleted** (AES-GCM decrypt of `data.bin`) |
| `zQe` | `SwipeAction.java` | interface |
| `zQf` | `TemplateMatcher.java` | |
| `Find13` | `InGameFinder.java` | friend-search automation |
| `FreeInsets16` | `WindowInsetsHelper.java` | |

`mapping.json` has every old simple name → new simple name (`null` for deleted classes;
folded synthetics map to their host class).

## Protection removed (task item 3)

- **`vXBridge11` deleted**: `a(Context)` SHA-256 signature check and `b(byte[], int)` AES-GCM
  decrypt are gone. `vX9` (key table) deleted too. No file calls `NativeShield`.
- **`zQb` deleted**: `SegmentDetector.e()` reads `models/segment.onnx` straight from assets
  and passes the bytes to `SegmentModel`.
- **Model loaders now load plain assets directly**:
  - `BushDetector` → `assets/models/bush.onnx`
  - `HybridModel` → `assets/models/hybrid_v1.onnx` / `assets/models/hybrid_v2.onnx`
  - `SegmentDetector` → `assets/models/segment.onnx`
- `HybridDetector.prepare()` no longer calls `YoloDetector.nativePreprocess(...)`; it always
  runs the Java letterbox path (the original `try/catch UnsatisfiedLinkError` was dropped).
- Credit/metadata strings: none of these classes contained the brand credit; log tags
  (`BUSH`, `FreeCamp`, `Mecha`, `MechaHUD`, `MechaCapture`) were kept as plain diagnostics.
- `MlKitException` constants used as magic numbers in template tables were inlined as numeric
  literals so these modules do not depend on `com.google.mlkit.common.MlKitException`.

## Public API / member names kept for other clusters

Only names used by files outside this cluster were preserved (verified by grep over
`jadx/sources`):

- `BushDetector`: ctor `(Object)`, `detect(FloatBuffer,int,int)`, `raw(FloatBuffer,int,int)`,
  static volatile `lastError`. (`detect` still calls `Z0.m` and `OverlayTracker.c(list,w,h)`.)
- `CampDetector` (was `Camp`): `frame(C0613h5, Image, List, int, int, float)`,
  `style(String)`; static package fields read by `FrameBudget` (`activeSession`, `locked`,
  `nextDecisionTime`, `slowAnalyzeUntil`, `suppressTouchUntil`, `lastFrameTime`) are renamed
  and only used inside this cluster.
- `HybridDetector` (was `Hybrid`): `detect(YoloDetector, Image)`, `release(YoloDetector)`,
  `prepare(Image, FloatBuffer, int)`, static field `owner` (set by `SegmentDetector`).
- `FrameBudget` (was `Budget`): `skip(C0613h5, Image)`.
- `Motion`: `page(View)`, `panel(View, boolean)`, `window(Activity)`.
- `Rows`: `display(LinearLayout, List)`, `icon(Context, String, ImageView.ScaleType)`,
  `search(Runnable)`; adapter overrides unchanged.
- `InGameFinder` (was `Find13`): `reset()`, `step(C0324b2, Image)` (plus the other public
  statics kept public; `a`,`b` pattern tables renamed `PATTERN_A`,`PATTERN_B`).
- `WindowInsetsHelper` (was `FreeInsets16`): `attach(Activity, View)`, `offset(ViewGroup)`,
  `restore(ViewGroup, int)`.
- `SegmentDetector` (was `zQ5`): `e(YoloDetector, Image)`, `h(YoloDetector)`,
  `i(float,float,float,float,ArrayList,float,float)`, `j(ArrayList,float,float,X1)`.
- `UltimateDetector` (was `zQ6`): `h(C0613h5, Image, List)`, `g()`, `c()`, `j()`,
  `b(Canvas)`, public static float fields `g`, `h` (field/method name overlap kept as in dex).
- `CaptureGuard` (was `zQ7`): ctor `(CaptureService)`, `a(Image): boolean`, `f()`.
- `LobbyDetector` (was `zQ10`): public static volatile `a` (mode), `f(Image): C0855m9`,
  `g()`, `h(C0855m9, long): boolean`.
- `HoldGestureController` (was `zQ14`):
  `a(AccessibilityService, Q1, boolean, GestureResultCallback, Handler)`, `c(AccessibilityService)`.
- `OverlayTracker` (was `zQ17`): `a(View, Canvas)`, `g(C0613h5, Image, List)`,
  `c(List, int, int)`.
- `OverlayCaptureGuard` (was `zQa`): `a(Image): boolean`, `b(View, Canvas): boolean`,
  `e()`, `f()`. Its state field `d` was renamed `state` (only used by `OverlayGuardToast`,
  ours; no external file reads `zQa.d`).
- `AccessibilitySwipeAction` (was `zQ13`) calls `zQfff.center()` / `zQfff.slide(...)`; `zQfff`
  belongs to classes.dex and keeps its original jadx name here for the global rename pass.

**External (other-cluster) names kept verbatim in code:** `C0535fc`, `G6`, `C0855m9`,
`C0631hc`, `Z0`, `C0613h5`, `C0325b3`, `C1285v8`, `YoloDetector`, `BotAccessibilityService`,
`CaptureService`, `C0324b2`, `C1087r2`, `Q1`, `X1`, `H6`, `zQfff`, `C0798l0`,
`RunnableC1136s3`, plus `HybridDetector.owner` set from `SegmentDetector`.

## Risky rewrites / jadx artifacts fixed

1. **`BushDetector.readAsset`** — jadx nested the stream close/`throw th` *inside* the read
   loop. Rebuilt as try-with-resources read loop from smali.
2. **`BushDetector.raw`** — jadx emitted `throw new Exception("shape-mismatch")`
   unconditionally after `decodeArray`. From smali: shape-valid array output decodes and falls
   through to `lastError=null; return nms(...)`; exception only when shape invalid. Also removed
   unused `nativePre`/`nativeResolved` reflection fields (only logged, never resolved).
3. **`Rows.loadIcon`** — cleaned broken nested try/finally into try-with-resources; same
   two-pass `inJustDecodeBounds` → sampled decode flow; `vXe` merged as nested `BitmapCache`.
4. **`CampDetector.processDetections`** — jadx duplicated the nearest/inside-box loop body
   because of register copies. Verified with r2ghidra: the `H && now < lockUntil` branch skips
   boxes that contain `(refX, refY)` with a `0.05*height` margin; restored that skip and
   removed the duplicated body. Everything else (unlocked tracking, locked nearby-box jump,
   5 s jump cycle) matches.
5. **`HybridDetector.c`** — NMS loop rewritten cleanly; verified against smali that the
   class-agnostic 0.45-overlap scan caps the result at 100 boxes. `reset`/`release`/`detect`
   state machine copied with renamed fields.
6. **`SegmentRegions` (zQ1)** — connected-component row scan: restored the `break` on the first
   mismatching row cell (jadx had lost it and always consumed to row 48). Region mapping
   (channel 2 → terrain class 3, channel 3 → passShot object, 0 → empty) kept.
7. **`SegmentDetector.d` (zQ5)** — jadx added candidates even when `SegmentFilter.a` returned
   false. Restored the skip per smali (`cls >= 2 && filter != null && !filter.a(...) → continue`).
   Also fixed the jadx name clash that wrote a caught `Exception` into static field `e`
   (the real code only logs it and sets `lastRegions=null; lastObjects=emptyList(); failed=true`).
   `e()` also restored the catch returning null and plain asset load.
8. **`CaptureGuard.c` (zQ7)** — jadx left `Method not decompiled`. Rebuilt entirely from
   smali: 24x40 max-channel sample grid, thresholds `>8`, `>=45`, `<320`, centre window
   `col 10..29 / row 6..17`, and the two clipped-mirror predicates
   (`rowSpan<=6 && (minRow<=1||maxRow>=22) && colSpan>=6`, or
   `colSpan<=10 && minCol<=1 && maxCol>=38 && rowSpan>=4`). `run()` resize path fixed to
   always call `a.a()` after a successful `a.i = 0`.
9. **`UltimateDetector.e` (zQ6)** — jadx loop variables were scrambled; rewritten from
   r2ghidra structure: coarse grid scan over radius candidates, pillar-ring checks, refine
   loop around best candidate, threshold `>=56`, drift reset and normalized center/radius.
10. **`LobbyDetector.i` (zQ10)** — reconstructed from smali + r2ghidra:
    - `brawl_pass_house`: pixel scan runs when `hit.b >= 0.86` **or**
      `ScreenChecks.a(frame,0.92,0.01,0.077,0.074,2) >= 37`; when `hit.b < 0.86` and that
      probe `< 37` the candidate is skipped (`continue`). Scan `xx 140..272 / yy 3..15`,
      magenta-ish count `>9` → `ROSTER OCR`.
    - type-4 candidates that fail the `c(frame) >= 0.5` / `conf >= 0.81` gate never update
      `best`; only types 6, 7, 30 feed `best`; `end_battle_top_left_continue_corner` with
      `ScreenChecks.c(frame,0.806,0.897,1)` skips the candidate; definitive match adds one
      entry and breaks, then post-loop `best` handling appends `best` (and prepends
      `a(23,best.b,0.865,0.907)` + `RESULT` when the list has only that entry).
    - float division restored for the type-25 width formula.
11. **`ScreenChecks` (zQ12)** — all long template tables injected verbatim from jadx.
    Checked `a,b,c,d,e,f,g,h,i,j,k,l,m` against r2ghidra/smali. `b()` fixed:
    skip/mode selection is
    `a2 >= 43 || (iA <= 63 && iA2 <= 30)`, otherwise mode-3 probe `> 18` triggers the
    continue-button + 7/6 markers (`iA>63 && iA2<16` → marker 7; `iA2<=30 || iA>=15` → just
    the continue marker; else marker 6); failing that, the `(0.91,0.915,1)` check runs.
    Confirmed float division in `i/j/k/l/m` and the weird `i12 < 429` patch-skip mask in `e()`.
12. **`TemplateMatcher` (zQf)** — `a()` and `b()` verified against r2ghidra; restored the
    proper `-6..6` refine loops, subsampling (`+=2`) indices and `k[(g*py)+px]` indexing.
13. **`InGameFinder` (Find13)** — `e()` rebuilt from smali/ghidra (PHI-heavy jadx output):
    luma downsample, 5 block sizes `{60,54,66,48,72}`, pattern-A dark-gate, variance gate
    `230400`, correlation formula, packed `(x<<16)|y` of block center; `step()` checked
    against r2ghidra. Fixed default exit code in state 7 (4 unless `!foundFlag`, then 5/6).
    Pattern byte tables injected from jadx with `MlKitException` constants inlined
    (101, 102, 204).
14. **`HoldGestureController` (zQ14)** — verified; `offset = (!continuous && startX >= 1.0f) ? -1 : 1`
    matches the smali `i2` logic; timer/random durations kept.
15. **`OverlayTracker` (zQ17)** — kept static `z`'s two roles as one `labelRectCount`
    (jadx had split into two names); guarded the original latent NPE when all 640 track slots
    are occupied and a fresh detection arrives (now skipped instead of `zq16.c()` on null).
    Dual paint passes (0,3 for non-enemies; 1,2 for enemies) preserved.
16. **`TemplateTracker` (vX7)** — restored that invalid box geometry simply returns (only the
    non-4/25 type mismatch clears `pending`), matching original `j = null` placement.
17. **`LobbyScreenProbe` (vXa)** — cleaned synthetic register shuffling; cache compare/save
    96x54 thumbnail logic matches; dead code in the original app (not referenced).
18. **`BushDetector.nms` / `HybridDetector.c` comparators** — `BushDetector$1`, `vX4`, `zQ0`
    folded into anonymous `Comparator`s / `sort(...)` calls.

## Compile check

`javac --release 8` against `liquid-blackbox-v2/android/android.jar` (API 35) plus minimal
stubs for the other-cluster classes and `ai.onnxruntime.*`: **0 errors**, 65 `.class` files
generated (34 top-level + anonymous/inner). Only unchecked/raw-type warnings remain (the
original code is raw-typed around `ArrayList`/`List`/`C0855m9.b`).

## Open issues / notes for integration

- `YoloDetector` (engine cluster) must drop `vXBridge11.a(context)` and its `vXBridge11` import:
  the class is deleted (`mapping.json` maps `vXBridge11` → `null`). Same for `vX9` / `zQb`.
- `zQfff` (classes.dex) is referenced by `AccessibilitySwipeAction`; make sure the global
  rename pass includes it and update this file accordingly (or keep the name).
- `LobbyScreenProbe`, `TemplateTracker`, `MarkerTemplates` are not reachable from live
  callers in the decompiled app (vXa/vX7 dead path) but were cleaned as requested.
- `OverlayCaptureGuard.c()` scans 3x3 probe cells using `state.c` as bar size; I kept
  the exact original offsets (`x = gx*cell + state.a + bar/2`, `y = state.b + bar/2 + gy*cell`).
- `SegmentRegions`/`SegmentFilter` operate in the 320x192 padded coordinate space; boxes are
  returned in original image coordinates after un-letterboxing (as original).
- `SegmentDetector` static fields renamed internally: `d` → `lastRegions`, `e` → `lastObjects`,
  `i` → `failed`; `OverlayTracker.g()` was updated accordingly. Nothing outside this cluster
  referenced those three.
- The two branches that were hardest to read from jadx (`ScreenChecks.b()` ready/skip gate and
  `LobbyDetector.i`'s brawl-pass gate) were each re-derived twice from r2 disassembly and
  r2ghidra; they are the first places to look if runtime behavior ever differs.
- No `JADX WARN`, `??` types, `UnsupportedOperationException`, `NativeShield`, `vXBridge11`,
  `vX9`, `zQb` or `.bin` asset names remain in `work/modules/*.java`.
