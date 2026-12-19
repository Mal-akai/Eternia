package eternia.model;

import java.util.*;

/**
 * Plays animations on a {@link Pose}, replacing GeckoLib's AnimationController for Dragonkind.
 *
 * An animator has ordered layers (Dragonkind uses a body layer and a head layer). Each layer plays one
 * animation at a time; a later layer overrides the bone channels it drives. Switching animation blends
 * from the layer's last output to the new animation over the layer's transition time, so motions never pop.
 * Client-side only: it computes visuals and never decides gameplay.
 */
public final class Animator {
    private final GeoModel model;
    private final Map<String, GeoAnimation> library;
    private final List<Layer> layers = new ArrayList<>();

    public Animator(GeoModel model, Map<String, GeoAnimation> library) {
        this.model = model; this.library = library;
    }

    /** Adds a layer; {@code transitionTicks} is the blend length when its animation changes (GeckoLib's transition). */
    public Layer layer(String name, int transitionTicks) {
        Layer l = new Layer(name, Math.max(0, transitionTicks));
        layers.add(l);
        return l;
    }

    /** Builds the pose for {@code ticks} (game ticks plus partial tick). Rest pose first, then each layer in order. */
    public void pose(Pose out, float ticks) {
        out.reset();
        for (Layer l : layers) l.apply(out, ticks);
    }

    public final class Layer {
        public final String name;
        private final int transition;
        private GeoAnimation current;
        private float started;          // tick the animation began (for blending)
        private float base, baseAt;     // animation-time seconds reached at tick baseAt (speed rebasing)
        private float speed = 1f;
        // Bones this layer drives, as resolved indices per channel, cached per animation.
        private int[][] driven = new int[3][0];
        private Pose snapshot;            // this layer's last output, for blending into a new animation
        private int[][] snapshotDriven = new int[3][0];
        private final float[] tmp = new float[3];
        private Pose last;                 // scratch copy of the most recent output

        private Layer(String name, int transition) { this.name = name; this.transition = transition; }

        /** Starts {@code animation} at {@code ticks}; null stops the layer. Re-requesting the playing animation does nothing. */
        public void play(String animation, float ticks) {
            GeoAnimation next = animation == null ? null : library.get(animation);
            if (animation != null && next == null) throw new IllegalArgumentException("unknown animation " + animation);
            if (next == current) return;
            if (last != null && transition > 0) {
                if (snapshot == null) snapshot = new Pose(model);
                System.arraycopy(last.rot, 0, snapshot.rot, 0, last.rot.length);
                System.arraycopy(last.pos, 0, snapshot.pos, 0, last.pos.length);
                System.arraycopy(last.scale, 0, snapshot.scale, 0, last.scale.length);
                snapshotDriven = driven;
            } else snapshotDriven = new int[3][0];
            current = next;
            started = ticks;
            base = 0; baseAt = ticks;
            driven = resolve(next);
        }

        /**
         * Playback speed multiplier (1 = authored speed). Changing speed rebases the timeline at {@code ticks},
         * so the animation continues from the same frame at the new rate: a slowing walk never jumps or runs backwards.
         */
        public void speed(float newSpeed, float ticks) {
            newSpeed = Math.max(0f, newSpeed);
            if (newSpeed == speed) return;
            base = elapsedAt(ticks); baseAt = ticks; speed = newSpeed;
        }

        private float elapsedAt(float ticks) { return base + (ticks - baseAt) / 20f * speed; }

        public String playing() { return current == null ? null : current.name; }
        public boolean finished(float ticks) { return current == null || current.finished(elapsedAt(ticks)); }

        private int[][] resolve(GeoAnimation a) {
            int[][] out = new int[3][];
            for (int c = 0; c < 3; c++) {
                var idx = new ArrayList<Integer>();
                if (a != null) for (var e : a.tracks.entrySet()) {
                    int b = model.indexOf(e.getKey());
                    if (b >= 0 && e.getValue()[c] != null) idx.add(b);   // bones missing from this model are skipped
                }
                out[c] = idx.stream().mapToInt(Integer::intValue).toArray();
            }
            return out;
        }

        private void apply(Pose out, float ticks) {
            float elapsed = elapsedAt(ticks);
            if (current != null) for (int c = 0; c < 3; c++) for (int b : driven[c]) {
                current.sample(model.bones.get(b).name(), c, elapsed, tmp);
                out.apply(b, c, tmp);
            }
            float f = transition == 0 ? 1f : Math.min(1f, (ticks - started) / transition);
            if (snapshot != null && f < 1f) {
                // Blend every channel either animation touches from the old output toward the new one.
                for (int c = 0; c < 3; c++) {
                    for (int b : snapshotDriven[c]) out.blendChannel(snapshot, b, c, f);
                    for (int b : driven[c]) if (!contains(snapshotDriven[c], b)) out.blendChannel(snapshot, b, c, f);
                }
            }
            if (last == null) last = new Pose(model);
            System.arraycopy(out.rot, 0, last.rot, 0, out.rot.length);
            System.arraycopy(out.pos, 0, last.pos, 0, out.pos.length);
            System.arraycopy(out.scale, 0, last.scale, 0, out.scale.length);
        }

        private static boolean contains(int[] a, int v) { for (int x : a) if (x == v) return true; return false; }
    }
}
