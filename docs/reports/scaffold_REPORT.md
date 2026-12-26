# Scaffold / build pipeline report — MechaAI project shell

Work dir: `~/mecha-reverse/work/scaffold/` · Project: `~/mecha-reverse/MechaAI/`
Tools: `~/mecha-reverse/tools/build_thirdparty_jar.sh`, `thirdparty_excludes.txt`,
`analyze_jar_reachability.py`, `dex2jar/`, `relocate/`.

## 1. Project skeleton created (`~/mecha-reverse/MechaAI`)

| Item | Status |
|---|---|
| `settings.gradle`, `build.gradle` (AGP 8.7.3 plugins, google/mavenCentral), `gradle.properties` | written |
| `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` | copied from `~/WaEnhancerX` (Gradle 9.1 wrapper bootstrap) |
| `gradle/wrapper/gradle-wrapper.properties` | `distributionUrl=gradle-8.9-bin.zip` (AGP 8.7.3 requires >= 8.9) |
| `app/build.gradle` | namespace/applicationId `com.projectvoid.botsim`, compileSdk 35, minSdk 26, targetSdk 35, versionCode 62, versionName "2.8.4", Java 8, `implementation fileTree(dir:'libs', include:['*.jar'])`, `packaging.jniLibs.useLegacyPackaging false` (matches manifest `extractNativeLibs=false`), release = debug-signed, lint non-fatal |
| `app/src/main/AndroidManifest.xml` | copied from `apktool/AndroidManifest.xml`; removed `package=`, `platformBuildVersion*`, `compileSdkVersion*` attrs (AGP 8 rejects `package=` in source manifest; namespace is in build.gradle). Components, permissions, `appComponentFactory`, all credit `<meta-data>` kept. Valid XML. |
| `app/src/main/res/` | full copy of `apktool/res` (106 resource dirs, 371 files, 3.3 MB) incl. `values/public.xml` — `aapt2 compile` + `link` accept it unchanged |
| `app/src/main/assets/` | 51 MB: `brawlers_info.json`, `brawl_ball_maps.json`, `license.txt`, `ui/` (icons+font), `mlkit-google-ocr-models/`, `dexopt/`, and `models/{main_yolo,bush,hybrid_v1,hybrid_v2,segment}.onnx` copied from `assets_decrypted/{m1,v0,v1,v2,data}.bin`. Encrypted `m1/v0/v1/v2/data.bin` NOT copied. |
| `app/src/main/jniLibs/<abi>/` | 12 `.so`, 107 MB: `libonnxruntime.so`, `libonnxruntime4j_jni.so`, `libmlkit_google_ocr_pipeline.so` × 4 ABIs. `libvoidshield.so` NOT copied. |
| `app/libs/thirdparty.jar` + `app/libs/README.md` | 1,933,636 bytes (1.84 MB), 2857 classes |
| `app/src/main/java/com/projectvoid/botsim/` | exists (currently also holds your `protection/` subpackage and `MechaAI/docs`, `MechaAI/jni`) |
| `MechaAI/build.sh` | offline builder (see §3) |
| `MechaAI/README.md` | layout, Gradle + offline build instructions, jar/relocation notes |

`tools/verify_project.py` passes on the skeleton: 0 errors (only expected missing-class warnings while
sources are empty), all 5 models/hash OK, assets OK, 12 native libs OK.

## 2. thirdparty.jar — IMPORTANT deviation from the planned javac-source build

**Compiling the jadx library sources is not viable.** Probe results:
- Raw compile of all 2767 jadx files: **127 syntax errors in 14 files** (`??` jadx type artifacts).
  `Tm.java` (15) and `C0613h5.java` (4), plus app-package `OverlayService.java` (18) were left out per
  instructions; I fixed syntax in the other 11 files in a scratch copy.
