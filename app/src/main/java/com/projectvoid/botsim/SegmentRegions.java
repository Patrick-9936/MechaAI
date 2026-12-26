package com.projectvoid.botsim;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * Decodes the 48x80 semantic terrain mask into rectangular regions (was SegmentRegions,
 * constructor of the same name from classes5.dex): terrain boxes go to {@link #terrain}
 * and pass-shot/spawn objects (type 3) to {@link #objects}.
 */
final class SegmentRegions {
    final int width;
    final int height;
    final long timestamp;
    final ArrayList<Detection> objects = new ArrayList<>();
    final ArrayList<float[]> terrain = new ArrayList<>();

    SegmentRegions(SegmentModel model, SegmentPreprocessor pre, int width, int height, long timestamp) {
        this.width = width;
        this.height = height;
        this.timestamp = timestamp;
        byte[] mask = new byte[3840];
        int i4 = 0;
        while (i4 < 3840) {
            float best = model.terrainBuffer.get(i4);
            for (int ch = 1; ch < 4; ch++) {
                float v = model.terrainBuffer.get((ch * 3840) + i4);
                if (v > best) {
                    mask[i4] = (byte) (ch == 2 ? 3 : ch == 3 ? 2 : 1);
                    best = v;
                }
            }
            i4++;
        }
        for (int row = 0; row < 48; row++) {
            for (int col = 0; col < 80; col++) {
                byte cls = mask[(row * 80) + col];
                if (cls == 0) {
                    continue;
                }
                int endCol = col + 1;
                while (endCol < 80 && mask[(row * 80) + endCol] == cls) {
                    endCol++;
                }
                int endRow = row + 1;
                while (endRow < 48) {
                    int r = endRow;
                    boolean same = true;
                    for (int c = col; c < endCol; c++) {
                        if (mask[(r * 80) + c] != cls) {
                            same = false;
                            break;
                        }
                    }
                    if (!same) {
                        break;
                    }
                    endRow++;
                }
                for (int r = row; r < endRow; r++) {
                    int base = r * 80;
                    Arrays.fill(mask, base + col, base + endCol, (byte) 0);
                }
                float x1 = Math.max(0.0f, ((col * 4) - pre.padX) / pre.scale);
                float y1 = Math.max(0.0f, ((row * 4) - pre.padY) / pre.scale);
                float x2 = Math.min(width - 1, ((endCol * 4) - pre.padX) / pre.scale);
                float y2 = Math.min(height - 1, ((endRow * 4) - pre.padY) / pre.scale);
                if (x2 <= x1 || y2 <= y1) {
                    continue;
                }
                if (cls == 3) {
                    this.terrain.add(new float[]{x1, y1, x2, y2});
                } else {
                    Detection box = new Detection(3, 0.9f, x1, y1, x2, y2);
                    box.passShot = cls == 2;
                    this.objects.add(box);
                }
            }
        }
    }
}
