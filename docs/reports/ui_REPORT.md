# UI / services / input cluster — cleaned sources (work/ui)

64 Java files, package `com.projectvoid.botsim` (flat). Mapping: **53 renames** in
`mapping.json`. Compiles clean with `javac -source 8 -target 8` against
`android.jar` (API 35) + `MechaAI/app/libs/thirdparty.jar` (+ stubs for the
engine/module classes owned by other agents).

## 1. Files & roles

### First-party app classes (com.projectvoid.botsim)
| Clean file | Old | Role |
|---|---|---|
| `MainActivity.java` | MainActivity | Programmatic main UI: HOME / STATS / SETTINGS tabs, brawler picker page, language chooser, MediaProjection consent, launches CaptureService + OverlayService |
| `CalibrationActivity.java` | CalibrationActivity | Fullscreen landscape host for `CalibrationOverlayView` |
| `CalibrationOverlayView.java` | C0514f2 | Calibration View: 10x10 grid, 7 draggable control-zone handles, SAVE/RESET |
| `CaptureService.java` | CaptureService | Foreground MediaProjection capture service, ImageReader -> engine `C0613h5`, notification |
| `OverlayService.java` | OverlayService | Floating pad: start/stop, brawler queue editor (grid + trophy values), menu size sliders, status/FPS lines, debug canvas host |
| `BotAccessibilityService.java` | BotAccessibilityService | Gesture AccessibilityService: taps, swipes, two-stroke/continuous combat gesture, static tap API used by engine |
| `DialogWatcher.java` | DialogWatcher (classes2.dex) | Polls Brawl Stars alert dialogs every 2 s + on window events, clicks Reload/Retry/Try again buttons |
| `ShizukuInputService.java` | ShizukuInputService | Shizuku UserService: reflective `IInputManager.injectInputEvent` |
| `IShizukuInput.java` | IShizukuInput | Binder interface + Stub/Proxy for the input UserService |
| `YoloDetector.java` | YoloDetector | Main ONNX detector (320x320 YOLO) + NMS; delegates to `zQ5.e` (segment) and `Hybrid.detect`; loads plain `models/main_yolo.onnx` |
| `InputServiceConnection.java` | `com.projectvoid.botsim.a` | ServiceConnection for the Shizuku UserService, updates `AdbInput` state |

### UI helpers (renamed from defpackage)
`UiKit` (AbstractC0678ib), `L10n` (AbstractC0280a6), `ShizukuState` (AbstractC0295aa),
`AdbInput` (C0798l0), `PointerSlot` (C0750k0), `OverlayCanvas` (C0849m3),
`BrawlerMeta` (C1087r2), `BrawlerCatalog` (AbstractC1135s2), `GradientTextView` (V9),
`GradientAnimator` (U9), `ProfileStore` (Rn), `Profile` (K8), `BrawlerPick` (J8),
`ControlZones` (C0325b3), `BotState` (Z0), `AccessibilityUtils` (Nn),
`Jitter` (AbstractC1442ya), `TapResultCallback` (R1), `GestureStrokeSpec` (Q1),
`BooleanSettingListener` (InterfaceC0329b7).

### Synthetic UI helper classes (cleaned)
`DebugVisionToggle` (C1234u5), `LobbyTapCallback` (C0276a2),
`CaptureDisplayListener` (C0752k2), `ProjectionStopCallback` (C0800l2),
`MenuSizeSeekListener` (C1093r8), `BotGestureRunnable` (I1),
`GestureCommandRunnable` (K1), `RetryLastGestureRunnable` (L1),
`BotGestureResultCallback` (O1; renamed to avoid clash with
`AccessibilityService.GestureResultCallback`), `SimpleGestureResultCallback` (P1),
`QuickTapRunnable` (RunnableC0417d0), `AdbHoldTapRunnable` (RunnableC0274a0),
`JitterTapRunnable` (RunnableC0369c0), `AdbInputRunnable` (RunnableC0512f0),
`AdbBindRunnable` (RunnableC0464e0), `UiRunnable` (RunnableC0702j0),
`BrawlerPickerController` (RunnableC1136s3), `TrophyTextWatcher` (C0281a7),
`MainClickActions` (T6), `TabClickActions` (V6), `UiClickActions` (W6),
`ToggleClickAction` (X6), `UiTextWatcher` (Y6), `RunnableOnClickListener` (Z6),
`OverlayQueueRemoveListener` (U6), `SettingToggleListener` (S6),
`OverlayRefreshRunnable` (RunnableC0998p8), `OverlayStartButtonListener`
(ViewOnClickListenerC1046q8), `OverlayDragTouchListener` (ViewOnTouchListenerC1475z6).

### New / owned Shizuku plumbing (replaces default-package synthetics)
- `ShizukuPermissionCallback.java` — interface `p(String, boolean)` replacing the
  C0855m9 case-14 holder in `ShizukuState.f`; implemented by `MainClickActions`
  (same behaviour: saves inputMode "shizuku", calls `AdbInput.a`, Toast, opens settings page).
