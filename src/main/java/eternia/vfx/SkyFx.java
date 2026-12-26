package eternia.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.level.block.Blocks;

/**
 * Sky sights and whirlwinds ({@link eternia.world.SkyScience}): one small mesh each, a few hundred plain see-through
 * quads and no particles. Rainbow, northern lights and shooting stars hang at a fixed distance around the viewer, as the
 * real ones do, and are only decoration, so Particles: Minimal hides them. A tornado is a danger and always shows.
 */
final class SkyFx {
    private SkyFx() {}
    private static final Identifier PIXEL = SpellFxRenderer.tex("pixel");
    private static final int[] BOW = {0xff4a3a, 0xff9a2e, 0xffe14a, 0x59d95a, 0x43b8ff, 0x4a63ff, 0x9a5cff};
    static final float FAR = 60;

    static boolean draws(int kind) { return kind >= SpellFx.TORNADO && kind <= SpellFx.STARS; }

    static void draw(SubmitNodeCollector out, PoseStack pose, SpellFxRenderer.State s) {
        float alpha = Math.clamp(Math.min(s.t / 40f, (s.life - s.t) / 40f), 0f, 1f);
        if (alpha <= 0) return;
        boolean wind = s.kind == SpellFx.TORNADO;
        if (!wind && Minecraft.getInstance().options.particles().get() == ParticleStatus.MINIMAL) return;
        pose.pushPose();
        if (wind) pose.translate(s.gx, s.gy, s.gz); else pose.translate(s.ex, s.ey, s.ez);
        if (wind) out.submitCustomGeometry(pose, RenderTypes.entityCutoutCull(WIND), (p, b) -> tornado(b, p, s, alpha, true));
        out.submitCustomGeometry(pose, RenderTypes.eyes(wind ? WIND : PIXEL), (p, b) -> {
            switch (s.kind) {
                case SpellFx.TORNADO -> tornado(b, p, s, alpha, false);
                case SpellFx.RAINBOW -> rainbow(b, p, s, alpha);
                case SpellFx.AURORA -> aurora(b, p, s, alpha);
                default -> stars(b, p, s, alpha);
            }
        });
        if (wind) debris(out, pose, s);
        pose.popPose();
    }

    /** One quad, seen from both sides, with a colour for each corner. */
    private static void quad(VertexConsumer b, PoseStack.Pose p, float[] a, float[] c, float[] d, float[] e, int ca, int cc, int cd, int ce) {
        SpellFxRenderer.v(b, p, a[0], a[1], a[2], 0, 0, ca); SpellFxRenderer.v(b, p, c[0], c[1], c[2], 0, 1, cc); SpellFxRenderer.v(b, p, d[0], d[1], d[2], 1, 1, cd); SpellFxRenderer.v(b, p, e[0], e[1], e[2], 1, 0, ce);
        SpellFxRenderer.v(b, p, e[0], e[1], e[2], 1, 0, ce); SpellFxRenderer.v(b, p, d[0], d[1], d[2], 1, 1, cd); SpellFxRenderer.v(b, p, c[0], c[1], c[2], 0, 1, cc); SpellFxRenderer.v(b, p, a[0], a[1], a[2], 0, 0, ca);
    }

    /** Opposite the sun; {@code length} is how many degrees its centre lies below the horizon. */
    private static void rainbow(VertexConsumer b, PoseStack.Pose p, SpellFxRenderer.State s, float alpha) {
        double yaw = Math.toRadians(s.yaw); float dx = (float) -Math.sin(yaw), dz = (float) Math.cos(yaw), rx = -dz, rz = dx;
        float down = (float) (FAR * Math.tan(Math.toRadians(s.length)));
        final int parts = 28;
        for (int band = 0; band < BOW.length; band++) {
            float outer = FAR * .9f - band * 1.1f, inner = outer - 1.1f;
            for (int i = 0; i < parts; i++) {
                double a0 = Math.PI * i / parts, a1 = Math.PI * (i + 1) / parts;
                quad(b, p, arc(a0, outer, down, dx, dz, rx, rz), arc(a0, inner, down, dx, dz, rx, rz), arc(a1, inner, down, dx, dz, rx, rz), arc(a1, outer, down, dx, dz, rx, rz),
                    bow(band, a0, alpha), bow(band, a0, alpha), bow(band, a1, alpha), bow(band, a1, alpha));
            }
        }
    }
    private static float[] arc(double a, float r, float down, float dx, float dz, float rx, float rz) {
        float side = (float) Math.cos(a) * r, up = (float) Math.sin(a) * r - down;
        return new float[]{dx * FAR + rx * side, up, dz * FAR + rz * side};
    }
    private static int bow(int band, double a, float alpha) { return SpellFxRenderer.argb(BOW[band], alpha * (.12f + .22f * (float) Math.sin(a)) * (band == 0 || band == 6 ? .6f : 1)); }

