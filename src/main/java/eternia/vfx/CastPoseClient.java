package eternia.vfx;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Client side of {@link CastPose}: who is posing, which pose, and how far through it. Read by the model mixin. */
public final class CastPoseClient {
    private CastPoseClient() {}
    record Active(int kind, long start, int millis) {}
    static final Map<Integer, Active> ACTIVE = new ConcurrentHashMap<>();
    /** Set once the model mixin has run (the launch test reports it). */
    public static volatile boolean applied;

    public static void receive(CastPose c) { ACTIVE.put(c.entity(), new Active(c.kind(), System.nanoTime(), Math.max(1, c.millis()))); }

    /** Pose for an entity: {kind, progress 0..1}, or null. */
    public static float[] of(int entity) {
        var a = ACTIVE.get(entity);
        if (a == null) return null;
        float t = (System.nanoTime() - a.start()) / 1e6f / a.millis();
        if (t >= 1f) { ACTIVE.remove(entity); return null; }
        return new float[]{a.kind(), t};
    }

    static float ease(float x) { return x * x * (3 - 2 * x); }

    /** How strongly the pose holds at progress t: in quickly, hold, out smoothly. */
    public static float weight(float t) { return t < 0.15f ? ease(t / 0.15f) : t > 0.7f ? ease((1f - t) / 0.3f) : 1f; }

    /** Arm angles: {rightX, rightY, rightZ, leftX, leftY, leftZ, bodyY}; radians, applied over the walking pose. */
    public static float[] angles(int kind, float t) {
        float w = weight(t);
        return switch (kind) {
            case CastPose.PUNCH -> {
                // wind back for the first fifth, then the fist snaps forward and holds
                float wind = t < 0.18f ? ease(t / 0.18f) : 0f, thrust = t < 0.18f ? 0f : w;
                yield new float[]{0.7f * wind - 1.6f * thrust, 0, 0, -0.5f * thrust, 0, 0, 0.45f * wind - 0.35f * thrust};
            }
            case CastPose.THRUST -> new float[]{-1.5f * w, -0.25f * w, 0, -1.5f * w, 0.25f * w, 0, 0};
            case CastPose.RAISE -> new float[]{-2.9f * w, 0, 0.25f * w, -2.9f * w, 0, -0.25f * w, 0};
            case CastPose.SLAM -> {
                float up = t < 0.4f ? ease(t / 0.4f) : 0f, down = t < 0.4f ? 0f : w;
                float x = -3.0f * up - 0.4f * down;
                yield new float[]{x, 0, 0.15f * up, x, 0, -0.15f * up, 0};
            }
            case CastPose.SPREAD -> new float[]{-0.5f * w, 0, 1.25f * w, -0.5f * w, 0, -1.25f * w, 0};
            default -> null;
        };
    }

    /** Lays the pose over whatever moved the arms before: the walking pose, or Fresh Animations (see {@link FreshPose}). */
    public static void apply(SwordPose.Body m, net.minecraft.client.renderer.entity.state.HumanoidRenderState state) {
        var pose = of(((PoseHolder) state).eternia$entity());
        if (pose == null) return;
        float[] a = angles((int) pose[0], pose[1]);
        if (a == null) return;
        float keep = 1f - weight(pose[1]);    // fade the walking swing out while the pose holds
        var right = m.rightArm(); var left = m.leftArm();
        right.xRot = right.xRot * keep + a[0]; right.yRot += a[1]; right.zRot += a[2];
        left.xRot = left.xRot * keep + a[3]; left.yRot += a[4]; left.zRot += a[5];
        m.body().yRot += a[6];
        applied = true;
    }
}
