package eternia.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import eternia.power.Vfx.Theme;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;

/**
 * The painted, moving pictures of spell effects and how each is laid into the world: flames, explosions, smoke, lightning,
 * splashes, ice, rock, blades and shock waves. {@code tools/generate_fx_art.py} paints them. Both the plain effect
 * ({@link SpellFxRenderer}) and the show around it ({@link Flourish}) use these. All places are relative to the effect.
 */
final class FxArt {
    private FxArt() {}

    /** A sheet of pictures, read row by row. */
    record Sheet(Identifier tex, int cols, int rows) {
        Sheet(String name, int cols, int rows) { this(SpellFxRenderer.tex("art/" + name), cols, rows); }
        int count() { return cols * rows; }
        float u(int frame) { return (float) (frame % cols) / cols; }
        float v(int frame) { return (float) (frame / cols % rows) / rows; }
    }
    static final Sheet[] FIRE = {new Sheet("fire_0", 8, 4), new Sheet("fire_1", 8, 4)}, BOOM = {new Sheet("boom_0", 6, 4), new Sheet("boom_1", 6, 4)};
    static final Sheet BOLT = new Sheet("bolt", 8, 1), ZAP = new Sheet("zap", 4, 2), SPLASH = new Sheet("splash", 4, 4),
        SLASH = new Sheet("slash", 1, 4), SHOCK = new Sheet("shock", 1, 1), SURGE = new Sheet("surge", 1, 1), BEAM = new Sheet("beam", 1, 1),
        ICE = new Sheet("ice", 4, 1), ROCK = new Sheet("rock", 1, 1), CRACKS = new Sheet("cracks", 1, 1), SWIRL = new Sheet("swirl", 1, 1),
        SHAFT = new Sheet("shaft", 1, 1), FLOW = new Sheet("flow", 1, 1), GALE = new Sheet("gale", 1, 1), GRIT = new Sheet("grit", 1, 1), ZONE = new Sheet("zone", 1, 1), PATH = new Sheet("path", 1, 1);
    /** What an element leaves in the air where others would leave a cloud: a picture of its own for each. {@code foot}: how far its middle stands over the ground, in half pictures; {@code many} and {@code big} beside the round puff; {@code thick}: how solid at least; {@code rolls}: any way up will do. */
    record Air(Sheet sheet, float foot, float many, float big, float thick, boolean rolls) { Air(String name, float foot, float many, float big, float thick, boolean rolls) { this(new Sheet(name, 4, 4), foot, many, big, thick, rolls); } }
    private static final Air FUMES = new Air(BOOM[1], .68f, .7f, 1, .75f, false), FROST = new Air("frost", .55f, .9f, .85f, .9f, false), STATIC = new Air("static", .5f, .8f, 1.1f, .95f, false), SPRAY = new Air("spray", .8f, .35f, 2, .9f, false),
        DUST = new Air("dust", .8f, .5f, 1.6f, .85f, false), GUST = new Air("gust", .5f, .7f, 1.3f, .85f, false), FLARE = new Air("flare", .6f, .45f, 1.4f, .95f, false), WISP = new Air("wisp", .88f, .25f, 1.8f, .9f, false),
        PULSE = new Air("pulse", .6f, .4f, 1.6f, .9f, false), HIT = new Air("hit", .6f, .3f, 1.5f, .9f, false), BUBBLES = new Air("puff", .6f, .6f, 1.5f, .8f, false), PETALS = new Air("petals", .85f, .45f, 1.7f, .95f, false),
        SPIRAL = new Air("spiral", .8f, .35f, 1.5f, .9f, false), ORBIT = new Air("orbit", .7f, .35f, 1.6f, .95f, false), RIFT = new Air("rift", .95f, .35f, 1.4f, .95f, false), SPLAT = new Air("splat", .55f, .45f, 1.6f, .9f, false);
    static Air air(Theme t) { return switch (t) { case FIRE -> FUMES; case ICE -> FROST; case LIGHTNING -> STATIC; case WATER -> SPRAY; case EARTH -> DUST; case WIND -> GUST; case LIGHT, TAO -> FLARE; case DARK -> WISP; case SOUND -> PULSE; case PHYSICAL -> HIT; case POISON -> BUBBLES; case HEALING, NATURE -> PETALS; case PSYCHIC -> SPIRAL; case GRAVITY -> ORBIT; case SPACE -> RIFT; case ACID -> SPLAT; }; }
    /** Its colour: dust is sand and darkness is grey, whatever the spell's colour. */
    static int airTone(Theme t, int rgb) { return switch (t) { case EARTH -> Glow.mix(rgb, 0xa2937c, .92f); case DARK -> 0x4a4850; default -> rgb; }; }
    static final Sheet[] CIRCLES = {new Sheet("circle_0", 1, 1), new Sheet("circle_1", 1, 1)};
    static final Sheet SEALS = new Sheet("seals", 4, 4);
    /** The sign of an element, for the heart of its magic circle. */
    static int seal(Theme t) { return switch (t) { case FIRE -> 0; case ICE -> 1; case LIGHTNING -> 2; case WATER -> 3; case EARTH -> 4; case WIND -> 5; case LIGHT, TAO -> 6; case DARK -> 7; case SOUND -> 8; case PHYSICAL -> 9; case POISON -> 10; case HEALING, NATURE -> 11; case PSYCHIC -> 12; case GRAVITY -> 13; case SPACE -> 14; case ACID -> 15; }; }
    /** Broken ground: stone, only touched by the colour of the power that broke it. */
    static int stone(int rgb) { return Glow.mix(rgb, 0x83776a, .82f); }

