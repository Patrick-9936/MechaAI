# MechaAI — Mecha AI Free 2.8.5 reconstructed project

Full Android project for `com.projectvoid.botsim` ("Mecha AI Free", versionCode 63, versionName 2.8.5):
Brawl Stars screen-capture AI bot — MediaProjection → ImageReader → ONNX Runtime detectors
(main YOLO, bush, hybrid v1/v2, arena segmentation) + MLKit OCR → decision engine → input injection
via Shizuku/ADB or AccessibilityService gestures.

Supported game packages: official Brawl Stars (`com.supercell.brawlstars`) and Null's Brawl
(`daniillnull.nulls.brawlstars`) — see `GamePackages`.

## Changes in 2.8.5 (bug-fix release)

- **Launch crash fixed.** The 2.8.4 APK crashed on launch because `thirdparty.jar` was built with
  dex2jar 2.4, whose `NewTransformer` replaces the type of `new-instance X` with the owner of the
  R8-shortened `<init>` call (usually `java/lang/Object`). That produced 698 wrong `NEW` sites and
  1,458 ART verification errors (including `K2.b()` executed from
  `androidx.startup.InitializationProvider` before the UI starts → `VerifyError` on the main
  thread). Fixed by a bytecode patch of `NewTransformer` (`tools/dex2jar/patch/`), rebuilding
  `thirdparty.jar`; the rebuilt dex passes ART verification with **0 errors**
  (`dex2oat64 --compiler-filter=verify` and `speed`). See `docs/CRASH_FIX_2.8.5.md`.
- **Null's Brawl support** (`daniillnull.nulls.brawlstars`) in `DialogWatcher`, `InGameFinder` and
  the manifest `<queries>`, via the new `GamePackages` helper; official package behaviour unchanged.
- **Adaptive launcher icon** (`mipmap-anydpi-v26/ic_launcher.xml`, `#3F51B5` background + inset
  `app_icon_without_background` foreground); manifest icon/roundIcon point to `@mipmap/ic_launcher`.
- **Crash log**: `CrashLog` writes uncaught exceptions to `files/last_crash.txt` (and the app's
  external files dir) before delegating to the default handler.
- Version bumped to **2.8.5 / versionCode 63**.

Recovered from the original APK:
- **all first-party sources** deobfuscated into `com.projectvoid.botsim` (130 Java files: 123 clean
  app/engine/detector/UI classes + 7 original protection classes);
- **all models decrypted** to plain ONNX in `app/src/main/assets/models/`;
- **datasets** (`brawlers_info.json`, `brawl_ball_maps.json`), icons/font, MLKit OCR assets kept;
- **native JNI source** of `libvoidshield.so` fully reconstructed under `jni/voidshield/`;
- **original protection layer** present in full (signature pins, anti-debug, AES-GCM asset crypto,
  JNI shield) but gated behind `ProtectionConfig.ENABLED` (false by default so the clean build runs
  with any signing key);
- **compilable and built**: Gradle project + offline `build.sh`; APK verified v2/v3-signed.

## Layout

