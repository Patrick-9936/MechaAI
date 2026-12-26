package com.projectvoid.botsim;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OnnxValue;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import android.content.Context;
import android.media.Image;
import com.projectvoid.botsim.protection.EncryptedAssetLoader;
import com.projectvoid.botsim.protection.ProtectionConfig;
import com.projectvoid.botsim.protection.ProtectionManager;
import com.projectvoid.botsim.protection.SignatureGuard;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;

/**
 * Main YOLO detector (320x320, classes Player/Teammate/Enemy/wall). First gives the
 * segmentation (SegmentDetector) and hybrid (HybridDetector) modules a chance to answer, then runs the main
 * ONNX model loaded from assets/models/main_yolo.onnx (or encrypted m1.bin when the
 * original protection layer is enabled: {@code ProtectionConfig.ENABLED}). Java preprocess only.
 */
public class YoloDetector implements AutoCloseable {
    public static final long[] f = {1, 3, 320, 320};
    public static final String[] g = {"Player", "Teammate", "Enemy", "wall"};
    /** Native preprocess flag: always false (Java path only). */
    public static final boolean h = false;
    public static volatile String i = "JAVA";
    public final Context a;
    public FloatBuffer b;
    public OrtEnvironment c;
    public OrtSession d;
    public String e;

    public YoloDetector(Context context) {
        if (ProtectionConfig.ENABLED) {
            // Original protection: vXBridge11.a(context) -> SecurityException("Invalid package signature")
            if (!SignatureGuard.verifyPackageSignature(context)) {
                throw new SecurityException("Invalid package signature");
            }
            if (!ProtectionManager.checkIntegrity(context)) {
                throw new SecurityException("Integrity check failed");
            }
        }
        this.b = ByteBuffer.allocateDirect(1228800).order(ByteOrder.nativeOrder()).asFloatBuffer();
        this.a = context.getApplicationContext();
    }

    public static float a(float value, float limit) {
        return Math.max(0.0f, Math.min(limit, value));
    }

    /** Decodes raw YOLO output buffer [1, 8, 2100] into detection boxes. */
    public static ArrayList b(FloatBuffer floatBuffer, Letterbox letterbox, int width, int height) {
        ArrayList out = new ArrayList();
        for (int col = 0; col < 2100; col++) {
            float score = floatBuffer.get(col + 8400);
            int cls = 0;
            for (int c = 1; c < 4; c++) {
                float s = floatBuffer.get(((c + 4) * 2100) + col);
                if (s > score) {
                    cls = c;
                    score = s;
                }
            }
            if (score < 0.35f) {
                continue;
            }
            float cx = floatBuffer.get(col);
            float cy = floatBuffer.get(col + 2100);
            float w = floatBuffer.get(col + 4200);
            float h = floatBuffer.get(col + 6300);
            float halfW = w * 0.5f;
            int padX = letterbox.b;
            float scale = letterbox.a;
            float maxX = width - 1;
            float x1 = a(((cx - halfW) - padX) / scale, maxX);
            float halfH = h * 0.5f;
            int padY = letterbox.c;
            float maxY = height - 1;
            float y1 = a(((cy - halfH) - padY) / scale, maxY);
            float x2 = a(((cx + halfW) - padX) / scale, maxX);
            float y2 = a(((cy + halfH) - padY) / scale, maxY);
            if (x2 > x1 && y2 > y1) {
                out.add(new Detection(cls, score, x1, y1, x2, y2));
            }
        }
        return out;
    }

