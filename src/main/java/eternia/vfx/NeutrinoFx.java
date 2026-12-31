package eternia.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Random;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/**
 * The show of a Neutrino Bomb, all from one entity in its middle: light is drawn in, a flash, a dome over the land that
 * comes apart, a wall of light that runs out to the edge of the circle and stands there, a pillar with halos, lightning,
 * and at the end the dome falls in on itself. {@code size} is the circle, {@code length} the wall's speed and {@code style} how long it draws in.
 */
final class NeutrinoFx {
    private NeutrinoFx() {}
    private static final float DOME = 64;
    private static final Identifier BEAM = SpellFxRenderer.BEAM, GLOW = SpellFxRenderer.GLOW, RING = SpellFxRenderer.RING;
    private static final Identifier SPACE = SpellFxRenderer.tex("barrier_space"), SOLID = SpellFxRenderer.tex("pixel"), SPARK = SpellFxRenderer.tex("barrier_lightning");

    static void draw(SubmitNodeCollector out, PoseStack pose, SpellFxRenderer.State s) {
        int rgb = s.color & 0xffffff;
        float charge = Math.max(0, s.style), t = s.t - charge, left = s.life - s.t;
        if (left <= 0) return;
        // The sky goes dark for as long as it lasts, so everything else shines.
        // Round the viewer, and near enough that the fog does not swallow it.
        float sky = Math.min(170, net.minecraft.client.Minecraft.getInstance().options.getEffectiveRenderDistance() * 16 * .7f);
        pose.pushPose(); pose.translate(s.ex, s.ey, s.ez);
        SpellFxRenderer.sphere(out.order(-2), pose, SOLID, sky, 0x080420, .78f * Math.min(1, s.t / 16) * Math.min(1, left / 40), 0);
        pose.popPose();
        if (t < 0) { gather(out, pose, s, rgb, s.t / charge); return; }
        float end = Math.min(1, left / 30), fall = end * end * (3 - 2 * end);   // the last second and a half: it falls in
        // The flash.
        if (t < 30) SpellFxRenderer.sphere(out, pose, GLOW, 90 * SpellFxRenderer.ease(Math.min(1, t / 10)), 0xffffff, 1 - t / 30, s.t);
        // The dome, and a second skin that turns the other way.
        float r = DOME * SpellFxRenderer.ease(Math.min(1, t / 14)) * fall * (1 + .015f * (float) Math.sin(s.t * .5f));
        SpellFxRenderer.sphere(out.order(-1), pose, SOLID, r * .98f, 0x1a0c52, .5f, 0);
        SpellFxRenderer.sphere(out, pose, SPACE, r, rgb, .8f, s.t * 1.5f);
        SpellFxRenderer.sphere(out, pose, SPARK, r * 1.02f, 0xffffff, .55f, -s.t * 2.5f);
        SpellFxRenderer.sphere(out, pose, GLOW, 9 + 3 * (float) Math.sin(s.t * .7f), 0xffffff, .9f, s.t);
        // The wall runs out, then stands at the edge and sinks.
        float reach = Math.min(s.size, t * s.length), stood = Math.max(0, t - s.size / s.length);
        wall(out, pose, reach, 90 * Math.max(.25f, 1 - stood / 90), rgb, Math.max(.35f, 1 - stood / 120) * fall, s.t);
        for (int i = 0; i < 3; i++) {   // rings on the ground, one after the other
            float k = (t - i * 14) / 50;
            if (k > 0 && k < 1) { pose.pushPose(); pose.translate(0, 1 + i, 0); SpellFxRenderer.flat(out, pose, RING, s.size * 1.2f * SpellFxRenderer.ease(k), i == 1 ? 0xffffff : rgb, 1 - k); pose.popPose(); }
        }
        // The pillar, two ribbons that climb round it, and its halos.
        float wide = (11 + 16 * Math.max(0, 1 - t / 40)) * fall;
        SpellFxRenderer.cylinder(out, pose, BEAM, wide, 300, rgb, .8f, s.t * 3);
        SpellFxRenderer.cylinder(out, pose, BEAM, wide * .5f, 300, 0xffffff, 1, -s.t * 3);
        for (int i = 0; i < 2; i++) ribbon(out, pose, 26 * fall, i * Math.PI + s.t * .12, 230 * Math.min(1, t / 25), i == 0 ? rgb : 0xc79bff, .85f);
        for (int i = 0; i < 4; i++) {
            float open = SpellFxRenderer.ease(Math.clamp((t - 6 - i * 5) / 14, 0, 1));
            pose.pushPose();
            pose.translate(0, 74 + i * 34, 0);
            pose.rotate(Axis.YP, s.t * .03f * (i % 2 == 0 ? 1 : -1));
            pose.rotate(Axis.ZP, .1f);
            SpellFxRenderer.flat(out, pose, i % 2 == 0 ? RING : SpellFxRenderer.CIRCLE, (88 - i * 16) * open * fall, i % 2 == 0 ? 0xffffff : rgb, .9f);
            pose.popPose();
        }
        // Lightning off the dome: a new set every three ticks, and many more of them at the start.
        var dice = new Random((long) (s.t / 3) * 7919L + s.life);
        int bolts = t < 90 ? 9 : 4;
        for (int i = 0; i < bolts; i++) bolt(out, pose, dice, s.size, fall);
    }

