# app/libs

`thirdparty.jar` — every third-party / library class of Mecha AI Free 2.8.4 (`com.projectvoid.botsim`,
versionCode 62), ready for `javac` (classpath) and `d8` (dexed into the APK together with the app classes).

- **2857 classes, ~1.84 MB**
- **Built by `~/mecha-reverse/tools/build_thirdparty_jar.sh`** from the original `apktool/classes.dex`
  (dex2jar 2.4 with the patched `NewTransformer` constructor fix in `tools/dex2jar/patch/` ->
  JVM class files), **not** from the jadx sources (see `../README.md` and
  `~/mecha-reverse/work/scaffold/REPORT.md` for why).
  The `NewTransformer` patch restores the real `new-instance` types that dex2jar 2.4 otherwise
  replaces with the R8-shortened `<init>` owner (`java/lang/Object` / superclass) — without it the
  dex has ~700 wrong `NEW` sites and ~1,458 ART verification errors (2.8.4 launch crash).
- Excluded (listed in `~/mecha-reverse/tools/thirdparty_excludes.txt`, rebuilt as clean sources in
  `app/src/main/java`): `com.projectvoid.botsim.**` (original app package + `R`, `NativeShield`, …)
  and the first-party engine class `h5` (`defpackage/C0613h5.java`). Everything else from
  `classes.dex` is still in this intermediate jar; the full list of obfuscated first-party classes
  will be added to the excludes file at integration and the jar rebuilt.

## Contents (named packages)

| Package | Contents |
|---|---|
| `ai.onnxruntime.*` (+ `providers`) | ONNX Runtime Java API + native JNI bindings |
| `com.google.mlkit.vision.text.*`, `com.google.mlkit.vision.common.*`, `com.google.mlkit.common.*` | MLKit OCR (bundled latin) public API |
| `com.google.android.gms.tasks.*` | GMS `Task`, `OnSuccessListener`, `OnFailureListener`, `TaskImpl` (relocated, see below) |
| `rikka.shizuku.*`, `moe.shizuku.api.*` | Shizuku API + provider |
| `androidx.*` | the few AndroidX classes kept by R8 (appcompat widgets, lifecycle, activity, startup, profileinstaller, core) |
| `kotlin.*` | `DebugProbesKt` only (rest of stdlib was R8-repackaged) |
| *(default package, ~2477 classes)* | R8-repackaged library internals (GMS, MLKit, protobuf-lite, bundled OCR pipeline, etc.) + not-yet-excluded first-party classes |

Note: the default package in the APK is what jadx shows as `defpackage.*`; Java code in a named
package (`com.projectvoid.botsim`) cannot import those classes directly — it must use the named
packages above (ONNX, MLKit, AndroidX, Shizuku).

## Relocated MLKit OCR Task API

R8 had renamed GMS Tasks into obfuscated default-package names (`za`, `IK`, `k8`, `m8`), which made
`TextRecognizer.process(...)` unusable from `com.projectvoid.botsim`. `tools/relocate/Relocate.java`
moves them back under real GMS names while building the jar:

| Obfuscated (jadx) | In `thirdparty.jar` | Methods |
|---|---|---|
| `za` (`AbstractC1490za`) | `com.google.android.gms.tasks.Task` | `addOnFailureListener(Executor, OnFailureListener)` (was `a`), `addOnSuccessListener(Executor, OnSuccessListener)` (was `b`), `getException()` (`c`), `getResult()` (`d`), `isSuccessful()` (`e`) |
| `IK` | `com.google.android.gms.tasks.TaskImpl` | same + `isComplete()` (`f`), `setException` (`g`), `setResult` (`h`), `cancel` (`i`), `trySetResult` (`j`), `checkComplete` (`k`), `notifyListeners` (`l`) |
| `k8` (`InterfaceC0758k8`) | `com.google.android.gms.tasks.OnFailureListener` | `onFailure(Exception)` |
| `m8` (`InterfaceC0854m8`) | `com.google.android.gms.tasks.OnSuccessListener` | `c(Object)` (was `onSuccess`, renamed by R8; works with lambdas) |

Note: `Task` is a raw type (no generics preserved by R8), so cast the result of `OnSuccessListener`
to `com.google.mlkit.vision.text.Text`:

```java
TextRecognizer rec = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
Task task = rec.process(InputImage.fromBitmap(bmp, 0));
task.addOnSuccessListener(executor, obj -> {
    Text text = (Text) obj;
    for (Text.TextBlock block : text.getTextBlocks()) { /* ... */ }
});
task.addOnFailureListener(executor, e -> { /* ... */ });
```

## Rebuilding

```sh
~/mecha-reverse/tools/build_thirdparty_jar.sh          # rebuild thirdparty.jar from classes.dex + excludes
~/mecha-reverse/tools/build_thirdparty_jar.sh --list   # show resolved exclude rules / classes
python3 ~/mecha-reverse/tools/analyze_jar_reachability.py  # refresh candidate first-party list
```

Excludes are read from `~/mecha-reverse/tools/thirdparty_excludes.txt` (jadx-relative `.java`
paths, package prefixes, or dotted class names; jadx aliases in `defpackage/` are mapped back to the
real default-package dex names, inner classes `X$*` are excluded with `X`).
