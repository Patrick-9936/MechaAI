package com.projectvoid.botsim;

import android.media.Image;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * HybridDetector detector (was HybridDetector): two small YOLO-like models (160x256) used when
 * the main/segment detectors return nothing; also provides the shared
 * letterbox preprocessor for the segmentation pipeline.
 */
public final class HybridDetector {
    static final int WIDTH = 256;
    static final int HEIGHT = 160;
    static final int ANCHORS = 840;
    static final float CONF = 0.35f;
    static final FloatBuffer inputBuffer = b(196608);
    static final FloatBuffer cropBuffer = b(122880);
    static final FloatBuffer fallbackInput = b(307200);
    static boolean disabled;
    static HybridModel mainModel;
    static HybridModel secondModel;
    static HybridModel selectedModel;
    static int rounds;
    static YoloDetector owner;

    static final Comparator<Detection> BY_CONF_DESC = new Comparator<Detection>() {
        @Override
        public int compare(Detection a, Detection b) {
            return Float.compare(b.b, a.b);
        }
    };

    static FloatBuffer b(int i2) {
        return ByteBuffer.allocateDirect(i2 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
    }

    static ArrayList c(FloatBuffer floatBuffer, int i2, int i3) {
        ArrayList<Detection> raw = new ArrayList<>();
        ArrayList<Detection> kept = new ArrayList<>();
        float f2 = i2 / 256.0f;
        int pad = ((256 - Math.round(i3 / f2)) / 2) - 48;
        for (int i4 = 0; i4 < ANCHORS; i4++) {
            float bestConf = CONF;
            int bestClass = -1;
            for (int i6 = 0; i6 < 4; i6++) {
                float conf = floatBuffer.get(((i6 + 4) * ANCHORS) + i4);
                if (conf > bestConf) {
                    bestClass = i6;
                    bestConf = conf;
                }
            }
            if (bestClass >= 0) {
                float cx = floatBuffer.get(i4) * f2;
                float cy = (floatBuffer.get(i4 + ANCHORS) - pad) * f2;
                float halfW = floatBuffer.get(i4 + 1680) * f2 * 0.5f;
                float halfH = floatBuffer.get(i4 + 2520) * f2 * 0.5f;
                float x1 = Math.max(0.0f, cx - halfW);
                float y1 = Math.max(0.0f, cy - halfH);
                float x2 = Math.min(i2 - 1, cx + halfW);
                float y2 = Math.min(i3 - 1, cy + halfH);
                if (x2 > x1 && y2 > y1) {
                    raw.add(new Detection(bestClass, bestConf, x1, y1, x2, y2));
                }
            }
        }
        raw.sort(BY_CONF_DESC);
        for (Detection box : raw) {
            if (kept.size() >= 100) {
                break;
            }
            boolean suppressed = false;
            for (Detection other : kept) {
                if (box.a == other.a) {
                    float inter = Math.max(0.0f, Math.min(box.e, other.e) - Math.max(box.c, other.c)) * Math.max(0.0f, Math.min(box.f, other.f) - Math.max(box.d, other.d));
                    float union = (((box.e - box.c) * (box.f - box.d)) + ((other.e - other.c) * (other.f - other.d))) - inter;
                    if (inter > union * 0.45f) {
                        suppressed = true;
                        break;
                    }
                }
            }
            if (!suppressed) {
                kept.add(box);
            }
        }
        return kept;
    }

    static FloatBuffer d(YoloDetector yoloDetector, Image image) {
        FloatBuffer floatBuffer = yoloDetector.b;
        if (floatBuffer.capacity() != 307200) {
            floatBuffer = fallbackInput;
        }
        if ((yoloDetector == owner && !disabled) || floatBuffer != yoloDetector.b) {
            prepare(image, floatBuffer, 320);
        }
        return floatBuffer;
    }

    public static synchronized DetectionFrame detect(YoloDetector yoloDetector, Image image) {
        DetectionFrame result;
        HybridModel model;
        try {
            YoloDetector previousOwner = owner;
            if (yoloDetector != previousOwner) {
                release(previousOwner);
                owner = yoloDetector;
            }
            if (disabled || image.getWidth() * HEIGHT < image.getHeight() * WIDTH) {
                return null;
            }
            try {
                prepare(image, inputBuffer, 320);
                cropBuffer.clear();
                for (int i2 = 0; i2 < 3; i2++) {
                    int base = 65536 * i2;
                    FloatBuffer buf = inputBuffer;
                    buf.limit(base + 53248);
                    buf.position(base + 12288);
                    cropBuffer.put(buf);
                }
                cropBuffer.rewind();
                if (mainModel == null && selectedModel == null) {
                    mainModel = new HybridModel(yoloDetector, "models/hybrid_v1.onnx");
                }
                if (selectedModel == null && rounds == 2) {
                    try {
                        secondModel = new HybridModel(yoloDetector, "models/hybrid_v2.onnx");
                    } catch (Exception unused) {
                        selectedModel = mainModel;
                    }
                }
                HybridModel current = selectedModel;
                if (current == null && ((current = secondModel) == null || ((rounds & 1) != 0 && mainModel.runCount < 6))) {
                    current = mainModel;
                }
                rounds++;
                try {
                    result = current.run(image.getWidth(), image.getHeight());
                } catch (Exception e2) {
                    HybridModel second = secondModel;
                    if (current != second || mainModel == null) {
                        throw e2;
                    }
                    second.close();
                    secondModel = null;
                    HybridModel first = mainModel;
                    selectedModel = first;
                    result = first.run(image.getWidth(), image.getHeight());
                }
                if (selectedModel == null && secondModel != null && mainModel.runCount >= 6 && secondModel.runCount >= 6) {
                    if (secondModel.medianTime() < mainModel.medianTime() * 0.93d) {
                        selectedModel = secondModel;
                        mainModel.close();
                        mainModel = null;
                    } else {
                        selectedModel = mainModel;
                        secondModel.close();
                        secondModel = null;
                    }
                }
                return result;
            } catch (Exception | LinkageError unused2) {
                release(yoloDetector);
                owner = yoloDetector;
                disabled = true;
                return null;
            }
        } catch (Throwable th) {
            throw th;
        }
    }

    static void prepare(Image image, FloatBuffer floatBuffer, int i2) {
        Image.Plane plane = image.getPlanes()[0];
        ByteBuffer buffer = plane.getBuffer();
        floatBuffer.clear();
        int width = image.getWidth();
        int height = image.getHeight();
        int pixelStride = plane.getPixelStride();
        int rowStride = plane.getRowStride();
        int position = buffer.position();
        float f3 = i2;
        float f4 = width;
        float f5 = height;
        float fMin = Math.min(f3 / f4, f3 / f5);
        int iRound = Math.round(f4 * fMin);
        int iRound2 = Math.round(f5 * fMin);
        int i3 = (i2 - iRound) / 2;
        int i4 = (i2 - iRound2) / 2;
        for (int y = 0; y < i2; y++) {
            for (int x = 0; x < i2; x++) {
                int dst = (y * i2) + x;
                int py = Math.min(height - 1, (int) (((y - i4) + 0.5f) / fMin));
                int px = Math.min(width - 1, (int) (((x - i3) + 0.5f) / fMin));
                int src = (py * rowStride) + position + (px * pixelStride);
                boolean pad = x < i3 || y < i4 || x >= i3 + iRound || y >= i4 + iRound2;
                for (int ch = 0; ch < 3; ch++) {
                    float value;
                    if (pad) {
                        value = 0.44705883f;
                    } else {
                        value = (buffer.get(src + ch) & 255) / 255.0f;
                    }
                    floatBuffer.put((ch * i2 * i2) + dst, value);
                }
            }
        }
    }

    public static synchronized void release(YoloDetector yoloDetector) {
        try {
            if (yoloDetector != owner) {
                return;
            }
            if (mainModel != null) {
                mainModel.close();
            }
            if (secondModel != null) {
                secondModel.close();
            }
            selectedModel = null;
            secondModel = null;
            mainModel = null;
            owner = null;
            disabled = false;
            rounds = 0;
        } catch (Throwable th) {
            throw th;
        }
    }
}