- `ShizukuBinderListener.java` (X9), `ShizukuDeadListener.java` (Y9),
  `ShizukuPermissionListener.java` (Z9) — Shizuku binder listeners held by `ShizukuState.h/i/j`.

### Deleted (protection)
- `NativeShield.java` — not emitted; `libvoidshield` never loaded.
- `Rm.java` — signature check class not emitted.
- `vXBridge11` call removed from `YoloDetector` constructor.

## 2. Protection removed

1. **`Rm.b(context)` signature/integrity check**
   - `MainActivity.onCreate`: removed the `if (!Rm.b(this)) { show "Integrity check failed"; return; }` gate.
   - `BotAccessibilityService.onServiceConnected`: removed `if (!Rm.b(this)) { disableSelf(); return; }`.
   - `Rm` not emitted; nothing else first-party calls it.
2. **`NativeShield` / `libvoidshield`**
   - `NativeShield` deleted; `System.loadLibrary("voidshield")` removed from `YoloDetector` static init (`h = false` always, `i = "JAVA"`).
   - `YoloDetector.ensureSession()` reads `assets/models/main_yolo.onnx` directly into ONNX Runtime; no `decryptModel`.
   - `nativePreprocess` native declaration removed; `d(Image)` uses only the Java letterbox/RGB->CHW loop (identical math/thresholds).
   - `YoloDetector.h` stays constant false; no native branch.
3. **`vXBridge11.a(context)`** removed from `YoloDetector` constructor.
4. **No credits touched**: all strings with `tg @mechabrawl_ai` / `real creator tg @mechabrawl_ai` kept in MainActivity, OverlayService, CalibrationOverlayView, CaptureService, L10n.

## 3. Rewrites / fixes of jadx artifacts

- **`W6.onClick` → `UiClickActions`** (jadx skipped the method): recovered from raw
  dex via jadx `--comments-level debug` pseudo-smali. Switch cases decoded:
  1 = input mode selector; 2 = MainActivity brawler-pick toggle; 3/default = overlay
  queue toggle (compare by Russian name, add row `d(name,-1,-1)`, toast УБРАН/В ОЧЕРЕДЬ).
- **`DialogWatcher.check`**: jadx produced uninitialised `i` / broken loop. Recovered
  from classes2.dex (`r2`): table scan, RU fallback, button match (`contains` EN/RU
  target), single-button fallback, first-clickable fallback. Mojibake strings restored
  to proper Russian (`бездейств/перезайти`, `потерян/вход`, `ошибка соединения/попробовать`,
  `невозможно/перезайти`, norm regex `[^a-z0-9а-яё ]`).
- **`AbstractC1135s2.c` → `BrawlerCatalog.c`**: jadx returned the first entry
  unconditionally; fixed from smali to case-insensitive lookup over id / English / Russian.
- **`YoloDetector.d`**: rebuilt from smali; removed native branch duplication, fixed
  `readAsset` (`f()`) try-with-resources loop. `close()` catches `RuntimeException`
  because the bundled ORT `OrtSession.close()` does not declare `OrtException`.
  `d(Image)` wraps checked `OrtException` into `RuntimeException` (keeps public signature
  without checked `throws`).
- **`OverlayService.e`**: all `??` types removed; brawler grid loop (7 per row) rewritten
  with typed locals; `q()` canvas show/hide logic cleaned.
- **`V6` → `TabClickActions`**: jadx loop-with-break fixed (iterates all 3 tabs, then
  `n(page)`, then `i()/j()` for queue page).
- **`UiKit.f` / `UiKit.c`**: try-with-resources / cache loops cleaned.
- **`ControlZones`**: replaced `AbstractC0723ja.c` with plain string concat.

## 4. Dropped dead / merged-library synthetic branches
- `C1234u5` → `DebugVisionToggle` only (GMS/Proto merged methods dropped).
- `RunnableC0702j0` → `UiRunnable`: kept cases 0 (AdbInput tick), 2 (bot menu tap loop),
  8 (open brawler page); dropped merged library cases (B6/Emoji/WorkManager/GMS/...)
  and the unreachable ADB self-test case 7 (its click was never constructed).
- `RunnableC1136s3` → `BrawlerPickerController`: kept `bind()` (used by modules `Rows`),
  search-filter mode and toggle-style mode; dropped library case 0 and dead ADB-dialog case 1.
- `RunnableC0464e0` → `AdbBindRunnable`: kept steps 0..2 (bind timeout/retry/reconnect);
  dropped GMS init steps.
- `Z6` → `RunnableOnClickListener`: dropped Toolbar/menu library branches.
- `Y6` → `UiTextWatcher`: dropped androidx SearchView branch; API 35 `SearchView` internals not available.
- `U6` → `OverlayQueueRemoveListener`: only overlay row removal (case 0 ADB-test click never used).
- `W6` case 0 (old playstyle `C1085r0` selector) dropped; case 4 no-op dropped.
- `T6` keeps all cases 0..6 including Shizuku connect (case 0) — see open issues.

