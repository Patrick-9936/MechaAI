# Native shield analysis — `libvoidshield.so`

Mecha AI Free 2.8.4 (`com.projectvoid.botsim`, versionCode 62) ships one tiny JNI
library (`libvoidshield.so`) in all four ABIs. This document records the exact
behaviour of every exported function, the constants, and how the library is
replaced in the clean rebuild.

Inputs (read-only, original APK):

| ABI | Path | Size | SHA-256 |
|---|---|---:|---|
| arm64-v8a | `apktool/lib/arm64-v8a/libvoidshield.so` | 7,776 | `3369a9a22c4c9ac558fb372e2265869fcc719809fe3d1bdc5b69ceade4af1a11` |
| armeabi-v7a | `apktool/lib/armeabi-v7a/libvoidshield.so` | 5,772 | `1a1a8eeedbfc9d19fc12911c57744364b7b84890925f03ebceb953de5983a404` |
| x86 | `apktool/lib/x86/libvoidshield.so` | 7,268 | `1547d2ff5fc2ec1a82a9936c2713b2fa39041352bcffa546ec97b2e40daf4879` |
| x86_64 | `apktool/lib/x86_64/libvoidshield.so` | 7,952 | `f1d48d83d35e1f29ff7782ed2fa6cc2452c3618ad2ff11ab32b27e2256576c59` |

Tooling used: `readelf`, `objdump` (arm64-v8a and x86_64 full disassembly),
`radare2` (armeabi-v7a Thumb), raw `.rodata`/literal-pool hex dumps, and a
byte-pattern search across all four ABIs to confirm constants.

## 1. Exports, imports, and absence of hidden hooks

All four ABIs export **exactly five** functions and nothing else (no
`JNI_OnLoad`, no `JNI_OnUnload`, no `RegisterNatives`, no other JNI entry points):

| Exported symbol | arm64-v8a | armeabi-v7a (Thumb) | x86 | x86_64 |
|---|---:|---:|---:|---:|
| `Java_com_projectvoid_botsim_NativeShield_nativeBrand` | 0x0b84 (96) | 0x0759* | 0x0bd0 (90) | 0x0b70 (67) |
| `Java_com_projectvoid_botsim_NativeShield_nativeSalt` | 0x0be4 (108) | 0x07c1 (96) | 0x0c30 (88) | 0x0bc0 (76) |
| `Java_com_projectvoid_botsim_NativeShield_nativeDecryptModel` | 0x0c50 (532) | 0x0821 (328) | 0x0c90 (582) | 0x0c10 (575) |
| `Java_com_projectvoid_botsim_NativeShield_nativeAntiDebug` | 0x0e64 (492) | 0x0969 (472) | 0x0ee0 (561) | 0x0e50 (545) |
| `Java_com_projectvoid_botsim_YoloDetector_nativePreprocess` | 0x1050 (808) | 0x0b41 (756) | 0x1120 (919) | 0x1080 (952) |

`*` armv7 symbol address includes the Thumb bit; r2 resolves the body at 0x758.

* Only libc imports: `malloc`, `memset`, `free`, `fopen`, `fgets`, `strncmp`,
  `strtol`, `fclose`, `strstr` (+ `fminf` on armv7); plus CRT `__cxa_atexit`,
  `__cxa_finalize`, `__register_atfork`.
* No `dlopen`/`dlsym`/`dlsym(RTLD_DEFAULT, ...)`, no `__android_log_print` call
  (although `liblog.so`/`libm.so`/`libdl.so` are listed in `DT_NEEDED`), no
  `ptrace`/`kill`/`syscall`, no network, no file writes, no `/proc/self/mem`.
* No `.init_array` / constructors (only `FINI_ARRAY` CRT teardown entries).
* No obfuscated/encrypted code stubs: `.text` is plain AArch64/Thumb/x86/x86-64
  produced by clang 18 (Android NDK r27, build-id `95aef517…` for arm64).
* The only "obfuscation" is string splitting: short rodata fragments are merged
  and reassembled on the stack (details below), plus the m1 XOR key stored as
  two halves `keyA`/`keyB` whose XOR yields the key.

