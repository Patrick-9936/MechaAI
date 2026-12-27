# Mecha AI Free 2.8.5 — launch crash fix, Null's Brawl support, adaptive icon

Version 2.8.5 (versionCode 63) is a bug-fix release over the 2.8.4 reconstruction.

## 1. Launch crash — root cause

**Symptom:** the 2.8.4 APK crashed immediately on launch on Android 15 (Xiaomi HyperOS).

**Cause:** `app/libs/thirdparty.jar` had been built from the original `classes.dex` with
**dex2jar 2.4**, whose IR pass `com.googlecode.dex2jar.ir.ts.NewTransformer` has a bug on
constructor calls that R8 had shortened:

* R8 rewrites a trivial constructor away, so a call site becomes
  `new-instance vK, LX; invoke-direct {vK}, LO.<init>(...)V` where `O` is a superclass of `X`
  (usually `java/lang/Object`).
* dex2jar's `NewTransformer.replace0()` merges those two IR statements into an `INVOKE_NEW`
  expression using the **`<init>` method owner (`O`)** as the type of the new object instead of
  the `new-instance` type (`X`).
* The generated class files therefore contained `new java/lang/Object()` (or `new O()`) where the
  DEX had `new-instance LX`, producing `NEW java/lang/Object` + `INVOKESPECIAL java/lang/Object.<init>`
  (and equivalents such as `new Kk` instead of `new Ad`) in the rebuilt APK.

Impact measured on the 2.8.4 release APK's `classes.dex` with the ART compiler
(`dex2oat64 --compiler-filter=verify` on the same device):

* **698 wrong `NEW` sites** in 678 methods (built from the original 9,245 `new-instance` sites;
  666 of them corrupted by this bug, the other 32 are legitimate `new Object()` sites).
* **1,458 ART verification errors** (`Verification error in ...` / `failed to verify`,
  e.g. `AA.<clinit>`, `AB.<clinit>`, `K2.b()`, `e0.run()`, ...).
* On startup, `androidx.startup.InitializationProvider.onCreate()` runs
  `androidx.emoji2.text.EmojiCompatInitializer.b()` → `K2.b()` (metadata loader creation), whose
  bytecode created `new java/lang/Object()` and stored it into `l3` — ART throws `VerifyError`
  on the main thread and the process dies before `MainActivity` is drawn.

This was a packaging/tool bug, **not** a bug in the reconstructed first-party sources and not a
missing resource or manifest problem.

### Fix

* `~/mecha-reverse/tools/dex2jar/patch/PatchNewTransformer.java` (ASM tree patcher) rewrites the
  two `Exprs.nInvokeNew` call sites in `NewTransformer.replaceAST` / `replace0` so the object type
  comes from `NewExpr.type` (the real `new-instance` class). It also makes
  `NewTransformer$TObject.init` public (the dex2jar classes are old-version class files without
  nest-mates). `make_patch.sh` regenerates the patched classes from `lib/dex-ir-v2.4.jar`.
* `tools/build_thirdparty_jar.sh` prepends `dex2jar/patch/patched` to the dex2jar classpath
  (rebuilding it automatically if missing) before running `Dex2jarCmd`.
* `thirdparty.jar` was rebuilt (2,823 classes). Every `NEW` instruction in the jar now matches the
  original DEX `new-instance` types (multiset comparison over all 3,188 methods: 0 mismatches;
  the single extra method is dex2jar's own generated hex helper).
* **Verification on the rebuilt APK** (device ART `dex2oat64`, arm64):
  `--compiler-filter=verify` → **0 verification errors** (was 1,458), and
  `--compiler-filter=speed` → AOT compilation succeeds.

### Defensive additions

* `CrashLog` — minimal uncaught-exception logger installed at the top of `MainActivity.onCreate`.
  On a crash it writes the stack trace to `files/last_crash.txt` and, when available,
  `Android/data/com.projectvoid.botsim/files/last_crash.txt`, then delegates to the previous
  handler so normal crash behaviour is unchanged. All I/O is guarded with `try/catch`.
* App version bumped to **2.8.5 / versionCode 63**.

## 2. Null's Brawl support

Both game packages are now accepted everywhere:

* official Brawl Stars — `com.supercell.brawlstars`
* Null's Brawl — `daniillnull.nulls.brawlstars`

Changes:

* New helper `GamePackages` (`BRAWL_STARS`, `NULLS_BRAWL`, `ALL`, `isBrawlPackage(CharSequence)`,
  `isBrawlPackage(String)`).
* `DialogWatcher` (`onEvent`, `check`) replaces the hard-coded `GAME_PKG` comparison with
  `GamePackages.isBrawlPackage(...)`.
* `InGameFinder.c(AccessibilityNodeInfo)` uses `GamePackages.isBrawlPackage(...)`.
* `AndroidManifest.xml` `<queries>` lists both packages.

No other hard-coded game-package references exist in the clean sources (`BotAccessibilityService`
has no package filter; it reacts to any window event and delegates to `DialogWatcher` /
`InGameFinder`). Behaviour for `com.supercell.brawlstars` is unchanged.

## 3. Launcher icon / resources

* Decoded resources: **374 files** in `app/src/main/res/` (was 371; +3 adaptive-icon files).
* `res/drawable/app_icon.png` — 1280×1280 RGB, 720,313 bytes (original legacy icon).
* `res/drawable/app_icon_without_background.png` — 1024×1024 RGBA, 637,242 bytes (foreground).
* `assets/ui/icons_brawlers/` — 112 brawler icons; `assets/ui/font/Nougat-ExtraBlack.ttf` present;
  MLKit OCR models, brawlers_info.json (111 brawlers) and brawl_ball_maps.json (88 maps) present.
* **Adaptive icon added** (Android 8+ / API 26+, minSdk 26):
  * `res/mipmap-anydpi-v26/ic_launcher.xml` — `<adaptive-icon>` with
    background `@drawable/ic_launcher_background` and foreground `@drawable/ic_launcher_foreground`.
  * `res/drawable/ic_launcher_background.xml` — solid `#3F51B5` (the original `app_icon.png`
    corner colour).
  * `res/drawable/ic_launcher_foreground.xml` — `<inset>` of `app_icon_without_background`
    by 14dp, keeping the artwork inside the 66dp adaptive safe zone.
  * Manifest `android:icon` / `android:roundIcon` now point to `@mipmap/ic_launcher`.
    `@drawable/app_icon` and `@drawable/app_icon_without_background` remain in resources
    (`MainActivity` uses the latter in the header).

## 4. Verification summary

* `python3 ~/mecha-reverse/tools/verify_project.py` → 132 Java files, 0 errors, 0 warnings.
* `./build.sh` → aapt2 link/javac/d8/apksigner clean; runner-built release APK:
  `versionCode 63`, `versionName 2.8.5`.
* `dex2oat64 --compiler-filter=verify` on the APK `classes.dex` → 0 verification errors;
  `--compiler-filter=speed` → OK.
* `apksigner verify` (v2+v3), 16 KiB alignment of stored `.so` entries.
* Not installed on a physical device in this environment (no root/Shizuku/installer UI);
  ART-level verification and AOT compilation on the device's own runtime (Android 15, arm64) were
  used as the runtime-correctness check instead.
