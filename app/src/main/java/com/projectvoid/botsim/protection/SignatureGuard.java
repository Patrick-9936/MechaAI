package com.projectvoid.botsim.protection;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.os.Build;

import java.security.MessageDigest;

/**
 * The two signature pins found in the original APK:
 *   - vXBridge11.a(Context): exactly one signer, SHA-256 == ORIGINAL_CERT_SHA256
 *   - Rm.b(ContextWrapper): package name matches, app is not debuggable (flags & 2 == 0),
 *     and some signer digest passes digest[i] ^ 90 == LEGACY_PIN_XOR90[i].
 */
public final class SignatureGuard {
    private SignatureGuard() {}

    public static boolean verifyPackageSignature(Context context) {
        try {
            PackageInfo info = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNATURES);
            Signature[] sigs = info.signatures;
            return ProtectionConfig.PACKAGE_NAME.equals(context.getPackageName())
                    && sigs != null
                    && sigs.length == 1
                    && MessageDigest.isEqual(sha256(sigs[0].toByteArray()),
                            hexToBytes(ProtectionConfig.ORIGINAL_CERT_SHA256));
        } catch (Throwable unused) {
            return false;
        }
    }

    public static boolean verifyLegacySignature(Context context) {
        try {
            if (!ProtectionConfig.PACKAGE_NAME.equals(context.getPackageName())) return false;
            int flags = context.getPackageManager()
                    .getApplicationInfo(context.getPackageName(), 0).flags;
            if ((flags & 2) != 0) return false; // FLAG_DEBUGGABLE
            Signature[] sigs = signers(context);
            if (sigs == null) return false;
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            for (Signature sig : sigs) {
                byte[] digest = md.digest(sig.toByteArray());
                if (digest.length != 32) continue;
                boolean ok = true;
                for (int i = 0; i < 32; i++) {
                    if (((byte) (digest[i] ^ 90)) != ProtectionConfig.LEGACY_PIN_XOR90[i]) {
                        ok = false;
                        break;
                    }
                }
                if (ok) return true;
            }
        } catch (Throwable unused) {
        }
        return false;
    }

    private static Signature[] signers(Context context) {
        PackageManager pm = context.getPackageManager();
        if (Build.VERSION.SDK_INT >= 28) {
            try {
                SigningInfo si = pm.getPackageInfo(context.getPackageName(),
                        PackageManager.GET_SIGNING_CERTIFICATES).signingInfo;
                if (si != null) {
                    Signature[] s = si.getApkContentsSigners();
                    if (s == null || s.length == 0) s = si.getSigningCertificateHistory();
                    if (s != null && s.length > 0) return s;
                }
            } catch (Throwable unused) {
            }
        }
        try {
            return pm.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNATURES).signatures;
        } catch (Throwable unused) {
            return null;
        }
    }

    private static byte[] sha256(byte[] data) throws Exception {
        return MessageDigest.getInstance("SHA-256").digest(data);
    }

    private static byte[] hexToBytes(String hex) {
        int n = hex.length() / 2;
        byte[] out = new byte[n];
        for (int i = 0; i < n; i++) {
            out[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }
}