## 5. Public APIs kept for engine / modules (original member names)
- `BotState` (Z0): all static fields + `a(float,float)`, `b(Context)`, `c(float,float,String)`, `d(String)`.
- `AdbInput` (C0798l0): all public fields (`a..T`, `J..Q`, slots etc.) and methods
  `A`, `a..z`, `b()`, `c()` (returns null as in original APK), `f`, `h`, `l`, `m`, `p` (no-op), `w`.
- `ProfileStore` (Rn) `a(Context)`, `b(Context,Profile)`, `SHOW_SMOOTH_MOVEMENT`.
- `Profile` (K8), `BrawlerPick` (J8), `BrawlerMeta` (C1087r2), `BrawlerCatalog` (AbstractC1135s2):
  all fields/constructors/methods (`a` list, `a(ArrayList,...)`, `b(String)`, `c(String)`).
- `ControlZones` (C0325b3): fields `a..n`, `o` labels, `a(Context)`, `b(int)`, `c(int)`.
- `TapResultCallback` (R1) `b(float,float,boolean)`; `GestureStrokeSpec` (Q1) both constructors/fields;
  `GestureCommandRunnable` (K1) ctor `(BotAccessibilityService, GestureStrokeSpec, int)`;
  `JitterTapRunnable` (RunnableC0369c0) ctor `(AdbInput, TapResultCallback, float, float)` for engine lobby swipe.
- `BotAccessibilityService`: static `d/e/g/h/i/j/m/n/o/p/q/s/t`, `m`, `l`, instance `a(Q1)`, `b(...)`, `c(...)`,
  `f(int)`, `k()`, `l()`; `GestureStrokeSpec` fields used by engine/zQ14.
- `LobbyTapCallback` (C0276a2): ctor `(int,Object)` implements `TapResultCallback` and
  `com.google.android.gms.tasks.OnFailureListener` (was default-package `InterfaceC0758k8`/k8);
  cases 0/1 drive `C0324b2` fields `k/h/i/j/f/g/e()`; `onFailure` feeds empty list to `T1`.
- `Rows` integration: `BrawlerPickerController.bind(Context, LinearLayout, Object, Object)` static,
  signature unchanged so modules `Rows.getView` works after global rename.
- `UiRunnable` (RunnableC0702j0) still used by `OverlayService`/`MainActivity`/`AdbInput`.

## 6. Open issues / notes for integration
1. **`a` → `InputServiceConnection`** intentionally NOT in `mapping.json`: a single-letter
   key would be replaced as a bare token across all sources by `integrate.py` (would corrupt
   every field/method named `a`). All references inside my files are updated; only
   `C0798l0.h()` (`AdbInput`) instantiated `new a()`. Add `"a": "InputServiceConnection"` only
   if the rename pass is made class-aware, otherwise exclude `com/projectvoid/botsim/a.java`.
2. **`MainClickActions` (T6) case 0** no longer depends on `C0855m9`: uses
   `ShizukuPermissionCallback` stored in `ShizukuState.f`. `ShizukuState.e` is now `Runnable`
   (never assigned in current code; `MainActivity.onDestroy` sets it null).
3. **`C0855m9`, `T`, `X9/Y9/Z9`, `InterfaceC0758k8`** no longer referenced anywhere in
   `work/ui` (verified by grep; only historical comments mention old names).
4. **`YoloDetector.nativePreprocess`** is gone (per brief). Modules `HybridDetector`
   already has its own Java preprocess and no longer calls it. Any leftover caller would fail to compile.
5. External old names kept for the global rename pass: `C0613h5`, `C0535fc`, `C0583gc`,
   `C0631hc`, `C0324b2`, `T1`, `Find13`, `zQ5`, `zQ6`, `zQ7`, `zQa`, `zQ14`, `zQ17`,
   `Hybrid`, `Rows`, `Motion`, `FreeInsets16`.
6. **`DialogWatcher`** string constants were mojibake in jadx; restored to Russian. Behaviour
   verified from classes2.dex smali, not run on-device.
7. `AdbInput.c()` returns `null` and `a(Context)`/`p()` are empty no-ops exactly like the
   shipped dex (Free build); `AdbInput.l()` is therefore always false (ADB path in BotEngine
   never activates), while UserService binding via `InputServiceConnection` still works.
8. `IShizukuInput` Proxy now wraps `RemoteException` into `RuntimeException` (checked
   exception was undeclared in dex); no behavioural change for live binders.
9. `BotAccessibilityService.b(...)` callback parameter typed `TapResultCallback` instead of
   `C0276a2` (only internal callers); `C0276a2` still implements it.
10. Not tested on device; validation = javac (Java 8, android.jar + thirdparty.jar) and
    integration simulation (`integrate.py` in temp dir: 117 mappings, 120 files, no conflicts,
    no errors in my files besides missing generated `R`).
