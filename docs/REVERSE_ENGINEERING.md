# Mecha AI Free 2.8.4 — reverse-engineering report

Complete write-up of the original APK `Mecha-AI-Free-26-Universal.apk`
(`com.projectvoid.botsim`, "Mecha AI Free", versionName **2.8.4**, versionCode **62**)
and how it was reconstructed into the clean `MechaAI` project.

Companion documents:
* `docs/NATIVE_SHIELD.md` — per-function disassembly analysis of `libvoidshield.so`
  (all 4 ABIs, constants, `nativePreprocess` semantics, pure-Java replacement).
* `docs/MODELS_AND_DATASETS.md` — full ONNX/dataset inventory, decoding constants,
  retraining/export guide, corrected asset keys.
* `work/assets/models/MODELS_REPORT.md` + `*.json` — machine-generated ONNX reports.
* `MechaAI/docs/PROTECTION_LAYER.md` — rebuilt original protection layer and how to
  switch it back on (off by default).

---

## 1. APK identity

| Property | Value |
|---|---|
| Package | `com.projectvoid.botsim` |
| App label | `Mecha AI Free` |
| versionName / versionCode | `2.8.4` / `62` |
| minSdk / targetSdk / compileSdk | 26 / 35 / 35 |
| Architecture | 4 ABIs: `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64` |
| APK size | 166,964,902 bytes (~159.2 MiB; Universal: 4 ABIs of ONNX Runtime + ML Kit OCR + 5 encrypted models) |
| Original APK | `/storage/emulated/0/Download/Telegram/Mecha-AI-Free-26-Universal.apk` |
| apktool output | `~/mecha-reverse/apktool/` |
| jadx output | `~/mecha-reverse/jadx/sources/` (7 dex) |

Manifest components (first-party):
* `MainActivity` (launcher, portrait) — settings/profile UI, permissions, starts capture/overlay.
* `CalibrationActivity` (landscape) — calibration zones UI.
* `CaptureService` (foreground service, `mediaProjection`, `FOREGROUND_SERVICE_MEDIA_PROJECTION`) — owns `MediaProjection` → `VirtualDisplay` → `ImageReader` and the `BotEngine`.
* `OverlayService` — floating overlay controls + debug vision boxes (`zQ17`).
* `BotAccessibilityService` (BIND_ACCESSIBILITY_SERVICE) — gesture dispatch, dialog watcher.
* `ShizukuInputService` — bound via Shizuku (`IShizukuInput.Stub`) to inject input events.

Permissions: `SYSTEM_ALERT_WINDOW`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PROJECTION`,
`POST_NOTIFICATIONS`, `ACCESS_NETWORK_STATE`, `INTERNET`, plus signature
`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. `<queries>` declares
`com.supercell.brawlstars` (target game is Brawl Stars; package presence checks).
Application metadata: `real_creator`, `author`, `developer`, `support`, `made_by`, etc. all
carry `tg @mechabrawl_ai`.

Libraries in `lib/<abi>/`: `libonnxruntime.so`, `libonnxruntime4j_jni.so`,
`libmlkit_google_ocr_pipeline.so`, **`libvoidshield.so`** (the protection library, removed in
the clean build).

---

## 2. Dex layout and obfuscation

All 7 dex files are in `apktool/classes*.dex`; per-dex class inventories in `inv/*.txt`.