    /** The same number for the same i and k, from 0 to 1. */
    static float rnd(int i, int k) { int h = i * 0x9E3779B1 ^ k * 0x85EBCA6B; h ^= h >>> 15; h *= 0xC2B2AE35; return ((h ^ h >>> 13) & 0xffff) / 65535f; }
    /** Less of it the nearer the eye is, so nobody's own spell blinds them. */
    static float near(SpellFxRenderer.State s, float x, float y, float z, float r) {
        float ax = s.ex - x, ay = s.ey - y, az = s.ez - z, d = (float) Math.sqrt(ax * ax + ay * ay + az * az);
        return Math.clamp((d - .5f - r * .25f) / (1 + r * .6f), 0, 1);
    }
    /** A four-cornered picture: middle, half its width as a vector, half its height as a vector (pointing to the picture's top). */
    static void quad(VertexConsumer b, PoseStack.Pose p, Sheet s, int frame, boolean flip, float x, float y, float z, float rx, float ry, float rz, float ux, float uy, float uz, int foot, int top) {
        float u0 = s.u(frame), u1 = u0 + 1f / s.cols, v0 = s.v(frame), v1 = v0 + 1f / s.rows; if (flip) { float k = u0; u0 = u1; u1 = k; }
        for (int side = 0; side < 2; side++) for (int j = 0; j < 4; j++) {
            int k = side == 0 ? j : 3 - j; float sx = k == 0 || k == 1 ? -1 : 1, sy = k == 1 || k == 2 ? 1 : -1;
            SpellFxRenderer.v(b, p, x + rx * sx + ux * sy, y + ry * sx + uy * sy, z + rz * sx + uz * sy, sx < 0 ? u0 : u1, sy > 0 ? v0 : v1, sy > 0 ? top : foot);
        }
    }

    /** Faces the viewer. */
    static void facing(SubmitNodeCollector out, PoseStack pose, SpellFxRenderer.State s, Sheet sheet, int frame, float x, float y, float z, float r, float roll, int rgb, float a) {
        a *= near(s, x, y, z, r); if (a <= .01f || r <= .01f || frame < 0 || frame >= sheet.count()) return;
        float vx = s.ex - x, vy = s.ey - y, vz = s.ez - z, n = Math.max(1e-3f, (float) Math.sqrt(vx * vx + vy * vy + vz * vz)); vx /= n; vy /= n; vz /= n;
        float h = Math.max(1e-3f, (float) Math.sqrt(vx * vx + vz * vz)), rx = vz / h, rz = -vx / h, up = vz * rx - vx * rz < 0 ? -1 : 1, ux = vy * rz * up, uy = (vz * rx - vx * rz) * up, uz = -vy * rx * up, cos = (float) Math.cos(roll) * r, sin = (float) Math.sin(roll) * r;
        int c = SpellFxRenderer.argb(rgb, a);
        Glow.solid(out, pose, sheet.tex, (p, b) -> quad(b, p, sheet, frame, false, x, y, z, rx * cos + ux * sin, uy * sin, rz * cos + uz * sin, ux * cos - rx * sin, uy * cos, uz * cos - rz * sin, c, c));
    }