    /** Decodes ONNX output tensor (either FloatBuffer or float[][][]) into detections. */
    public static ArrayList c(OnnxValue onnxValue, Letterbox letterbox, int width, int height) throws OrtException {
        if (onnxValue instanceof OnnxTensor) {
            try {
                FloatBuffer buffer = ((OnnxTensor) onnxValue).getFloatBuffer();
                if (buffer.capacity() == 16800) {
                    return b(buffer, letterbox, width, height);
                }
            } catch (Throwable unused) {
            }
        }
        Object value = onnxValue.getValue();
        if (!(value instanceof float[][][])) {
            throw new OrtException("e11");
        }
        float[][][] array = (float[][][]) value;
        if (array.length != 1 || array[0].length != 8 || array[0][0].length != 2100) {
            throw new IllegalArgumentException("e12");
        }
        ArrayList out = new ArrayList();
        float[][] rows = array[0];
        for (int col = 0; col < 2100; col++) {
            float score = rows[4][col];
            int cls = 0;
            for (int c = 1; c < 4; c++) {
                float s = rows[c + 4][col];
                if (s > score) {
                    cls = c;
                    score = s;
                }
            }
            if (score < 0.35f) {
                continue;
            }
            float cx = rows[0][col];
            float cy = rows[1][col];
            float w = rows[2][col];
            float h = rows[3][col];
            float halfW = w * 0.5f;
            int padX = letterbox.b;
            float scale = letterbox.a;
            float maxX = width - 1;
            float x1 = a(((cx - halfW) - padX) / scale, maxX);
            float halfH = h * 0.5f;
            int padY = letterbox.c;
            float maxY = height - 1;
            float y1 = a(((cy - halfH) - padY) / scale, maxY);
            float x2 = a(((cx + halfW) - padX) / scale, maxX);
            float y2 = a(((cy + halfH) - padY) / scale, maxY);
            if (x2 > x1 && y2 > y1) {
                out.add(new Detection(cls, score, x1, y1, x2, y2));
            }
        }
        return out;
    }

    /** Class-wise NMS sorted by confidence (IoU threshold 0.45, max 100 kept). */
    public static ArrayList e(ArrayList list) {
        list.sort(new Comparator() {
            @Override // java.util.Comparator
            public int compare(Object o1, Object o2) {
                return Double.compare(((Detection) o2).b, ((Detection) o1).b);
            }
        });
        ArrayList kept = new ArrayList();
        Iterator it = list.iterator();
        while (it.hasNext()) {
            Detection det = (Detection) it.next();
            Iterator kit = kept.iterator();
            boolean duplicate = false;
            while (kit.hasNext()) {
                Detection other = (Detection) kit.next();
                if (det.a != other.a) {
                    continue;
                }
                float maxX = Math.max(det.c, other.c);
                float maxY = Math.max(det.d, other.d);
                float minX = Math.min(det.e, other.e);
                float minY = Math.min(det.f, other.f);
                float inter = Math.max(0.0f, minY - maxY) * Math.max(0.0f, minX - maxX);
                float unionish = (Math.max(0.0f, other.f - other.d) * Math.max(0.0f, other.e - other.c))
                        + (Math.max(0.0f, det.f - det.d) * Math.max(0.0f, det.e - det.c)) - inter;
                float iou = unionish > 0.0f ? inter / unionish : 0.0f;
                if (iou > 0.45f) {
                    duplicate = true;
                    break;
                }
            }
            if (!duplicate) {
                kept.add(det);
                if (kept.size() >= 100) {
                    break;
                }
            }
        }
        return kept;
    }

    @Override // java.lang.AutoCloseable
    public final synchronized void close() {
        SegmentDetector.h(this);
        HybridDetector.release(this);
        synchronized (this) {
            OrtSession session = this.d;
            if (session != null) {
                try {
                    session.close();
                } catch (RuntimeException unused) {
                }
                this.d = null;
            }
        }
    }

    private void ensureSession() {
        synchronized (this) {
            if (this.d != null) {
                return;
            }
            BotState.d("ЗАГРУЗКА МОДЕЛИ");
            byte[] model;
            try {
                model = f();
            } catch (IOException ex) {
                throw new RuntimeException(ex);
            }
            BotState.d("ЗАПУСК ONNX RUNTIME");
            this.c = OrtEnvironment.getEnvironment();
            OrtSession.SessionOptions options = new OrtSession.SessionOptions();
            try {
                options.setIntraOpNumThreads(Math.min(4, Runtime.getRuntime().availableProcessors()));
                options.addConfigEntry("session.intra_op.allow_spinning", "0");
                options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
                BotState.d("ОПТИМИЗАЦИЯ ГРАФА CPU");
                this.d = this.c.createSession(model, options);
                options.close();
                BotState.d("СЕССИЯ ONNX ГОТОВА");
                this.e = this.d.getInputNames().iterator().next();
            } catch (Throwable th) {
                try {
                    options.close();
                    throw th;
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                    throw new RuntimeException(th);
                }
            }
        }
    }

