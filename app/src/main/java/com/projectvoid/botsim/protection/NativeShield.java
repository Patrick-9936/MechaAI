package com.projectvoid.botsim.protection;

/**
 * Original JNI bridge to libvoidshield.so (reconstructed C source: jni/voidshield/voidshield.c).
 * Kept in full for the original protection layer; only called when
 * {@link ProtectionConfig#ENABLED} is true.
 */
public final class NativeShield {
    private static volatile boolean loaded;

    private NativeShield() {}

    public static boolean ensureLoaded() {
        if (loaded) return true;
        try {
            System.loadLibrary("voidshield");
            loaded = true;
        } catch (Throwable unused) {
            loaded = false;
        }
        return loaded;
    }

    public static boolean antiDebug() {
        if (!ensureLoaded()) return true;
        try {
            return nativeAntiDebug();
        } catch (Throwable unused) {
            return true;
        }
    }

    public static String brand() {
        if (!ensureLoaded()) return "real creator tg @mechabrawl_ai";
        try {
            String s = nativeBrand();
            return s != null ? s : "real creator tg @mechabrawl_ai";
        } catch (Throwable unused) {
            return "real creator tg @mechabrawl_ai";
        }
    }

    public static byte[] decryptModel(byte[] encrypted) {
        if (!ensureLoaded()) {
            throw new SecurityException("native lib not loaded");
        }
        byte[] out = nativeDecryptModel(encrypted);
        if (out == null || out.length == 0) {
            throw new SecurityException("model decrypt failed");
        }
        return out;
    }

    public static byte[] salt() {
        if (!ensureLoaded()) throw new SecurityException();
        byte[] s = nativeSalt();
        if (s == null || s.length != 16) throw new SecurityException();
        return s;
    }

    public static native boolean nativeAntiDebug();
    public static native String nativeBrand();
    public static native byte[] nativeDecryptModel(byte[] data);
    public static native byte[] nativeSalt();
}
