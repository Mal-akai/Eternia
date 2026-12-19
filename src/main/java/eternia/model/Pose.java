package eternia.model;

import java.util.Arrays;

/**
 * Per-bone transforms for one frame, stored as flat arrays (no per-bone objects, no allocation per frame).
 *
 * Units and signs follow the convention Dragonkind's procedural code was written against (GeckoLib 4):
 * rotation in radians with Bedrock X and Y negated, position in pixels with Bedrock X negated, scale as a
 * multiplier. Keeping that convention lets the old head-look, banking and sleep code port with the same
 * numbers. VERIFY IN GAME: sign conventions are taken from GeckoLib's documented behaviour, not run here.
 */
public final class Pose {
    public final GeoModel model;
    final float[] rot, pos, scale;   // 3 floats per bone
    private final float[] baseRot;

    public Pose(GeoModel model) {
        this.model = model;
        int n = model.bones.size();
        rot = new float[n * 3]; pos = new float[n * 3]; scale = new float[n * 3]; baseRot = new float[n * 3];
        for (int i = 0; i < n; i++) {
            float[] r = model.bones.get(i).rotation();
            baseRot[i * 3] = rad(-r[0]); baseRot[i * 3 + 1] = rad(-r[1]); baseRot[i * 3 + 2] = rad(r[2]);
        }
        reset();
    }

    /** Back to the model's rest pose. */
    public void reset() {
        System.arraycopy(baseRot, 0, rot, 0, rot.length);
        Arrays.fill(pos, 0f);
        Arrays.fill(scale, 1f);
    }

    public int bone(String name) { return model.indexOf(name); }

    public float rotX(int b) { return rot[b * 3]; }
    public float rotY(int b) { return rot[b * 3 + 1]; }
    public float rotZ(int b) { return rot[b * 3 + 2]; }
    public float posX(int b) { return pos[b * 3]; }
    public float posY(int b) { return pos[b * 3 + 1]; }
    public float posZ(int b) { return pos[b * 3 + 2]; }
    public float scaleX(int b) { return scale[b * 3]; }
    public float scaleY(int b) { return scale[b * 3 + 1]; }
    public float scaleZ(int b) { return scale[b * 3 + 2]; }

    public void setRotX(int b, float v) { rot[b * 3] = v; }
    public void setRotY(int b, float v) { rot[b * 3 + 1] = v; }
    public void setRotZ(int b, float v) { rot[b * 3 + 2] = v; }
    public void setPosX(int b, float v) { pos[b * 3] = v; }
    public void setPosY(int b, float v) { pos[b * 3 + 1] = v; }
    public void setPosZ(int b, float v) { pos[b * 3 + 2] = v; }
    public void setScale(int b, float x, float y, float z) { scale[b * 3] = x; scale[b * 3 + 1] = y; scale[b * 3 + 2] = z; }

    /** Converts one authored keyframe value into this pose's convention and writes it to a bone. */
    void apply(int b, int channel, float[] v) {
        int o = b * 3;
        switch (channel) {
            case GeoAnimation.ROTATION -> {
                rot[o] = baseRot[o] + rad(-v[0]); rot[o + 1] = baseRot[o + 1] + rad(-v[1]); rot[o + 2] = baseRot[o + 2] + rad(v[2]);
            }
            case GeoAnimation.POSITION -> { pos[o] = -v[0]; pos[o + 1] = v[1]; pos[o + 2] = v[2]; }
            default -> { scale[o] = v[0]; scale[o + 1] = v[1]; scale[o + 2] = v[2]; }
        }
    }

    /** Copies one channel of one bone from {@code other}. */
    void copyChannel(Pose other, int b, int channel) {
        float[] src = channel == GeoAnimation.ROTATION ? other.rot : channel == GeoAnimation.POSITION ? other.pos : other.scale;
        float[] dst = channel == GeoAnimation.ROTATION ? rot : channel == GeoAnimation.POSITION ? pos : scale;
        System.arraycopy(src, b * 3, dst, b * 3, 3);
    }

    /** Linear blend of one channel of one bone: this = from + (this - from) * f. */
    void blendChannel(Pose from, int b, int channel, float f) {
        float[] a = channel == GeoAnimation.ROTATION ? from.rot : channel == GeoAnimation.POSITION ? from.pos : from.scale;
        float[] d = channel == GeoAnimation.ROTATION ? rot : channel == GeoAnimation.POSITION ? pos : scale;
        for (int i = b * 3; i < b * 3 + 3; i++) d[i] = a[i] + (d[i] - a[i]) * f;
    }

    static float rad(float deg) { return (float) Math.toRadians(deg); }
}
