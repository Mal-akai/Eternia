package eternia.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;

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

    /** A funnel of turning stripes with a skirt of dust. {@code size} 1 is a tornado, smaller is a dust devil. */
    private static void tornado(VertexConsumer b, PoseStack.Pose p, SpellFxRenderer.State s, float alpha) {
        final int levels = 14, sides = 12;
        var level = Minecraft.getInstance().level;
        int color = shade(s.color, level == null ? 1 : 1 - .06f * level.getSkyDarken());   // drawn fully lit, so storms and nights must darken it
        for (int i = 0; i < levels; i++) for (int j = 0; j < sides; j++) {
            int light = j % 3 == 0 ? shade(color, 1.25f) : j % 3 == 1 ? color & 0xffffff : shade(color, .75f);
            float a = alpha * (i == levels - 1 ? .12f : .5f);
            int lo = SpellFxRenderer.argb(light, i == 0 ? a * .4f : a), hi = SpellFxRenderer.argb(light, i >= levels - 2 ? a * .3f : a);
            quad(b, p, wall(i + 1, j, s, levels, sides), wall(i, j, s, levels, sides), wall(i, j + 1, s, levels, sides), wall(i + 1, j + 1, s, levels, sides), hi, lo, lo, hi);
        }
        for (int i = 0; i < 12; i++) {
            float turn = s.t * .22f + i * 2.4f, r = s.size * (2.2f + i % 4 * .8f), y = s.size * (.3f + (i * 5 % 12) * .4f), w = s.size * (.18f + .08f * (i % 3));
            float x = (float) Math.cos(turn) * r, z = (float) Math.sin(turn) * r; int c = SpellFxRenderer.argb(shade(color, .55f), alpha);
            SpellFxRenderer.segment(b, p, x, y - w, z, x, y + w, z, w, c, c);
        }
    }
    private static float[] wall(int i, int j, SpellFxRenderer.State s, int levels, int sides) {
        float k = i / (float) levels, high = 24 * s.size * k, r = s.size * (.7f + 1.1f * k + 5.2f * k * k * k), a = (float) (Math.PI * 2 * (j % sides) / sides) + s.t * .32f - k * 3.2f;
        float bend = s.size * 1.6f * k;
        return new float[]{(float) (Math.cos(a) * r + Math.sin(s.t * .05 + k * 3) * bend), high, (float) (Math.sin(a) * r + Math.cos(s.t * .04 + k * 2.4) * bend)};
    }
    private static int shade(int rgb, float by) {
        return Math.min(255, (int) ((rgb >> 16 & 255) * by)) << 16 | Math.min(255, (int) ((rgb >> 8 & 255) * by)) << 8 | Math.min(255, (int) ((rgb & 255) * by));
    }
}
