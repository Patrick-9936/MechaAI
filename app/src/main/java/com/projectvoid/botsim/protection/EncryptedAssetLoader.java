package com.projectvoid.botsim.protection;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/**
 * Loads ONNX models either from plain assets/models/*.onnx (protection disabled)
 * or from original encrypted assets (protection enabled).
 */
public final class EncryptedAssetLoader {
    private EncryptedAssetLoader() {}

    public static byte[] readAsset(Context context, String name) throws Exception {
        try (InputStream in = context.getAssets().open(name)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return bos.toByteArray();
        }
    }

    public static byte[] loadMainModel(Context context) throws Exception {
        if (!ProtectionConfig.ENABLED) return readAsset(context, ProtectionConfig.ASSET_MAIN_PLAIN);
        byte[] enc = readProtectedOrRoot(context, ProtectionConfig.ASSET_MAIN_ENCRYPTED);
        if (NativeShield.ensureLoaded()) {
            try {
                return NativeShield.decryptModel(enc);
            } catch (Throwable ignored) {
            }
        }
        return AssetCrypto.decryptMainModelXor(enc);
    }

    public static byte[] loadBushModel(Context context) throws Exception {
        if (!ProtectionConfig.ENABLED) return readAsset(context, ProtectionConfig.ASSET_BUSH_PLAIN);
        return AssetCrypto.decryptAesGcm(
                readProtectedOrRoot(context, ProtectionConfig.ASSET_BUSH_ENCRYPTED), 0);
    }

    public static byte[] loadHybridV1(Context context) throws Exception {
        if (!ProtectionConfig.ENABLED) return readAsset(context, ProtectionConfig.ASSET_HYBRID1_PLAIN);
        return AssetCrypto.decryptAesGcm(
                readProtectedOrRoot(context, ProtectionConfig.ASSET_HYBRID1_ENCRYPTED), 1);
    }

    public static byte[] loadHybridV2(Context context) throws Exception {
        if (!ProtectionConfig.ENABLED) return readAsset(context, ProtectionConfig.ASSET_HYBRID2_PLAIN);
        return AssetCrypto.decryptAesGcm(
                readProtectedOrRoot(context, ProtectionConfig.ASSET_HYBRID2_ENCRYPTED), 2);
    }

    public static byte[] loadSegmentModel(Context context) throws Exception {
        if (!ProtectionConfig.ENABLED) return readAsset(context, ProtectionConfig.ASSET_SEGMENT_PLAIN);
        return AssetCrypto.decryptDataBin(
                readProtectedOrRoot(context, ProtectionConfig.ASSET_SEGMENT_ENCRYPTED));
    }

    private static byte[] readProtectedOrRoot(Context context, String encryptedName) throws Exception {
        try {
            return readAsset(context, ProtectionConfig.PROTECTED_ASSET_DIR + encryptedName);
        } catch (Exception ignored) {
            return readAsset(context, encryptedName);
        }
    }
}