    /** Before it goes off: streaks and rings of light fall into a point that swells, and at the last moment shrinks to nothing. */
    private static void gather(SubmitNodeCollector out, PoseStack pose, SpellFxRenderer.State s, int rgb, float k) {
        out.submitCustomGeometry(pose, RenderTypes.eyes(BEAM), (p, b) -> {
            var dice = new Random(s.life);
            for (int i = 0; i < 70; i++) {
                double turn = dice.nextDouble() * Math.PI * 2, up = dice.nextDouble() * 1.3;
                float way = (k * 2.2f + dice.nextFloat()) % 1, d = s.size * (1 - way * way), long_ = 6 + 22 * way, x = (float) (Math.cos(turn) * Math.cos(up)), y = (float) Math.sin(up), z = (float) (Math.sin(turn) * Math.cos(up));
                strip(b, p, x * d, y * d, z * d, x * (d + long_), y * (d + long_), z * (d + long_), .5f, .1f, SpellFxRenderer.argb(i % 3 == 0 ? 0xffffff : rgb, Math.min(1, way * 3) * Math.min(1, k * 4)));
            }
        });
        for (int i = 0; i < 3; i++) {
            float way = (k * 2 + i / 3f) % 1;
            pose.pushPose(); pose.translate(0, 1 + i * .3f, 0); SpellFxRenderer.flat(out, pose, RING, s.size * (1 - way), rgb, way); pose.popPose();
        }
        float r = k < .8f ? 3 + 14 * k : 14 * (1 - k) * 5 + .5f;
        SpellFxRenderer.sphere(out, pose, GLOW, r, 0xffffff, 1, s.t * 4);
        SpellFxRenderer.sphere(out, pose, SPARK, r * 1.5f, 0xc79bff, .7f, -s.t * 6);
    }

    /** Three sheets round the whole circle, bright at the foot and gone at the top. */
    private static void wall(SubmitNodeCollector out, PoseStack pose, float r, float high, int rgb, float a, float t) {
        if (r < 1 || a <= 0) return;
        final int SIDES = 72;
        final float[] at = {-50, 0, high * .25f, high}, bright = {.6f, 1, .65f, 0};
        for (int sheet = 0; sheet < 3; sheet++) {
            final float in = Math.max(.5f, r - sheet * 4), strong = a * (1 - sheet * .25f), drift = t * (.02f + sheet * .013f) + sheet * .37f;
            final int color = sheet == 1 ? 0xffffff : rgb;
            out.submitCustomGeometry(pose, RenderTypes.eyes(BEAM), (p, b) -> {
                for (int i = 0; i < SIDES; i++) for (int k = 0; k < 3; k++) {
                    double a0 = Math.PI * 2 * i / SIDES, a1 = Math.PI * 2 * (i + 1) / SIDES;
                    float x0 = in * (float) Math.cos(a0), z0 = in * (float) Math.sin(a0), x1 = in * (float) Math.cos(a1), z1 = in * (float) Math.sin(a1), u0 = i * .5f + drift, u1 = u0 + .5f, v0 = at[k] / 40, v1 = at[k + 1] / 40;
                    int low = SpellFxRenderer.argb(color, strong * bright[k]), up = SpellFxRenderer.argb(color, strong * bright[k + 1]);
                    quad(b, p, x0, at[k], z0, x0, at[k + 1], z0, x1, at[k + 1], z1, x1, at[k], z1, u0, u1, v0, v1, low, up);
                }
            });
        }
    }