    /** Three slow curtains over the northern sky, green at the foot and fading to rose. */
    private static void aurora(VertexConsumer b, PoseStack.Pose p, SpellFxRenderer.State s, float alpha) {
        final int parts = 30;
        for (int c = 0; c < 3; c++) for (int i = 0; i < parts; i++) {
            float[] lo0 = curtain(c, i, 0, s.t, parts), lo1 = curtain(c, i + 1, 0, s.t, parts), mid0 = curtain(c, i, 7, s.t, parts), mid1 = curtain(c, i + 1, 7, s.t, parts), hi0 = curtain(c, i, 24, s.t, parts), hi1 = curtain(c, i + 1, 24, s.t, parts);
            float l0 = ray(c, i, s.t, parts) * alpha, l1 = ray(c, i + 1, s.t, parts) * alpha;
            int foot0 = SpellFxRenderer.argb(0x58ffa0, l0 * .1f), foot1 = SpellFxRenderer.argb(0x58ffa0, l1 * .1f), bright0 = SpellFxRenderer.argb(0x5affb4, l0 * .5f), bright1 = SpellFxRenderer.argb(0x5affb4, l1 * .5f);
            quad(b, p, mid0, lo0, lo1, mid1, bright0, foot0, foot1, bright1);
            quad(b, p, hi0, mid0, mid1, hi1, 0xff6fb0 & 0xffffff, bright0, bright1, 0xff6fb0 & 0xffffff);
        }
    }
    private static float[] curtain(int c, int i, float up, float t, int parts) {
        float x = (i / (float) parts - .5f) * 130;
        float z = -48 + c * 14 + (float) (Math.sin(x * .06 + c * 2 + t * .012) * 7 + Math.sin(x * .15 - t * .02 + c) * 2.5);
        return new float[]{x, 30 + c * 7 + up + (float) Math.sin(x * .045 + c * 1.7 + t * .01) * 4, z};
    }
    private static float ray(int c, int i, float t, int parts) {
        float edge = (float) Math.sin(Math.PI * i / parts);
        return edge * (.55f + .45f * (float) Math.sin(i * 1.9 + c * 2.3 + t * .045) * (float) Math.sin(i * .7 - t * .02));
    }

    /** A streak every two thirds of a second, each gone in under a second. */
    private static void stars(VertexConsumer b, PoseStack.Pose p, SpellFxRenderer.State s, float alpha) {
        final int every = 13, lasts = 15;
        for (int n = Math.max(0, (int) (s.t - lasts) / every); n * every <= s.t; n++) {
            float age = (s.t - n * every) / lasts;
            if (age < 0 || age >= 1) continue;
            double a = n * 2.399963 + s.yaw * .1, high = .5 + .6 * ((n * 7) % 10) / 10.0;
            float x = (float) (Math.cos(a) * Math.cos(high)) * 80, y = (float) Math.sin(high) * 80, z = (float) (Math.sin(a) * Math.cos(high)) * 80;
            float go = 34 * age, tail = 14 * Math.min(1, age * 3), sx = (float) -Math.sin(a) * .8f, sz = (float) Math.cos(a) * .8f, sy = -.5f;
            int head = SpellFxRenderer.argb(n % 4 == 0 ? 0xffe9b0 : 0xeaf4ff, alpha * (1 - age * age));
            SpellFxRenderer.segment(b, p, x + sx * (go - tail), y + sy * (go - tail), z + sz * (go - tail), x + sx * go, y + sy * go, z + sz * go, .3f, head & 0xffffff, head);
        }
    }