Conclusion: there are **no other hidden protection mechanisms or JNI hooks** in
`libvoidshield.so`. Deleting the `.so` and its Java layer removes all native
protection.

## 2. `nativeBrand()` → credit string

Java declaration: `public static native String nativeBrand();`

arm64-v8a (`0x0b84..0x0be3`): assembles a 30-byte C string on the stack and calls
`(*env)->NewStringUTF(env, sp)` (JNI table offset `0x538`, index 167):

| stack offset | source | bytes | text |
|---:|---|---|---|
| 0–7 | rodata `0x858` | `72 65 61 6c 20 63 72 65` | `real cre` |
| 8–15 | rodata `0x860` | `61 74 6f 72 20 74 67 20` | `ator tg ` |
| 16–23 | rodata `0x828` | `40 6d 65 63 68 61 62 72` | `@mechabr` |
| 24–27 | imm `0x5f6c7761` | `61 77 5f 6c` | `awl_` |
| 28–29 | imm `0x6961` | `61 69` | `ai` |
| 30 | `wzr` | `00` | NUL |

**Exact returned string (30 chars): `real creator tg @mechabrawl_ai`**

Cross-checked on x86_64 (16 bytes "real creator tg " copied from rodata `0x850`,
then `movl $0x63656d40` = `@mec` at +0x10, `movabs $0x5f6c776172626168` =
`habrawl_` at +0x14, `movw $0x6961` = `ai` at +0x1c, NUL at +0x1e) and armv7
(stack `vst1.8` copies from literal pools + `0x5f6c7761`/`0x6961`). The Java fallback string in
`NativeShield.brand()` is `"tg @mechabrawl_ai"`; the native string adds the
`real creator ` prefix. Note `NativeShield.brand()` has **no callers** in the
app (the same credit is hardcoded in UI strings).

## 3. `nativeSalt()` → 16-byte constant

Java declaration: `public static native byte[] nativeSalt();`

arm64-v8a (`0x0be4..0x0c4f`):
1. `ldr q0, [rodata 0x870]` → 16 bytes.
2. `NewByteArray(env, 16)` (JNI offset `0x580`, index 176).
3. `SetByteArrayRegion(env, arr, 0, 16, sp)` (JNI offset `0x680`, index 208).
4. Returns the array (or null if allocation failed).

**Exact 16-byte constant (hex): `95034dfe64d837aa11cb58268fbc70e9`**

Same bytes at rodata `0x600` (x86), literal pool `0x810` (armv7), rodata `0x820`
(x86_64). `NativeShield.salt()` also has **no callers** in the app.

## 4. `nativeDecryptModel(byte[])` → skip 4 bytes + repeating 32-byte XOR

Java declaration: `public static native byte[] nativeDecryptModel(byte[] data);`

arm64-v8a (`0x0c50..0x0e63`), exact semantics:

1. `if (data == null) return null;` (`cbz x2`)
2. `len = GetArrayLength(data)` (JNI `0x558`, index 171). `if (len < 5) return null;`
   (`cmp w0, #5; b.ge` — length 4 or less leaves nothing after the header).
3. `in = GetByteArrayElements(data, NULL)` (JNI `0x5c0`, index 184); if null → return null.
4. `newLen = len - 4`.
5. `outArr = NewByteArray(newLen)`; if null → release input (`JNI_ABORT = 2`) and return null.
6. `tmp = malloc(newLen)`; if null → release input and return null.
7. Decrypt loop for `i = 0 .. newLen-1`:
   `tmp[i] = data[4 + i] XOR key[i & 31]`
   In the arm64 disassembly the key is obfuscated: the main/vector loop XORs
   with the 32 bytes at `0x880..0x89f`, and the tail/short path computes
   `key[i&31] = rodata[0x8a0 + (i&31)] XOR rodata[0x8c0 + (i&31)]`. Both give
   the same bytes (verified: `0x8a0 ^ 0x8c0 == 0x880`):
   * `keyA @0x8a0` = `1fa2773be8059c44d06229b15e8a13f67d0c9138c54f26ab88146ef32a9751c0`
   * `keyB @0x8c0` = `454160f2aa8ef395fef621072d702697d433e0fa9dab2d3da5e30ae999171d15`
   * **effective key** = `5ae317c9428b6fd12e9408b673fa3561a93f71c258e40b962df7641ab3804cd5`
   (x86 and x86_64 keep the effective key contiguously in `.rodata` at `0x610` /
   `0x830` and do not bother with the XOR split; armv7 uses `.rodata 0x698 ^ 0x6b8`.)