    /** Stretched from one point to another and turned round that line to face the viewer; the picture's top is at the second point. */
    static void along(SubmitNodeCollector out, PoseStack pose, SpellFxRenderer.State s, Sheet sheet, int frame, boolean flip, float x0, float y0, float z0, float x1, float y1, float z1, float half, int rgb, float a0, float a1) {
        float dx = (x1 - x0) / 2, dy = (y1 - y0) / 2, dz = (z1 - z0) / 2, x = x0 + dx, y = y0 + dy, z = z0 + dz, vx = s.ex - x, vy = s.ey - y, vz = s.ez - z;
        float sx = dy * vz - dz * vy, sy = dz * vx - dx * vz, sz = dx * vy - dy * vx, n = (float) Math.sqrt(sx * sx + sy * sy + sz * sz); if (n < 1e-4f) return; float k = half / n;
        int foot = SpellFxRenderer.argb(rgb, a0 * near(s, x0, y0, z0, half)), top = SpellFxRenderer.argb(rgb, a1 * near(s, x1, y1, z1, half));
        Glow.solid(out, pose, sheet.tex, (p, b) -> quad(b, p, sheet, frame, flip, x, y, z, sx * k, sy * k, sz * k, dx, dy, dz, foot, top));
    }

    /** A picture lying on the ground. */
    static void flat(SubmitNodeCollector out, PoseStack pose, Sheet sheet, int frame, float y, float r, float turn, int rgb, float a) {
        if (a <= .01f || r <= .01f) return; int c = SpellFxRenderer.argb(rgb, a); float cos = (float) Math.cos(turn) * r, sin = (float) Math.sin(turn) * r;
        out.submitCustomGeometry(pose, Glow.art(sheet.tex), (p, b) -> quad(b, p, sheet, frame, false, 0, y, 0, cos, 0, sin, -sin, 0, cos, c, c));
    }

    /** One flame or cloud of a crowd: where its foot is, how high and wide, which picture of which sheet, how thick. */
    record Card(float x, float y, float z, float w, float h, int sheet, int frame, boolean flip, float lean, float roll, float a) {}
    /** A crowd of standing pictures that face the viewer, the far ones first. */
    static void crowd(SubmitNodeCollector out, PoseStack pose, SpellFxRenderer.State s, Sheet[] sheets, java.util.List<Card> cards, int rgb) {
        cards.sort(java.util.Comparator.comparingDouble(c -> -Math.hypot(s.ex - c.x, s.ez - c.z)));
        for (int k = 0; k < sheets.length; k++) {
            final int which = k;
            Glow.solid(out, pose, sheets[k].tex, (p, b) -> {
                for (var c : cards) {
                    if (c.sheet != which) continue; float a = c.a * near(s, c.x, c.y + c.h / 2, c.z, c.h * .7f); if (a <= .01f) continue;
                    float ax = s.ex - c.x, az = s.ez - c.z, m = Math.max(.01f, (float) Math.sqrt(ax * ax + az * az)), rx = az / m * c.w / 2, rz = -ax / m * c.w / 2; int col = SpellFxRenderer.argb(rgb, a);
                    if (c.roll != 0) { float cos = (float) Math.cos(c.roll), sin = (float) Math.sin(c.roll); quad(b, p, sheets[which], c.frame, c.flip, c.x, c.y + c.h / 2, c.z, rx * cos, c.h / 2 * sin, rz * cos, -rx * sin, c.h / 2 * cos, -rz * sin, col, col); }
                    else quad(b, p, sheets[which], c.frame, c.flip, c.x + rx * c.lean, c.y + c.h / 2, c.z + rz * c.lean, rx, 0, rz, rx * c.lean, c.h / 2, rz * c.lean, col, col);
                }
            });
        }
    }

