package com.projectvoid.botsim;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

/**
 * Clean Java replacement for {@code NativeShield} / {@code YoloDetector.nativePreprocess}.
 *
 * <p>Reverse-engineered from {@code libvoidshield.so} (all 4 ABIs — arm64-v8a,
 * armeabi-v7a, x86, x86_64). The original library exported only 5 JNI functions
 * and had no JNI_OnLoad / RegisterNatives / constructors. In the cleaned app
 * {@code libvoidshield.so} is deleted, models are stored already decrypted under
 * {@code assets/models/*.onnx}, and everything below is plain Java.</p>
 *
 * <p>What was dropped:
 * <ul>
 *   <li>{@code nativeAntiDebug()} — /proc/self/status TracerPid check and
 *       /proc/self/maps substring scan ("frida", "gadget", "linjector",
 *       "gum-js-loop", "xposed", "libsubstrate"). It was dead code (no callers).
 *       {@link #antiDebug()} now always returns {@code false}.</li>
 *   <li>{@code nativeBrand()} — returned the 30-char string
 *       "real creator tg @mechabrawl_ai" (assembled on the stack from rodata
 *       fragments). Kept here only as {@link #BRAND} for credit displays; the
 *       app itself hardcodes the same credit in its UI strings.</li>
 *   <li>{@code nativeSalt()} — 16-byte constant, unused by any app code.</li>
 *   <li>{@code System.loadLibrary("voidshield")} and the {@code YoloDetector.h}
 *       native branch — the Java-only preprocess below is equivalent (and can be
 *       made bit-exact, see {@link #letterboxPreprocess}).</li>
 * </ul>
 *
 * <p>Integration: copy this file as {@code NativeShield.java} (rename the class
 * to {@code NativeShield}) if keeping existing call sites, or call
 * {@link #letterboxPreprocess} directly from {@code YoloDetector} / {@code Hybrid}.
 * The clean asset loaders should read {@code models/main_yolo.onnx},
 * {@code models/bush.onnx}, {@code models/hybrid_v1.onnx},
 * {@code models/hybrid_v2.onnx}, {@code models/segment.onnx} with no decryption.</p>
 */
public final class NativeShieldRemoved {

    private NativeShieldRemoved() {
    }

    /** Exact string returned by nativeBrand() in libvoidshield.so. */
    public static final String BRAND = "real creator tg @mechabrawl_ai";

    /** Hex form of nativeSalt() (libvoidshield.so .rodata @ 0x870 on arm64-v8a). */
    public static final String SALT_HEX = "95034dfe64d837aa11cb58268fbc70e9";

    /** Exact 16-byte value returned by nativeSalt(). */
    public static final byte[] SALT = {
            (byte) 0x95, 0x03, 0x4d, (byte) 0xfe,
            0x64, (byte) 0xd8, 0x37, (byte) 0xaa,
            0x11, (byte) 0xcb, 0x58, 0x26,
            (byte) 0x8f, (byte) 0xbc, 0x70, (byte) 0xe9
    };

    /**
     * 32-byte XOR key used by nativeDecryptModel for assets/m1.bin
     * (stored literally at .rodata 0x880 on arm64-v8a and 0x830 on x86_64;
     * on arm64 it is also obfuscated as rodata[0x8a0..0x8bf] XOR rodata[0x8c0..0x8df]).
     */
    public static final byte[] MODEL_XOR_KEY = {
            (byte) 0x5a, (byte) 0xe3, 0x17, (byte) 0xc9,
            0x42, (byte) 0x8b, 0x6f, (byte) 0xd1,
            0x2e, (byte) 0x94, 0x08, (byte) 0xb6,
            0x73, (byte) 0xfa, 0x35, 0x61,
            (byte) 0xa9, 0x3f, 0x71, (byte) 0xc2,
            0x58, (byte) 0xe4, 0x0b, (byte) 0x96,
            0x2d, (byte) 0xf7, 0x64, 0x1a,
            (byte) 0xb3, (byte) 0x80, 0x4c, (byte) 0xd5
    };

    /** Length of the discarded m1.bin header ("de ad be ef"). */
    public static final int MODEL_HEADER_LEN = 4;

    /**
     * Credit string (nativeBrand). No JNI involved.
     */
    public static String brand() {
        return BRAND;
    }

    /**
     * Unused salt constant (nativeSalt). Returns a defensive copy.
     */
    public static byte[] salt() {
        return SALT.clone();
    }

    /**
     * Anti-debug check was removed. Native returned true when a tracer / Frida /
     * Xposed / Substrate artefact was detected; this stub always reports clean.
     */
    public static boolean antiDebug() {
        return false;
    }

    /**
     * Exact Java port of {@code nativeDecryptModel(byte[])}:
     * returns null when {@code encrypted == null} or {@code encrypted.length < 5};
     * otherwise skips the first 4 bytes ("deadbeef") and XORs the rest with
     * {@link #MODEL_XOR_KEY}, repeating the key every 32 bytes.
     *
     * <p>Only needed if the app keeps the encrypted assets/m1.bin. The cleaned
     * project loads assets/models/main_yolo.onnx directly and does not call this.</p>
     */
    public static byte[] xorModel(byte[] encrypted) {
        if (encrypted == null || encrypted.length < MODEL_HEADER_LEN + 1) {
            return null;
        }
        int outLen = encrypted.length - MODEL_HEADER_LEN;
        byte[] out = new byte[outLen];
        byte[] key = MODEL_XOR_KEY;
        for (int i = 0; i < outLen; i++) {
            out[i] = (byte) (encrypted[i + MODEL_HEADER_LEN] ^ key[i & 31]);
        }
        return out;
    }

