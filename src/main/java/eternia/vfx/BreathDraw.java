package eternia.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a breath attack like a hand-drawn cartoon: hard bands of colour inside an ink line, with flames, shards or
 * bubbles tearing off it. Looks only; the server decides who is hit.
 *
 * <p>The stream is a set of nested tubes, ink on the outside and white-hot in the middle. Only the half of each tube
 * that faces away from the viewer is drawn, so from any side the colours lie in clean bands, and from inside it is a
 * tunnel rushing past. Everything is solid with hard edges (no blending), so nothing has to be sorted; only the soft
 * halos are see-through. All points are relative to the camera.
 */
public final class BreathDraw {
    private BreathDraw() {}

    /**
     * One breath at one moment, in ticks and blocks. charge: time since the breath in began, or below 0. fire: time
     * since it came out, or below 0. over: time since it stopped, or below 0. offset: how far the mouth sits in front
     * of the point the server measures the cone from. blocked: it ends against something solid.
     */
    public record Shot(BreathStyle style, Vec3 mouth, Vec3 end, float scale, float offset, float range, float charge, float fire, float over, boolean blocked, int seed) {}

    /** Ticks of breathing in, of the stream racing to its full length, and of the last of it flying off. */
    public static final float CHARGE = 16, REACH = 3.5f, FADE = 9;
    private static final float FLOW = 1.9f;                 // blocks per tick that the pattern rushes along
    private static final int PERIOD = 16;                   // blocks before the pattern repeats
    private static final int BALL = 18;

    private static final Map<BreathStyle, Identifier> SHEETS = new EnumMap<>(BreathStyle.class);
    private static Identifier sheet(BreathStyle s) { return SHEETS.computeIfAbsent(s, k -> SpellFxRenderer.tex("breath/" + k.key())); }

    /** The real half-width of the cone, {@code d} blocks along it (the same as the server's hit test). */
    public static double reach(double d, double scale) { return Math.min(7.5, .52 * scale + .205 * Math.max(0, d)); }