| Dex | Size | Classes | Contents / purpose |
|---|---:|---:|---|
| `classes.dex` | 1,618,444 | 2,871 | App package `com.projectvoid.botsim/*`, R8-repackaged third-party libraries (GMS, MLKit, protobuf, androidx/kotlin, Shizuku, ONNX Runtime wrappers), and first-party classes renamed into `defpackage` (`C*`, etc.). Kept library packages: `ai.onnxruntime.*`, `rikka.shizuku.*`, `moe.shizuku.*`, `androidx.*`, `kotlin.*`, `com.google.*`. |
| `classes2.dex` | 7,164 | 2 | `com.projectvoid.botsim.DialogWatcher` (+`$1`) — accessibility-based native dialog/reload watchdog (`start/stop/poll/check`, polls Shizuku/dialog frames, localised RU/EN string tables). |
| `classes3.dex` | 8,632 | 3 | `BushDetector` (+`$1`, `$Letterbox`) — 1-class bush detector on `v0.bin` (320×320, 2100 anchors, 5 ch). |
| `classes4.dex` | 34,100 | 22 | Second obfuscation scheme: `Budget`, `Camp`, `Hybrid`, `Motion`, `Rows`, `vX0..vXf`, `vXBridge11`. Logic: hybrid detector + vX6 model loader, AES-GCM bridge (`vXBridge11`) and keys (`vX9`), camp/showdown decision loop (`Camp`), frame budget, motion, rows adapter, small helpers. |
| `classes5.dex` | 137,312 | 24 | Second obfuscation scheme: `zQ0..zQ17` (except missing numbers), `zQa..zQf`, `zQfff`. Segmentation detector stack (`zQ5`, `zQ3` model, `zQ2` preprocessor, `zQ4` filter, `zQ1` terrain regions, `zQb` AES-GCM of `data.bin`), capture guard (`zQ7`), template/OCR boxes (`zQ10`, `zQf`, `zQ16`), overlay capture guard/tracker (`zQ11`, `zQ12`, `zQ14`, `zQ15`, `zQ16`, `zQ17`). |
| `classes6.dex` | 12,668 | 1 | `Find13` — in-game finder / accessibility helper (brawler select screen automation support). |
| `classes7.dex` | 2,812 | 1 | `FreeInsets16` — edge-to-edge insets helper for overlay/activities. |

Obfuscation structure:
1. **R8 renaming** of first-party classes into `defpackage/` with short names (`C0613h5`, `W1`,
   `E6`, `C0535fc`, `C1285v8`, ...). Public library APIs (ONNX Runtime, Shizuku, MLKit,
   AndroidX/Kotlin, protobuf) kept their packages.
2. **Second-scheme dex split** (`classes4/5`): `vX*` and `zQ*` class names, same first-party
   code; classes reference each other across dex boundaries.
3. **String splitting** in the native lib only (rodata fragments assembled on stack); Java
   strings remain in dex (including Russian/English UI strings via `AbstractC0280a6.c()`).

Nothing was encrypted at the dex level; no packer, no dynamically loaded dex, no reflection
loader beyond normal Shizuku/ONNX Runtime JNI.

---

## 3. Runtime architecture

```
MediaProjection (screen capture, RGBA_8888)
        │
        ▼  CaptureService: VirtualDisplay → ImageReader(1 = RGBA_8888)
        │  zQ7 CaptureGuard: clipped-mirror reset, rotation/dimension checks, frame pacing
        ▼
BotEngine / C0613h5 .a(Image)  (per frame, min ~140 ms)
        ├─ landscape gate, throttle, lobby/auto-grind branch (AutoGrindController, LobbyController)
        ├─ OCR / template pipeline  (MLKit TextRecognizer wrapper W1 + zQ10 template/box detector,
        │                            OcrSession H6, OcrBox G6, LobbyScreenProbe/zQ10 templates)
        ├─ YoloDetector.d(Image):
        │     1) zQ5.e()  → SegmentDetector (`data.bin`, 320×192 → objects + terrain)
        │        enabled landscape; returns null when unavailable
        │     2) Hybrid.detect() (`v1.bin`/`v2.bin`, 160×256, 840 anchors; landscape aspect ≥ 1.6)
        │        → null if disabled/exception
        │     3) main YOLOv8 (`m1.bin`, 320×320, 2100 anchors, 4 classes)
        │   returns DetectionFrame (C0631hc: List<C0535fc> boxes + inference ms)
        ├─ BushDetector (`v0.bin`, 320×320) called on demand from Camp (bush camping mode),
        │  using Hybrid.d() to supply the 320×320 preprocessed FloatBuffer
        ├─ BrawlerData (Y1): `brawlers_info.json` → X1 stats (ranges, wall rules, hold_attack)
        ├─ Decision engine:
        │     • BotEngine state machine (match vs lobby, OCR brawler lookup, aim/attack/move)
        │     • Camp/CampDetector (showdown bush camping, safe-spot learning, jump/reposition)
        │     • Navigator (C1285v8): steering around obstacles, yellow-pixel escape, super/gadget
        │     • FrameShiftTracker (C0661i5): 54×120 luma grid movement compensation
        │     • AbilityDetector (C0321b): pixel probes on gadget/hyper buttons
        │     • StrafeState (J9), Budget, Motion, RankTables
        │     • AutoGrindController (C0324b2): brawler pick screen OCR + tap/swipe automation
        │     • LobbyController (E6): lobby button templates, PLAY-tap, result screens
        └─ Output → MoveState (C1237u8) {dx, dy, attack, useSuper, useGadget, useHyper, holdMs}
                 → input injection:
                     • ShizukuInputService (Shizuku binder → IInputManager.injectInputEvent)
                     • BotAccessibilityService.dispatchGesture (Path strokes, taps, holds)
                     via ControlZones/calibration profile from CalibrationActivity
```