    /** Pixel wind, wisps, dust and cloud, four tiles in one picture: tools/generate_tornado.py. */
    private static final Identifier WIND = SpellFxRenderer.tex("tornado");
    private enum Tile { DENSE, WISPS, DUST, CLOUD }
    /** Skins inside this one are hard pixels that hide what is behind them; the rest are see-through air. */
    private static final int SOLID = 3;
    /** Hard pixels are drawn where the picture is at least half opaque: the game leaves out everything under .1. */
    private static final float HARD = .2f;
    /** One skin of the funnel: its tile, how wide, solid and bright it is, its turn a tick (the sign is the way round) and its twist. */
    private record Skin(Tile tile, float wide, float solid, float bright, float turn, float twist) {}
    /** From the dark core out. Every skin turns against the one inside it. */
    private static final Skin[] SKINS = {
        new Skin(Tile.DENSE, .8f, 1, .72f, .5f, 1.3f), new Skin(Tile.WISPS, 1.08f, .95f, 1.15f, -.38f, 1), new Skin(Tile.WISPS, 1.42f, .85f, .95f, .3f, .8f),
        new Skin(Tile.WISPS, 1.85f, .7f, 1.4f, -.22f, .6f), new Skin(Tile.WISPS, 2.4f, .5f, 1.2f, .15f, .4f)};
    /** Pieces up and round the funnel. A tile is {@link #SPAN} pieces wide. */
    private static final int LEVELS = 12, SIDES = 16, SPAN = 8, RISE = 4;

    /** How many skins to draw: the Particles setting and a low frame rate both lower it, as with everything in skill weather. */
    static int skins() { return Math.max(2, eternia.world.SkillWeatherClient.share(SKINS.length)); }

