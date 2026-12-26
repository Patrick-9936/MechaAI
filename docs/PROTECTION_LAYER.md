# Original protection layer — full sources & how it was built

Everything that the original APK used for protection is reconstructed in this project.
Default build (`ProtectionConfig.ENABLED = false`) is clean and loads plain ONNX models,
so it compiles/runs with any signing key. The original layer can be switched on at build
time (see "Enable protection" below).

## 1. Native shield — `libvoidshield.so`

- Source: `jni/voidshield/voidshield.c` (+ `Android.mk`, `CMakeLists.txt`), full 1:1
  reconstruction of all 4 ABI builds.
- Java bridge: `app/src/main/java/com/projectvoid/botsim/protection/NativeShield.java`.
- Functions:
  - `nativeBrand()` → `"real creator tg @mechabrawl_ai"`
  - `nativeSalt()` → `95034dfe64d837aa11cb58268fbc70e9`
  - `nativeDecryptModel(byte[])` → drop first 4 bytes, XOR with `KeyA[i % 32] ^ KeyB[i % 32]`
    - Key A (rodata `0x8a0`): `1fa2773be8059c44d06229b15e8a13f67d0c9138c54f26ab88146ef32a9751c0`
    - Key B (rodata `0x8c0`): `454160f2aa8ef395fef621072d702697d433e0fa9dab2d3da5e30ae999171d15`
    - `KeyA ^ KeyB` = `5ae317c9428b6fd12e9408b673fa3561a93f71c258e40b962df7641ab3804cd5`
      (compiler-folded table at `0x880` used by the 32-byte SIMD loop; tail reads 0x8a0/0x8c0)
  - `nativeAntiDebug()` → `/proc/self/status` (`TracerPid:` != 0) and `/proc/self/maps`
    markers: `frida`, `gadget`, `gum-js-loop`, `linjector`, `xposed`, `libsubstrate`
  - `YoloDetector.nativePreprocess(...)` → letterbox RGBA→CHW float32, fill `114/255`,
    nearest-neighbour sampling, 3 planes R/G/B.
- Pure-Java equivalents (used when `ProtectionConfig.ENABLED`) live in `AntiDebug.java`
  and `AssetCrypto.java`; JNI is used first if the `.so` is packaged.

## 2. Signature checks

- `SignatureGuard.verifyPackageSignature(context)` — original `vXBridge11.a`:
  package must be `com.projectvoid.botsim`, exactly one signer, SHA-256 of signing
  certificate == `c26743a0dc0e403f81a80a6c66d4ef5b28bbed101c656a06d1caadf14c6f04ca`.
- `SignatureGuard.verifyLegacySignature(context)` — original `Rm.b`:
  package matches, `ApplicationInfo.flags & 2 == 0` (not debuggable), signer digest
  satisfies `(digest[i] ^ 90) == Rm.a[i]` (same target digest `c26743a0…`).
- Original call sites (restored as optional hooks in clean code):
  - `YoloDetector` constructor: `vXBridge11.a(context)` → `SecurityException("Invalid package signature")`.
  - `MainActivity.onCreate`: `Rm.b(this)` false → shows `"Integrity check failed"` and stops.
  - `BotAccessibilityService.onServiceConnected`: `Rm.b(this)` false → `disableSelf()`.

**Important:** both pins are tied to the original Mecha signing certificate. If you enable
protection with your own keystore, replace `ProtectionConfig.ORIGINAL_CERT_SHA256` and
`LEGACY_PIN_XOR90` (or keep the original APK signature) or the checks will fail by design.

## 3. Encrypted assets

| File | Plain model | Scheme | Key |
|---|---|---|---|
| `m1.bin` | `models/main_yolo.onnx` | 4-byte `deadbeef` + XOR `KeyA[i%32]^KeyB[i%32]` | Key A/B (`0x8a0`/`0x8c0`) |
| `v0.bin` | `models/bush.onnx` | AES-256-GCM, IV(12)+ct+tag(16), AAD `00` | `2c161f2607d62d0f7b9570fecf0ba74d5919a9091c47e01e3ab64fa1a27fe09a` (`vX9.a(0)`) |
| `v1.bin` | `models/hybrid_v1.onnx` | AES-256-GCM, AAD `01` | `25a7b4a49ed6cf1772dd3bf0d84363ae164ddfc86725bfdcd4f227710dee1e80` (`vX9.a(1)`) |
| `v2.bin` | `models/hybrid_v2.onnx` | AES-256-GCM, AAD `02` | `11c66e2b43be9726c5d4b3a1b6eaecfae26f2182a4e1fe7a0d11b2a28ed681a3` (`vX9.a(2)`) |
| `data.bin` | `models/segment.onnx` | AES-256-GCM, no AAD | `1993e430…3070e5` (`zQb`) |

Sources: `AssetCrypto.java`, `EncryptedAssetLoader.java`.
`tools/decrypt_assets.py` (decrypt original APK assets) and `tools/protect_assets.py`
(re-encrypt plain models into `assets/protected/`).

## 4. Enable protection

```sh
# 1) re-encrypt models into app/src/main/assets/protected/
python3 tools/protect_assets.py
# 2) flip ProtectionConfig.ENABLED to true (set in Java file)
sed -i 's/public static final boolean ENABLED = false;/public static final boolean ENABLED = true;/' \
  MechaAI/app/src/main/java/com/projectvoid/botsim/protection/ProtectionConfig.java
# 3) optional: build libvoidshield.so with NDK from jni/voidshield and copy to jniLibs/<abi>/
# 4) build (build.sh --protect also does steps 1+2 automatically when present)
```

Clean-build note: `ProtectionConfig.ENABLED` is `false` in the delivered tree, the
protection package still compiles and is fully present under `.../botsim/protection/`.