- Once syntax was fixed, javac surfaced **1402 real semantic errors across 651 files** (jadx had
  stopped before attribution): 661 "constructor cannot be applied" (R8 moved/removed constructors —
  e.g. 10 protobuf builder classes + `xg`-style classes extending `AbstractC0054Ek`; 28 enums jadx
  failed to restore, duplicated enum constants), 275 cannot find symbol, 29 bad `Map.Entry` casts,
  16 `modCount has protected access`, Kotlin/ONNX/protobuf/MLKit/gms files broken, etc. Fixing all
  647 files by hand was out of scope and error-prone.

**Chosen solution (delivered, tested):** `tools/build_thirdparty_jar.sh` converts the original
`apktool/classes.dex` to JVM `.class` files with **dex2jar 2.4** (stored in `tools/dex2jar/lib`,
20 MB, downloaded from the official GitHub release; cached conversion in
`tools/dex2jar/.cache/classes-dex2jar.jar`), giving exact, runtime-correct library bytecode
(enums, synthetics, protobuf builders, MLKit internals all intact). The script then:
1. reads `tools/thirdparty_excludes.txt` (jadx-relative `.java` paths, package dirs, dotted names);
   jadx's fake `defpackage/` paths are mapped back to the real **default-package** dex names using
   `renamed from:` info (e.g. `defpackage/C0613h5.java` → `h5.class`, `C1202ta` → `ta`, `C0916nb` →
   `nb`, `AbstractC0785ko` → `ko`); excluding a class also drops its `X$*` inner classes;
2. runs `tools/relocate/Relocate.java` (ASM 9.5) while packing:
   - copies all non-excluded classes,
   - **relocates the R8-obfuscated MLKit Task API** to real GMS names:
     `za`→`com.google.android.gms.tasks.Task`, `IK`→`TaskImpl`, `k8`→`OnFailureListener`
     (method `onFailure(Exception)`), `m8`→`OnSuccessListener` (method `c(Object)`, works with
     lambdas). `Task` methods renamed: `a`→`addOnFailureListener`, `b`→`addOnSuccessListener`,
     `c`→`getException`, `d`→`getResult`, `e`→`isSuccessful`; `TaskImpl`: `f`→`isComplete`,
     `g`→`setException`, `h`→`setResult`, `i`→`cancel`, `j`→`trySetResult`, `k`→`checkComplete`,
     `l`→`notifyListeners`.
   Why: in the original dex `TextRecognizer.process(InputImage)` returns default-package `za`
   (Task) and listeners are default-package `k8`/`m8`; clean sources in named package
   `com.projectvoid.botsim` cannot reference those. Relocation makes normal MLKit OCR code compile
   (`Task task = rec.process(img); task.addOnSuccessListener(exec, o -> ((Text)o)...)`).

**Current jar result** (intermediate excludes = `com/projectvoid/botsim/` + `R.java` + `C0613h5`):
- raw `classes.dex`: 2871 classes (2.81 MB classfiles)
- **kept: 2857 classes, excluded: 14 classes** (13 in `com/projectvoid/botsim`: app classes,
  `NativeShield`, `R`, `a`, … + `h5.class`), relocated 4 classes (Task/TaskImpl/2 listeners)
- `MechaAI/app/libs/thirdparty.jar`: 1,933,636 bytes, 2857 classes, sha256
  `5d1ff9f5560992bfdc7c5b8c8c851cd4eb50d0488f5d9adf4f0a59603fba6c78`
- javac test: a package `com.projectvoid.botsim` test class using `OrtEnvironment`, `OrtSession`,
  `OnnxTensor`, `TensorInfo`, `TextRecognition`/`TextRecognizer`/`TextRecognizerOptions`/`InputImage`,
  relocated `Task` + lambdas/anonymous listeners, `Shizuku` **compiles cleanly** against
  `android.jar + thirdparty.jar` (Java 8).

