// libvoidshield.so — full reconstructed JNI source (arm64-v8a / armeabi-v7a / x86 / x86_64)
// Reversed from Mecha AI Free 2.8.4 (com.projectvoid.botsim), libvoidshield.so
// Exports:
//   Java_com_projectvoid_botsim_NativeShield_nativeBrand
//   Java_com_projectvoid_botsim_NativeShield_nativeSalt
//   Java_com_projectvoid_botsim_NativeShield_nativeDecryptModel
//   Java_com_projectvoid_botsim_NativeShield_nativeAntiDebug
//   Java_com_projectvoid_botsim_YoloDetector_nativePreprocess
//
// This is the ORIGINAL protection library source, kept for reference/reproducibility.
// The clean app does NOT load this library and does NOT call any of these functions:
//   - model decryption is gone (plain ONNX files in assets/models/)
//   - signature/anti-debug checks are removed
//   - YoloDetector uses its pure-Java preprocess path
//
// Build (NDK): see Android.mk / CMakeLists.txt in this directory.

#include <jni.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#define VOIDSHIELD_BRAND "real creator tg @mechabrawl_ai"

// 16-byte salt returned by nativeSalt() (rodata 0x870 in arm64 lib)
static const uint8_t kSalt[16] = {
    0x95, 0x03, 0x4d, 0xfe, 0x64, 0xd8, 0x37, 0xaa,
    0x11, 0xcb, 0x58, 0x26, 0x8f, 0xbc, 0x70, 0xe9
};

// Two 32-byte XOR keys stored in rodata: Key A at 0x8a0, Key B at 0x8c0.
// The compiler folded KeyA ^ KeyB into the 32-byte constant at 0x880 used by the
// optimised 32-byte loop; the tail loop XORs the two tables directly (0x8a0 ^ 0x8c0).
// Both forms are equivalent: KeyA[i] ^ KeyB[i] == 5ae317c9... (the 0x880 table).
static const uint8_t kKeyA[32] = {
    0x1f, 0xa2, 0x77, 0x3b, 0xe8, 0x05, 0x9c, 0x44,
    0xd0, 0x62, 0x29, 0xb1, 0x5e, 0x8a, 0x13, 0xf6,
    0x7d, 0x0c, 0x91, 0x38, 0xc5, 0x4f, 0x26, 0xab,
    0x88, 0x14, 0x6e, 0xf3, 0x2a, 0x97, 0x51, 0xc0
};
static const uint8_t kKeyB[32] = {
    0x45, 0x41, 0x60, 0xf2, 0xaa, 0x8e, 0xf3, 0x95,
    0xfe, 0xf6, 0x21, 0x07, 0x2d, 0x70, 0x26, 0x97,
    0xd4, 0x33, 0xe0, 0xfa, 0x9d, 0xab, 0x2d, 0x3d,
    0xa5, 0xe3, 0x0a, 0xe9, 0x99, 0x17, 0x1d, 0x15
};

// Background/letterbox fill used by nativePreprocess: 114/255 = 0.44705883f
static const float kFillValue = 0.44705883f;

JNIEXPORT jstring JNICALL
Java_com_projectvoid_botsim_NativeShield_nativeBrand(JNIEnv *env, jclass clazz) {
    (void)clazz;
    return (*env)->NewStringUTF(env, VOIDSHIELD_BRAND);
}

JNIEXPORT jbyteArray JNICALL
Java_com_projectvoid_botsim_NativeShield_nativeSalt(JNIEnv *env, jclass clazz) {
    (void)clazz;
    jbyteArray out = (*env)->NewByteArray(env, 16);
    if (out != NULL) {
        (*env)->SetByteArrayRegion(env, out, 0, 16, (const jbyte *)kSalt);
    }
    return out;
}

// Input format: [4-byte header][payload]; returns payload XOR kModelXorKey (rotating 32 bytes).
// Returns NULL if input is NULL or shorter than 5 bytes.
JNIEXPORT jbyteArray JNICALL
Java_com_projectvoid_botsim_NativeShield_nativeDecryptModel(JNIEnv *env, jclass clazz, jbyteArray input) {
    (void)clazz;
    if (input == NULL) return NULL;
    jsize len = (*env)->GetArrayLength(env, input);
    if (len < 5) return NULL;

    jbyte *src = (*env)->GetByteArrayElements(env, input, NULL);
    if (src == NULL) return NULL;

    jsize out_len = len - 4;
    uint8_t *tmp = (uint8_t *)malloc((size_t)out_len);
    if (tmp == NULL) {
        (*env)->ReleaseByteArrayElements(env, input, src, JNI_ABORT);
        return NULL;
    }
    for (jsize i = 0; i < out_len; i++) {
        tmp[i] = (uint8_t)src[i + 4] ^ kKeyA[i & 31] ^ kKeyB[i & 31];
    }
    jbyteArray out = (*env)->NewByteArray(env, out_len);
    if (out != NULL) {
        (*env)->SetByteArrayRegion(env, out, 0, out_len, (const jbyte *)tmp);
    }
    memset(tmp, 0, (size_t)out_len);
    free(tmp);
    (*env)->ReleaseByteArrayElements(env, input, src, JNI_ABORT);
    return out;
}