    /**
     * A funnel of torn wind whose skins turn against each other, hanging from a turning cloud, with dust billowing round
     * its foot. The side towards the light is paler, so it reads as round. {@code size} under 1 is a dust devil.
     * It is drawn in two rounds: hard pixels, which cannot fade and so shrink away instead, and see-through ones.
     */
    private static void tornado(VertexConsumer b, PoseStack.Pose p, SpellFxRenderer.State s, float alpha, boolean hard) {
        var level = Minecraft.getInstance().level;
        float day = level == null ? 1 : 1 - .03f * level.getSkyDarken();   // drawn fully lit, so storms and nights must darken it, but it stays paler than the sky
        boolean small = s.size < 1;
        int skins = small ? 2 : skins(), first = small ? 1 : 0;
        float down = s.t / 30f;   // it reaches down from the cloud
        if (!small && hard) {
            cloud(b, p, s, day, alpha, 14, 0, -.035f);
            if (skins > 2) cloud(b, p, s, day * .82f, alpha, 8.5f, -1.6f, .06f);
        }
        for (int n = first; n < first + skins && n < SKINS.length; n++) {
            if ((n < SOLID && !small) != hard) continue;   // a dust devil is all see-through, so that its top can fade
            Skin k = SKINS[n];
            for (int i = 0; i < LEVELS; i++) for (int j = 0; j < SIDES; j++) {
                float a = alpha * k.solid, lo = a * reach(i, down), hi = a * (small && i == LEVELS - 1 ? 0 : reach(i + 1, down));
                if (hard ? lo <= 0 : lo <= 0 && hi <= 0) continue;
                if (hard) lo = hi = n == 0 ? 1 : HARD;
                float bright = k.bright * day;
                int u = k.turn > 0 ? j % SPAN : SPAN - 1 - j % SPAN;
                float u0 = (k.turn > 0 ? u : u + 1) / (float) SPAN, u1 = (k.turn > 0 ? u + 1 : u) / (float) SPAN, v1 = 1 - i % RISE / (float) RISE, v0 = v1 - 1f / RISE;
                // The core and the fourth skin need only their near half: the far one never or hardly shows.
                float grow = hard ? alpha : 1;
                piece(b, p, k.tile, wall(i + 1, j + 1, s, k, grow), wall(i, j + 1, s, k, grow), wall(i, j, s, k, grow), wall(i + 1, j, s, k, grow),
                    lit(s.color, bright, i + 1, j + 1, s, k, hi), lit(s.color, bright, i, j + 1, s, k, lo), lit(s.color, bright, i, j, s, k, lo), lit(s.color, bright, i + 1, j, s, k, hi), u1, u0, v0, v1, n != 0 && n != 3);
            }
        }
        if (down < 1 || !hard) return;
        // Grass and leaves throw up the earth under them; sand, snow, clay and water their own colour.
        boolean green = (s.dust >> 8 & 255) > (s.dust >> 16 & 255) && (s.dust >> 8 & 255) > (s.dust & 255);
        int dust = green ? 0xb8977a : mix(0xd8d0c4, s.dust);
        float settle = Math.min(1, (down - 1) * 2) * alpha;
        // Clods of dust that face the viewer, roll round the foot both ways, rise and shrink as they go out.
        double look = Math.atan2(s.ez - s.gz, s.ex - s.gx);
        float rx = (float) -Math.sin(look), rz = (float) Math.cos(look);
        for (int n = 0; n < (small ? 8 : skins > 2 ? 30 : 12); n++) {
            float age = (s.t * (.012f + n % 3 * .004f) + n * .371f) % 1, wide = s.size * (1.1f + n % 4 * .28f) * (1 - age * age) * settle;
            float r = s.size * (.9f + n % 5 * .3f + age * 1.8f), y = s.size * (.35f + age * (1.2f + n % 3 * .7f));
            double a = n * 2.4 + s.t * (n % 3 == 0 ? -.13 : .2);
            float x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r, u = n % 2 * .5f, v = n / 2 % 2 * .5f;
            int c = SpellFxRenderer.argb(shade(dust, day * side(a) * 1.15f), 1), low = SpellFxRenderer.argb(shade(dust, day * side(a) * .85f), 1);
            piece(b, p, Tile.DUST, new float[]{x - rx * wide, y + wide, z - rz * wide}, new float[]{x - rx * wide, y - wide, z - rz * wide}, new float[]{x + rx * wide, y - wide, z + rz * wide}, new float[]{x + rx * wide, y + wide, z + rz * wide}, c, low, low, c, u, u + .5f, v, v + .5f, true);
        }
    }
    /** The cloud it hangs from: a ragged disc, slightly raised at the rim. */
    private static void cloud(VertexConsumer b, PoseStack.Pose p, SpellFxRenderer.State s, float day, float alpha, float wide, float lower, float speed) {
        float turn = s.t * speed, top = 24 * s.size + lower * s.size, a = 1;
        wide *= alpha;
        float[] mid = middle(1, s);
        for (int j = 0; j < SIDES; j++) {
            float[] o0 = ring(j, turn, wide * s.size, top + 1.5f), o1 = ring(j + 1, turn, wide * s.size, top + 1.5f), i0 = ring(j, turn, s.size, top - 1), i1 = ring(j + 1, turn, s.size, top - 1);
            for (float[] v : new float[][]{o0, o1, i0, i1}) { v[0] += mid[0]; v[2] += mid[1]; }
            int c0 = shade(s.color, day * .95f * side(j, turn)), c1 = shade(s.color, day * .95f * side(j + 1, turn));
            piece(b, p, Tile.CLOUD, o0, i0, i1, o1, SpellFxRenderer.argb(c0, a), SpellFxRenderer.argb(shade(c0, .7f), a), SpellFxRenderer.argb(shade(c1, .7f), a), SpellFxRenderer.argb(c1, a), j % 4 / 4f, (j % 4 + 1) / 4f, 0, 1, true);
        }
    }
    /** A piece of a tile between four corners: top, bottom, the next bottom, the next top. */
    private static void piece(VertexConsumer b, PoseStack.Pose p, Tile tile, float[] a, float[] c, float[] d, float[] e, int ca, int cc, int cd, int ce, float u0, float u1, float v0, float v1, boolean both) {
        float x = tile.ordinal() % 2 * .5f, y = tile.ordinal() / 2 * .5f;
        u0 = x + .001f + u0 * .498f; u1 = x + .001f + u1 * .498f; v0 = y + .001f + v0 * .498f; v1 = y + .001f + v1 * .498f;
        SpellFxRenderer.v(b, p, a[0], a[1], a[2], u0, v0, ca); SpellFxRenderer.v(b, p, c[0], c[1], c[2], u0, v1, cc); SpellFxRenderer.v(b, p, d[0], d[1], d[2], u1, v1, cd); SpellFxRenderer.v(b, p, e[0], e[1], e[2], u1, v0, ce);
        if (!both) return;
        SpellFxRenderer.v(b, p, e[0], e[1], e[2], u1, v0, ce); SpellFxRenderer.v(b, p, d[0], d[1], d[2], u1, v1, cd); SpellFxRenderer.v(b, p, c[0], c[1], c[2], u0, v1, cc); SpellFxRenderer.v(b, p, a[0], a[1], a[2], u0, v0, ca);
    }
    /** Fades out into the cloud at the top, and grows down to the ground at the start. */
    private static float reach(int i, float down) { return Math.clamp((down - 1) * LEVELS + i, 0, 1) * (i >= LEVELS ? .25f : 1); }
    private static float[] ring(int j, float turn, float r, float y) {
        double a = Math.PI * 2 * (j % SIDES) / SIDES + turn;
        return new float[]{(float) Math.cos(a) * r, y, (float) Math.sin(a) * r};
    }
    /** How much light falls on this side, which stays put while the wind turns past it. */
    private static float side(double angle) { return .86f + .34f * (float) Math.cos(angle - .8); }
    private static float side(int j, float turn) { return side(Math.PI * 2 * (j % SIDES) / SIDES + turn); }
    private static int lit(int color, float bright, int i, int j, SpellFxRenderer.State s, Skin n, float alpha) {
        return SpellFxRenderer.argb(shade(color, bright * side(angle(i, j, s, n)) * (1 - .3f * i / LEVELS * i / LEVELS)), alpha);
    }
    private static float angle(int i, int j, SpellFxRenderer.State s, Skin n) {
        return (float) (Math.PI * 2 * (j % SIDES) / SIDES) + s.t * n.turn - Math.signum(n.turn) * i / LEVELS * n.twist;
    }
    private static float[] wall(int i, int j, SpellFxRenderer.State s, Skin n, float grow) {
        float k = i / (float) LEVELS, a = angle(i, j, s, n);
        // Bulges climb the funnel, and each side of it swells in turn.
        float swell = 1 + .13f * (float) Math.sin(k * 15 - s.t * .22 + n.wide * 4) + .1f * (float) Math.sin(a * 2 + k * 6 + s.t * .1);
        float r = grow * s.size * n.wide * swell * (.8f + .9f * k + 3.4f * k * k * k);
        float[] mid = middle(k, s);
        return new float[]{(float) Math.cos(a) * r + mid[0], 24 * s.size * k, (float) Math.sin(a) * r + mid[1]};
    }
    /** The funnel sways: where its middle is at a height from 0 to 1. */
    private static float[] middle(float k, SpellFxRenderer.State s) {
        float bend = s.size * 1.6f * k;
        return new float[]{(float) Math.sin(s.t * .05 + k * 3) * bend, (float) Math.cos(s.t * .04 + k * 2.4) * bend};
    }