UI layer (`work/ui`): `MainActivity` (settings, profile store, language RU/EN, permissions,
start/stop), `OverlayService` (floating panel, bot state text, debug vision via `zQ17.g`
drawing Player/Teammate/Enemy/Wall/Bush boxes), `CalibrationActivity` +
`CalibrationOverlayView` (drag control zones), `DialogWatcher`, `BotAccessibilityService`,
`ShizukuInputService`, Shizuku bind helpers, `UiKit`/`AbstractC0678ib` styling (palette
`#071220/#122B44`, font `Nougat-ExtraBlack.ttf`, icons from `ui/icons_brawlers`).

Key data classes (renamed in engine cluster): `C0535fc → Detection` (class id, confidence,
box, `gx/gy` aim override, `passShot`, `spawn`), `C0583gc → Letterbox(scale,padX,padY)`,
`C0631hc → DetectionFrame`, `G6 → OcrBox`, `C0613h5 → BotEngine`, `C1285v8 → Navigator`,
`C1237u8 → MoveState`, `C0661i5 → FrameShiftTracker`, `C0321b → AbilityDetector`,
`Y1 → BrawlerData`, `C0324b2 → AutoGrindController`, `E6 → LobbyController`, `W1 → TextOcr`.

Detection class ids used across engine/overlay: `0 Player`, `1 Teammate`, `2 Enemy`,
`3 Wall` (segmentation walls and main-YOLO wall), `4 Bush` (Debug overlay table
`zQ17.t = {"Player","Teammate","Enemy","Wall","Bush"}`).

---

## 4. Protection layers (exact constants)

There are **four** protection layers; all are removed/disabled in the clean rebuild.

### 4.1 Package signature pin #1 — `defpackage.vXBridge11.a(Context)` (called by `YoloDetector` constructor)

* Reads `PackageInfo` signatures via `context.getPackageManager().getPackageInfo(pkg, 64)`.
* Requires package name `com.projectvoid.botsim`, exactly **1** signer, and
  `MessageDigest.isEqual(pin, SHA-256(signer.toByteArray()))`.
* Pin (32 bytes):
  `c26743a0dc0e403f81a80a6c66d4ef5b28bbed101c656a06d1caadf14c6f04ca`
* Any mismatch/exception → `throw new SecurityException("Invalid package signature")`.
* Called from `YoloDetector(Context)` constructor (line 58 of jadx source).
* **Clean rebuild**: remove the call and the class.

### 4.2 Package signature pin #2 — `defpackage.Rm.b(ContextWrapper)` (cached wrapper around `Rm.a`)

* `Rm.a(ContextWrapper)` supports API ≥ 28 (`signingInfo.apkContentsSigners`, fallback
  `signingCertificateHistory`) and older `getPackageInfo(pkg, 64).signatures`.
