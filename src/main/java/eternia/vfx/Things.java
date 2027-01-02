package eternia.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * The effects that are no magic at all: marks on the ground that say where something will happen, cords, and the paper and
 * ribbons of presents and parties. Paper and cords are lit by the world like any block. Pictures: tools/generate_fx_art.py.
 */
final class Things {
    private Things() {}
    private static final Identifier SHEET = SpellFxRenderer.tex("art/things");
    private static final int[] PAPER = {0xe8433f, 0xffc936, 0x3f8cf0, 0x58c850, 0xa45be0, 0xff7fb8, 0xf7f4ea};

    /** A rim with dashes, and for short ones a second rim that grows until the time is over. */
    static void zone(SubmitNodeCollector out, PoseStack pose, SpellFxRenderer.State s, float a) {
        float r = s.size, wide = Math.min(.5f, r * .3f); int rgb = s.color & 0xffffff;
        FxArt.ring(out, pose, FxArt.ZONE, 0, .06f, 0, FxArt.EAST, FxArt.SOUTH, r - wide, r, Math.max(2, Math.round(r * 2.1f)), s.life > 120 ? s.t * .002f : 0, rgb, a);
        float k = r * Math.min(1, s.t / (s.life - 2)); if (s.life <= 120 && k > .3f) FxArt.ring(out, pose, FxArt.ZONE, 0, .05f, 0, FxArt.EAST, FxArt.SOUTH, k - .22f, k, Math.max(2, Math.round(k * 2.1f)), 0, rgb, a * .75f);
    }

    /** Arrow heads that run the way the danger will; the stretch that is full shows how long is left. */
    static void path(SubmitNodeCollector out, PoseStack pose, SpellFxRenderer.State s, float a) {
        double yaw = Math.toRadians(s.yaw), pitch = Math.toRadians(s.pitch); float dx = (float) (-Math.sin(yaw) * Math.cos(pitch)), dy = (float) -Math.sin(pitch), dz = (float) (Math.cos(yaw) * Math.cos(pitch)), half = Math.max(.75f, s.size), h = Math.max(.01f, (float) Math.hypot(dx, dz)), sx = dz / h * half, sz = -dx / h * half, each = half * 1.5f, run = s.t * .05f, full = s.length * Math.min(1, s.t / (s.life - 2));
        out.submitCustomGeometry(pose, Glow.art(FxArt.PATH.tex()), (p, b) -> {
            strip(b, p, 0, full, dx, dy, dz, sx, sz, each, run, SpellFxRenderer.argb(s.color & 0xffffff, a)); strip(b, p, full, s.length, dx, dy, dz, sx, sz, each, run, SpellFxRenderer.argb(s.color & 0xffffff, a * .3f));
        });
    }
    private static void strip(VertexConsumer b, PoseStack.Pose p, float from, float to, float dx, float dy, float dz, float sx, float sz, float each, float run, int c) {
        if (to - from < .01f) return; float v0 = run - from / each, v1 = run - to / each, y = .05f;
        FxArt.patch(b, p, dx * from - sx, dy * from + y, dz * from - sz, 0, v0, c, dx * to - sx, dy * to + y, dz * to - sz, 0, v1, c, dx * to + sx, dy * to + y, dz * to + sz, 1, v1, c, dx * from + sx, dy * from + y, dz * from + sz, 1, v0, c);
    }