**Notes / corrections for integration:**
- **`Tm` is not first-party**: it is `androidx.profileinstaller.ProfileInstaller` (R8-renamed),
  called by `ProfileInstallReceiver` and `ProfileInstallerInitializer` (registered in the manifest's
  `androidx.startup.InitializationProvider`, runs at app start). It is **kept in the jar**
  (dex2jar restores it intact; no need to skip it). I removed it from the excludes.
- **Do not over-exclude library-reachable default-package classes.** `tools/analyze_jar_reachability.py`
  computes classes reachable from the 380 named-package library classes: 2477 default-package
  classes in jar → 2064 reachable, 413 not reachable. `tools/firstparty_candidates_jadx.txt` lists
  the 413 candidates (405 as `defpackage/X.java`, 8 synthetic/unmapped: `F6, J1, N1, Q6, R6, g0`,
  ...). They are safe to add to `thirdparty_excludes.txt` at integration. Caveat: some
  first-party-looking classes ARE referenced by library code due to R8 lambda merging and must stay
  in the jar unless you also rewrite their callers:
  - `qK` (jadx `C1058qK`, shared lambda holder) ← `androidx.profileinstaller.ProfileInstallerInitializer`
  - `m9` (jadx `C0855m9`) ← `com.google.android.gms.common.internal.a` and `ProfileInstallReceiver`
  - `Tm` ← `ProfileInstallReceiver`/`qK`; `E6`, `Rm`, `S1`, `W1`, `b2`, `a2`, `i0`, `C1058qK`…
    are reachable transitively through `qK`/`m9`. `Rm` (signature guard) stays as dead code unless
    you accept breaking those synthetic callers; clean sources never call it.
  - `vXBridge11`, `NativeShield`, `h5` are NOT reachable from named library classes.
- `lib/reachability`: `tools/library_reachable_default.txt` = the 2064 dex names the libraries need.
- `integrate.py` rewrites `thirdparty_excludes.txt` with only rewritten classes; after running it,
  re-run `tools/build_thirdparty_jar.sh` (1 s with cached dex2jar) and optionally append
  `tools/firstparty_candidates_jadx.txt` entries (format matches: `defpackage/OldName.java`).
- If `integrate.py` adds a `defpackage/<jadx-alias>.java` that maps to a class already excluded by
  package/prefix, no harm.

## 3. Offline builder `MechaAI/build.sh` — tested end-to-end

Pipeline (bash, Termux tools only):
1. `aapt2 compile --dir res -o res.zip` (works with `values/public.xml`; 8 s)
2. `aapt2 link -I android.jar --manifest <build copy with package="com.projectvoid.botsim"> -A assets
   --java gen --min-sdk-version 26 --target-sdk-version 35 --version-code 62 --version-name 2.8.4
   -0 onnx -0 tflite -0 binarypb -0 prof -0 profm -o base.apk res.zip` → `gen/.../R.java`
   (`Manifest.java` removed), base APK 54 MB
3. `javac -J-Xmx1024m -source 8 -target 8 -cp android.jar:thirdparty.jar` on
   `src/main/java/**/*.java` (a `com/projectvoid/botsim/R.java` in sources is ignored in favour of the
   generated one) + generated `R.java`
4. `d8 --min-api 26 --lib android.jar --output dex app-classes.jar thirdparty.jar` → single
   `classes.dex` (1.6 MB; d8 warnings = 3169 "Expected stack map table…" from dex2jar output, benign,
   d8 recomputes frames; no d8 errors)
5. Python `zipfile` appends `classes*.dex` (deflated) and `lib/<abi>/*.so` (STORED, straight from
   `jniLibs`, no copies on disk) to base apk
6. `zipalign -f 16384 base.apk aligned.apk` — old zipalign here lacks `-P 16`, so 16384 is passed as
   the general alignment: verified all 12 `.so` entries are 16384-aligned, other stored entries
   (resources.arsc, onnx, PNGs) are 4-byte aligned, `zipalign -c 4` passes.
