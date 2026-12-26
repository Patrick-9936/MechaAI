package com.projectvoid.botsim;

import android.media.Image;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

/**
 * Letterbox preprocessor for the segmentation model (was SegmentPreprocessor): produces a
 * 3x192x320 CHW float input buffer (mean-padded) from an RGBA_8888 Image plane.
 */
final class SegmentPreprocessor {
    final int width;
    final int height;
    final FloatBuffer squareRgb;
    final FloatBuffer input;
    float scale;
    int padX;
    int padY;

    SegmentPreprocessor(int width, int height) {
        this.width = width;
        this.height = height;
        int channels = width * 3;
        this.squareRgb = SegmentDetector.allocateBuffer(width * channels);
        this.input = SegmentDetector.allocateBuffer(channels * height);
    }

    void a(Image image) {
        int imageWidth = image.getWidth();
        int imageHeight = image.getHeight();
        float f = imageWidth;
        float f2 = imageHeight;
        float fMin = Math.min(this.width / f, this.height / f2);
        this.scale = fMin;
        this.padX = (this.width - Math.round(fMin * f)) / 2;
        this.padY = (this.height - Math.round(this.scale * f2)) / 2;
        this.input.clear();
        if (((long) imageWidth) * ((long) this.height) < ((long) imageHeight) * ((long) this.width)
                || image.getPlanes()[0].getBuffer().position() != 0) {
            Image.Plane plane = image.getPlanes()[0];
            ByteBuffer buffer = plane.getBuffer();
            int rowStride = plane.getRowStride();
            int pixelStride = plane.getPixelStride();
            int scaledW = Math.round(f * this.scale);
            int scaledH = Math.round(f2 * this.scale);
            for (int y = 0; y < this.height; y++) {
                for (int x = 0; x < this.width; x++) {
                    int dst = (this.width * y) + x;
                    boolean pad = x < this.padX || x >= this.padX + scaledW || y < this.padY || y >= this.padY + scaledH;
                    int src = buffer.position()
                            + (Math.min(imageHeight - 1, (int) (((y - this.padY) + 0.5f) / this.scale)) * rowStride)
                            + (Math.min(imageWidth - 1, (int) (((x - this.padX) + 0.5f) / this.scale)) * pixelStride);
                    for (int ch = 0; ch < 3; ch++) {
                        this.input.put((this.width * ch * this.height) + dst, pad ? 0.44705883f : (buffer.get(src + ch) & 255) / 255.0f);
                    }
                }
            }
        } else {
            HybridDetector.prepare(image, this.squareRgb, this.width);
            for (int ch = 0; ch < 3; ch++) {
                int w = this.width;
                int h = this.height;
                int base = (ch * w * w) + (((w - h) / 2) * w);
                this.squareRgb.limit((w * h) + base);
                this.squareRgb.position(base);
                this.input.put(this.squareRgb);
            }
        }
        this.input.rewind();
    }
}
