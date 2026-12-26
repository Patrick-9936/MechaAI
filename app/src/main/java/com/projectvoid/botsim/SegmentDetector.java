package com.projectvoid.botsim;

import android.content.Context;
import android.media.Image;
import android.util.Log;
import com.projectvoid.botsim.protection.EncryptedAssetLoader;
import com.projectvoid.botsim.protection.ProtectionConfig;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

/**
 * Arena segmentation detector (was SegmentDetector): loads assets/models/segment.onnx, runs
 * the model on a 320x192 letterboxed frame and decodes objects + terrain regions.
 * Public entry points kept from the original: e(detector, image), h(detector),
 * i(...), j(...).
 */
public final class SegmentDetector {
    static final int GRID = 960;
    static final int TERRAIN_PLANE = 3840;
    static final String MODEL_ASSET = "models/segment.onnx";
    static volatile SegmentRegions lastRegions;
    static YoloDetector owner;
    static SegmentModel model;
    static SegmentPreprocessor preprocessor;
    static boolean failed;
    static final SegmentFilter filter = new SegmentFilter();
    static volatile List<Detection> lastObjects = Collections.emptyList();

    static FloatBuffer allocateBuffer(int i2) {
        return ByteBuffer.allocateDirect(i2 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
    }

    static boolean pathBlocked(float x1, float y1, float x2, float y2) {
        for (Detection box : lastObjects) {
            if (!box.passShot) {
                float dx = x2 - x1;
                float dy = y2 - y1;
                if (dx != 0.0f || (x1 >= box.c && x1 <= box.e)) {
                    if (dy != 0.0f || (y1 >= box.d && y1 <= box.f)) {
                        float t1 = dx == 0.0f ? 0.0f : (box.c - x1) / dx;
                        float t2 = dx == 0.0f ? 1.0f : (box.e - x1) / dx;
                        float t3 = dy != 0.0f ? (box.d - y1) / dy : 0.0f;
                        float t4 = dy != 0.0f ? (box.f - y1) / dy : 1.0f;
                        if (Math.max(0.02f, Math.max(Math.min(t1, t2), Math.min(t3, t4))) <= Math.min(0.98f, Math.min(Math.max(t1, t2), Math.max(t3, t4)))) {
                            return false;
                        }
                    }
                }
            }
        }
        return true;
    }

    static ArrayList d(FloatBuffer floatBuffer, int i2, int i3, float f2, int i4, int i5, SegmentPreprocessor zq2, FloatBuffer floatBuffer2, SegmentFilter zq4) {
        ArrayList<Detection> arrayList = new ArrayList<>();
        ArrayList<Detection> accepted = new ArrayList<>();
        for (int cls = 0; cls < 4; cls++) {
            int clsOffset = cls * GRID;
            for (int idx = 0; idx < GRID; idx++) {
                float logit = floatBuffer.get(clsOffset + idx);
                if (logit <= -0.6190392f) {
                    continue;
                }
                int row = idx / 40;
                int col = idx % 40;
                boolean isMax = true;
                for (int rr = Math.max(row - 1, 0); rr <= Math.min(row + 1, 23) && isMax; rr++) {
                    for (int cc = Math.max(col - 1, 0); cc <= Math.min(col + 1, 39); cc++) {
                        if (floatBuffer.get((rr * 40) + clsOffset + cc) > logit) {
                            isMax = false;
                            break;
                        }
                    }
                }
                if (!isMax) {
                    continue;
                }
                float x = (((col + 0.5f) + floatBuffer.get(idx + 3840)) * 8.0f - i4) / f2;
                float y = (((row + 0.5f) + floatBuffer.get(idx + 4800)) * 8.0f - i5) / f2;
                if (x < 0.0f || x >= i2 || y < 0.0f || y >= i3) {
                    continue;
                }
                float boxW = (((float) Math.exp(floatBuffer.get(idx + 5760))) * 12.0f) / f2;
                float boxH = (((float) Math.exp(floatBuffer.get(idx + 6720))) * 16.0f) / f2;
                float x1 = Math.max(0.0f, x - boxW);
                float y1 = Math.max(0.0f, y - boxH);
                float x2 = Math.min(i2 - 1, boxW + x);
                float y2 = Math.min(i3 - 1, y + boxH);
                if (x2 <= x1 || y2 <= y1) {
                    continue;
                }
                Detection box = new Detection(cls == 3 ? 2 : cls, (float) (1.0d / (Math.exp(-logit) + 1.0d)), x1, y1, x2, y2);
                box.spawn = cls == 3;
                float gx = x + ((floatBuffer.get(idx + 7680) * 24.0f) / f2);
                float gy = y + ((floatBuffer.get(idx + 8640) * 32.0f) / f2);
                if (gx >= x1 && gx <= x2 && gy >= y1 && gy <= y2 + (boxH * 0.3f) && gy < i3) {
                    box.gx = gx;
                    box.gy = gy;
                }
                if (cls >= 2 && zq4 != null && !zq4.a(box, zq2, floatBuffer2)) {
                    continue;
                }
                arrayList.add(box);
            }
        }
        arrayList.sort(new Comparator<Detection>() {
            @Override
            public int compare(Detection a, Detection b) {
                return Float.compare(b.b, a.b);
            }
        });
        boolean hasZero = false;
        for (Detection box : arrayList) {
            if (box.a == 0 && hasZero) {
                continue;
            }
            boolean suppressed = false;
            for (Detection k : accepted) {
                float inter = Math.max(0.0f, Math.min(box.e, k.e) - Math.max(box.c, k.c)) * Math.max(0.0f, Math.min(box.f, k.f) - Math.max(box.d, k.d));
                float union = (((box.e - box.c) * (box.f - box.d)) + ((k.e - k.c) * (k.f - k.d))) - inter;
                if (inter > union * 0.48f) {
                    suppressed = true;
                    break;
                }
            }
            if (suppressed) {
                continue;
            }
            if (box.a == 0) {
                hasZero = true;
            }
            accepted.add(box);
            if (accepted.size() >= 48) {
                break;
            }
        }
        return accepted;
    }

    public static synchronized DetectionFrame e(YoloDetector yoloDetector, Image image) {
        try {
            YoloDetector previous = owner;
            if (previous != yoloDetector) {
                h(previous);
                owner = yoloDetector;
                HybridDetector.owner = yoloDetector;
            }
            if (failed || image.getWidth() < image.getHeight()) {
                return null;
            }
            try {
                if (model == null) {
                    preprocessor = new SegmentPreprocessor(320, 192);
                    byte[] modelBytes = ProtectionConfig.ENABLED
                            ? EncryptedAssetLoader.loadSegmentModel(yoloDetector.a)
                            : readAsset(yoloDetector.a, MODEL_ASSET);
                    model = new SegmentModel(modelBytes, preprocessor.input);
                }
                long start = System.nanoTime();
                preprocessor.a(image);
                model.run();
                int width = image.getWidth();
                int height = image.getHeight();
                SegmentFilter segmentFilter = filter;
                segmentFilter.b(start, width, height);
                SegmentModel current = model;
                FloatBuffer objects = current.objectsBuffer;
                SegmentPreprocessor pre = preprocessor;
                ArrayList boxes = d(objects, width, height, pre.scale, pre.padX, pre.padY, pre, current.terrainBuffer, segmentFilter);
                segmentFilter.c();
                SegmentRegions regions = new SegmentRegions(current, preprocessor, width, height, start);
                boxes.addAll(regions.objects);
                lastObjects = regions.objects;
                lastRegions = regions;
                return new DetectionFrame(boxes, (System.nanoTime() - start) / 1000000.0f);
            } catch (Exception e2) {
                Log.w("Mecha", "Detector unavailable", e2);
                lastRegions = null;
                lastObjects = Collections.emptyList();
                failed = true;
                return null;
            } catch (LinkageError e3) {
                Log.w("Mecha", "Detector unavailable", e3);
                lastRegions = null;
                lastObjects = Collections.emptyList();
                failed = true;
                return null;
            }
        } catch (Throwable th2) {
            throw th2;
        }
    }

    static byte[] readAsset(Context context, String str) throws IOException {
        try (DataInputStream dataInputStream = new DataInputStream(context.getAssets().open(str))) {
            byte[] bArr = new byte[dataInputStream.available()];
            dataInputStream.readFully(bArr);
            return bArr;
        }
    }

    public static synchronized void h(YoloDetector yoloDetector) {
        try {
            if (yoloDetector != owner) {
                return;
            }
            filter.e();
            if (model != null) {
                model.close();
            }
            lastRegions = null;
            lastObjects = Collections.emptyList();
            owner = null;
            model = null;
            preprocessor = null;
            failed = false;
        } catch (Throwable th) {
            throw th;
        }
    }

    public static float[] i(float f2, float f3, float f4, float f5, ArrayList arrayList, float f6, float f7) {
        if (Math.abs(f4) >= 0.02f && Math.abs(f5) >= 0.02f) {
            float signX = Math.signum(f4);
            float signY = Math.signum(f5);
            if (!Navigator.g(f2, f3, signX, 0.0f, arrayList, f6, f7)) {
                return new float[]{signX, 0.0f};
            }
            if (!Navigator.g(f2, f3, 0.0f, signY, arrayList, f6, f7)) {
                return new float[]{0.0f, signY};
            }
        }
        return null;
    }

    public static Detection j(ArrayList arrayList, float f2, float f3, X1 x1) {
        Iterator it = arrayList.iterator();
        Detection best = null;
        int bestCost = 99;
        double bestDist = Double.MAX_VALUE;
        while (it.hasNext()) {
            Detection box = (Detection) it.next();
            if (box.a == 2) {
                double dist = Math.hypot(box.a() - f2, box.b() - f3);
                int cost = 0;
                int spawnCost = box.spawn ? 2 : 0;
                if ((x1 == null || !x1.e) && !pathBlocked(f2, f3, box.a(), box.b())) {
                    cost = 1;
                }
                int total = spawnCost + cost;
                if (total < bestCost || (total == bestCost && dist < bestDist)) {
                    best = box;
                    bestCost = total;
                    bestDist = dist;
                }
            }
        }
        return best;
    }
}