    /** Ground on fire out to {@code spread}: each flame burns where it stands, taller towards the middle. */
    static void flames(SubmitNodeCollector out, PoseStack pose, SpellFxRenderer.State s, int n, float spread, float full, float tall, int rgb, float a) {
        var cards = new java.util.ArrayList<Card>(n);
        for (int i = 0; i < n; i++) {
            int q = i + s.seed * 31; float d = (float) Math.sqrt((i + .3f) / n), at = d * full * .95f; if (at > spread) continue;
            double turn = i * 2.399963 + s.seed; float age = Math.clamp((spread - at) / Math.max(.5f, full * .25f), 0, 1), end = Math.clamp((s.life - s.t - 5 * rnd(q, 5)) / 6, 0, 1);
            float h = tall * (1.25f - .55f * d) * (.7f + .6f * rnd(q, 1)) * (.35f + .65f * age) * (.4f + .6f * end);
            cards.add(new Card((float) Math.cos(turn) * at, -h * .04f, (float) Math.sin(turn) * at, h * .8f, h, i & 1, ((int) (s.t / 2) * 2 + (int) (rnd(q, 2) * 32)) % 32, rnd(q, 3) < .5f, (rnd(q, 4) - .5f) * .4f, 0, a * age * end));
        }
        crowd(out, pose, s, FIRE, cards, rgb);
    }
    /** What the spell's element leaves in the air ({@link #air}), on and over the ground, spreading outward as it swells; {@code again}: more keeps coming. Fire leaves the smoke its explosion ends in. */
    static void smoke(SubmitNodeCollector out, PoseStack pose, SpellFxRenderer.State s, int n, float x, float y, float z, float from, float to, float r, float rise, float age, float lasts, boolean again, int rgb, float a) {
        var theme = SpellFxRenderer.theme(s.style); var air = air(theme); n = Math.max(2, Math.round(n * air.many)); r *= air.big; a = Math.min(1, a * air.thick / .55f); rgb = airTone(theme, rgb);
        var cards = new java.util.ArrayList<Card>(n);
        for (int i = 0; i < n; i++) {
            int q = i + s.seed * 17; float k = age / lasts; k = again ? (k + rnd(q, 6)) % 1 : k * (.85f + .3f * rnd(q, 6)); if (k < 0 || k >= 1) continue;
            double turn = Math.PI * 2 * (i + .7 * rnd(q, 7)) / n; float d = from + (to - from) * (again ? (float) Math.sqrt(rnd(q, 8)) : SpellFxRenderer.ease(k) * (.75f + .3f * rnd(q, 8))), w = r * (.7f + .7f * rnd(q, 9)) * (.7f + .5f * k) * 2;
            cards.add(new Card(x + (float) Math.cos(turn) * d, y + w * (air.foot - 1) / 2 + rise * k, z + (float) Math.sin(turn) * d, w, w, 0, theme == Theme.FIRE ? 11 + (int) (k * 13) : (int) (k * 16), rnd(q, 10) < .5f, 0, air.rolls ? rnd(q, 11) * 6.283f : 0, a * Math.min(1, k * 8)));
        }
        crowd(out, pose, s, new Sheet[]{air.sheet}, cards, rgb);
    }

