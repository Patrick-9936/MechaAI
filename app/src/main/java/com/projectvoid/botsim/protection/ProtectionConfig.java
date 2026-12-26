package com.projectvoid.botsim.protection;

/**
 * Original build-time protection configuration for Mecha AI Free 2.8.4.
 *
 * Protection layer in the shipped APK:
 *   1. Package signature pin (SHA-256 of signing certificate, checked in two places:
 *      vXBridge11.a / SignatureGuard.verifyPackageSignature and Rm.b / verifyLegacySignature).
 *   2. Native anti-debug + brand/salt/model XOR in libvoidshield.so (jni/voidshield).
 *   3. AES-GCM encrypted ONNX assets v0.bin / v1.bin / v2.bin / data.bin and
 *      XOR-encrypted m1.bin (4-byte header + KeyA^KeyB).
 *
 * In this reconstructed project the flag is false by default so the project builds and
 * runs with any signing key and plain ONNX assets. Flip {@link #ENABLED} to true (or run
 * tools/protect_assets.py + build.sh --protect) to activate the original protection layer.
 */
public final class ProtectionConfig {
    private ProtectionConfig() {}

    /** Master switch for the original protection layer. */
    public static final boolean ENABLED = false;

    public static final String PACKAGE_NAME = "com.projectvoid.botsim";

    /** SHA-256 of the original Mecha signing certificate (hex), pinned by both checks. */
    public static final String ORIGINAL_CERT_SHA256 =
            "c26743a0dc0e403f81a80a6c66d4ef5b28bbed101c656a06d1caadf14c6f04ca";

    /** Original obfuscated pin from Rm.a: expected_digest[i] = digest[i] ^ 90. */
    public static final byte[] LEGACY_PIN_XOR90 = {
            -104, 61, 25, -6, -122, 84, 26, 101, -37, -14, 80, 54, 60, -114, -75, 1,
            114, -31, -73, 74, 70, 63, 48, 92, -117, -112, -9, -85, 22, 53, 94, -112
    };

    /** Encrypted asset names as shipped (under assets/ or assets/protected/ when staged). */
    public static final String ASSET_MAIN_ENCRYPTED = "m1.bin";     // 4-byte header + KeyA^KeyB XOR
    public static final String ASSET_BUSH_ENCRYPTED = "v0.bin";     // AES-GCM key index 0, AAD {0}
    public static final String ASSET_HYBRID1_ENCRYPTED = "v1.bin";  // AES-GCM key index 1, AAD {1}
    public static final String ASSET_HYBRID2_ENCRYPTED = "v2.bin";  // AES-GCM key index 2, AAD {2}
    public static final String ASSET_SEGMENT_ENCRYPTED = "data.bin"; // AES-GCM zQb key, no AAD

    /** Plain model paths used when protection is disabled. */
    public static final String ASSET_MAIN_PLAIN = "models/main_yolo.onnx";
    public static final String ASSET_BUSH_PLAIN = "models/bush.onnx";
    public static final String ASSET_HYBRID1_PLAIN = "models/hybrid_v1.onnx";
    public static final String ASSET_HYBRID2_PLAIN = "models/hybrid_v2.onnx";
    public static final String ASSET_SEGMENT_PLAIN = "models/segment.onnx";

    /** Directory staged by tools/protect_assets.py; checked first when protection is enabled. */
    public static final String PROTECTED_ASSET_DIR = "protected/";
}