* For each signer digest: checks `digest[i] ^ 90 == Rm.a[i]` where `Rm.a` is the 32-byte array
  `{-104, 61, 25, -6, -122, 84, 26, 101, -37, -14, 80, 54, 60, -114, -75, 1, 114, -31,
  -73, 74, 70, 63, 48, 92, -117, -112, -9, -85, 22, 53, 94, -112}`
  (`XOR 90` decodes to the same SHA-256 pin `c26743a0…c6f04ca` above).
* `Rm.b(ContextWrapper)` (cached in static `Rm.b` Boolean): package name must equal
  `com.projectvoid.botsim` (built from char arrays `'c','o','m'` + `"projectvoid"` + `"botsim"`),
  `ApplicationInfo.flags & 2 == 0` (not debuggable), and `Rm.a(...)` true.
* Callers:
  * `MainActivity.onCreate`: if `!Rm.b(this)` → shows a plain `TextView` `"Integrity check failed"` and returns (app blocked).
  * `BotAccessibilityService.onServiceConnected`: if `!Rm.b(this)` → `disableSelf(); return;`.
* **Clean rebuild**: remove both checks (done in cleaned UI sources).

### 4.3 Native shield — `libvoidshield.so` (all 4 ABIs, ~5.7–8 KB each)

Java wrapper: `com.projectvoid.botsim.NativeShield` plus `YoloDetector`'s own
`System.loadLibrary("voidshield")` static block and
`public static native int nativePreprocess(...)`.

Exports (no other JNI hooks, no `JNI_OnLoad`, no constructors/init_array, imports only libc):

| Symbol | Behaviour / exact constants |
|---|---|
| `nativeBrand()` | returns 30-char string **`real creator tg @mechabrawl_ai`** (assembled on stack from rodata fragments `real cre` + `ator tg ` + `@mechabr` + `awl_` + `ai`). Java `NativeShield.brand()` adds fallback `"tg @mechabrawl_ai"`; no callers. |
| `nativeSalt()` | returns 16 bytes **`95034dfe64d837aa11cb58268fbc70e9`** (rodata `0x870` arm64). No callers. |
| `nativeDecryptModel(byte[])` | if null or `len < 5` → null; output length `len-4`; `out[i] = in[4+i] ^ key[i & 31]`, key = **`5ae317c9428b6fd12e9408b673fa3561a93f71c258e40b962df7641ab3804cd5`**. Stored literally at rodata `0x880` on arm64; also present as `keyA` (`0x8a0`, `1fa2773b…2a9751c0`) XOR `keyB` (`0x8c0`, `454160f2…99171d15`); x86/x86_64 store the 32-byte key directly; armv7 uses `rodata 0x698 ^ 0x6b8` + literal `0x940`. |
| `nativeAntiDebug()` | returns `1` if `/proc/self/status` has `TracerPid:` with non-zero value **or** any line of `/proc/self/maps` contains `frida`, `gadget`, `linjector`, `gum-js-loop`, `xposed`, `libsubstrate`; else `0`. No callers. |
| `YoloDetector.nativePreprocess(ByteBuffer, int w, int h, int pixelStride, int rowStride, int offset, FloatBuffer out, int size)` | letterbox to `size×size` planar CHW float32 RGB/255, fill `0.44705883f` (114/255, `0x3ee4e4e5`), nearest sampling with `invScale = 1f/scale`, multiply by `1/255f` (`0x3b808081`), bounds check `idx+2 >= capacity`; returns 1 on success, 0 on non-direct/short buffers or bad dims. Used by `YoloDetector.detect` (size 320) and `Hybrid.prepare` (size 256/320). |

Full disassembly-level details, JNI table indices, arm64/x86 differences, and the bit-exact
pure-Java equivalent: **`docs/NATIVE_SHIELD.md`**; drop-in helper:
`work/native/NativeShieldRemoved.java`.

**Clean rebuild**: `libvoidshield.so` is not packaged in `MechaAI/app/src/main/jniLibs/`
(only ONNX Runtime + MLKit `.so` remain), no `System.loadLibrary("voidshield")`, no JNI
calls; preprocess uses the Java path; models are plain ONNX.

### 4.4 Encrypted model assets