    /** A lightning bolt from one point to another, forked, drawn anew every other tick. */
    static void bolt(SubmitNodeCollector out, PoseStack pose, SpellFxRenderer.State s, int which, float x0, float y0, float z0, float x1, float y1, float z1, float wide, int rgb, float a) {
        float len = (float) Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0)); int parts = Math.max(1, Math.round(len / 6)), beat = (int) (s.t / 2);
        for (int i = 0; i < parts; i++) {
            float u = (float) i / parts, w = (float) (i + 1) / parts; int q = (which * 5 + i) * 13 + beat + s.seed;
            along(out, pose, s, BOLT, (int) (rnd(q, 11) * 7.99f), rnd(q, 12) < .5f, x0 + (x1 - x0) * u, y0 + (y1 - y0) * u, z0 + (z1 - z0) * u, x0 + (x1 - x0) * w, y0 + (y1 - y0) * w, z0 + (z1 - z0) * w, len / parts / 8 * wide, rgb, a, a);
        }
    }

    /** A ring lying flat (or in any plane given by two unit vectors), a strip picture bent round it: its top on the inside. */
    static void ring(SubmitNodeCollector out, PoseStack pose, Sheet sheet, float x, float y, float z, float[] ax, float[] bx, float in, float o, float times, float turn, int rgb, float a) {
        if (a <= .01f || o <= .02f) return; int c = SpellFxRenderer.argb(rgb, a);
        Glow.solid(out, pose, sheet.tex, (p, b) -> {
            final int parts = 40;
            for (int i = 0; i < parts; i++) {
                double a0 = Math.PI * 2 * i / parts, a1 = Math.PI * 2 * (i + 1) / parts; float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1), u0 = turn + times * i / parts, u1 = turn + times * (i + 1) / parts;
                float x0 = ax[0] * c0 + bx[0] * s0, y0 = ax[1] * c0 + bx[1] * s0, z0 = ax[2] * c0 + bx[2] * s0, x1 = ax[0] * c1 + bx[0] * s1, y1 = ax[1] * c1 + bx[1] * s1, z1 = ax[2] * c1 + bx[2] * s1;
                patch(b, p, x + x0 * in, y + y0 * in, z + z0 * in, u0, 0, c, x + x1 * in, y + y1 * in, z + z1 * in, u1, 0, c, x + x1 * o, y + y1 * o, z + z1 * o, u1, 1, c, x + x0 * o, y + y0 * o, z + z0 * o, u0, 1, c);
            }
        });
    }
    static final float[] EAST = {1, 0, 0}, SOUTH = {0, 0, 1};

    /** A wall of licking energy round a circle, leaning outward. */
    static void wall(SubmitNodeCollector out, PoseStack pose, float r, float high, float lean, float turn, int rgb, float a) {
        if (a <= .01f || r <= .05f) return; int c = SpellFxRenderer.argb(rgb, a); float times = Math.max(1, Math.round(r * 6.283f / Math.max(.6f, high) / 5.3f));
        out.submitCustomGeometry(pose, Glow.art(SURGE.tex), (p, b) -> {
            final int parts = 40; float o = r + high * lean;
            for (int i = 0; i < parts; i++) {
                double a0 = Math.PI * 2 * i / parts, a1 = Math.PI * 2 * (i + 1) / parts; float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1), u0 = turn + times * i / parts, u1 = turn + times * (i + 1) / parts;
                patch(b, p, c0 * o, high, s0 * o, u0, 0, c, c1 * o, high, s1 * o, u1, 0, c, c1 * r, 0, s1 * r, u1, 1, c, c0 * r, 0, s0 * r, u0, 1, c);
            }
        });
    }

    /** The path of a blade: part of a ring from one angle to another, thin at both ends, its cutting edge outside. */
    static void slash(VertexConsumer b, PoseStack.Pose p, int frame, float from, float to, float r, float deep, float y, float tilt, boolean upright, int c) {
        final int parts = 20; float v0 = SLASH.v(frame), v1 = v0 + .25f;
        for (int i = 0; i < parts; i++) {
            float u0 = (float) i / parts, u1 = (float) (i + 1) / parts; double a0 = from + (to - from) * u0, a1 = from + (to - from) * u1; int k0 = tail(c, u0), k1 = tail(c, u1); float s0 = (float) Math.sin(a0), c0 = (float) Math.cos(a0), s1 = (float) Math.sin(a1), c1 = (float) Math.cos(a1), in = r * (1 - deep);
            if (upright) patch(b, p, s0 * in, y + c0 * in, 0, u0, v0, k0, s1 * in, y + c1 * in, 0, u1, v0, k1, s1 * r, y + c1 * r, 0, u1, v1, k1, s0 * r, y + c0 * r, 0, u0, v1, k0);
            else patch(b, p, s0 * in, y + s0 * in * tilt, c0 * in, u0, v0, k0, s1 * in, y + s1 * in * tilt, c1 * in, u1, v0, k1, s1 * r, y + s1 * r * tilt, c1 * r, u1, v1, k1, s0 * r, y + s0 * r * tilt, c0 * r, u0, v1, k0);
        }
    }
    /** The blade's trail thins out behind it. */
    private static int tail(int c, float u) { return (int) ((c >>> 24) * (.12f + .88f * (float) Math.pow(u, .8))) << 24 | c & 0xffffff; }

    /** A six-sided crystal from its foot along a direction: a body that widens, then a point. {@code light}: which side catches it. */
    static void crystal(VertexConsumer b, PoseStack.Pose p, float x, float y, float z, float dx, float dy, float dz, float r, float h, int face, int c) {
        float n = (float) Math.sqrt(dx * dx + dy * dy + dz * dz); dx /= n; dy /= n; dz /= n; float ax = Math.abs(dy) > .9f ? 1 : -dz, ay = 0, az = Math.abs(dy) > .9f ? 0 : dx;
        float k = ax * dx + ay * dy + az * dz; ax -= dx * k; ay -= dy * k; az -= dz * k; n = (float) Math.sqrt(ax * ax + ay * ay + az * az); ax /= n; ay /= n; az /= n; float bx = dy * az - dz * ay, by = dz * ax - dx * az, bz = dx * ay - dy * ax;
        float neck = h * .72f, tx = x + dx * h, ty = y + dy * h, tz = z + dz * h;
        for (int i = 0; i < 6; i++) {
            float[] q = new float[12]; float w0 = r * .72f, w1 = r;
            for (int j = 0; j < 2; j++) { double a = Math.PI * (i + j) / 3; float cos = (float) Math.cos(a), sin = (float) Math.sin(a), ox = ax * cos + bx * sin, oy = ay * cos + by * sin, oz = az * cos + bz * sin;
                q[j * 6] = x + ox * w0; q[j * 6 + 1] = y + oy * w0; q[j * 6 + 2] = z + oz * w0; q[j * 6 + 3] = x + dx * neck + ox * w1; q[j * 6 + 4] = y + dy * neck + oy * w1; q[j * 6 + 5] = z + dz * neck + oz * w1; }
            float u0 = (face + i) % 4 / 4f, u1 = u0 + .25f;
            patch(b, p, q[3], q[4], q[5], u0, .28f, c, q[9], q[10], q[11], u1, .28f, c, q[6], q[7], q[8], u1, 1, c, q[0], q[1], q[2], u0, 1, c);
            patch(b, p, tx, ty, tz, (u0 + u1) / 2, 0, c, tx, ty, tz, (u0 + u1) / 2, 0, c, q[9], q[10], q[11], u1, .28f, c, q[3], q[4], q[5], u0, .28f, c);
        }
    }
    /** A tumbling lump of rock with uneven corners. */
    static void rock(VertexConsumer b, PoseStack.Pose p, float x, float y, float z, float r, float turn, int seed, int c) {
        float cos = (float) Math.cos(turn), sin = (float) Math.sin(turn), cs = (float) Math.cos(turn * .7f + seed), sn = (float) Math.sin(turn * .7f + seed); float[][] q = new float[8][];
        for (int i = 0; i < 8; i++) {
            float px = ((i & 1) * 2 - 1) * r * (.55f + .6f * rnd(seed + i, 1)), py = ((i >> 1 & 1) * 2 - 1) * r * (.5f + .6f * rnd(seed + i, 2)), pz = ((i >> 2) * 2 - 1) * r * (.55f + .6f * rnd(seed + i, 3));
            float qx = px * cos - pz * sin, qz = px * sin + pz * cos; q[i] = new float[]{x + qx, y + py * cs - qz * sn, z + py * sn + qz * cs};
        }
        int[][] f = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};
        for (int i = 0; i < 6; i++) { float u = rnd(seed + i, 4) * .6f, w = rnd(seed + i, 5) * .6f; float[] k = q[f[i][0]], l = q[f[i][1]], m = q[f[i][2]], o = q[f[i][3]]; patch(b, p, k[0], k[1], k[2], u, w, c, l[0], l[1], l[2], u + .35f, w, c, m[0], m[1], m[2], u + .35f, w + .35f, c, o[0], o[1], o[2], u, w + .35f, c); }
    }

    /** Any four corners, seen from both sides. */
    static void patch(VertexConsumer b, PoseStack.Pose p, float x0, float y0, float z0, float u0, float v0, int c0, float x1, float y1, float z1, float u1, float v1, int c1, float x2, float y2, float z2, float u2, float v2, int c2, float x3, float y3, float z3, float u3, float v3, int c3) {
        SpellFxRenderer.v(b, p, x0, y0, z0, u0, v0, c0); SpellFxRenderer.v(b, p, x1, y1, z1, u1, v1, c1); SpellFxRenderer.v(b, p, x2, y2, z2, u2, v2, c2); SpellFxRenderer.v(b, p, x3, y3, z3, u3, v3, c3);
        SpellFxRenderer.v(b, p, x3, y3, z3, u3, v3, c3); SpellFxRenderer.v(b, p, x2, y2, z2, u2, v2, c2); SpellFxRenderer.v(b, p, x1, y1, z1, u1, v1, c1); SpellFxRenderer.v(b, p, x0, y0, z0, u0, v0, c0);
    }
}
