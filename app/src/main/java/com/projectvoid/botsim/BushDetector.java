package com.projectvoid.botsim;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OnnxValue;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;
import android.content.Context;
import android.content.res.AssetManager;
import android.util.Log;
import com.projectvoid.botsim.protection.EncryptedAssetLoader;
import com.projectvoid.botsim.protection.ProtectionConfig;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;

/**
 * Small YOLO-style bush detector (320x320, 5 channels, 2100 anchors).
 * Model: assets/models/bush.onnx
 */
public final class BushDetector {
    private static final int ANCHORS = 2100;
    private static final int CH = 5;
    private static final float CONF = 0.45f;
    private static final int INPUT = 320;
    private static final float IOU = 0.45f;
    private static final long[] SHAPE = {1, 3, 320, 320};
    private static final String MODEL_ASSET = "models/bush.onnx";
    public static volatile String lastError = null;

    private final Object context;
    private OrtEnvironment environment;
    private String inputName;
    private OrtSession session;

    public List detect(FloatBuffer floatBuffer, int i, int i2) {
        List listRaw = raw(floatBuffer, i, i2);
        if (BotState.m) {
            OverlayTracker.c(listRaw, i, i2);
        }
        return listRaw;
    }

    public BushDetector(Object obj) {
        this.context = obj;
    }