    public static void submit(SubmitNodeCollector out, PoseStack pose, Shot shot) {
        if (shot.over > FADE || shot.mouth.distanceToSqr(shot.end) < .04) return;
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(sheet(shot.style), false), (p, b) -> new Pen(p, b, shot, false).all());
        out.submitCustomGeometry(pose, RenderTypes.eyes(sheet(shot.style)), (p, b) -> new Pen(p, b, shot, true).halos());
    }

    private static final class Pen {
        final PoseStack.Pose pose; final VertexConsumer out; final Shot s; final BreathStyle st; final boolean soft;
        final Vec3 dir, side, up; final double length; final float t, twos;
        /** How far the front has got, and where the tail has let go of the mouth. */
        final double front, tail;

        Pen(PoseStack.Pose pose, VertexConsumer out, Shot s, boolean soft) {
            this.pose = pose; this.out = out; this.s = s; st = s.style; this.soft = soft;
            Vec3 way = s.end.subtract(s.mouth);
            length = way.length(); dir = way.scale(1 / length);
            side = dir.cross(Math.abs(dir.y) > .98 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(); up = side.cross(dir);
            t = s.fire;
            twos = (float) Math.floor((t < 0 ? s.charge : t) / 1.6f);          // hand-drawn things change about 12 times a second
            front = t < 0 ? 0 : length * Math.min(1, t / REACH);
            tail = s.over < 0 ? 0 : length * Math.pow(Math.min(1, s.over / FADE), 1.4);
        }

        void all() {
            if (t < 0) { charge(); return; }
            stream();
            for (int i = 0; i < st.ribbons; i++) ribbon(i);
            for (int i = 0; i < st.bolts; i++) bolt(i);
            for (int i = 0; i < st.rings; i++) {
                double at = (i * length / st.rings + t * 1.25) % length;
                if (at > tail && at < front) hoop(point(at), dir, radius(at) * 1.22, radius(at) * .13, st.bright);
            }
            for (int i = 0; i < st.licks; i++) lick(i);
            for (int i = 0; i < st.chunks; i++) chunk(i);
            for (int i = 0; i < st.puffs; i++) puff(i);
            for (int i = 0; i < st.signs; i++) sign(i);
            muzzle();
            if (front >= length) impact(); else burst(point(front), radius(front) * 1.5, 11, 5);
        }

        // ---- the stream -------------------------------------------------------------------------------------------

        Vec3 point(double at) { return s.mouth.add(dir.scale(at)); }
        Vec3 around(double a) { return side.scale(Math.cos(a)).add(up.scale(Math.sin(a))); }

        double radius(double at) {
            double r = reach(at + s.offset, s.scale) * st.wide;
            double open = Math.min(1, at / (2.6 * s.scale));
            r *= .30 + .70 * open * (2 - open);
            r *= 1 + .07 * Math.sin(at * .9 - t * 1.7);                         // swells that travel outward
            double nose = Math.min(front, 2.2 * s.scale), left = front - at;
            if (!(s.blocked && front >= length) && left < nose) r *= Math.sqrt(Math.max(0, 1 - Math.pow(1 - left / nose, 2)));
            if (s.over >= 0) r *= 1 - .55 * Math.min(1, s.over / FADE);
            return r;
        }

        void stream() {
            // Outermost first: ink, deep, mid, bright, hot. The hot heart narrows to a point.
            double[] near = {1, .93, .74, .54, .34}, far = {1, .95, .70, .34, .03};
            int n = st.sides;
            // Someone inside the stream looks out through gaps, up the tunnel to the mouth, instead of at a wall of colour.
            double along = -s.mouth.dot(dir), off = s.mouth.add(dir.scale(along)).length();
            boolean inside = along > 0 && along < length + 2 && off < radius(Math.min(along, length)) * 1.1;
            double shift = t * FLOW;
            int first = (int) Math.floor(tail - shift), last = (int) Math.ceil(front - shift);
            for (int layer = 0; layer < 5; layer++) {
                Vec3[] a = new Vec3[n + 1], b = new Vec3[n + 1];
                boolean ready = false;
                for (int j = first; j < last; j++) {
                    // Slices are fixed to the moving pattern, so lumps and holes travel with the flow.
                    double x0 = Math.max(tail, j + shift), x1 = Math.min(front, j + 1 + shift);
                    if (x1 - x0 < 1e-4) { ready = false; continue; }
                    if (!ready) ring(a, x0, j + (x0 - j - shift), layer, near, far);
                    ring(b, x1, j + (x1 - j - shift), layer, near, far);
                    ready = true;
                    // Right beside a viewer inside it, the inner colours would fill the whole screen with one flat tone.
                    if (inside && layer > 1 && Math.abs(along - (x0 + x1) * .5) < layer * 2.6 - 3) { ready = false; continue; }
                    double q = (x0 + x1) * .5 / s.range;
                    // The far end tears open so you can see out of it. The ink line keeps the shape a little longer.
                    double worn = q * 3.5 + layer * .12 - .35 + (s.over < 0 ? 0 : s.over * .35);
                    if (inside) worn += Math.max(0, 1 - Math.abs(along - (x0 + x1) * .5) / 11) * 2.6;
                    int panel = Math.clamp((int) worn, 0, 3), row = Math.floorMod(j, PERIOD);
                    float v0 = (row + (float) (x0 - j - shift)) * 8, v1 = (row + (float) (x1 - j - shift)) * 8;
                    for (int i = 0; i < n; i++) {
                        float u0 = panel * 64 + 64f * i / n, u1 = panel * 64 + 64f * (i + 1) / n;
                        Vec3 mid = a[i].add(b[i + 1]).scale(.5), normal = b[i].subtract(a[i]).cross(a[i + 1].subtract(a[i]));
                        Vec3 outward = a[i].add(a[i + 1]).scale(.5).subtract(point(x0));
                        if (normal.dot(outward) < 0) normal = normal.scale(-1);
                        if (normal.dot(mid) <= 0) continue;                      // only the half turned away from the viewer
                        quad(a[i], a[i + 1], b[i + 1], b[i], u0, v0, u1, v0, u1, v1, u0, v1, st.tone(layer), 255);
                    }
                    var swap = a; a = b; b = swap;
                }
            }
        }

        void ring(Vec3[] into, double at, double matter, int layer, double[] near, double[] far) {
            double q = at / s.range, r = radius(at) * (near[layer] + (far[layer] - near[layer]) * Math.min(1, q));
            if (layer == 0) r += .05 + .03 * s.scale;
            Vec3 c = point(at);
            double turn = st.twist * at - t * st.twist * 1.6;
            for (int i = 0; i <= st.sides; i++) {
                int k = i % st.sides;
                double lump = 1 + st.lump * (layer == 0 ? 1.15 : 1) * (wave(matter * .55, k, layer / 2) * 2 - 1) * Math.min(1, at / 3);
                into[i] = c.add(around(turn + k * 2 * Math.PI / st.sides).scale(r * lump));
            }
        }

        /** Smooth random numbers along the stream, one row for every side. */
        double wave(double x, int k, int layer) {
            int i = (int) Math.floor(x); double f = x - i; f = f * f * (3 - 2 * f);
            return hash(i, k * 7 + layer) * (1 - f) + hash(i + 1, k * 7 + layer) * f;
        }

        // ---- things riding on it ----------------------------------------------------------------------------------

        /** A band winding round the stream, with an ink edge. */
        void ribbon(int i) {
            double wind = .3, spin = t * .55, phase = i * 2 * Math.PI / st.ribbons;
            Vec3 last = null, lastWide = null;
            for (double at = Math.max(tail, .6); at <= front; at += .7) {
                double r = radius(at), a = phase + at * wind - spin, gap = Math.sin(at * .8 + i * 2 - t * .9);
                Vec3 c = point(at).add(around(a).scale(r * 1.1)), wide = dir.scale(gap < -.55 ? 0 : (.05 + .035 * r) * Math.min(1, gap + .55));
                if (last != null) {
                    flat(last.subtract(lastWide), last.add(lastWide), c.add(wide), c.subtract(wide), i % 2 == 0 ? st.bright : st.hot);
                    Vec3 b0 = lastWide.scale(1.55), b1 = wide.scale(1.55);
                    flat(back(last.subtract(b0)), back(last.add(b0)), back(c.add(b1)), back(c.subtract(b1)), st.ink);
                }
                last = c; lastWide = wide;
            }
        }

        /** Lightning that runs the length of the stream and is somewhere else on every drawing. */
        void bolt(int i) {
            int k = (int) twos * 13 + i * 101;
            double a = hash(k, 1) * 2 * Math.PI, step = 1.1;
            Vec3 last = null;
            for (double at = Math.max(tail, .3); at <= front; at += step) {
                double r = radius(at);
                a += (hash(k + (int) (at * 5), 2) - .5) * 1.5;
                Vec3 c = point(at).add(around(a).scale(r * (.75 + .9 * hash(k + (int) (at * 5), 3))));
                if (last != null) {
                    double w = .05 + .035 * r;
                    beam(last, c, w, st.hot); beamBack(last, c, w * 2.3, st.ink);
                    if (hash(k + (int) (at * 5), 4) > .78) {
                        Vec3 fork = c.add(around(a).scale(r * .9)).add(dir.scale(1.2));
                        spike(c, fork, w * 1.3, st.bright); beamBack(c, fork, w * 1.6, st.ink);
                    }
                }
                last = c;
            }
        }

        /** Where a loose piece is now: 0 to 1 through its life, or below 0 when it is not there. */
        double life(int i, int kind, double span) {
            double lap = t / span + hash(i, kind), born = (Math.floor(lap) - hash(i, kind)) * span;
            return born < -REACH || s.over >= 0 && born > t - s.over ? -1 : lap - Math.floor(lap);
        }

        /** 1 when a piece sits on the side nearest the viewer. Most of those are left out, so the bands stay readable. */
        double toward(Vec3 c, Vec3 lean) { return -c.dot(lean) / Math.max(.1, c.length()); }

        void lick(int i) {
            double k = life(i, 11, 7 + 4 * hash(i, 12)); if (k < 0) return;
            double at = hash(i, 13) * length * .8 + k * 6 * s.scale; if (at > front || at < tail) return;
            double a = hash(i, 14) * 2 * Math.PI + t * .05, r = radius(at);
            Vec3 lean = around(a), c = point(at).add(lean.scale(r * (.92 + .35 * k)));
            if (toward(c, lean) > .35) return;
            card(c, (.4 + .42 * r) * (.8 + .5 * hash(i, 15)), dir.scale(.9).add(lean.scale(.75)), (int) (k * 8), 0);
        }

        void chunk(int i) {
            double k = life(i, 21, length / 1.7 + 3); if (k < 0) return;
            double at = k * (length + 1); if (at > front || at < tail) return;
            double a = hash(i, 22) * 2 * Math.PI + t * st.twist, r = radius(at) * (.35 + 1.05 * hash(i, 23));
            Vec3 c = point(at).add(around(a).scale(r));
            if (i % 3 != 0 && toward(c, around(a)) > .5) return;
            // Boulders, drops and moons tumble; crystals and embers point where they fly.
            boolean aimed = st == BreathStyle.FIRE || st == BreathStyle.WATER || st == BreathStyle.ACID || st == BreathStyle.LIGHTNING;
            double spin = t * .35 + i;
            card(c, (.22 + .17 * r) * (.7 + .8 * hash(i, 24)), aimed ? dir : side.scale(Math.cos(spin)).add(up.scale(Math.sin(spin))).add(dir.scale(.4)), i & 7, 2);
        }

        void puff(int i) {
            double k = life(i, 31, 12); if (k < 0) return;
            double at = length * (.35 + .65 * Math.sqrt(hash(i, 32))) + k * 3; if (at > front || at < tail) return;
            Vec3 lean = around(hash(i, 33) * 2 * Math.PI);
            Vec3 c = point(at).add(lean.scale(radius(at) * (.75 + .7 * k))).add(0, k * 1.2, 0);
            if (toward(c, lean) > .4) return;
            card(c, (.6 + .30 * radius(at)) * (.7 + .6 * hash(i, 34)), new Vec3(0, 1, 0), (int) (k * 8), 1);
        }

        void sign(int i) {
            double k = life(i, 41, 13); if (k < 0) return;
            double at = k * length; if (at > front || at < tail || at < 1.5) return;
            Vec3 c = point(at).add(around(i * 2.4 + t * .12).scale(radius(at) * 1.08));
            card(c, .35 + .28 * radius(at), new Vec3(0, 1, 0).add(side.scale(.35 * Math.sin(t * .5 + i))), 3 + (i & 1), 3);
        }

        // ---- the set pieces ---------------------------------------------------------------------------------------

        /** Breathing in: streaks pour into a wobbling ball, it shrinks to a point, and one bright glint warns you. */
        void charge() {
            double u = Math.clamp(s.charge / CHARGE, 0, 1), z = s.scale;
            for (int i = 0; i < 26; i++) {
                double k = (s.charge / 6 + hash(i, 51)) % 1;
                if (s.charge < k * 6 || u > .9) continue;
                double a = hash(i, 52) * 2 * Math.PI, h = hash(i, 53) * 1.7 - .55, far = (1 - k * k) * (2.2 + 2 * hash(i, 54)) * z;
                Vec3 out = around(a).scale(Math.sqrt(Math.max(0, 1 - h * h))).add(dir.scale(h)).normalize();
                Vec3 head = s.mouth.add(out.scale(far)), end = s.mouth.add(out.scale(far + (.4 + .8 * k) * z));
                double w = .045 * z;
                spike(head, end, w, i % 3 == 0 ? st.hot : st.bright); spike(back(head.subtract(out.scale(.1 * z))), back(end.add(out.scale(.16 * z))), w * 2.2, st.ink);
                if (i % 4 == 0) card(head, .16 * z, out, i & 7, 2);
            }
            double gather = u < .84 ? .62 * Math.pow(u / .84, .7) : .62 * (1 - (u - .84) / .16 * .72);
            double r = gather * z * (1 + .08 * Math.sin(s.charge * 2.1));
            burst(s.mouth, r * 2.1, 9, 5);
            ball(s.mouth, r);
            hoop(s.mouth, dir, (1.9 - 1.5 * ((s.charge / 7) % 1)) * z * u, .07 * z, st.mid);
            if (u > .8) glint(s.mouth, 2.6 * z * Math.sin(Math.PI * Math.min(1, (u - .8) / .2 * .9 + .1)));
        }

        void muzzle() {
            if (s.over >= 0) return;
            double z = s.scale, kick = Math.max(0, 1 - t / 5);
            Vec3 c = s.mouth.add(dir.scale(.15 * z));
            if (s.mouth.length() > 1.6) {                                         // a half-dragon looks past their own
                burst(c, (.95 + 1.5 * kick + .12 * Math.sin(t * 2)) * z, 12, 7);
                ball(c, (.42 + .4 * kick) * z);
            }
            for (int i = 0; i < 2; i++) {                                         // shock rings thrown out as it lets go
                double k = (t - i * 2.5) / 9; if (k <= 0 || k >= .8) continue;            // gone before it thins to a hair
                double grow = 1 - Math.pow(1 - k, 2.5);
                hoop(point((.5 + 3.2 * grow) * z), dir, (1 + 3.4 * grow) * z, .34 * z * (1 - k), i == 0 ? st.hot : st.mid);
            }
        }

        void impact() {
            if (s.over > 5) return;
            double r = radius(length * .97), since = t - REACH, z = r * (s.blocked ? 1 : .7);
            Vec3 c = point(length - .25);
            double pop = Math.max(0, 1 - since / 5);
            if (s.blocked) {
                burst(c, z * (1.25 + .8 * pop), 14, 9);
                for (int i = 0; i < 3; i++) {
                    double k = (since / 8 + i / 3.) % 1; if (since < k * 8) continue;
                    hoop(c.subtract(dir.scale(.3 + .5 * k)), dir, z * (.6 + 1.5 * k), z * .16 * (1 - k), i % 2 == 0 ? st.bright : st.mid);
                }
            }
            for (int i = 0; i < 18; i++) {
                double k = life(i, 61, 9); if (k < 0 || t - k * 9 < REACH - 1) continue;
                Vec3 lean = around(hash(i, 62) * 2 * Math.PI), at = c.add(lean.scale(z * (.4 + 1.5 * k))).subtract(dir.scale((s.blocked ? 1.7 : -1.5) * k * (.4 + hash(i, 63))));
                if (i % 3 == 0) card(at.add(0, k * (1 - k) * 2, 0), .2 + .16 * r, lean, i & 7, 2);
                else card(at, (.45 + .32 * r) * (.7 + .6 * hash(i, 64)), lean.add(0, .5, 0), (int) (k * 8), i % 3 == 1 && st.licks > 6 ? 0 : 1);
            }
        }

        void halos() {
            double z = s.scale; int glow = st == BreathStyle.DARKNESS ? st.ink : st.mid;
            if (t < 0) { halo(s.mouth, 2.6 * z * Math.clamp(s.charge / CHARGE, 0, 1), glow, 120); return; }
            int fade = s.over < 0 ? 255 : (int) (255 * Math.max(0, 1 - s.over / FADE));
            if (s.over < 0) halo(s.mouth, 3.2 * z, glow, 110);
            for (double at = Math.max(tail, 3); at < front; at += 4) halo(point(at), radius(at) * 2.1, glow, 34 * fade / 255);
            if (front >= length) halo(point(length - .4), radius(length * .97) * 2.4, glow, 80 * fade / 255);
        }

        // ---- brushes ----------------------------------------------------------------------------------------------

        /** A jagged cartoon star facing the viewer: ink, then colour, then white. It is redrawn on every "twos" step. */
        void burst(Vec3 c, double r, int points, int salt) {
            if (r < .02) return;
            int k = (int) twos * 31 + salt;
            Vec3 view = c.normalize(), x = view.cross(Math.abs(view.y) > .98 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), y = x.cross(view);
            double turn = hash(k, 71) * 2;
            double[] size = {1.14, 1, .72, .44}; int[] tone = {st.ink, st.mid, st.bright, st.hot};
            for (int layer = 0; layer < 4; layer++) {
                Vec3 at = c.add(view.scale((.06 - .02 * layer) * r));
                for (int i = 0; i < points; i++) {
                    double a = turn + i * 2 * Math.PI / points, half = Math.PI / points, far = r * (.62 + .55 * hash(k + i, 72)) * size[layer] + (layer == 0 ? .05 * r : 0), in = r * .42 * size[layer];
                    Vec3 tip = at.add(x.scale(Math.cos(a) * far)).add(y.scale(Math.sin(a) * far));
                    Vec3 l = at.add(x.scale(Math.cos(a - half) * in)).add(y.scale(Math.sin(a - half) * in)), q = at.add(x.scale(Math.cos(a + half) * in)).add(y.scale(Math.sin(a + half) * in));
                    flat(at, l, tip, q, tone[layer]);
                }
            }
        }

        void ball(Vec3 c, double r) {
            Vec3 view = c.normalize(), x = view.cross(new Vec3(0, 1, 0.01)).normalize(), y = x.cross(view);
            double[] size = {1.16, 1, .8, .58}; int[] tone = {st.ink, st.mid, st.bright, st.hot};
            for (int layer = 0; layer < 4; layer++) {
                Vec3 at = c.subtract(view.scale((.1 + .03 * layer) * r));
                for (int i = 0; i < BALL; i += 2) {
                    Vec3[] p = new Vec3[3];
                    for (int j = 0; j < 3; j++) { double a = (i + j) * 2 * Math.PI / BALL; p[j] = at.add(x.scale(Math.cos(a) * r * size[layer])).add(y.scale(Math.sin(a) * r * size[layer])); }
                    flat(at, p[0], p[1], p[2], tone[layer]);
                }
            }
        }

        void glint(Vec3 c, double r) {
            Vec3 view = c.normalize(), x = view.cross(new Vec3(0, 1, 0.01)).normalize(), y = x.cross(view), at = c.subtract(view.scale(.5 * s.scale));
            for (int i = 0; i < 4; i++) {
                Vec3 a = i % 2 == 0 ? x : y, b = i % 2 == 0 ? y : x; double sign = i < 2 ? 1 : -1, far = r * (i % 2 == 0 ? 1.35 : 1);
                spike(at.subtract(a.scale(sign * r * .05)), at.add(a.scale(sign * far)), r * .09, st == BreathStyle.DARKNESS ? st.ink : 0xffffff);
                Vec3 b0 = at.add(view.scale(.05 * s.scale));
                spike(b0.subtract(a.scale(sign * r * .1)), b0.add(a.scale(sign * far * 1.12)), r * .17, st.mid);
            }
        }

        /** A ring standing across the flow, with an ink line on both sides. Seen from its edge it would be a bare stick, so there it thins out and goes. */
        void hoop(Vec3 c, Vec3 axis, double r, double wide, int color) {
            double facing = Math.abs(axis.dot(c.normalize()));
            wide *= Math.clamp((facing - .16) * 5, 0, 1);
            if (r <= wide || wide < .01) return;
            int n = 28;
            double line = .03 + wide * .22;
            for (int i = 0; i < n; i++) {
                Vec3 a = around(i * 2 * Math.PI / n), b = around((i + 1) * 2 * Math.PI / n), dish = axis.scale(-wide * .5), rim = axis.scale(line);
                flat(c.add(a.scale(r - wide)), c.add(b.scale(r - wide)), c.add(b.scale(r)).add(dish), c.add(a.scale(r)).add(dish), color);
                flat(back(c.add(a.scale(r - wide - line)).add(rim)), back(c.add(b.scale(r - wide - line)).add(rim)),
                    back(c.add(b.scale(r + line)).add(dish).subtract(rim)), back(c.add(a.scale(r + line)).add(dish).subtract(rim)), st.ink);
            }
        }

        /** A line that always shows its broad side to the viewer. */
        void beam(Vec3 a, Vec3 b, double w, int color) {
            Vec3 x = b.subtract(a).cross(a).normalize().scale(w);
            flat(a.subtract(x), a.add(x), b.add(x), b.subtract(x), color);
        }
        void beamBack(Vec3 a, Vec3 b, double w, int color) { beam(back(a), back(b), w, color); }
        void spike(Vec3 a, Vec3 b, double w, int color) {
            Vec3 x = b.subtract(a).cross(a).normalize().scale(w);
            flat(a.subtract(x), a.add(x), b, b, color);
        }
        /** A little further from the viewer, so ink lies behind its colour. */
        Vec3 back(Vec3 p) { return p.scale(1 + .06 / Math.max(.5, p.length())); }

        /** One 32x32 picture from the lower half of the sheet, turned so its top points along {@code top}. */
        void card(Vec3 c, double half, Vec3 top, int column, int row) {
            double away = c.length();
            if (away < .9) return;                                                // never slap one flat across the eyes
            half = Math.min(half, away * .24);
            Vec3 view = c.scale(1 / away), y = top.subtract(view.scale(top.dot(view)));
            y = y.lengthSqr() < 1e-4 ? view.cross(new Vec3(1, 0, 0)).normalize() : y.normalize();
            Vec3 x = view.cross(y).scale(half); y = y.scale(half);
            float u = Math.clamp(column, 0, 7) * 32 + .02f, v = 128 + row * 32 + .02f, e = 31.96f;
            quad(c.subtract(x).add(y), c.add(x).add(y), c.add(x).subtract(y), c.subtract(x).subtract(y), u, v, u + e, v, u + e, v + e, u, v + e, 0xffffff, 255);
        }

        void halo(Vec3 c, double half, int color, int alpha) {
            double away = c.length(); if (away < 1.5 || alpha <= 0) return;
            Vec3 view = c.scale(1 / away), x = view.cross(new Vec3(0, 1, .01)).normalize().scale(half), y = x.cross(view);
            quad(c.subtract(x).add(y), c.add(x).add(y), c.add(x).subtract(y), c.subtract(x).subtract(y), 32.1f, 224.1f, 63.9f, 224.1f, 63.9f, 255.9f, 32.1f, 255.9f, color, (int) (alpha * Math.min(1, (away - 1.5) / 4)));
        }

        void flat(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) { quad(a, b, c, d, 16, 240, 16, 240, 16, 240, 16, 240, color, 255); }

        /** Every quad is wound to face the viewer, or the game would shade it as an unlit back. */
        void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, float ua, float va, float ub, float vb, float uc, float vc, float ud, float vd, int color, int alpha) {
            Vec3 normal = c.subtract(a).cross(d.subtract(b));
            if (normal.dot(a.add(c)) <= 0) { put(a, ua, va, color, alpha); put(b, ub, vb, color, alpha); put(c, uc, vc, color, alpha); put(d, ud, vd, color, alpha); }
            else { put(d, ud, vd, color, alpha); put(c, uc, vc, color, alpha); put(b, ub, vb, color, alpha); put(a, ua, va, color, alpha); }
        }
        void put(Vec3 p, float u, float v, int color, int alpha) {
            out.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(color >> 16 & 255, color >> 8 & 255, color & 255, alpha)
                .setUv(u / 256f, v / 256f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        }

        double hash(int a, int b) {
            int h = a * 0x9E3779B1 ^ b * 0x85EBCA77 ^ s.seed * 0xC2B2AE3D; h ^= h >>> 15; h *= 0x2C1B3C6D; h ^= h >>> 12; h *= 0x297A2D39; h ^= h >>> 15;
            return (h & 0xffffff) / (double) 0x1000000;
        }
    }
}
