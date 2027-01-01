package eternia.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import eternia.world.SkillWeatherClient;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

/**
 * A falling star and its landing ({@link eternia.forging.Starfall}), drawn like the dragons' breath: a solid cartoon in
 * nested bands of colour, finely painted, and the light and the great blast round it from the painted spell pictures ({@link FxArt}). The burning tail is white at the head and
 * runs through cyan and blue into violet and rose. No particles. Art: tools/generate_starfall.py.
 */
final class StarfallFx {
    private StarfallFx() {}
    private static final Identifier SHEET = SpellFxRenderer.tex("starfall");
    /** The bands of the fire from the outside in, at the head and at the end of the tail. */
    private static final int[] HEAD = {0x2440d8, 0x2f8bff, 0x3fdcff, 0xb8f9ff, 0xffffff}, TAIL = {0x7a2cf0, 0xc45cff, 0xff72e0, 0xffb4e6, 0xfff2c0};
    private static final int INK = 0x1b1250, CYAN = 0x6ff0ff, ROSE = 0xff7fd6, GOLD = 0xffdf7a, WHITE = 0xffffff;
    private static final int SIDES = 28;

    /** The painted plume behind it, and the painted blast, shock wave and torn ground of the landing. All places are relative to the landing. */
    private static void paint(SubmitNodeCollector out, PoseStack pose, SpellFxRenderer.State s) {
        float t = s.t;
        if (s.kind == SpellFx.FALLING_STAR) {
            Vec3 way = SpellFx.starPath(s.yaw, 1).normalize(), at = SpellFx.starPath(s.yaw, Math.max(0, s.life - t)); int n = VisualSettings.count(3, 7);
            for (int i = 0; i < n; i++) {                                            // tongues of painted fire torn off the tail
                float k = (t / 11 + i / (float) n) % 1; double turn = i * 2.4 + t * .1; Vec3 side = way.cross(new Vec3(0, 1, 0)).normalize(), off = side.scale(Math.cos(turn)).add(side.cross(way).scale(Math.sin(turn))).scale(2.4); Vec3 a = at.add(off).add(way.scale(-1 + k * 26)), b = a.add(way.scale(12 + 6 * k)).add(off.scale(.8));
                FxArt.along(out, pose, s, FxArt.FIRE[i & 1], (int) (t * 1.2f + i * 9) % 32, (i & 2) == 0, (float) a.x, (float) a.y, (float) a.z, (float) b.x, (float) b.y, (float) b.z, 4.4f - 1.5f * k, Pen.mix(0x35b4ff, 0xe050e8, k), .8f * (1 - k), .8f * (1 - k));
            }
            return;
        }
        if (t < 30) for (int i = 0; i < 3; i++) {                                    // the blast: the sky breaks into blue and violet shards, with a flare between them
            float k = (t - i * 2) / 26; if (k < 0 || k >= 1) continue; double a = i * 2.6 + s.yaw;
            FxArt.facing(out, pose, s, (i & 1) == 0 ? FxArt.air(eternia.power.Vfx.Theme.SPACE).sheet() : FxArt.air(eternia.power.Vfx.Theme.LIGHT).sheet(), 1 + (int) (k * 14), i == 0 ? 0 : (float) Math.cos(a) * 4.5f, i == 0 ? 4 : 2.6f + i, i == 0 ? 0 : (float) Math.sin(a) * 4.5f, (i == 0 ? 10 : 6.5f) * (.6f + .4f * (float) Math.sqrt(k)), i, i == 0 ? 0x58d8ff : 0xe08cff, Math.min(1, (1 - k) * 2.2f));
        }
        if (t < 20) { float k = t / 20, r = 3 + 21 * SpellFxRenderer.ease(k); FxArt.ring(out, pose, FxArt.SHOCK, 0, .3f, 0, FxArt.EAST, FxArt.SOUTH, r * .55f, r, 3, 0, 0x5fdcff, 1 - k * k); }
        if (t < 90) FxArt.flat(out, pose, FxArt.CRACKS, 0, .06f, 9 * Math.min(1, t / 5), s.yaw, 0x46c8ff, Math.min(1, (90 - t) / 50));
        if (t < 12) FxArt.facing(out, pose, s, FxArt.ZAP, (int) (t / 12 * 8), 0, 2, 0, 11, t < 6 ? 0 : 1, 0xa8f0ff, .9f);
    }