8. `SetByteArrayRegion(outArr, 0, newLen, tmp)` (JNI `0x680`).
9. `memset(tmp, 0, newLen); free(tmp);`
10. `ReleaseByteArrayElements(data, in, JNI_ABORT=2)` (JNI `0x600`, index 192) — input is not copied back.
11. Return `outArr`.

The encrypted `assets/m1.bin` therefore has a 4-byte header `de ad be ef`
followed by the ONNX bytes XORed with the 32-byte key. Decryption is verified
by `tools/decrypt_assets.py`: `m1.bin` → `main_yolo.onnx`, SHA-256
`bd9e4b81620f452a9e7b049772233fbf24495e2e1e7220fc91b95df9b7f86061`.

Note: this XOR function only protects `m1.bin`. `v0/v1/v2/data.bin` use
AES-256-GCM in Java (`vXBridge11.b` / `vX9.a` and `zQb.a`), not native code.

## 5. `nativeAntiDebug()` → tracer/instrumentation check

Java declaration: `public static native boolean nativeAntiDebug();`
(`NativeShield.antiDebug()` returns this directly; **no callers** anywhere in
the app.)

arm64-v8a (`0x0e64..0x104f`). Returns `jboolean 1` = detection, `0` = clean.

### 5.1 `/proc/self/status` check
* `fopen("/proc/self/status", "r")` (rodata `0x8e0`, mode `"r"` @ `0x902`).
* Builds `"TracerPid:"` on the stack (`"TracerPi"` @ rodata `0x850` + `0x3a64` = `"d:"`).
* Loop `fgets(buf, 256, fp)`; on each line `strncmp(line, "TracerPid:", 10)`.
* On match: `strtol(line + 10, NULL, 10)`, `fclose`, and if value != 0 →
  **return 1**. If zero → continue to the maps check. If EOF or fopen fails →
  continue to maps check.

### 5.2 `/proc/self/maps` check
* `fopen("/proc/self/maps", "r")` (rodata `0x8f2`). If fopen fails → return 0.
* Builds six needles on the stack (from merged rodata fragments `0x810..0x86b`
  + immediates):
  * `frida` (`"frid"` @0x810 + `'a'`)
  * `gadget` (`"gadg"` @0x818 + `"et"`)
  * `linjector` (`"linjecto"` @0x830 + `'r'`)
  * `gum-js-loop` (`"gum-js-l"` @0x840 + `"oop"`)
  * `xposed` (`"xpos"` @0x838 + `"ed"`)
  * `libsubstrate` (`"libsubst"` @0x868 + `"rate"`)
* Loop `fgets(line, 512, fp)`, then `strstr(line, needle)` for each of the six
  strings in the order above. Any match → `fclose` → **return 1**.
* EOF → `fclose` → **return 0**.

No other checks (no ptrace, no port scan, no package scan, no exit/kill).
Java side: remove the whole class/methods; if a stub is needed for compilation,
`antiDebug()` should return `false` (not detected).

## 6. `YoloDetector.nativePreprocess(...)` → native letterbox / CHW float

Java declaration:
```java
public static native int nativePreprocess(
    ByteBuffer plane, int width, int height, int pixelStride, int rowStride,
    int offset, FloatBuffer out, int size);
```
Call sites (true argument order confirmed in `Hybrid.prepare`, jadx mangled
registers in `YoloDetector.detect`):
* `YoloDetector.detect`: `plane[0]` buffer from `android.media.Image`, `size=320`,
  output `YoloDetector.b` (FloatBuffer capacity 307,200 = 3·320·320).
