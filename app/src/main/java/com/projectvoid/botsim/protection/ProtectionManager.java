package com.projectvoid.botsim.protection;

import android.content.Context;

/**
 * Entry point for the original protection layer. Called from MainActivity /
 * BotAccessibilityService / YoloDetector when {@link ProtectionConfig#ENABLED} is true.
 * Matches original behavior:
 *   - signature checks (vXBridge11.a + Rm.b) -> SecurityException / integrity failure
 *   - anti-debug (libvoidshield.nativeAntiDebug)
 */
public final class ProtectionManager {
    private ProtectionManager() {}

    /** @return true if integrity is OK (or protection disabled), false if tampered. */
    public static boolean checkIntegrity(Context context) {
        if (!ProtectionConfig.ENABLED) return true;
        try {
            if (!SignatureGuard.verifyPackageSignature(context)) return false;
            if (!SignatureGuard.verifyLegacySignature(context)) return false;
            if (AntiDebug.isDebuggerDetected()) return false;
            return true;
        } catch (Throwable unused) {
            return false;
        }
    }

    public static void enforceOrThrow(Context context) {
        if (ProtectionConfig.ENABLED && !checkIntegrity(context)) {
            throw new SecurityException("Integrity check failed");
        }
    }
}