    /** It shoots out, hangs a little, and is gone at once at the end. */
    static void cord(SubmitNodeCollector out, PoseStack pose, SpellFxRenderer.State s) {
        double yaw = Math.toRadians(s.yaw), pitch = Math.toRadians(s.pitch); float dx = (float) (-Math.sin(yaw) * Math.cos(pitch)), dy = (float) -Math.sin(pitch), dz = (float) (Math.cos(yaw) * Math.cos(pitch)), len = s.length * Math.min(1, (s.t + 1) / 3), w = Math.max(.03f, s.size) / 2, h = (float) Math.hypot(dx, dz), sag = h * len * .035f;
        float ax = h < .01f ? 1 : dz / h, az = h < .01f ? 0 : -dx / h, bx = dy * az, by = dz * ax - dx * az, bz = -dy * ax; int c = 0xff000000 | s.color, parts = h < .01f ? 1 : 10;
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(SHEET), (p, b) -> {
            for (int i = 0; i < parts; i++) for (int side = 0; side < 2; side++) {
                float k0 = (float) i / parts, k1 = (float) (i + 1) / parts, l0 = len * k0, l1 = len * k1, y0 = -sag * 4 * k0 * (1 - k0), y1 = -sag * 4 * k1 * (1 - k1), u0 = l0 / (w * 8), u1 = l1 / (w * 8), ox = (side == 0 ? ax : bx) * w, oy = side == 0 ? 0 : by * w, oz = (side == 0 ? az : bz) * w;
                quad(b, p, s.lightCoords, c, dx * l0 - ox, dy * l0 + y0 - oy, dz * l0 - oz, u0, 0, dx * l1 - ox, dy * l1 + y1 - oy, dz * l1 - oz, u1, 0, dx * l1 + ox, dy * l1 + y1 + oy, dz * l1 + oz, u1, .5f, dx * l0 + ox, dy * l0 + y0 + oy, dz * l0 + oz, u0, .5f);
            }
        });
    }

    /** Scraps of paper that keep drifting down round a present. */
    static void gift(SubmitNodeCollector out, PoseStack pose, SpellFxRenderer.State s, float a) {
        if (a < .5f) return;
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(SHEET), (p, b) -> {
            for (int i = 0; i < 14; i++) {
                float k = (s.t / 70 + FxArt.rnd(i, 1)) % 1; double turn = i * 2.4 + s.t * .012; float d = s.size * (.55f + .5f * FxArt.rnd(i, 2));
                scrap(b, p, s, i, (float) Math.cos(turn) * d + (float) Math.sin(s.t * .09 + i) * .15f, s.gy + .03f + 2.8f * (1 - k), (float) Math.sin(turn) * d, s.t * .16f + i, .085f * Math.min(1, Math.min(k, 1 - k) * 8));
            }
        });
    }
    /** The burst: everything is thrown up at once, slowed by the air, and comes down turning until it lies on the floor. */
    static void party(SubmitNodeCollector out, PoseStack pose, SpellFxRenderer.State s) {
        int n = Math.clamp((int) s.length, 8, 160), ribbons = Math.min(9, n / 10); float shrink = Math.clamp((s.life - s.t) / 10, 0, 1);
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(SHEET), (p, b) -> {
            float[] at = new float[3];
            for (int i = 0; i < n; i++) { fly(at, s, i, s.t); scrap(b, p, s, i, at[0], at[1], at[2], at[1] <= s.gy + .04f ? i : s.t * (.18f + .2f * FxArt.rnd(i, 7)) + i, (.085f + .06f * FxArt.rnd(i, 8)) * shrink); }
            for (int i = 0; i < ribbons; i++) {   // a curl that trails behind its head
                int c = 0xff000000 | PAPER[i % PAPER.length]; float[] was = null; final int parts = 14;
                for (int j = 0; j <= parts; j++) {
                    fly(at, s, 1000 + i, Math.max(0, s.t - j * .55f)); double turn = j * .9 + i + s.t * .12; float wide = .16f * Math.min(1, s.t / 6) * shrink; float[] now = {at[0] + (float) Math.cos(turn) * wide, at[1] + j * .035f * Math.min(1, s.t / 6), at[2] + (float) Math.sin(turn) * wide};
                    if (was != null) { float w = .07f * shrink; quad(b, p, s.lightCoords, c, was[0], was[1] - w, was[2], (j - 1) / 8f, .875f, now[0], now[1] - w, now[2], j / 8f, .875f, now[0], now[1] + w, now[2], j / 8f, 1, was[0], was[1] + w, was[2], (j - 1) / 8f, 1); }
                    was = now;
                }
            }
        });
    }
    /** Where piece {@code i} is at a time. */
    private static void fly(float[] at, SpellFxRenderer.State s, int i, float t) {
        int q = i + s.seed * 13; double turn = FxArt.rnd(q, 1) * 6.283; float drift = 1 - (float) Math.exp(-t / 6), out = s.size * (.3f + 1.4f * FxArt.rnd(q, 2)), up = s.size * (.4f + 1.5f * FxArt.rnd(q, 3)), fall = Math.max(0, t - 5), sway = Math.min(1, fall / 12) * .22f;
        at[0] = (float) Math.cos(turn) * out * drift + sway * (float) Math.sin(t * .17 + q); at[2] = (float) Math.sin(turn) * out * drift + sway * (float) Math.cos(t * .14 + q);
        at[1] = Math.max(s.gy + .03f + .0007f * (i % 20), up * drift - (.055f + .03f * FxArt.rnd(q, 4)) * fall * Math.min(1, fall / 10));
    }
    private static void scrap(VertexConsumer b, PoseStack.Pose p, SpellFxRenderer.State s, int i, float x, float y, float z, float turn, float r) {
        if (r < .005f) return; boolean lies = y <= s.gy + .06f; float cos = (float) Math.cos(turn), sin = (float) Math.sin(turn), tilt = lies ? 0 : (float) Math.sin(turn * 1.7f), flat = (float) Math.sqrt(1 - tilt * tilt), u = (i & 7) / 8f;
        float ax = cos * r, az = sin * r, bx = -sin * r * flat, by = tilt * r, bz = cos * r * flat;
        quad(b, p, s.lightCoords, 0xff000000 | PAPER[i % PAPER.length], x - ax - bx, y - by, z - az - bz, u, .5625f, x - ax + bx, y + by, z - az + bz, u, .8125f, x + ax + bx, y + by, z + az + bz, u + .125f, .8125f, x + ax - bx, y - by, z + az - bz, u + .125f, .5625f);
    }

    /** Four corners, seen from both sides, lit by the world. */
    private static void quad(VertexConsumer b, PoseStack.Pose p, int light, int c, float x0, float y0, float z0, float u0, float v0, float x1, float y1, float z1, float u1, float v1, float x2, float y2, float z2, float u2, float v2, float x3, float y3, float z3, float u3, float v3) {
        v(b, p, light, c, x0, y0, z0, u0, v0); v(b, p, light, c, x1, y1, z1, u1, v1); v(b, p, light, c, x2, y2, z2, u2, v2); v(b, p, light, c, x3, y3, z3, u3, v3);
    }
    private static void v(VertexConsumer b, PoseStack.Pose p, int light, int c, float x, float y, float z, float u, float v) { b.addVertex(p, x, y, z).setColor(c).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0, 1, 0); }
}