    /** Alias matching the old {@code NativeShield.decryptModel(byte[])} call site. */
    public static byte[] decryptModel(byte[] encrypted) {
        byte[] out = xorModel(encrypted);
        if (out == null) {
            throw new SecurityException("model decrypt failed");
        }
        return out;
    }

    /**
     * Pure-Java replacement for {@code YoloDetector.nativePreprocess(...)},
     * bit-exact with the native implementation for finite positive dimensions.
     *
     * <p>Native semantics (arm64-v8a verified):</p>
     * <ul>
     *   <li>Returns false if src/dst is null, width/height/size &lt; 1, either
     *       buffer is not direct, or dst capacity &lt; 3*size*size.</li>
     *   <li>Fills the whole destination with 114/255f (0x3ee4e4e5).</li>
     *   <li>scale = min(size/width, size/height); rw = max(1, (int)(width*scale + 0.5f));
     *       rh = max(1, (int)(height*scale + 0.5f)); padX = (size-rw)/2; padY = (size-rh)/2.</li>
     *   <li>For y in [padY, min(size, padY+rh)), x in [padX, min(size, padX+rw)):
     *       sx = clamp((int)(((x-padX)+0.5f) * (1.0f/scale)), 0, width-1);
     *       sy = clamp((int)(((y-padY)+0.5f) * (1.0f/scale)), 0, height-1);
     *       idx = offset + sy*rowStride + sx*pixelStride;
     *       if (idx + 2 &gt;= src.capacity()) leave gray;
     *       else dst[y*size + x] = (src[idx]   &amp; 255) * (1.0f/255.0f);
     *            dst[size*size + y*size + x] = (src[idx+1] &amp; 255) * (1.0f/255.0f);
     *            dst[2*size*size + y*size + x] = (src[idx+2] &amp; 255) * (1.0f/255.0f);</li>
     *   <li>RGB planar CHW layout [C][H][W]; 3 consecutive bytes per pixel
     *       (RGBA_8888 plane: pixelStride=4, bytes 0,1,2 = R,G,B).</li>
     *   <li>Returns true.</li>
     * </ul>
     *
     * <p>Bit-exactness notes vs the old Java fallback:
     * the native code multiplies by the float constant 1.0f/255.0f (0x3b808081),
     * whereas the jadx fallback divides by 255.0f — those differ by 1 ULP for
     * 126 of the 256 byte values. It also precomputes invScale = 1.0f/scale and
     * multiplies instead of dividing by scale. This method uses the native order
     * (multiply by inv255 and invScale) so the floats are identical.</p>
     *
     * <p>This helper accepts heap buffers too (a pure-Java bonus); if a
     * {@code null}/short buffer is passed it returns false like the native code.</p>
     */
    public static boolean letterboxPreprocess(ByteBuffer src, int width, int height,
                                              int pixelStride, int rowStride, int offset,
                                              FloatBuffer dst, int size) {
        if (src == null || dst == null || width < 1 || height < 1 || size < 1) {
            return false;
        }
        int plane = size * size;
        int total = plane * 3;
        if (dst.capacity() < total) {
            return false;
        }
        float gray = 0.44705883f; // 114/255f == 0x3ee4e4e5
        for (int i = 0; i < total; i++) {
            dst.put(i, gray);
        }
        float scale = Math.min((float) size / (float) width, (float) size / (float) height);
        int rw = Math.max(1, (int) (width * scale + 0.5f));
        int rh = Math.max(1, (int) (height * scale + 0.5f));
        int padX = (size - rw) / 2;
        int padY = (size - rh) / 2;
        float invScale = 1.0f / scale;
        float inv255 = 1.0f / 255.0f;
        int capacity = src.capacity();
        int yEnd = Math.min(size, padY + rh);
        int xEnd = Math.min(size, padX + rw);
        for (int y = (padY < 0 ? 0 : padY); y < yEnd; y++) {
            int sy = (int) (((y - padY) + 0.5f) * invScale);
            if (sy < 0) {
                sy = 0;
            } else if (sy >= height) {
                sy = height - 1;
            }
            int rowBase = offset + sy * rowStride;
            int dstRow = y * size;
            for (int x = (padX < 0 ? 0 : padX); x < xEnd; x++) {
                int sx = (int) (((x - padX) + 0.5f) * invScale);
                if (sx < 0) {
                    sx = 0;
                } else if (sx >= width) {
                    sx = width - 1;
                }
                int idx = rowBase + sx * pixelStride;
                if (idx + 2 >= capacity) {
                    continue;
                }
                int outIdx = dstRow + x;
                dst.put(outIdx, (src.get(idx) & 255) * inv255);
                dst.put(outIdx + plane, (src.get(idx + 1) & 255) * inv255);
                dst.put(outIdx + 2 * plane, (src.get(idx + 2) & 255) * inv255);
            }
        }
        return true;
    }
}
