package com.projectvoid.botsim;

/**
 * One detection produced by the ONNX pipeline (YOLO / hybrid / segmentation / bush).
 *
 * Field names are part of the data contract with the detector modules (YoloDetector,
 * CampDetector, SegmentDetector, UltimateDetector, OverlayTracker, HybridDetector, SegmentRegions, SegmentFilter) and must not be renamed.
 */
public final class Detection {
    /** Class id. 0 = player, 1 = teammate/follower, 2 = enemy, 3 = bush/obstacle, -1 = filtered. */
    public final int a;
    /** Confidence. */
    public final float b;
    /** Box left, top, right, bottom in pixels. */
    public final float c;
    public final float d;
    public final float e;
    public final float f;
    /** Optional movement override (player position from movement detector). */
    public float gx;
    public float gy;
    /** True when this obstacle can be shot through / ignored by aim pathing. */
    public boolean passShot;
    /** True when this enemy is freshly spawned (used by target picker). */
    public boolean spawn;

    public Detection(int classId, float confidence, float left, float top, float right, float bottom) {
        this.a = classId;
        this.b = confidence;
        this.c = left;
        this.d = top;
        this.e = right;
        this.f = bottom;
    }

    /** Center X; prefers the override gx when set. */
    public final float a() {
        float f = this.gx;
        return f > 0.0f ? f : (this.c + this.e) * 0.5f;
    }

    /** Center Y; prefers the override gy when set. */
    public final float b() {
        float f = this.gy;
        return f > 0.0f ? f : (this.d + this.f) * 0.5f;
    }
}
