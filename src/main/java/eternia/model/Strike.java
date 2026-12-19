package eternia.model;

import java.util.*;

/**
 * An attack whose hits come from the animation itself.
 *
 * A strike names the animation and one or more hit volumes: a sphere attached to a bone (for example a
 * sphere at the tip of the lower jaw for a bite), active only during a window of ticks. The server plays
 * the animation on its own {@link Rig}, and each tick inside a window checks the sphere where the bone
 * really is. The client starts the same animation from the same server tick, so what players see and
 * what hurts them line up. Each target is hit at most once per volume per strike.
 *
 * Pure data and maths: the Minecraft side supplies target boxes and applies damage.
 */
public final class Strike {
    /** A sphere on a bone, live from {@code fromTick} to {@code toTick} inclusive (ticks since the strike began). */
    public record Volume(String bone, float[] localPoint, float radius, int fromTick, int toTick) {}

    public final String animation;
    public final int lengthTicks;
    public final List<Volume> volumes;

    public Strike(String animation, int lengthTicks, List<Volume> volumes) {
        this.animation = animation; this.lengthTicks = lengthTicks; this.volumes = List.copyOf(volumes);
    }

    /** Live hit spheres at {@code tick}, in model space (blocks), written as x, y, z, radius per entry. */
    public int liveSpheres(Animator animator, Animator.Layer layer, Pose pose, Rig rig, int startTick, int tick, float[] out) {
        int age = tick - startTick, n = 0;
        if (age < 0 || age > lengthTicks) return 0;
        boolean solved = false;
        float[] p = new float[3];
        for (Volume v : volumes) {
            if (age < v.fromTick() || age > v.toTick()) continue;
            if (!solved) { animator.pose(pose, tick); rig.solve(pose); solved = true; }
            int b = rig.model().indexOf(v.bone());
            if (b < 0) continue;
            rig.locate(b, v.localPoint()[0], v.localPoint()[1], v.localPoint()[2], p);
            out[n * 4] = p[0]; out[n * 4 + 1] = p[1]; out[n * 4 + 2] = p[2]; out[n * 4 + 3] = v.radius();
            n++;
        }
        return n;
    }

    /**
     * Authoring helper: finds the ticks where a bone point is moving outward fastest (horizontal distance from the model's origin)
     * during an animation, which is where a strike visually lands. Returns {from, to} ticks covering the
     * fastest {@code width} consecutive ticks. Used to propose hit windows; a designer confirms them.
     */
    public static int[] suggestWindow(GeoModel model, Map<String, GeoAnimation> library, String animation,
                                      String bone, float[] localPoint, int width) {
        GeoAnimation a = library.get(animation);
        int len = Math.max(1, Math.round(a.length * 20));
        var animator = new Animator(model, library);
        var layer = animator.layer("probe", 0);
        layer.play(animation, 0);
        var pose = new Pose(model);
        var rig = new Rig(model);
        int b = model.indexOf(bone);
        float[] p = new float[3];
        float[] forward = new float[len + 1];
        for (int t = 0; t <= len; t++) {
            animator.pose(pose, t);
            rig.solve(pose);
            rig.locate(b, localPoint[0], localPoint[1], localPoint[2], p);
            forward[t] = (float) Math.sqrt(p[0] * p[0] + p[2] * p[2]); // reach, independent of facing
        }
        int best = 0; float bestGain = Float.NEGATIVE_INFINITY;
        for (int t = 0; t + width <= len; t++) {
            float gain = forward[t + width] - forward[t];
            if (gain > bestGain) { bestGain = gain; best = t; }
        }
        return new int[]{best, best + width};
    }
}