    private static void ribbon(SubmitNodeCollector out, PoseStack pose, float r, double turn, float high, int rgb, float a) {
        final int STEPS = 60;
        out.submitCustomGeometry(pose, RenderTypes.eyes(BEAM), (p, b) -> {
            for (int i = 0; i < STEPS; i++) {
                float k0 = (float) i / STEPS, k1 = (float) (i + 1) / STEPS;
                double a0 = turn + k0 * 14, a1 = turn + k1 * 14;
                float x0 = r * (float) Math.cos(a0), z0 = r * (float) Math.sin(a0), x1 = r * (float) Math.cos(a1), z1 = r * (float) Math.sin(a1), y0 = k0 * high, y1 = k1 * high;
                int c = SpellFxRenderer.argb(rgb, a * (1 - k0));
                quad(b, p, x0, y0, z0, x0, y0 + 7, z0, x1, y1 + 7, z1, x1, y1, z1, 0, 1, 0, 1, c, c);
            }
        });
    }

    /** A jagged bolt from the skin of the dome down to somewhere in the circle. */
    private static void bolt(SubmitNodeCollector out, PoseStack pose, Random dice, float size, float a) {
        final int PARTS = 9;
        double turn = dice.nextDouble() * Math.PI * 2, up = .5 + dice.nextDouble() * .9;
        float x = DOME * (float) (Math.cos(turn) * Math.cos(up)), y = DOME * (float) Math.sin(up), z = DOME * (float) (Math.sin(turn) * Math.cos(up));
        double to = turn + (dice.nextDouble() - .5); float far = DOME + 8 + dice.nextFloat() * (size - DOME - 8), tx = far * (float) Math.cos(to), tz = far * (float) Math.sin(to);
        var at = new float[PARTS + 1][];
        for (int i = 0; i <= PARTS; i++) {
            float k = (float) i / PARTS, off = i == 0 || i == PARTS ? 0 : 7;
            at[i] = new float[]{x + (tx - x) * k + (dice.nextFloat() - .5f) * 2 * off, y + (-6 - y) * k + (float) Math.sin(k * Math.PI) * 14 + (dice.nextFloat() - .5f) * off, z + (tz - z) * k + (dice.nextFloat() - .5f) * 2 * off};
        }
        out.submitCustomGeometry(pose, RenderTypes.eyes(GLOW), (p, b) -> {
            for (int i = 0; i < PARTS; i++) {
                strip(b, p, at[i][0], at[i][1], at[i][2], at[i + 1][0], at[i + 1][1], at[i + 1][2], 2.2f, 2.2f, SpellFxRenderer.argb(0xb58cff, .85f * a));
                strip(b, p, at[i][0], at[i][1], at[i][2], at[i + 1][0], at[i + 1][1], at[i + 1][2], .7f, .7f, SpellFxRenderer.argb(0xffffff, a));
            }
        });
    }

    /** A line with some width, as two crossed bands, so it shows from every side. */
    private static void strip(VertexConsumer b, PoseStack.Pose p, float x0, float y0, float z0, float x1, float y1, float z1, float w0, float w1, int c) {
        float dx = x1 - x0, dz = z1 - z0, flat = (float) Math.sqrt(dx * dx + dz * dz), sx = flat < .01f ? 1 : -dz / flat, sz = flat < .01f ? 0 : dx / flat;
        quad(b, p, x0 - sx * w0, y0, z0 - sz * w0, x1 - sx * w1, y1, z1 - sz * w1, x1 + sx * w1, y1, z1 + sz * w1, x0 + sx * w0, y0, z0 + sz * w0, .3f, .7f, .4f, .6f, c, c);
        quad(b, p, x0, y0 - w0, z0, x1, y1 - w1, z1, x1, y1 + w1, z1, x0, y0 + w0, z0, .3f, .7f, .4f, .6f, c, c);
    }

    /** Both faces. {@code c0} colours the first and last corner. */
    private static void quad(VertexConsumer b, PoseStack.Pose p, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, float u0, float u1, float v0, float v1, int c0, int c1) {
        SpellFxRenderer.v(b, p, ax, ay, az, u0, v0, c0); SpellFxRenderer.v(b, p, bx, by, bz, u0, v1, c1); SpellFxRenderer.v(b, p, cx, cy, cz, u1, v1, c1); SpellFxRenderer.v(b, p, dx, dy, dz, u1, v0, c0);
        SpellFxRenderer.v(b, p, dx, dy, dz, u1, v0, c0); SpellFxRenderer.v(b, p, cx, cy, cz, u1, v1, c1); SpellFxRenderer.v(b, p, bx, by, bz, u0, v1, c1); SpellFxRenderer.v(b, p, ax, ay, az, u0, v0, c0);
    }
}