    private synchronized void ensureLoaded() throws Exception {
        AssetManager assets;
        if (this.session != null) {
            return;
        }
        Object obj = this.context;
        if (obj == null) {
            throw new Exception("no-context");
        }
        if (obj instanceof Context) {
            assets = ((Context) obj).getAssets();
        } else {
            assets = (AssetManager) obj.getClass().getMethod("getAssets", null).invoke(this.context, null);
        }
        byte[] model;
        if (ProtectionConfig.ENABLED && obj instanceof Context) {
            model = EncryptedAssetLoader.loadBushModel((Context) obj);
        } else {
            model = readAsset(assets, MODEL_ASSET);
        }
        if (model == null || model.length == 0) {
            throw new Exception("model-empty");
        }
        this.environment = OrtEnvironment.getEnvironment();
        OrtSession.SessionOptions sessionOptions = new OrtSession.SessionOptions();
        try {
            sessionOptions.setIntraOpNumThreads(Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors())));
            sessionOptions.addConfigEntry("session.intra_op.allow_spinning", "0");
            sessionOptions.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
            OrtSession ortSession = this.environment.createSession(model, sessionOptions);
            this.session = ortSession;
            this.inputName = ortSession.getInputNames().iterator().next();
            Log.i("BUSH", "m3 loaded session, input=" + this.inputName + " bytes=" + model.length);
        } finally {
            sessionOptions.close();
        }
    }

    private byte[] readAsset(AssetManager assetManager, String str) throws Exception {
        try (InputStream inputStream = assetManager.open(str);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[65536];
            int n;
            while ((n = inputStream.read(buffer)) > 0) {
                out.write(buffer, 0, n);
            }
            return out.toByteArray();
        }
    }

    public List raw(FloatBuffer floatBuffer, int i, int i2) {
        try {
            ensureLoaded();
            Letterbox letterbox = letterbox(i, i2);
            floatBuffer.rewind();
            OnnxTensor inputTensor = OnnxTensor.createTensor(this.environment, floatBuffer, SHAPE);
            try {
                HashMap<String, OnnxTensor> inputs = new HashMap<>();
                inputs.put(this.inputName, inputTensor);
                OrtSession.Result result = this.session.run(inputs);
                FloatBuffer flatOutput = null;
                float[][][] arrayOutput = null;
                try {
                    OnnxValue value = result.get(0);
                    try {
                        if (value instanceof OnnxTensor) {
                            flatOutput = ((OnnxTensor) value).getFloatBuffer();
                        }
                    } catch (Throwable unused) {
                    }
                    if (flatOutput == null || flatOutput.capacity() < 10500) {
                        Object raw = result.get(0).getValue();
                        if (!(raw instanceof float[][][])) {
                            throw new Exception("bad-output");
                        }
                        arrayOutput = (float[][][]) raw;
                        flatOutput = null;
                    }
                } finally {
                    if (result != null) {
                        result.close();
                    }
                }
                ArrayList<float[]> detections = new ArrayList<>();
                if (flatOutput != null && flatOutput.capacity() >= 10500) {
                    decodeFlat(flatOutput, letterbox, i, i2, detections);
                } else {
                    boolean ok = false;
                    if (arrayOutput != null && arrayOutput.length == 1) {
                        float[][] fArr = arrayOutput[0];
                        if (fArr.length == CH && fArr[0].length == ANCHORS) {
                            decodeArray(fArr, letterbox, i, i2, detections);
                            ok = true;
                        }
                    }
                    if (!ok) {
                        throw new Exception("shape-mismatch");
                    }
                }
                lastError = null;
                return nms(detections);
            } finally {
                if (inputTensor != null) {
                    inputTensor.close();
                }
            }
        } catch (Throwable th) {
            lastError = th.getClass().getSimpleName() + ":" + th.getMessage();
            Log.e("BUSH", "detect err=" + lastError, th);
            return new ArrayList();
        }
    }

    private static Letterbox letterbox(int i, int i2) {
        float f = i;
        float f2 = i2;
        float fMin = Math.min(320.0f / f, 320.0f / f2);
        return new Letterbox(fMin, (320 - Math.max(1, Math.round(f * fMin))) / 2, (320 - Math.max(1, Math.round(f2 * fMin))) / 2);
    }

    private static void decodeFlat(FloatBuffer floatBuffer, Letterbox letterbox, int i, int i2, List<float[]> list) {
        for (int i3 = 0; i3 < ANCHORS; i3++) {
            float f = floatBuffer.get(i3 + 8400);
            if (f >= CONF) {
                addBox(list, f, floatBuffer.get(i3), floatBuffer.get(i3 + ANCHORS), floatBuffer.get(i3 + 4200), floatBuffer.get(i3 + 6300), letterbox, i, i2);
            }
        }
    }

    private static void decodeArray(float[][] fArr, Letterbox letterbox, int i, int i2, List<float[]> list) {
        for (int i3 = 0; i3 < ANCHORS; i3++) {
            float f = fArr[4][i3];
            if (f >= CONF) {
                addBox(list, f, fArr[0][i3], fArr[1][i3], fArr[2][i3], fArr[3][i3], letterbox, i, i2);
            }
        }
    }

    private static void addBox(List<float[]> list, float f, float f2, float f3, float f4, float f5, Letterbox letterbox, int i, int i2) {
        float halfW = f4 * 0.5f;
        float x1 = ((f2 - halfW) - letterbox.padX) / letterbox.scale;
        float halfH = f5 * 0.5f;
        float y1 = ((f3 - halfH) - letterbox.padY) / letterbox.scale;
        float x2 = ((f2 + halfW) - letterbox.padX) / letterbox.scale;
        float y2 = ((f3 + halfH) - letterbox.padY) / letterbox.scale;
        float maxX = i - 1;
        float clampX1 = clamp(x1, 0.0f, maxX);
        float clampX2 = clamp(x2, 0.0f, maxX);
        float maxY = i2 - 1;
        float clampY1 = clamp(y1, 0.0f, maxY);
        float clampY2 = clamp(y2, 0.0f, maxY);
        if (clampX2 <= clampX1 || clampY2 <= clampY1) {
            return;
        }
        list.add(new float[]{clampX1, clampY1, clampX2, clampY2, f});
    }

    private static List<float[]> nms(List<float[]> list) {
        Collections.sort(list, new Comparator<float[]>() {
            @Override
            public int compare(float[] a, float[] b) {
                return Float.compare(b[4], a[4]);
            }
        });
        ArrayList<float[]> kept = new ArrayList<>();
        for (float[] box : list) {
            if (kept.size() >= 100) {
                break;
            }
            boolean overlaps = false;
            for (float[] other : kept) {
                if (iou(box, other) > IOU) {
                    overlaps = true;
                    break;
                }
            }
            if (!overlaps) {
                kept.add(box);
            }
        }
        return kept;
    }

    private static float iou(float[] a, float[] b) {
        float interX = Math.max(a[0], b[0]);
        float interY = Math.max(a[1], b[1]);
        float inter = Math.max(0.0f, Math.min(a[2], b[2]) - interX) * Math.max(0.0f, Math.min(a[3], b[3]) - interY);
        float union = (((a[2] - a[0]) * (a[3] - a[1])) + ((b[2] - b[0]) * (b[3] - b[1]))) - inter;
        if (union <= 0.0f) {
            return 0.0f;
        }
        return inter / union;
    }

    private static int clamp(int i, int i2, int i3) {
        return Math.max(i2, Math.min(i3, i));
    }

    private static float clamp(float f, float f2, float f3) {
        return Math.max(f2, Math.min(f3, f));
    }

    private static final class Letterbox {
        final int padX;
        final int padY;
        final float scale;

        Letterbox(float f, int i, int i2) {
            this.scale = f;
            this.padX = i;
            this.padY = i2;
        }
    }
}