| APK asset | Plain model | Scheme | Key / parameters |
|---|---|---|---|
| `assets/m1.bin` | `models/main_yolo.onnx` | 4-byte header `de ad be ef` + repeating 32-byte XOR | key `5ae317c9428b6fd12e9408b673fa3561a93f71c258e40b962df7641ab3804cd5` (= keyA^keyB) |
| `assets/v0.bin` | `models/bush.onnx` | AES-256-GCM, 12-byte IV ‖ ct ‖ 16-byte tag, AAD `{0x00}` | `2c161f2607d62d0f7b9570fecf0ba74d5919a9091c47e01e3ab64fa1a27fe09a` (`vX9.a(0)`) |
| `assets/v1.bin` | `models/hybrid_v1.onnx` | AES-256-GCM, AAD `{0x01}` | `25a7b4a49ed6cf1772dd3bf0d84363ae164ddfc86725bfdcd4f227710dee1e80` (`vX9.a(1)`) |
| `assets/v2.bin` | `models/hybrid_v2.onnx` | AES-256-GCM, AAD `{0x02}` | `11c66e2b43be9726c5d4b3a1b6eaecfae26f2182a4e1fe7a0d11b2a28ed681a3` (`vX9.a(2)`) |
| `assets/data.bin` | `models/segment.onnx` | AES-256-GCM, no AAD | `1993e430f9be3d245768bca64b49e346d8500384b90ec7cf34f7b6ae223070e5` (`zQb`) |

GCM keys come from the signed `byte[]` literals in `vX9.java` (classes4.dex) and
`zQb.java` (classes5.dex). **The hex quoted in `BRIEFING.md` for `vX9[0..2]` had
transcription typos** (vX9[0] byte 18 `a7`→`a9`, vX9[1] byte 23 `c0`→`dc`, vX9[2] bytes
6/15/19 `9a`→`97`, `e6`→`fa`, `86`→`82`) and fail GCM tag verification; the table above is
verified by full decryption of all five assets.

Decrypted SHA-256 (identical to `work/assets/models/*.onnx`):
* `main_yolo.onnx` `bd9e4b81620f452a9e7b049772233fbf24495e2e1e7220fc91b95df9b7f86061`
* `bush.onnx` `8079150e8c04b326d990ef26d4e1ae18b9452c56443623090438af8747731ad7`
* `hybrid_v1.onnx` `7f8c44059f89c519ba19b85a1aac13e37f9bc942f5f45f7bca6df0c0c016fe91`
* `hybrid_v2.onnx` `d2ce7d21b7b5192f9d6691c1f4a9c72eb6bca69a71985bfd509fac2a8497f01a`
* `segment.onnx` `4903f62ed00fccd8f9f93d25f8627b07ade73c1f3e85b83bd82a8beea8ccc2a5`

Tools: `tools/decrypt_assets.py` (APK → work/assets/models, SHA-256 verified, writes
`decryption_manifest.json`), `tools/inspect_onnx.py` (pure-Python protobuf parser), and
`tools/protect_assets.py` (inverse: plain models → encrypted `protected/*.bin`, fixed to
use the correct GCM keys).

### 4.5 Things that are *not* protection

* No license check, no server validation, no trial gate. `T2.LICENSE_CHECK_FAILED` is just
  a GMS `ConnectionResult` constant string in the repackaged Play Services classes.
* Credits (`real creator tg @mechabrawl_ai`) appear in manifest metadata, notification text,
  overlay and MainActivity; they are not enforcement.
* No integrity check on dex/APK content beyond the two signing-cert pins above.

---

## 5. Models and datasets (summary)

