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
        out.submitCustomGeometry(pose, RenderTypes.eyes(PIXEL), (p, b) -> {
            switch (s.kind) {
                case SpellFx.TORNADO -> tornado(b, p, s, alpha);
                case SpellFx.RAINBOW -> rainbow(b, p, s, alpha);
                case SpellFx.AURORA -> aurora(b, p, s, alpha);
                default -> stars(b, p, s, alpha);
            }
        });
        if (wind) debris(out, pose, s);
        pose.popPose();
    }

    private static void face(VertexConsumer b, PoseStack.Pose p, float[] a, float[] c, float[] d, float[] e, int ca, int cc, int cd, int ce) {
        SpellFxRenderer.v(b, p, a[0], a[1], a[2], 0, 0, ca); SpellFxRenderer.v(b, p, c[0], c[1], c[2], 0, 1, cc); SpellFxRenderer.v(b, p, d[0], d[1], d[2], 1, 1, cd); SpellFxRenderer.v(b, p, e[0], e[1], e[2], 1, 0, ce);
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

    /** One skin of the funnel: its width, how solid and how bright it is, its turn a tick (the sign is the way round) and its twist. */
    private record Skin(float wide, float solid, float bright, float turn, float twist) {}
    /** From the dark core out. Every skin turns against the one inside it. */
    private static final Skin[] SKINS = {
        new Skin(.6f, .95f, .4f, .62f, 4.2f), new Skin(1, .6f, 1, -.4f, 3.4f), new Skin(1.4f, .55f, .7f, .3f, 2.8f),
        new Skin(1.85f, .42f, 1.35f, -.22f, 2.2f), new Skin(2.4f, .2f, .9f, .15f, 1.6f)};
    private static final int LEVELS = 12, SIDES = 12;

    /** How many skins to draw: the Particles setting and a low frame rate both lower it, as with everything in skill weather. */
    static int skins() {
        int most = eternia.world.SkillWeatherClient.share(SKINS.length);
        return Math.max(2, most);
    }

    /** A funnel of skins that turn against each other, over two turning rings of dust. {@code size} under 1 is a dust devil. */
    private static void tornado(VertexConsumer b, PoseStack.Pose p, SpellFxRenderer.State s, float alpha) {
        var level = Minecraft.getInstance().level;
        int color = shade(s.color, level == null ? 1 : 1 - .06f * level.getSkyDarken());   // drawn fully lit, so storms and nights must darken it
        int skins = s.size < 1 ? 2 : skins(), first = s.size < 1 ? 1 : 0;
        float down = s.t / 30f;   // it reaches down from the cloud
        for (int n = first; n < first + skins && n < SKINS.length; n++) {
            Skin k = SKINS[n];
            for (int i = 0; i < LEVELS; i++) for (int j = 0; j < SIDES; j++) {
                int streak = (j * 5 + n * 3) % 7;   // uneven stripes, some of them gaps in the outer skins
                if (n > 2 && streak == 0) continue;
                int c = shade(color, k.bright * (.72f + streak * .09f));
                float a = alpha * k.solid * (n > 0 && streak > 4 ? .6f : 1);
                int lo = SpellFxRenderer.argb(c, a * reach(i, down)), hi = SpellFxRenderer.argb(c, a * reach(i + 1, down));
                float[] v0 = wall(i + 1, j, s, k), v1 = wall(i, j, s, k), v2 = wall(i, j + 1, s, k), v3 = wall(i + 1, j + 1, s, k);
                if (n == 1 || n == 4) quad(b, p, v0, v1, v2, v3, hi, lo, lo, hi);
                else face(b, p, v0, v1, v2, v3, hi, lo, lo, hi);   // only the near half: the far one hardly shows and costs as much
            }
        }
        if (down < 1) return;
        int dust = shade(level == null ? s.color : mix(s.color, s.dust), level == null ? 1 : 1 - .06f * level.getSkyDarken());
        for (int ring = 0; ring < 2; ring++) for (int j = 0; j < SIDES; j++) {
            if ((j * 5 + ring) % 7 == 0) continue;
            float turn = s.t * (ring == 0 ? .34f : -.24f), in = s.size * (1.2f + ring * 1.1f), out = s.size * (2.4f + ring * 1.7f), high = s.size * (1.5f + (j * 7 % 5) * .35f - ring * .5f);
            int lo = SpellFxRenderer.argb(shade(dust, .8f + .08f * (j % 4)), alpha * (.5f - ring * .18f)), hi = lo & 0xffffff;
            quad(b, p, ring(j, turn, out, high), ring(j, turn, in, -.3f), ring(j + 1, turn, in, -.3f), ring(j + 1, turn, out, high), hi, lo, lo, hi);
        }
    }
    /** Fades out into the cloud at the top, and grows down to the ground at the start. */
    private static float reach(int i, float down) { return Math.clamp((down - 1) * LEVELS + i, 0, 1) * (i >= LEVELS ? 0 : i == LEVELS - 1 ? .5f : 1); }
    private static float[] ring(int j, float turn, float r, float y) {
        double a = Math.PI * 2 * (j % SIDES) / SIDES + turn;
        return new float[]{(float) Math.cos(a) * r, y, (float) Math.sin(a) * r};
    }
    private static float[] wall(int i, int j, SpellFxRenderer.State s, Skin n) {
        float k = i / (float) LEVELS, high = 24 * s.size * k, r = s.size * n.wide * (.8f + .9f * k + 3.6f * k * k * k), a = (float) (Math.PI * 2 * (j % SIDES) / SIDES) + s.t * n.turn - Math.signum(n.turn) * k * n.twist;
        float[] mid = middle(k, s);
        return new float[]{(float) Math.cos(a) * r + mid[0], high, (float) Math.sin(a) * r + mid[1]};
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
            float size = (.45f + i % 3 * .2f) * Math.min(1, (.64f - k) * 12);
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