    static boolean draws(int kind) { return kind == SpellFx.FALLING_STAR || kind == SpellFx.STAR_IMPACT; }

    static void draw(SubmitNodeCollector out, PoseStack pose, SpellFxRenderer.State s) {
        if (s.t > s.life) return;
        paint(out, pose, s);
        pose.pushPose();
        pose.translate(s.ex, s.ey, s.ez);   // every point below is relative to the viewer's eye
        boolean falls = s.kind == SpellFx.FALLING_STAR;
        if (falls || s.t < 75) out.submitCustomGeometry(pose, RenderTypes.entityCutout(SHEET, false), (p, b) -> { var pen = new Pen(p, b, s); if (falls) pen.fall(); else pen.land(); });
        out.submitCustomGeometry(pose, Glow.type(SHEET), (p, b) -> { var pen = new Pen(p, b, s); if (falls) pen.fallLight(); else pen.landLight(); });
        pose.popPose();
    }

    private static final class Pen {
        final PoseStack.Pose pose; final VertexConsumer out; final SpellFxRenderer.State s;
        final float t; final int twos;
        /** The landing place. */
        final Vec3 spot;
        /** Along the tail, and two directions across it. */
        Vec3 axis, side, up;

        Pen(PoseStack.Pose pose, VertexConsumer out, SpellFxRenderer.State s) {
            this.pose = pose; this.out = out; this.s = s; t = s.t; twos = (int) (t / 1.6f);   // hand-drawn things change about 12 times a second
            spot = new Vec3(-s.ex, -s.ey, -s.ez);
            Vec3 from = SpellFx.starPath(s.yaw, 1);
            aim(s.kind == SpellFx.FALLING_STAR ? from.normalize() : new Vec3(0, 1, 0));
        }
        void aim(Vec3 way) {
            axis = way;
            side = way.cross(Math.abs(way.y) > .98 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(); up = side.cross(way);
        }
        Vec3 head(float at) { return spot.add(SpellFx.starPath(s.yaw, Math.max(0, s.life - at))); }
        Vec3 around(double a) { return side.scale(Math.cos(a)).add(up.scale(Math.sin(a))); }

        // ---- the fall ---------------------------------------------------------------------------------------------

        static final double LONG = 44, WIDE = 3;

        void fall() {
            Vec3 at = head(t);
            fire(at, LONG * Math.min(1, .25 + t / 14), WIDE, 1);
            rock(at, 1.7);
            for (int k = 0; k < 3; k++) {                                            // ribbons of light wound round the tail
                Vec3 last = null; int n = 34;
                for (int i = 0; i <= n; i++) {
                    double q = i / (double) n, a = k * 2.094 + q * 9 - t * .5;
                    Vec3 p = at.add(axis.scale(1 + q * 36)).add(around(a).scale(WIDE * (1.15 + .5 * Math.sin(q * 3)) * (1 - q * .5)));
                    if (last != null) { flame(last, p, .62 * Math.sin(Math.PI * Math.pow(i / (n + 1.), .6)), k * 21, (float) (i * 9 - t * 11), k == 0 ? CYAN : k == 1 ? ROSE : GOLD); }
                    last = p;
                }
            }
            for (int n = (int) (t / 9); n >= 0 && t - n * 9 < 18; n--) {             // rings of broken air left hanging in its path
                double k = (t - n * 9) / 18;
                hoop(head(n * 9), 3.2 + 6.5 * (1 - Math.pow(1 - k, 2.2)), .85 * (1 - k), n % 2 == 0 ? 0xd8fdff : 0x9fb4ff);
            }
            for (int i = 0; i < 12; i++) {                                           // pieces that break off and burn up behind it
                double every = 16 + i % 4 * 5, k = (t + hash(i, 5) * every) / every; int go = (int) k; k -= go;
                double far = 1.5 + k * 26; Vec3 lean = around(hash(i * 91 + go, 6) * 6.283);
                Vec3 p = at.add(axis.scale(far)).add(lean.scale(1.6 + k * 5));
                spike(p, p.add(axis.scale(4 * (1 - k) + 1)).add(lean.scale(-.5)), .3 * (1 - k) + .05, i % 3 == 0 ? GOLD : CYAN);
                card(p, .75 * (1 - k * .7), lean, 2 + i % 2);
            }
            int many = SkillWeatherClient.share(56);
            for (int i = 0; i < many; i++) {                                         // stars left along the way, twinkling as they go out
                double born = Math.floor((t - i * 28. / many) / 28) * 28 + i * 28. / many, age = (t - born) / 28;
                if (born < 0 || age >= 1) continue;
                int id = i + (int) (born / 28) * 97;
                Vec3 p = head((float) born).add(around(hash(id, 1) * 6.283).scale(.8 + hash(id, 2) * 3.4)).add(axis.scale(hash(id, 3) * 3)).add(0, -age * age * 3, 0);
                star(p, (.55 + 1.1 * hash(id, 4)) * (1 - age), id);
            }
        }
        void fallLight() {
            Vec3 at = head(t); double beat = 1 + .1 * Math.sin(t * 1.9);
            halo(at, 34 * beat, 0x3f8cff, 70); halo(at, 14 * beat, CYAN, 100); halo(at, 6 * beat, WHITE, 120);
            for (int i = 1; i < 9; i++) halo(at.add(axis.scale(i * 6)), 7.5 - i * .5, mix(0x46c8ff, 0xd04ae0, i / 9.), 90 - i * 8);
            glint(at, 17 * beat, 255);
            double near = Math.clamp((t - s.life + 30) / 30, 0, 1);                  // the ground lights up before it lands
            if (near > 0) halo(spot, 5 + 13 * near, CYAN, (int) (170 * near * near));
        }

        /** Nested teardrops of fire that trail from {@code at} along the axis. Only the half turned away from the viewer is drawn, so the bands never hide each other. */
        void fire(Vec3 at, double length, double wide, double nose) {
            double[] thick = {1.06, .96, .76, .56, .36}, reach = {1, .95, .78, .58, .4};
            for (int layer = 0; layer < 5; layer++) {
                double len = length * reach[layer], front = wide * 1.15 * thick[layer] * nose;
                int parts = 26 - layer * 2;
                Vec3[] a = null; double xa = 0;
                for (int j = 0; j <= parts; j++) {
                    double q = j / (double) parts, x = -front + (len + front) * q * (.35 + .65 * q);   // closer together at the head
                    Vec3[] b = new Vec3[SIDES + 1];
                    double r = wide * thick[layer] * (x < 0 ? Math.sqrt(Math.max(0, 1 - x * x / (front * front))) : Math.pow(Math.max(0, 1 - x / len), .8));
                    for (int i = 0; i <= SIDES; i++) {
                        int k = i % SIDES; double lump = 1 + .3 * Math.min(1, Math.max(0, x) / 6) * (lump(x * .35 - t * .8, k, layer) * 2 - 1);
                        b[i] = at.add(axis.scale(x)).add(around(k * 6.2832 / SIDES + x * .06).scale(r * lump));
                    }
                    if (a != null) {
                        double far = Math.clamp((xa + x) * .5 / len, 0, 1);
                        int panel = Math.clamp((int) (far * 4.2 - .3 + layer * .1), 0, 3), color = mix(HEAD[layer], TAIL[layer], Math.pow(Math.clamp((xa + x) * .5 / length, 0, 1), .8));
                        Vec3 mid = at.add(axis.scale(xa));
                        float v0 = (float) (xa * 7 - t * 13), v1 = (float) (x * 7 - t * 13), drop = (float) Math.floor(v0 / 128) * 128;
                        v0 -= drop; v1 -= drop;
                        if (v1 > 128) { v0 -= v1 - 128; v1 = 128; if (v0 < 0) v0 = 0; }
                        for (int i = 0; i < SIDES; i++) {
                            Vec3 normal = b[i].subtract(a[i]).cross(b[i + 1].subtract(a[i])), outward = b[i].add(b[i + 1]).scale(.5).subtract(mid);
                            if (j == 1) outward = axis.scale(-1);
                            if (normal.dot(outward) < 0) normal = normal.scale(-1);
                            if (normal.dot(a[i].add(b[i + 1])) <= 0) continue;
                            float u0 = panel * 64 + 64f * i / SIDES, u1 = panel * 64 + 64f * (i + 1) / SIDES;
                            quad(a[i], a[i + 1], b[i + 1], b[i], u0, v0, u1, v0, u1, v1, u0, v1, color, 255);
                        }
                    }
                    a = b; xa = x;
                }
            }
        }

        /** The stone itself: a lumpy ball of twelve by six flat faces, cracked and glowing, tumbling end over end. */
        void rock(Vec3 at, double r) {
            var turn = new org.joml.Quaternionf().rotationXYZ(t * .21f, t * .13f, t * .17f);
            int lon = 10, lat = 6; Vec3[][] p = new Vec3[lat + 1][lon + 1];
            for (int i = 0; i <= lat; i++) for (int j = 0; j <= lon; j++) {
                double a = Math.PI * i / lat, b = 6.2832 * (j % lon) / lon, k = r * (.8 + .4 * hash(i == 0 || i == lat ? i : i * 20 + j % lon, 8));
                var v = turn.transform(new org.joml.Vector3f((float) (Math.sin(a) * Math.cos(b) * k), (float) (Math.cos(a) * k), (float) (Math.sin(a) * Math.sin(b) * k)));
                p[i][j] = at.add(v.x, v.y, v.z);
            }
            for (int i = 0; i < lat; i++) for (int j = 0; j < lon; j++) {
                Vec3 mid = p[i][j].add(p[i + 1][j + 1]).add(p[i + 1][j]).add(p[i][j + 1]).scale(.25);
                if (mid.subtract(at).dot(mid) > 0) continue;                         // the far side
                float u = j % 5 * 12.8f, v = 160 + i * 10.6f;
                double light = .72 + .28 * mid.subtract(at).normalize().dot(axis.scale(-1));
                quad(p[i][j], p[i][j + 1], p[i + 1][j + 1], p[i + 1][j], u, v, u + 12.7f, v, u + 12.7f, v + 10.5f, u, v + 10.5f, mix(0x9a86d8, WHITE, light), 255);
            }
        }

        // ---- the landing ------------------------------------------------------------------------------------------

        void land() {
            if (t < 34) {                                                            // a column of the same fire shoots back up
                double k = t / 34, grow = Math.min(1, t / 4);
                fire(spot.add(0, .4, 0), 46 * grow * (1 - .3 * k), 3.4 * Math.pow(1 - k, .7), .4);
            }
            if (t < 9) burst(spot.add(0, 1.2, 0), (4 + 9 * Math.min(1, t / 3)) * Math.min(1, (9 - t) / 4));
            aim(new Vec3(0, 1, 0));
            for (int i = 0; i < 3; i++) {                                            // shock rings over the ground
                double k = (t - i * 4) / 20; if (k <= 0 || k >= 1) continue;
                hoop(spot.add(0, .35 + i * 1.5, 0), 1 + (19 - i * 5) * (1 - Math.pow(1 - k, 2.6)), (1.9 - i * .4) * (1 - k), i == 0 ? 0xd8fdff : i == 1 ? ROSE : CYAN);
            }
            if (t < 22) for (int i = 0; i < 18; i++) {                               // a crown of light, thrown out and pulled back in
                double k = t / (13 + 9 * hash(i, 21)); if (k >= 1) continue;
                double tall = (6 + 9 * hash(i, 22)) * Math.sin(Math.PI * Math.sqrt(k)), lean = .35 + .75 * hash(i, 23);
                Vec3 way = around(i * 6.2832 / 18 + hash(i, 24) * .3).scale(Math.cos(lean)).add(0, Math.sin(lean), 0), foot = spot.add(way.scale(.8)), tip = foot.add(way.scale(tall));
                double w = .75 * (1 - k * .6);
                spike(back(back(foot)), tip.add(way.scale(.5)), w + .2, INK); spike(back(foot), tip, w, i % 3 == 0 ? ROSE : 0x36b8ff); spike(foot, foot.add(way.scale(tall * .72)), w * .55, WHITE);
            }
            int puffs = SkillWeatherClient.share(30);
            for (int i = 0; i < puffs; i++) {                                        // billows of night-coloured smoke roll away
                double k = (t - 1 - 5 * hash(i, 31)) / (34 + 22 * hash(i, 32)); if (k <= 0 || k >= 1) continue;
                double far = 1.5 + (6 + 6 * hash(i, 33)) * (1 - Math.pow(1 - k, 3));
                Vec3 p = spot.add(around(i * 2.4).scale(far)).add(0, .2 + k * (1 + 3 * hash(i, 34)), 0);
                card(p, (1.1 + 1.2 * hash(i, 35)) * Math.min(1, k * 7) * (1 - .3 * k), new Vec3(0, 1, 0).add(around(i * 2.4).scale((hash(i, 36) - .5) * 1.5)), 4 + Math.min(3, (int) (k * 4.2)));
            }
            for (int i = 0; i < 14; i++) {                                           // glowing splinters fly in arcs, each with its own tail
                double go = .3 + .32 * hash(i, 41), rise = .55 + .5 * hash(i, 42); Vec3 way = around(i * 2.4 + 1);
                Vec3 p = arc(way, go, rise, t), q = arc(way, go, rise, Math.max(0, t - 4));
                if (p.y < spot.y - .4 || t > 45) continue;
                if (t > 1) { spike(p, q, .24, i % 2 == 0 ? CYAN : GOLD); spike(back(p), back(q), .38, INK); }
                card(p, .5, way, 2 + i % 2);
            }
            int many = SkillWeatherClient.share(36);
            for (int i = 0; i < many; i++) {                                         // and stars drift back down
                double life = 34 + 38 * hash(i, 51), k = t / life; if (k >= 1) continue;
                Vec3 p = spot.add(around(hash(i, 52) * 6.283).scale((2 + 10 * hash(i, 53)) * (1 - Math.pow(1 - k, 3)))).add(0, 1 + (4 + 12 * hash(i, 54)) * Math.sin(Math.PI * Math.min(1, .15 + k * .85)), 0);
                star(p, (.4 + .8 * hash(i, 55)) * Math.min(1, (1 - k) * 2), i);
            }
        }
        private Vec3 arc(Vec3 way, double go, double rise, double at) { return spot.add(way.scale(go * at)).add(0, .5 + rise * at - .026 * at * at, 0); }

        void landLight() {
            double flash = Math.max(0, 1 - t / 22);
            if (flash > 0) { halo(spot.add(0, 1.5, 0), 30, 0x3f8cff, (int) (150 * flash)); halo(spot.add(0, 1.5, 0), 15, CYAN, (int) (220 * flash)); halo(spot.add(0, 1.5, 0), 8, WHITE, (int) (255 * flash)); }
            if (t < 14) glint(spot.add(0, 1.5, 0), 26 * Math.sin(Math.PI * Math.min(1, .3 + t / 20)), (int) (255 * (1 - t / 14)));
            // While the stone is hot a thin shaft of light marks it. It goes out with the heat, or when the stone is dug up.
            if (s.hidden) return;
            double left = Math.clamp((s.life - t) / s.life, 0, 1), start = Math.clamp((t - 14) / 20, 0, 1), beat = .85 + .15 * Math.sin(t * .13);
            if (start <= 0) return;
            Vec3 view = spot.multiply(1, 0, 1); if (view.lengthSqr() < 1) return;
            Vec3 x = view.normalize().cross(new Vec3(0, 1, 0));
            for (int i = 0; i < 2; i++) {
                double w = (i == 0 ? 1.3 : .4) * (.4 + .6 * left), tall = 34; int a = (int) ((i == 0 ? 120 : 190) * start * beat * Math.min(1, left * 3));
                Vec3 foot = spot.add(0, .3, 0), top = foot.add(0, tall, 0);
                shaft(foot, top, x.scale(w), i == 0 ? 0x48c8ff : 0xe8ffff, a);
            }
            halo(spot, 2.6 * beat, CYAN, (int) (110 * start * left));
        }
        /** Soft at both edges and gone at the top. */
        void shaft(Vec3 a, Vec3 b, Vec3 x, int color, int alpha) {
            float u = 160.5f, v = 192;                                               // the middle line of the round glow, stretched
            for (int k = 0; k < 6; k++) {
                Vec3 p = a.lerp(b, k / 6.), q = a.lerp(b, (k + 1) / 6.); int c0 = (int) (alpha * (1 - k / 6.)), c1 = (int) (alpha * (1 - (k + 1) / 6.));
                put(p.subtract(x), 128.5f, v, color, c0); put(p.add(x), 191.5f, v, color, c0); put(q.add(x), 191.5f, v, color, c1); put(q.subtract(x), 128.5f, v, color, c1);
                put(q.subtract(x), 128.5f, v, color, c1); put(q.add(x), 191.5f, v, color, c1); put(p.add(x), 191.5f, v, color, c0); put(p.subtract(x), 128.5f, v, color, c0);
            }
        }

        // ---- brushes ----------------------------------------------------------------------------------------------

        void star(Vec3 p, double size, int id) {
            if (size < .06) return;
            size *= .72 + .28 * Math.sin(t * .9 + id * 2.1);
            card(p, size, new Vec3(0, 1, 0), id % 3 == 0 ? 1 : 0);
        }

        /** The painted flash facing the viewer, the other drawing of it on every "twos" step. */
        void burst(Vec3 c, double r) {
            Vec3 view = c.normalize(), x = across(view), y = x.cross(view); double a = twos * 2.4, cos = Math.cos(a) * r * 1.2, sin = Math.sin(a) * r * 1.2; float u = (twos & 1) == 0 ? 64.2f : 192.2f, v = 160.2f, e = 63.6f;
            Vec3 i = x.scale(cos).add(y.scale(sin)), j = y.scale(cos).subtract(x.scale(sin));
            quad(c.subtract(i).add(j), c.add(i).add(j), c.add(i).subtract(j), c.subtract(i).subtract(j), u, v, u + e, v, u + e, v + e, u, v + e, WHITE, 255);
        }
        /** A ring across the axis with an ink line on both sides; it thins out where it would be seen from its edge. */
        void hoop(Vec3 c, double r, double wide, int color) {
            wide *= Math.clamp((Math.abs(axis.dot(c.normalize())) - .04) * 6, .25, 1);
            if (wide < .02 || r <= wide) return;
            int n = 32; double line = .04 + wide * .2;
            for (int i = 0; i < n; i++) {
                Vec3 a = around(i * 6.2832 / n), b = around((i + 1) * 6.2832 / n), dish = axis.scale(wide * .6);
                quad(c.add(a.scale(r - wide)), c.add(b.scale(r - wide)), c.add(b.scale(r)).add(dish), c.add(a.scale(r)).add(dish), 4, i * 4, 4, i * 4 + 4, 20, i * 4 + 4, 20, i * 4, color, 255);
                flat(back(c.add(a.scale(r - wide - line))), back(c.add(b.scale(r - wide - line))), back(c.add(b.scale(r + line)).add(dish)), back(c.add(a.scale(r + line)).add(dish)), INK);
            }
        }
        /** Four long rays of light, as from a lens. */
        void glint(Vec3 c, double r, int alpha) {
            Vec3 view = c.normalize(), x = across(view), y = x.cross(view); c = c.subtract(view.scale(2));
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4 + .12, far = r * (i % 4 == 0 ? 1.5 : i % 2 == 0 ? 1 : .45), w = r * .035;
                Vec3 way = x.scale(Math.cos(a)).add(y.scale(Math.sin(a))), over = x.scale(-Math.sin(a)).add(y.scale(Math.cos(a)));
                ray(c, way.scale(far), over.scale(w * 2.6), 0x66d8ff, alpha / 2); ray(c, way.scale(far * .8), over.scale(w), WHITE, alpha);
            }
        }
        private void ray(Vec3 c, Vec3 far, Vec3 w, int color, int alpha) {
            Vec3[] p = {c.subtract(w), c.add(w), c.add(far), c.add(far)}; boolean flip = p[2].subtract(p[0]).cross(p[1].subtract(p[0])).dot(c) < 0;
            for (int i = 0; i < 4; i++) { int k = flip ? 3 - i : i; put(p[k], 240, 240, color, k < 2 ? alpha : 0); }
        }
        static Vec3 across(Vec3 view) { return view.cross(new Vec3(0, 1, .01)).normalize(); }
        /** A strip of torn fire that shows its broad side: a third of a panel wide, with a white-hot thread down its middle. */
        void flame(Vec3 a, Vec3 b, double w, float u, float v, int color) {
            v -= (float) Math.floor(v / 128) * 128; if (v > 118) v = 118;
            Vec3 x = b.subtract(a).cross(a).normalize().scale(w), thin = x.scale(.22);
            quad(a.subtract(x), a.add(x), b.add(x), b.subtract(x), 128 + u, v, 149 + u, v, 149 + u, v + 9, 128 + u, v + 9, color, 255);
            Vec3 c = a.scale(.997), d = b.scale(.997);
            quad(c.subtract(thin), c.add(thin), d.add(thin), d.subtract(thin), 64 + u, v, 72 + u, v, 72 + u, v + 9, 64 + u, v + 9, WHITE, 255);
        }
        void spike(Vec3 a, Vec3 b, double w, int color) { Vec3 x = b.subtract(a).cross(a).normalize().scale(w); flat(a.subtract(x), a.add(x), b, b, color); }
        /** A little further from the viewer, so ink lies behind its colour. */
        static Vec3 back(Vec3 p) { return p.scale(1 + .12 / Math.max(.5, p.length())); }
        /** One 32x32 picture, turned so its top points along {@code top}. */
        void card(Vec3 c, double half, Vec3 top, int column) {
            double away = c.length(); if (away < .9 || half < .03) return;          // never slap one flat across the eyes
            half = Math.min(half, away * .24);
            Vec3 view = c.scale(1 / away), y = top.subtract(view.scale(top.dot(view)));
            y = y.lengthSqr() < 1e-4 ? across(view) : y.normalize();
            Vec3 x = view.cross(y).scale(half); y = y.scale(half);
            float u = column * 32 + .13f, v = 128.13f, e = 31.74f;
            quad(c.subtract(x).add(y), c.add(x).add(y), c.add(x).subtract(y), c.subtract(x).subtract(y), u, v, u + e, v, u + e, v + e, u, v + e, WHITE, 255);
        }
        void halo(Vec3 c, double half, int color, int alpha) {
            double away = c.length(); if (away < 1.5 || alpha <= 0) return;
            Vec3 view = c.scale(1 / away), x = across(view).scale(half), y = x.cross(view);
            quad(c.subtract(x).add(y), c.add(x).add(y), c.add(x).subtract(y), c.subtract(x).subtract(y), 128.1f, 160.1f, 191.9f, 160.1f, 191.9f, 223.9f, 128.1f, 223.9f, color, (int) (Math.min(255, alpha) * Math.min(1, (away - 1.5) / 6)));
        }
        void flat(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) { quad(a, b, c, d, 240, 240, 240, 240, 240, 240, 240, 240, color, 255); }
        /** Every quad is wound to face the viewer, or the game would shade it as an unlit back. */
        void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, float ua, float va, float ub, float vb, float uc, float vc, float ud, float vd, int color, int alpha) {
            if (c.subtract(a).cross(d.subtract(b)).dot(a.add(c)) <= 0) { put(a, ua, va, color, alpha); put(b, ub, vb, color, alpha); put(c, uc, vc, color, alpha); put(d, ud, vd, color, alpha); }
            else { put(d, ud, vd, color, alpha); put(c, uc, vc, color, alpha); put(b, ub, vb, color, alpha); put(a, ua, va, color, alpha); }
        }
        void put(Vec3 p, float u, float v, int color, int alpha) {
            out.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(color >> 16 & 255, color >> 8 & 255, color & 255, alpha)
                .setUv(u / 256f, v / 256f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        }
        static int mix(int a, int b, double k) {
            int c = 0; for (int i = 16; i >= 0; i -= 8) c |= (int) ((a >> i & 255) + ((b >> i & 255) - (a >> i & 255)) * k) << i;
            return c;
        }
        /** The lumps of the fire, running smoothly from side to side. */
        static double lump(double x, int k, int layer) { double f = k % 4 / 4.; f = f * f * (3 - 2 * f); return wave(x, k / 4 * 3 + layer) * (1 - f) + wave(x, (k / 4 + 1) % (SIDES / 4) * 3 + layer) * f; }
        /** Smooth random numbers along x, one row for every k. */
        static double wave(double x, int k) { int i = (int) Math.floor(x); double f = x - i; f = f * f * (3 - 2 * f); return hash(i, k + 100) * (1 - f) + hash(i + 1, k + 100) * f; }
        static double hash(int a, int b) {
            int h = a * 0x9E3779B1 ^ b * 0x85EBCA77; h ^= h >>> 15; h *= 0x2C1B3C6D; h ^= h >>> 12; h *= 0x297A2D39; h ^= h >>> 15;
            return (h & 0xffffff) / (double) 0x1000000;
        }
    }
}
