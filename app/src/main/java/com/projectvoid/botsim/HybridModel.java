package com.projectvoid.botsim;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;
import com.projectvoid.botsim.protection.EncryptedAssetLoader;
import com.projectvoid.botsim.protection.ProtectionConfig;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

/**
 * One hybrid detector ONNX session (was HybridModel): input 1x3x160x256 float, output
 * 1x8x840 (4 classes + 4 box coords, 840 anchors).
 */
final class HybridModel {
    final OrtSession session;
    final OnnxTensor inputTensor;
    final OnnxTensor outputTensor;
    final Map<String, OnnxTensor> inputs;
    final Map<String, OnnxTensor> outputs;
    final String assetName;
    final FloatBuffer outputBuffer = HybridDetector.b(6720);
    final long[] timings = new long[5];
    int runCount;

    HybridModel(YoloDetector yoloDetector, String assetName) throws Exception {
        this.assetName = assetName;
        OrtEnvironment environment = OrtEnvironment.getEnvironment();
        byte[] modelBytes;
        if (ProtectionConfig.ENABLED) {
            modelBytes = assetName.contains("v2")
                    ? EncryptedAssetLoader.loadHybridV2(yoloDetector.a)
                    : EncryptedAssetLoader.loadHybridV1(yoloDetector.a);
        } else {
            try (InputStream inputStream = yoloDetector.a.getAssets().open(assetName)) {
                modelBytes = new byte[inputStream.available()];
                new DataInputStream(inputStream).readFully(modelBytes);
            }
        }
        OrtSession.SessionOptions sessionOptions = new OrtSession.SessionOptions();
        try {
            sessionOptions.setIntraOpNumThreads(Math.min(4, Runtime.getRuntime().availableProcessors()));
            sessionOptions.addConfigEntry("session.intra_op.allow_spinning", "0");
            sessionOptions.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
            this.session = environment.createSession(modelBytes, sessionOptions);
        } finally {
            sessionOptions.close();
        }
        FloatBuffer inputBuffer = HybridDetector.cropBuffer;
        inputBuffer.rewind();
        this.inputTensor = OnnxTensor.createTensor(environment, inputBuffer, new long[]{1, 3, 160, 256});
        this.outputTensor = OnnxTensor.createTensor(environment, this.outputBuffer, new long[]{1, 8, 840});
        this.inputs = Collections.singletonMap(this.session.getInputNames().iterator().next(), this.inputTensor);
        this.outputs = Collections.singletonMap(this.session.getOutputNames().iterator().next(), this.outputTensor);
    }

    void close() {
        try {
            this.outputTensor.close();
        } catch (Exception unused) {
        }
        try {
            this.inputTensor.close();
        } catch (Exception unused2) {
        }
        try {
            this.session.close();
        } catch (Exception unused3) {
        }
    }

    long medianTime() {
        long[] copy = (long[]) this.timings.clone();
        Arrays.sort(copy);
        return copy[2];
    }

    DetectionFrame run(int width, int height) throws Exception {
        long start = System.nanoTime();
        OrtSession.Result result = this.session.run(this.inputs, this.outputs);
        try {
            FloatBuffer buffer = this.outputBuffer;
            if (buffer.remaining() != 6720) {
                throw new IOException("Unexpected output size");
            }
            long elapsed = System.nanoTime() - start;
            int count = this.runCount;
            if (count > 0 && count <= 5) {
                this.timings[count - 1] = elapsed;
            }
            this.runCount = count + 1;
            return new DetectionFrame(HybridDetector.c(buffer, width, height), elapsed / 1000000.0f);
        } finally {
            if (result != null) {
                result.close();
            }
        }
    }
}