7. `apksigner sign` with generated `build/debug.keystore` (RSA 2048, androiddebugkey/android),
   v1 off, v2+v3 on, v4 off → `build/MechaAI-2.8.4-debug.apk` (166,978,978 bytes, ~160 MB),
   `apksigner verify`: v2+v3 true.

Test run: created a stub `com.projectvoid.botsim.MainActivity` in `work/scaffold/test_src` (uses
`R.string.accessibility_label`, `OrtEnvironment.getAvailableProviders()`, MLKit relocated `Task` +
`TextRecognizer`, `Shizuku.getVersion()`), built with `APP_JAVA_DIR=work/scaffold/test_src ./build.sh`:
**exit 0 in 60 s**, APK verified (package `com.projectvoid.botsim`, versionCode 62, versionName 2.8.4,
minSdk 26, targetSdk 35, application-label 'Mecha AI Free', 434 entries, `classes.dex` contains
`MainActivity`, `R`, `com/google/android/gms/tasks/Task`, `ai/onnxruntime/OrtEnvironment`,
`rikka/shizuku/Shizuku`). Stub sources and the 160 MB test APK were deleted afterwards
(`build/debug.keystore` kept; disk free ~1.0 GB). Not install-tested on a device (no adb).

Gradle side was not executed on-device (no Gradle/SDK here). Notes for Android Studio use:
- wrapper is Gradle 8.9 + AGP 8.7.3 (compileSdk 35 needs AGP >= 8.6; 8.7.3 chosen);
- source manifest intentionally has no `package=` attribute; `build.sh` injects it only into its
  temp copy because `aapt2 link` requires it;
- `app/libs/thirdparty.jar` is a plain classes jar (no Android resources/AndroidManifest), so AGP
  packaging excludes are minimal.

## 4. Known blockers / risks

- Full app sources not integrated yet (not this job): `MainActivity`, services, engine/UI modules are
  in other agents' work dirs. `build.sh` needs all referenced classes present; compile of partial
  trees fails with missing-symbol errors (expected).
- MLKit public API in jar is R8-obfuscated beyond Task relocation: `TextRecognizer` also extends
  default-package interfaces and has `getOptionalFeatures()` returning `L4[]` (default package) —
  irrelevant unless app code calls those; `process(...)`, `close()` are fine. `Text`/`TextBlock`/
  `TextRecognizerOptions`/`InputImage` are fully named and clean.
- MLKit `Task` is a raw type after relocation (generics erased by R8): caller casts listener result
  to `Text`. `OnSuccessListener` method name is `c(Object)` (R8 rename) — lambdas/anonymous classes
  work; don't call `onSuccess` by name.
- `ProfileInstallerInitializer` requires default-package `qK` (`C1058qK`) at runtime; excluding it
  (or classes it needs transitively) will crash app startup via `androidx.startup`.
- d8 emits ~3169 stack-map warnings for dex2jar classes (no errors); if a runtime `VerifyError`
  ever shows up on a specific class, that class is the place to look.
- 16 KB page devices: `.so` files are zip-aligned to 16 KiB, but the ELF binaries themselves come
  from the original APK (4 KB segment alignment) — unchanged by this build; fine for 4 KB devices.
- `app/build.gradle` references AGP 8.7.3 from google()/mavenCentral(); requires network on first
  Gradle sync in Android Studio.
- Disk: MechaAI ~163 MB (jniLibs 107 MB, assets 51 MB, res 3.3 MB, jar 1.9 MB) + tools ~23 MB
  (dex2jar 20 MB, relocate 0.4 MB, cache 2 MB). Test APK removed; a real build needs ~330 MB free
  for intermediates.

## 5. Files in work/scaffold

- `REPORT.md` (this file), `build_test.log` (last build.sh run output).
- Scratch fixedsrc copies of the 11 jadx library files attempted before switching to dex2jar were
  removed (not needed).