// Returns JNI_TRUE when a debugger/instrumentation footprint is found:
//   - /proc/self/status has "TracerPid:" with a non-zero value
//   - /proc/self/maps contains any of the marker strings below
// Otherwise returns JNI_FALSE.
JNIEXPORT jboolean JNICALL
Java_com_projectvoid_botsim_NativeShield_nativeAntiDebug(JNIEnv *env, jclass clazz) {
    (void)env;
    (void)clazz;
    FILE *f = fopen("/proc/self/status", "r");
    if (f != NULL) {
        char line[256];
        while (fgets(line, sizeof(line), f) != NULL) {
            if (strncmp(line, "TracerPid:", 10) == 0) {
                long pid = strtol(line + 10, NULL, 10);
                fclose(f);
                if (pid != 0) return JNI_TRUE;
                break;
            }
        }
        fclose(f);
    }
    f = fopen("/proc/self/maps", "r");
    if (f != NULL) {
        static const char *const markers[] = {
            "frida", "gadget", "gum-js-loop", "linjector", "xposed", "libsubstrate"
        };
        char line[512];
        while (fgets(line, sizeof(line), f) != NULL) {
            for (size_t i = 0; i < sizeof(markers) / sizeof(markers[0]); i++) {
                if (strstr(line, markers[i]) != NULL) {
                    fclose(f);
                    return JNI_TRUE;
                }
            }
        }
        fclose(f);
    }
    return JNI_FALSE;
}

// Letterbox RGBA -> CHW float32 preprocessor for YOLO (size = 320).
// Java signature:
//   public static native int nativePreprocess(
//       ByteBuffer buffer, int width, int height, int pixelStride,
//       int rowStride, int position, FloatBuffer out, int size);
// Returns 1 on success, 0 on bad arguments/capacity.
JNIEXPORT jint JNICALL
Java_com_projectvoid_botsim_YoloDetector_nativePreprocess(
    JNIEnv *env, jclass clazz, jobject buffer, jint width, jint height,
    jint pixel_stride, jint row_stride, jint offset,
    jobject out_buffer, jint size) {
    (void)clazz;
    if (size < 1 || width < 1 || height < 1) return 0;

    uint8_t *src = (uint8_t *)(*env)->GetDirectBufferAddress(env, buffer);
    float *dst = (float *)(*env)->GetDirectBufferAddress(env, out_buffer);
    if (src == NULL || dst == NULL) return 0;

    jlong src_cap = (*env)->GetDirectBufferCapacity(env, buffer);
    jlong dst_cap = (*env)->GetDirectBufferCapacity(env, out_buffer);
    if (src_cap < 1) return 0;
    if (dst_cap < (jlong)size * (jlong)size * 3) return 0;

    int s = (int)size;
    int plane_stride = s * s;
    int total = plane_stride * 3;

    // Fill all three planes with gray (114/255).
    for (int i = 0; i < total; i++) dst[i] = kFillValue;

    float scale = (float)s / (float)width;
    float sy = (float)s / (float)height;
    if (sy < scale) scale = sy;

    int new_w = (int)((float)width * scale + 0.5f);
    if (new_w < 1) new_w = 1;
    int new_h = (int)((float)height * scale + 0.5f);
    if (new_h < 1) new_h = 1;

    int pad_x = (s - new_w) / 2;
    int pad_y = (s - new_h) / 2;
    int x_end = pad_x + new_w;
    if (x_end > s) x_end = s;
    int y_end = pad_y + new_h;
    if (y_end > s) y_end = s;

    float inv_scale = 1.0f / scale;
    int max_x = width - 1;
    int max_y = height - 1;

    for (int y = pad_y; y < y_end; y++) {
        int src_y = (int)(inv_scale * ((float)(y - pad_y) + 0.5f));
        if (src_y < 0) src_y = 0;
        if (src_y >= height) src_y = max_y;

        int row_off = src_y * row_stride;
        float *row_r = dst + y * s + pad_x;
        float *row_g = row_r + plane_stride;
        float *row_b = row_g + plane_stride;

        for (int x = 0; x < (x_end - pad_x); x++) {
            int src_x = (int)(inv_scale * ((float)x + 0.5f));
            if (src_x < 0) src_x = 0;
            if (src_x >= width) src_x = max_x;

            int idx = offset + row_off + src_x * pixel_stride;
            if ((jlong)idx + 2 >= src_cap) continue;
            row_r[x] = (float)src[idx] / 255.0f;
            row_g[x] = (float)src[idx + 1] / 255.0f;
            row_b[x] = (float)src[idx + 2] / 255.0f;
        }
    }
    return 1;
}