* `Hybrid.prepare(image, floatBuffer, size)`: same, `size=320` (for BushDetector /
  segmentation helper buffer) or `size=256` (Hybrid model input buffer
  `Hybrid.d`, 196,608 = 3·256·256).

arm64-v8a (`0x1050..0x137f`) exact algorithm:

1. **Validation / return 0**
   * `if (width < 1 || height < 1 || size < 1) return 0;`
   * `src = GetDirectBufferAddress(plane)` (JNI table offset `0x730`, index 230)
     and `dst = GetDirectBufferAddress(out)`. If either is `NULL` → return 0
     (non-direct heap buffers are rejected; caller then uses its Java fallback).
   * `srcCap = GetDirectBufferCapacity(plane)`, `dstCap = GetDirectBufferCapacity(out)`
     (offset `0x738`, index 231).
   * `if (srcCap < 1 || dstCap < 3 * size * size) return 0;`
2. **Fill with gray**
   * Fills all `3 * size * size` floats with `0x3ee4e4e5` = `0.44705883f` = `114f/255f`
     (arm64 vector fill: `dup v1.4s, 0x3ee4e4e5`; x86_64 rodata `0x810`).
3. **Letterbox geometry**
   * `scale = fminnm((float) size / (float) width, (float) size / (float) height)`
     (arm64 FMA variant of `min`; Java `Math.min(size/width, size/height)` is
     identical for positive finite inputs).
   * `rw = max(1, (int)(width * scale + 0.5f))`  (arm64 uses `fmadd s1, width, scale, 0.5f`;
     x86_64 uses `mulss`+`addss`; Java `(int)(w*scale + 0.5f)` matches x86_64 and
     arm64 except theoretical 1-ULP boundary cases, and matches `Math.round` for
     normal positive values — note `Math.round(0.49999997f)` special-case differs).
   * `rh = max(1, (int)(height * scale + 0.5f))`
   * `padX = (size - rw) / 2`  (Java truncation semantics; arm64 emulates C
     truncation for negative diffs via `diff + (diff<0 ? 1 : 0) >> 1`)
   * `padY = (size - rh) / 2`
4. **Sample loop** (only the non-padded rectangle is touched; rest stays gray)
   * `invScale = 1.0f / scale` (computed once, `fdiv`).
   * `for y in [padY, min(padY + rh, size))`:
     * `sy = (int)(((y - padY) + 0.5f) * invScale)` (`fcvtzs` truncation toward 0);
       clamp: negative → 0, `>= height` → `height - 1`.
     * `rowBase = offset + sy * rowStride`
     * `for x in [padX, min(padX + rw, size))`:
       * `sx = (int)(((x - padX) + 0.5f) * invScale)`; negative → 0,
         `>= width` → `width - 1`.
       * `idx = rowBase + sx * pixelStride`
       * **bounds**: if `idx + 2 >= srcCap` → skip (leave gray).
       * else write three planar floats (CHW):
         * `out[y*size + x]             = (src[idx]     & 0xFF) * (1.0f/255.0f)`
         * `out[size*size + y*size + x] = (src[idx + 1] & 0xFF) * (1.0f/255.0f)`
         * `out[2*size*size + y*size + x] = (src[idx + 2] & 0xFF) * (1.0f/255.0f)`
       * `1.0f/255.0f` constant = `0x3b808081` (x86_64 rodata `0x8cc`, armv7 `0xe30`).
5. **Return 1** on success.

### 6.1 Pixel format / layout
* The sampler reads **3 consecutive bytes** at `offset + sy*rowStride + sx*pixelStride`
  and treats them as R, G, B in that order.
* Output layout is planar CHW, `[3][size][size]`, float32 in `[0,1]`, padded with
  `114/255f` (0.44705883f).
* The producer is `ImageReader` `Image.getPlanes()[0]`; with RGBA_8888
  (`pixelStride=4`, bytes 0/1/2 = R/G/B) this is RGB. With a YUV_420_888 Y-plane
  (`pixelStride=1`) the same code would read luma as 3 different channels — the
  app's capture format determines the semantics. The Java fallback in
  `YoloDetector.detect` and `Hybrid.prepare` does exactly the same 0/1/2 read.

