# jni/ — native libraries used by Mecha AI

The APK shipped four native libraries per ABI:

| Library | Origin | Source availability | In clean project |
|---|---|---|---|
| `libvoidshield.so` | First-party small JNI shield (7–8 KB, 5 JNI functions) | **Fully reconstructed** in `jni/voidshield/voidshield.c` from disassembly of all 4 ABIs | Source kept for reference; **not loaded/called** by clean app code (protection removed), not copied to `app/src/main/jniLibs` |
| `libonnxruntime.so` | Microsoft ONNX Runtime **1.20.0** (open source, MIT) | Upstream: https://github.com/microsoft/onnxruntime/tree/v1.20.0 | Prebuilt in `app/src/main/jniLibs/` |
| `libonnxruntime4j_jni.so` | ONNX Runtime Java JNI bridge **1.20.0** (open source, MIT) | Upstream: `onnxruntime/java/` at tag `v1.20.0` | Prebuilt in `app/src/main/jniLibs/` |
| `libmlkit_google_ocr_pipeline.so` | Google ML Kit Text Recognition (bundled), **16.0.1** (closed source) | Google does not publish sources; AAR contains prebuilt `.so` (see `com.google.mlkit:text-recognition:16.0.1`) | Prebuilt in `app/src/main/jniLibs/`; MLKit OCR assets in `app/src/main/assets/mlkit-google-ocr-models/` |

## libvoidshield.so reconstruction

`jni/voidshield/voidshield.c` recreates the original library 1:1:

- `NativeShield.nativeBrand()` → `"real creator tg @mechabrawl_ai"`
- `NativeShield.nativeSalt()` → 16 bytes `95 03 4d fe 64 d8 37 aa 11 cb 58 26 8f bc 70 e9`
- `NativeShield.nativeDecryptModel(byte[])` → skips 4-byte header (`deadbeef` for `m1.bin`), XORs rest with `KeyA[i % 32] ^ KeyB[i % 32]`:
  - Key A (rodata `0x8a0`): `1fa2773be8059c44d06229b15e8a13f67d0c9138c54f26ab88146ef32a9751c0`
  - Key B (rodata `0x8c0`): `454160f2aa8ef395fef621072d702697d433e0fa9dab2d3da5e30ae999171d15`
  - `KeyA ^ KeyB` = `5ae317c9428b6fd12e9408b673fa3561a93f71c258e40b962df7641ab3804cd5` — this folded constant is what the compiler used in the 32-byte SIMD loop at rodata `0x880`; tail bytes read `0x8a0`/`0x8c0` directly.
- `NativeShield.nativeAntiDebug()` → checks `/proc/self/status` (`TracerPid:`) and `/proc/self/maps` (frida/gadget/gum-js-loop/linjector/xposed/libsubstrate)
- `YoloDetector.nativePreprocess(...)` → letterbox RGBA → CHW float32, background 114/255 (`0.44705883f`), nearest-neighbor sampling, planes R/G/B

Build it with the Android NDK if you ever want the original library back:

```sh
# ndk-build path:
ndk-build -C jni/voidshield NDK_PROJECT_PATH=null APP_BUILD_SCRIPT=jni/voidshield/Android.mk \
  APP_ABI="arm64-v8a armeabi-v7a x86 x86_64" APP_PLATFORM=android-26

# or CMake:
cmake -S jni/voidshield -B build/voidshield \
  -DCMAKE_TOOLCHAIN_FILE=$ANDROID_NDK/build/cmake/android.toolchain.cmake \
  -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-26
cmake --build build/voidshield
```

The clean app (deobfuscated sources in `app/src/main/java`) never loads `voidshield`:
models are plain decrypted ONNX in `app/src/main/assets/models/`, signature checks and
anti-debug are gone, and `YoloDetector` uses the pure-Java preprocess implementation
that existed as a fallback in the original APK.

### ONNX Runtime sources (1.20.0)

To build ONNX Runtime from source for Android:

```sh
git clone --branch v1.20.0 --depth 1 https://github.com/microsoft/onnxruntime
./build.sh --config Release --android --android-abi arm64-v8a --build_java --parallel
```

The Java classes (`ai.onnxruntime.*`) are in `app/libs/thirdparty.jar` (identical to
`onnxruntime-android:1.20.0`); source is at `onnxruntime/java/src/main/java/ai/onnxruntime/`.

### MLKit OCR pipeline

`libmlkit_google_ocr_pipeline.so` is Google's closed-source bundled OCR pipeline shipped
inside `com.google.mlkit:text-recognition:16.0.1` (with `play-services-mlkit-text-recognition:19.0.1`,
`play-services-mlkit-text-recognition-common:19.1.0`, `text-recognition-bundled-common:17.0.0`).
No source exists publicly; the prebuilt library and its models are kept for compatibility.