    /** Real blocks carried round the funnel, half of them what the ground here is made of. Only drawn, never placed. */
    private static void debris(SubmitNodeCollector out, PoseStack pose, SpellFxRenderer.State s) {
        var mc = Minecraft.getInstance(); var level = mc.level;
        if (level == null || s.size < 1 || s.t < 35 || s.life - s.t < 30) return;
        int many = eternia.world.SkillWeatherClient.share(16);
        for (int i = 0; i < many; i++) {
            float k = .04f + ((s.t * (.0035f + i % 3 * .0012f) + i * .137f) % 1) * .6f;   // each climbs, then starts again at the bottom
            float r = s.size * (1.6f + i % 4 * .55f + 3.2f * k), a = i * 2.4f + s.t * (i % 2 == 0 ? .3f : -.24f);
            float[] mid = middle(k, s);
            pose.pushPose();
            pose.translate(mid[0] + Math.cos(a) * r, 24 * s.size * k, mid[1] + Math.sin(a) * r);
            float size = (.55f + i % 3 * .3f) * Math.min(1, (.64f - k) * 12);
            pose.scale(size, size, size);
            pose.mulPose(new org.joml.Matrix4f().rotationXYZ(s.t * .19f + i, s.t * .23f, i));
            pose.translate(-.5f, -.5f, -.5f);
            var m = new net.minecraft.client.renderer.block.MovingBlockRenderState();
            m.randomSeedPos = m.blockPos = s.above; m.biome = level.getBiome(s.above); m.cardinalLighting = level.cardinalLighting(); m.lightEngine = level.getLightEngine();
            m.blockState = i % 2 == 0 && s.under != null ? s.under : (i % 4 == 1 ? Blocks.OAK_LEAVES : i % 8 == 3 ? Blocks.OAK_LOG : Blocks.DIRT).defaultBlockState();
            out.submitMovingBlock(pose, m, 0);
            pose.popPose();
        }
    }
    private static int mix(int a, int b) { return ((a >> 16 & 255) + (b >> 16 & 255)) / 2 << 16 | ((a >> 8 & 255) + (b >> 8 & 255)) / 2 << 8 | ((a & 255) + (b & 255)) / 2; }
    private static int shade(int rgb, float by) {
        return Math.min(255, (int) ((rgb >> 16 & 255) * by)) << 16 | Math.min(255, (int) ((rgb >> 8 & 255) * by)) << 8 | Math.min(255, (int) ((rgb & 255) * by));
    }
}