```
MechaAI/
├── settings.gradle, build.gradle, gradle.properties, gradlew, gradlew.bat, gradle/wrapper/
│     AGP 8.7.3 / Gradle 8.9 wrapper (Android Studio)
├── build.sh                        offline Termux builder (aapt2 + javac + d8 + zipalign + apksigner)
├── build/MechaAI-2.8.5-debug.apk   built + signed APK (160 MB, arm64-v8a/armeabi-v7a/x86/x86_64)
├── app/
│   ├── build.gradle                namespace/applicationId com.projectvoid.botsim, compileSdk 35,
│   │                               minSdk 26, targetSdk 35, Java 8, only dep = libs/*.jar
│   ├── libs/thirdparty.jar         2823 library classes (ONNX Runtime 1.20.0 API, MLKit OCR,
│   │                               Shizuku, AndroidX, GMS/protobuf/MLKit internals); built from
│   │                               original classes.dex via patched dex2jar 2.4 (NewTransformer
│   │                               constructor fix, see tools/dex2jar/patch) with R8-obfuscated MLKit
│   │                               Task API relocated to com.google.android.gms.tasks.*
│   └── src/main/
│       ├── AndroidManifest.xml     original manifest (components/permissions/credits)
│       ├── java/com/projectvoid/botsim/
│       │   ├── *.java              125 clean first-party classes (flat package; +GamePackages, +CrashLog):
│       │   │                       MainActivity, OverlayService, CaptureService,
│       │   │                       BotAccessibilityService, DialogWatcher, ShizukuInputService,
│       │   │                       IShizukuInput, YoloDetector, BotEngine, LobbyController,
│       │   │                       TextOcr, OcrSession, Navigator, AutoGrindController,
│       │   │                       BushDetector, HybridDetector, SegmentDetector, LobbyDetector,
│       │   │                       InGameFinder, ScreenChecks, TemplateMatcher, AdbInput,
│       │   │                       ShizukuState, UiKit, L10n, Profile/ProfileStore, Detection,
│       │   │                       Letterbox, DetectionFrame, BotState, ControlZones, ...
│       │   └── protection/         original protection layer (7 classes):
│       │                           NativeShield, SignatureGuard (vXBridge11 + Rm pins),
│       │                           AntiDebug, AssetCrypto (vX9/zQb keys + KeyA^KeyB), 
│       │                           EncryptedAssetLoader, ProtectionManager, ProtectionConfig
│       ├── res/                    full decoded resources (values/public.xml included) + adaptive icon
│       │                           (mipmap-anydpi-v26/ic_launcher.xml, ic_launcher_background/foreground)
│       ├── assets/
│       │   ├── models/main_yolo.onnx   ← decrypted m1.bin   (YOLOv8n 320×320, 4 classes)
│       │   ├── models/bush.onnx        ← decrypted v0.bin   (320×320, bushes)
│       │   ├── models/hybrid_v1.onnx   ← decrypted v1.bin   (160×256, 4 classes)
│       │   ├── models/hybrid_v2.onnx   ← decrypted v2.bin   (INT8 QDQ copy)
│       │   ├── models/segment.onnx     ← decrypted data.bin (320×192 objects+terrain)
│       │   ├── brawlers_info.json (111 brawlers), brawl_ball_maps.json (88 maps),
│       │   ├── license.txt, ui/ (112 brawler icons + font)
│       │   └── mlkit-google-ocr-models/ (bundled MLKit latin OCR models)
│       └── jniLibs/<abi>/          libonnxruntime.so, libonnxruntime4j_jni.so,
│                                   libmlkit_google_ocr_pipeline.so (4 ABIs, 12 .so).
│                                   libvoidshield.so is NOT shipped (source only).
├── jni/
│   ├── README.md                   native library table + build instructions
│   └── voidshield/                 FULL reconstructed original JNI source:
│                                    voidshield.c, Android.mk, CMakeLists.txt
├── tools/                          decrypt_assets.py, inspect_onnx.py, protect_assets.py,
│                                   deobfuscation_map.json, README.md
├── docs/
│   ├── REVERSE_ENGINEERING.md      complete APK/architecture/protection write-up
│   ├── MODELS_AND_DATASETS.md      model shapes/classes, dataset schema, retraining/export guide
│   ├── NATIVE_SHIELD.md            libvoidshield.so function-by-function analysis (4 ABIs)
│   ├── PROTECTION_LAYER.md         original protection layer, keys, how to re-enable
│   ├── CRASH_FIX_2.8.5.md          2.8.5 launch-crash root cause + fix, Null's Brawl, adaptive icon
│   ├── DEOBFUSCATION_MAP.md        120 old → clean class mappings
│   ├── models-report/              per-model ONNX JSON reports + MODELS_REPORT.md
│   └── reports/                    cluster/scaffold deobfuscation reports
└── README.md
```

## Building

### Android Studio / Gradle

Open `MechaAI/` (JDK 17+, Android SDK Platform 35 + Build-Tools 35). `./gradlew assembleDebug`
builds a debug APK; there are **no Maven runtime dependencies** — everything third-party is in
`app/libs/thirdparty.jar`; Gradle only downloads the AGP plugin.

### Offline (Termux, verified on this device)

```sh
cd ~/mecha-reverse/MechaAI
./build.sh
# -> build/MechaAI-2.8.5-debug.apk  (160 MB, v2+v3 signed)
```

`build.sh` uses `aapt2`, `javac`, `d8`, `zipalign`, `apksigner`, `keytool` and
`~/liquid-blackbox-v2/android/android.jar` (override `ANDROID_JAR=`). Env: `APP_JAVA_DIR=`,
`SKIP_SIGN=1`, `JAVA_HEAP=`.