| File | Role | Input → Output | Size |
|---|---|---|---:|
| `models/main_yolo.onnx` | `YoloDetector` YOLOv8n 4-class (Player, Teammate, Enemy, wall) | `images [1,3,320,320]` → `output0 [1,8,2100]`, thr 0.35, NMS 0.45 class-aware, cap 100 | 12.65 MB |
| `models/bush.onnx` | `BushDetector` 1-class `bushes` | `images [1,3,320,320]` → `output0 [1,5,2100]`, thr 0.45, NMS 0.45 | 12.62 MB |
| `models/hybrid_v1.onnx` | wide-aspect 4-class YOLO (v1, float) | `images [1,3,160,256]` → `output0 [1,8,840]`, thr 0.35, NMS 0.45 cap 100 | 12.60 MB |
| `models/hybrid_v2.onnx` | INT8 QDQ copy of hybrid (auto-selected if median time < 93% of v1) | same `[1,3,160,256]` → `[1,8,840]` | 3.42 MB |
| `models/segment.onnx` | `zQ5` custom INT8 QDQ dense detector | `rgb [1,3,192,320]` → `objects [1,10,24,40]`, `terrain [1,4,48,80]`; logit thr −0.6190392 (~0.35), peak 3×3, NMS 0.48 cap 48 | 0.41 MB |

Datasets (fully detailed in `docs/MODELS_AND_DATASETS.md`):
* `brawlers_info.json` — 111 brawlers; fields `safe_range`, `attack_range`, `super_range`,
  `super_type` (damage 44 / other 21 / charge 20 / spawnable 14 / other_target 11 / dash 1),
  `ignore_walls_for_attacks` (19 true), `ignore_walls_for_supers` (77 true), `hold_attack`
  (0 except hank/angelo=3); optional `actual_name` (8), newer stats (`rarity`, `speed`,
  projectile radius/speed) on 6 entries. Loaded once into `Y1.b`, used for combat ranges.
* `brawl_ball_maps.json` — 88 maps × 33×21 tile grids (60,984 tiles), chars `. # B W S X E O
  ~ * 1 5 6 L`; **unreferenced by any dex string** (bundled/planned dataset).
* `license.txt` — third-party notices (Shizuku Apache 2.0, ONNX Runtime MIT, ML Kit OCR
  Apache 2.0, "Battle model best(3).onnx… AGPL-3.0"), DEV-build note.
* `ui/icons_brawlers/` — 112 icons (104 WebP, 7 PNG, 1 JPEG; extensions mostly wrong —
  93 `.png` files are actually WebP), 9.56 MB total, 68 distinct dimensions mostly
  555×401; naming variants `Brawl_*`, `BS-Brawler-*`, rarity prefixes, lowercase names;
  all 111 brawlers resolve through `AbstractC0678ib.c` normalization+aliases.
* `ui/font/Nougat-ExtraBlack.ttf` (27.7 KB); `mlkit-google-ocr-models/` TFLite OCR models;
  `dexopt/baseline.prof(.profm)`.

---

## 6. Deobfuscation and rebuild approach

1. **Semantic clustering** of first-party classes by reading bytecode/source:
   * *engine* (`work/engine/`): `C0613h5→BotEngine`, `E6→LobbyController`, `W1→TextOcr`,
     `H6→OcrSession`, `G6→OcrBox`, `C0535fc→Detection`, `C0583gc→Letterbox`,
     `C0631hc→DetectionFrame`, `C1285v8→Navigator`, `C1237u8→MoveState`,
     `C0661i5→FrameShiftTracker`, `C0321b→AbilityDetector`, `J9→StrafeState`,
     `Y1→BrawlerData`, `C0324b2→AutoGrindController`, `C0391cb→RankTables`,
     `T1→BrawlerRequestCallback`, `U1→BrawlerRequest`, helpers `X1`, `C0273a`,
     `I9` kept; mapping in `work/engine/mapping.json`, report in `work/engine/REPORT.md`.
   * *modules* (`work/modules/`): `zQ5→SegmentDetector`, `zQ3→SegmentModel`,
     `zQ2→SegmentPreprocessor`, `zQ4→SegmentFilter`, `zQ1→SegmentRegions`,
     `zQb→` segment asset loader, `Hybrid→HybridDetector`, `vX6→HybridModel`,
     `HybridModel`, `BushDetector` kept (plain `models/bush.onnx`), `Camp→CampDetector`,
     `Rows`, `Motion`, `Budget`, `zQ7→CaptureGuard`, `zQ10→LobbyDetector` (+
     `TemplateMatcher`, `TemplateRef`, `MarkerTemplates`), `vXa→LobbyScreenProbe`,
     `zQ17→OverlayTracker` (+ `OverlayTrack`), `zQ15→OverlayBatch`,
     `zQ8→OverlayGuardToast`, `zQ9→HudProbeState`, `zQa→OverlayCaptureGuard`,
     `zQ12→ScreenChecks`, `zQ6→UltimateDetector`, `zQ13→AccessibilitySwipeAction`,
     `zQ14→HoldGestureController`, `vXb→SwipeGesture`, `Find13`,
     `FreeInsets16→WindowInsetsHelper`.
   * *ui* (`work/ui/`): `MainActivity`, `OverlayService`, `CaptureService`,
     `BotAccessibilityService`, `ShizukuInputService`, `CalibrationActivity` +
     `CalibrationOverlayView`, `DialogWatcher`, Shizuku/ADB input runnables, overlay
     drawing helpers, `AbstractC0678ib→UiKit`, `Z0→DebugLog`, `AbstractC0280a6→L10n`,
     `C0514f2→CalibrationOverlayView`, profile/settings classes, etc. (58 cleaned files).
