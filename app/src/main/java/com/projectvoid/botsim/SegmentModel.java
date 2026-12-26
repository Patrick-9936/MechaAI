package com.projectvoid.botsim;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;
import java.nio.FloatBuffer;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * ONNX session wrapper for the segmentation model (was SegmentModel): input "rgb" 1x3x192x320,
 * outputs "objects" 1x10x24x40 (Heads: 4 class logits SoA + 4 box + 2 keypoint)
 * and "terrain" 1x4x48x80.
 */
final class SegmentModel implements AutoCloseable {
    final OrtSession session;
    final OnnxTensor inputTensor;
    final OnnxTensor objectsTensor;
    final OnnxTensor terrainTensor;
    final Map<String, OnnxTensor> inputs;
    final Map<String, OnnxTensor> outputs;
    final FloatBuffer objectsBuffer;
    final FloatBuffer terrainBuffer;

    SegmentModel(byte[] modelBytes, FloatBuffer input) throws Exception {
        HashMap<String, OnnxTensor> outMap = new HashMap<>();
        this.outputs = outMap;
        this.objectsBuffer = SegmentDetector.allocateBuffer(9600);
        this.terrainBuffer = SegmentDetector.allocateBuffer(15360);
        OrtEnvironment environment = OrtEnvironment.getEnvironment();
        OrtSession.SessionOptions sessionOptions = new OrtSession.SessionOptions();
        try {
            sessionOptions.setIntraOpNumThreads(Math.min(4, Runtime.getRuntime().availableProcessors()));
            sessionOptions.addConfigEntry("session.intra_op.allow_spinning", "0");
            sessionOptions.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
            this.session = environment.createSession(modelBytes, sessionOptions);
        } finally {
            sessionOptions.close();
        }
        this.inputTensor = OnnxTensor.createTensor(environment, input, new long[]{1, 3, 192, 320});
        this.inputs = Collections.singletonMap("rgb", this.inputTensor);
        this.objectsTensor = OnnxTensor.createTensor(environment, this.objectsBuffer, new long[]{1, 10, 24, 40});
        this.terrainTensor = OnnxTensor.createTensor(environment, this.terrainBuffer, new long[]{1, 4, 48, 80});
        outMap.put("objects", this.objectsTensor);
        outMap.put("terrain", this.terrainTensor);
    }

    void run() throws Exception {
        OrtSession.Result result = this.session.run(this.inputs, this.outputs);
        if (result != null) {
            result.close();
        }
    }

    @Override // java.lang.AutoCloseable
    public void close() {
        try {
            this.inputTensor.close();
            this.objectsTensor.close();
            this.terrainTensor.close();
            this.session.close();
        } catch (Exception unused) {
        }
    }
}