## Protection layer (full sources, disabled by default)

The original APK baked in:
1. **Signature pin** — `vXBridge11.a()` and `Rm.b()` both require signer cert SHA-256
   `c26743a0dc0e403f81a80a6c66d4ef5b28bbed101c656a06d1caadf14c6f04ca`; `Rm.b` also requires
   `(flags & 2) == 0` (not debuggable).
2. **Anti-debug** — `/proc/self/status` `TracerPid:` and `/proc/self/maps` markers
   (`frida`, `gadget`, `gum-js-loop`, `linjector`, `xposed`, `libsubstrate`).
3. **Encrypted assets** — `m1.bin`: header `deadbeef` + XOR `KeyA[i%32]^KeyB[i%32]`
   (keys at `0x8a0`/`0x8c0`; folded table at `0x880`); `v0/v1/v2.bin`: AES-256-GCM with keys
   `vX9.a(0/1/2)` + AAD `00/01/02`; `data.bin`: AES-GCM key `zQb`.
4. **JNI shield** — `libvoidshield.so`: brand/salt/decryptModel/antiDebug/nativePreprocess,
   reconstructed 1:1 in `jni/voidshield/voidshield.c`.

All of it is present in `.../protection/` and `jni/voidshield/`. In the clean build
`ProtectionConfig.ENABLED = false`: the hooks in `YoloDetector`, `MainActivity`,
`BotAccessibilityService`, `BushDetector`, `HybridModel`, `SegmentDetector` short-circuit to a no-op
and load plain ONNX. To activate the original layer:
```sh
python3 tools/protect_assets.py          # models -> assets/protected/{m1,v0,v1,v2,data}.bin
# set ProtectionConfig.ENABLED = true, replace ORIGINAL_CERT_SHA256 / LEGACY_PIN_XOR90
# with your signing cert (or keep the original Mecha signature), optionally build
# libvoidshield.so from jni/voidshield with the NDK and drop it into jniLibs/<abi>/
./build.sh
```
See `docs/PROTECTION_LAYER.md` for details and the original call sites.

## Third-party jar

`app/libs/thirdparty.jar` (2823 classes, 1.8 MB) is built from the original `apktool/classes.dex`
with **patched** dex2jar 2.4, filtered by `~/mecha-reverse/tools/thirdparty_excludes.txt`
(48 classes excluded: app package + non-library-reachable first-party classes) and with the
R8-obfuscated MLKit Task API relocated (`za`→`Task`, `IK`→`TaskImpl`,
`k8`/`m8`→`OnFailureListener`/`OnSuccessListener`).

> dex2jar 2.4 bug fix: `NewTransformer` used the `<init>` call's owner (R8 shortens trivial
> constructors to the superclass, often `java/lang/Object`) instead of the `new-instance` type.
> `~/mecha-reverse/tools/dex2jar/patch/PatchNewTransformer.java` patches the two
> `Exprs.nInvokeNew` call sites; `build_thirdparty_jar.sh` prepends the patched classes to the
> dex2jar classpath automatically (`patch/make_patch.sh` regenerates them if missing).
> Without this patch the jar produces ~700 wrong `NEW` instructions and 1,458 ART verification
> errors — the 2.8.4 launch crash.
Library-reachable old classes stay in the jar under default-package names because R8-merged
library internals (MLKit TaskImpl queue, AndroidX/profileinstaller lambdas, GMS) still reference
them; clean app code never calls them. Rebuild: `~/mecha-reverse/tools/build_thirdparty_jar.sh`.

## Verification

- `python3 ~/mecha-reverse/tools/verify_project.py` → 0 errors (sources, models sha256, assets, no
  `libvoidshield.so`, no unguarded protection refs, no default-package imports).
- `./build.sh` → `javac` 0 errors, `d8` 0 errors (only benign stack-map warnings from dex2jar),
  APK v2+v3 signature verified, all `.so` 16 KiB-aligned.
- ART verification of the final `classes.dex` with the device's own runtime
  (`/apex/com.android.art/bin/dex2oat64 --compiler-filter=verify` and `speed`) → 0 verification
  errors, AOT compile OK (the 2.8.4 dex reported 1,458 verification errors).
- Not installed on a device/emulator from this environment (no root/adb/installer UI).