2. **Flat package** `com.projectvoid.botsim`; all `defpackage.*` imports removed; inner/nested
   classes kept nested; Java 8 syntax only.
3. **Member naming**: cross-cluster public/package members keep original jadx names
   (`a()`, `b(...)`, fields) until the global rename pass; private members renamed freely.
   Each cluster provides `mapping.json` (`OldSimpleName → NewSimpleName`) consumed by
   `tools/integrate.py`.
4. **Jadx artifact repair**: fixed duplicated/malformed control flow (asset read loops in
   `YoloDetector.f`, `BushDetector.readAsset`, `zQ5.g`, `C0613h5` JSON loading, `vX6`
   constructor), `??` types, synthetic lambdas converted to anonymous classes.
5. **Protection removal in clean sources**:
   * signature checks (`vXBridge11.a`, `Rm.b`) removed from `YoloDetector`, `MainActivity`,
     `BotAccessibilityService`;
   * no `libvoidshield.so`, no `System.loadLibrary`, no `nativePreprocess`;
   * plain assets: `models/main_yolo.onnx`, `models/bush.onnx`, `models/hybrid_v1.onnx`,
     `models/hybrid_v2.onnx`, `models/segment.onnx`; asset loaders updated
     (`YoloDetector.f` / `BushDetector` / `HybridModel` / `SegmentModel` / `BotEngine`);
   * pure-Java letterbox preprocessing in `YoloDetector` / `SegmentPreprocessor` / helper
     (`work/native/NativeShieldRemoved.java` provides exact reference implementation).
6. **Optional protection reconstruction** (not active by default): `MechaAI/app/src/main/
   java/com/projectvoid/botsim/protection/` (`ProtectionConfig`, `NativeShield`,
   `SignatureGuard`, `EncryptedAssetLoader`, `AssetCrypto`, `AntiDebug`, `ProtectionManager`)
   and `MechaAI/jni/voidshield/voidshield.c` + `Android.mk`/`CMakeLists.txt` recreate the
   original protection 1:1 for study. `ProtectionConfig.ENABLED = false` by default; clean
   build uses plain assets and original-pin checks are bypassed. `tools/protect_assets.py`
   stages encrypted `protected/*.bin` when enabled.
7. **Verification**: `tools/verify_project.py` checks package, no protection remnants, no
   `defpackage` imports, asset presence, model hashes, no `libvoidshield.so`; compile
   checks with `javac -source 8 -target 8` against `android.jar` (API 35) and
   `app/libs/thirdparty.jar` (repackaged library classes); final `tools/integrate.py`
   merges clusters and applies mappings.