### 6.2 Pure-Java equivalence
Yes — a pure-Java implementation can be **bit-identical** (see
`work/native/NativeShieldRemoved.java#letterboxPreprocess`):

* Use `out[...] = (byte & 0xFF) * (1.0f / 255.0f)` (constant-folded to
  `0x3b808081`). The original Java fallback divides by `255.0f` instead; division
  and multiplication by the rounded reciprocal differ by **1 ULP for 126 of the
  256 possible byte values** (e.g. byte 3: `0x3c40c0c2` vs `0x3c40c0c1`). That
  does not change detections materially, but multiplication is the exact match
  to native.
* Precompute `invScale = 1.0f / scale` and multiply (`((d + 0.5f) * invScale)`);
  the Java fallback divides by `scale` instead — again potentially 1 ULP
  different at source-pixel boundaries.
* Use `src.capacity()` (native `GetDirectBufferCapacity`) not `src.limit()` for
  the `idx + 2 >= cap` check (differs only when a direct buffer has
  `limit < capacity`; the `ImageReader` plane buffer normally has
  `position == 0` and `limit == capacity`).
* Fill gray `0.44705883f` over the whole `3*S*S` first, then only sample inside
  `[padX, padX+rw) × [padY, padY+rh)`.
* Native rejects non-direct buffers and returns 0 (the app then falls back to
  Java); a Java-only implementation can simply accept any `ByteBuffer`.
* The jadx fallback in `YoloDetector.detect` is otherwise the same algorithm and
  already produces the same boxes (same thresholds in the model output space);
  the native branch existed only to avoid Java loop overhead. `Hybrid.prepare`
  does not even bounds-check `byteBuffer.get(...)` in its fallback while native
  checks `idx+2 >= capacity`.

## 7. Java-side callers and removal plan

Grep across `jadx/sources` shows:

| API | Callers in app | Action |
|---|---|---|
| `NativeShield.decryptModel` | `YoloDetector.detect` line 280 (m1.bin only) | remove; load `models/main_yolo.onnx` directly |
| `YoloDetector.nativePreprocess` (static native on `YoloDetector`) | `YoloDetector.detect` (line 331, mangled), `Hybrid.prepare` (line 188) | remove `native` declaration; use Java letterbox helper (or original fallback) |
| `NativeShield.brand` / `NativeShield.salt` / `NativeShield.antiDebug` | none | drop; constants kept in `NativeShieldRemoved` for reference |
| `System.loadLibrary("voidshield")` | `YoloDetector` static block, `NativeShield.ensureLoaded` | delete |
| `vXBridge11.b` AES-GCM (v0/v1/v2) | `BushDetector.ensureLoaded`, `vX6` constructor | delete; load `models/bush.onnx`, `models/hybrid_v1.onnx`, `models/hybrid_v2.onnx` plain |
| `zQb.a` AES-GCM (data.bin) | `zQ5.e` | delete; load `models/segment.onnx` plain |

The `YoloDetector` static block in jadx also sets diagnostics: `i` (`"C"` /
`"JAVA(load:…)"` / `"JAVA(ret=…)"`) and `h` (native available flag). In clean
code drop `h`/`i` native tracking or set `i = "JAVA"`.

Clean replacement helper: `work/native/NativeShieldRemoved.java` (compiles with
plain `javac`; no Android/JNI imports beyond `java.nio`):
* `BRAND`, `SALT_HEX`, `SALT`, `MODEL_XOR_KEY`, `xorModel(byte[])`,
  `decryptModel(byte[])`, `brand()`, `salt()`, `antiDebug()` (returns `false`),
  `letterboxPreprocess(ByteBuffer, int, int, int, int, int, FloatBuffer, int)`.

Verified: `xorModel` on the original `assets/m1.bin` reproduces
`main_yolo.onnx` SHA-256 `bd9e4b81620f452a9e7b049772233fbf24495e2e1e7220fc91b95df9b7f86061`
and `BRAND.length() == 30`.