    private void putGray(int index) {
        this.b.put(index, 0.44705883f);
        this.b.put(102400 + index, 0.44705883f);
        this.b.put(204800 + index, 0.44705883f);
    }

    /** Detects objects on one camera frame (segmentation -> hybrid -> main YOLO). */
    public DetectionFrame d(Image image) {
        DetectionFrame seg = SegmentDetector.e(this, image);
        if (seg != null) {
            return seg;
        }
        DetectionFrame hybrid = HybridDetector.detect(this, image);
        if (hybrid != null) {
            return hybrid;
        }
        ensureSession();
        BotState.d("ПОДГОТОВКА 320×320");
        long preprocessStart = System.nanoTime();
        int width = image.getWidth();
        int height = image.getHeight();
        float scale = Math.min(320.0f / width, 320.0f / height);
        int scaledW = Math.max(1, Math.round(width * scale));
        int scaledH = Math.max(1, Math.round(height * scale));
        int padX = (320 - scaledW) / 2;
        int padY = (320 - scaledH) / 2;
        Image.Plane plane = image.getPlanes()[0];
        ByteBuffer buffer = plane.getBuffer();
        int bufferPos = buffer.position();
        int pixelStride = plane.getPixelStride();
        int rowStride = plane.getRowStride();
        for (int y = 0; y < 320; y++) {
            boolean insideY = y >= padY && y < padY + scaledH;
            int srcY = insideY ? Math.max(0, Math.min(height - 1, (int) (((y - padY) + 0.5f) / scale))) : 0;
            int rowBase = (srcY * rowStride) + bufferPos;
            for (int x = 0; x < 320; x++) {
                int idx = (y * 320) + x;
                if (!insideY || x < padX || x >= padX + scaledW) {
                    putGray(idx);
                } else {
                    int srcX = Math.max(0, Math.min(width - 1, (int) (((x - padX) + 0.5f) / scale)));
                    int offset = (srcX * pixelStride) + rowBase;
                    if (offset + 2 >= buffer.limit()) {
                        putGray(idx);
                    } else {
                        this.b.put(idx, (buffer.get(offset) & 255) / 255.0f);
                        this.b.put(102400 + idx, (buffer.get(offset + 1) & 255) / 255.0f);
                        this.b.put(204800 + idx, (buffer.get(offset + 2) & 255) / 255.0f);
                    }
                }
            }
        }
        Letterbox letterbox = new Letterbox(scale, padX, padY);
        BotState.h = (System.nanoTime() - preprocessStart) / 1000000.0f;
        BotState.d("ПЕРВЫЙ ИНФЕРЕНС CPU");
        long runStart = System.nanoTime();
        this.b.rewind();
        OnnxTensor input = null;
        OrtSession.Result result = null;
        try {
            input = OnnxTensor.createTensor(this.c, this.b, f);
            HashMap map = new HashMap();
            map.put(this.e, input);
            result = this.d.run(map);
            float runMs = (System.nanoTime() - runStart) / 1000000.0f;
            long nmsStart = System.nanoTime();
            ArrayList detections = e(c(result.get(0), letterbox, image.getWidth(), image.getHeight()));
            BotState.i = (System.nanoTime() - nmsStart) / 1000000.0f;
            return new DetectionFrame(detections, runMs);
        } catch (OrtException ex) {
            throw new RuntimeException(ex);
        } finally {
            if (result != null) {
                try {
                    result.close();
                } catch (Throwable ignored) {
                }
            }
            if (input != null) {
                try {
                    input.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** Reads the plain ONNX model from assets/models/main_yolo.onnx (or protected m1.bin if protection is enabled). */
    public byte[] f() throws IOException {
        if (ProtectionConfig.ENABLED) {
            try {
                return EncryptedAssetLoader.loadMainModel(this.a);
            } catch (IOException io) {
                throw io;
            } catch (Exception ex) {
                throw new IOException(ex);
            }
        }
        InputStream in = this.a.getAssets().open("models/main_yolo.onnx");
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try {
                byte[] chunk = new byte[65536];
                int read;
                while ((read = in.read(chunk)) > 0) {
                    out.write(chunk, 0, read);
                }
                return out.toByteArray();
            } finally {
                out.close();
            }
        } finally {
            in.close();
        }
    }
}