### Known integration notes (open items for the assembler)
* **Corrected AES keys**: `tools/protect_assets.py` is fixed, but
  `MechaAI/app/src/main/java/com/projectvoid/botsim/protection/AssetCrypto.java` lines 25–27
  still contain the typo'd `vX9` keys from `BRIEFING.md` (`…5919a7091c…`,
  `…25bfc0d4…`, `…43be9a26…b6eaece6…`). Replace with the three verified keys in §4.4 /
  `docs/MODELS_AND_DATASETS.md`. (Clean build with `ENABLED=false` is unaffected; enabling
  protection would produce undecryptable assets otherwise.)
* `MechaAI/jni/voidshield/voidshield.c` preprocess divides by `255.0f` where the original
  arm64 native code multiplies by `1.0f/255.0f` (1 ULP difference on 126 byte values) and
  omits the original's `kKeyA ^ kKeyB` obfuscation in favour of the equivalent folded key;
  functionally identical for study. The clean build does not use this library.
* `MechaAI` tree as assembled contains the `protection/` package and assets; cleaned app
  sources come from `work/{engine,modules,ui}` via `tools/integrate.py`.

---

## 7. Build notes (Termux/Android, no Gradle/SDK install)

Environment: Termux, Java 21 `javac` with `-source 8 -target 8`, `d8`, `aapt2`,
`apksigner`, `zipalign`, `python3` (no `/tmp` — use `$TMPDIR`); `android.jar` for compile
checks at `~/liquid-blackbox-v2/android/android.jar` (API 35).

Project layout `~/mecha-reverse/MechaAI/`:
* `app/src/main/java/com/projectvoid/botsim/` — flat cleaned first-party sources (Java 8).
* `app/src/main/assets/` — `models/*.onnx` (plain), `brawlers_info.json`,
  `brawl_ball_maps.json`, `license.txt`, `ui/icons_brawlers/*`, `ui/font/*`,
  `mlkit-google-ocr-models/*`, `dexopt/*`.
* `app/src/main/jniLibs/<abi>/` — only `libonnxruntime.so`, `libonnxruntime4j_jni.so`,
  `libmlkit_google_ocr_pipeline.so` (no `libvoidshield.so`).
* `app/libs/thirdparty.jar` — rebuilt library classes for offline compilation
  (`tools/build_thirdparty_jar.sh`, uses `tools/dex2jar` and `tools/relocate` ASM jars).
* `build.sh` — offline pipeline:
  1. `aapt2 compile res/` → `res.zip`;
  2. `aapt2 link` manifest + assets + R.java (`--min-sdk-version 26 --target-sdk-version 35
     --version-code 62 --version-name 2.8.4`, no-compress `-0 onnx -0 tflite -0 binarypb
     -0 prof -0 profm`);
  3. `javac -source 8 -target 8` (app sources + generated R.java, classpath
     `android.jar:app/libs/thirdparty.jar`, heap `JAVA_HEAP=1024m`);
  4. `d8 --min-api 26` app classes + thirdparty jar → `classes*.dex`;
  5. append dex files + `lib/<abi>/*.so` (stored uncompressed) to APK;
  6. `zipalign` 16 KiB (16 KB page-friendly) and `apksigner` (debug keystore; `SKIP_SIGN=1`
     stops after zipalign).
  Output `build/MechaAI-2.8.4-debug.apk`. `build.sh --protect` runs `tools/protect_assets.py`
  and enables protection automatically if desired.
* Start from clean sources with `ProtectionConfig.ENABLED = false`, any signing key works;
  protection, if enabled after fixing the keys, pins the **original** Mecha certificate
  `c26743a0…c6f04ca` unless `ProtectionConfig.ORIGINAL_CERT_SHA256` /
  `LEGACY_PIN_XOR90` are replaced.

### Rebuild checklist
1. `python3 tools/decrypt_assets.py` → 5 models verified in `work/assets/models/` (done).
2. `python3 tools/inspect_onnx.py` → JSON reports + `MODELS_REPORT.md` (done).
3. Clean sources in `work/engine`, `work/modules`, `work/ui` + `tools/integrate.py` →
   `MechaAI/app/src/main/java/com/projectvoid/botsim/`.
4. `python3 tools/verify_project.py` → 0 failures.
5. `bash MechaAI/build.sh` → APK in `MechaAI/build/`.
