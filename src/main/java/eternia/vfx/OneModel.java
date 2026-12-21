package eternia.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * The One (White Room, Noxys 20 Dec): a vast 3D figure whose body is a window into deep space. Each vertex takes its
 * texture from the direction you see it in, so the galaxy inside him stays put in the sky while you move and his
 * outline slides over it. A violet rim lights his edges, two stars burn for eyes, and his reflection stands in the lake.
 * Original design: a tall, slender being with broad shoulders and a short mantle, built from smooth ellipsoids.
 */
final class OneModel {
    private OneModel() {}
    static final Identifier GALAXY = SpellFxRenderer.tex("galaxy"), GLOW = SpellFxRenderer.tex("glow");

    /** Body parts as ellipsoids, in fractions of his height: centre x, y, z, radii x, y, z. Front faces -z. */
    static final float[][] PARTS = {
        {0, 0.905f, 0, 0.052f, 0.066f, 0.058f},          // head
        {0, 0.835f, 0.004f, 0.028f, 0.04f, 0.028f},      // neck
        {0, 0.715f, 0, 0.135f, 0.095f, 0.075f},          // chest
        {0, 0.585f, 0, 0.095f, 0.085f, 0.065f},          // waist
        {0, 0.47f, 0, 0.105f, 0.07f, 0.068f},            // hips
        {-0.052f, 0.25f, 0, 0.048f, 0.23f, 0.05f},       // legs
        {0.052f, 0.25f, 0, 0.048f, 0.23f, 0.05f},
        {-0.15f, 0.765f, 0, 0.055f, 0.05f, 0.055f},      // shoulders
        {0.15f, 0.765f, 0, 0.055f, 0.05f, 0.055f},
        {-0.178f, 0.645f, 0, 0.04f, 0.115f, 0.042f},     // upper arms
        {0.178f, 0.645f, 0, 0.04f, 0.115f, 0.042f},
        {-0.19f, 0.455f, -0.01f, 0.034f, 0.105f, 0.036f}, // forearms
        {0.19f, 0.455f, -0.01f, 0.034f, 0.105f, 0.036f},
        {-0.192f, 0.33f, -0.015f, 0.028f, 0.042f, 0.03f}, // hands
        {0.192f, 0.33f, -0.015f, 0.028f, 0.042f, 0.03f},
        {0, 0.62f, 0.07f, 0.17f, 0.24f, 0.035f},         // a short mantle down his back
    };
    static final int LON = 18, LAT = 12;

    /** Draws him (and his reflection, dimmer) with feet at the entity's origin; eye = viewer's eye relative to that. */
    static void draw(SubmitNodeCollector out, PoseStack pose, float height, float alpha, float ex, float ey, float ez, float t) {
        float breathe = 1f + 0.006f * (float) Math.sin(t * 0.05);
        for (int mirror = 0; mirror < 2; mirror++) {
            final float a = mirror == 0 ? alpha : alpha * 0.45f, flip = mirror == 0 ? 1 : -1;
            final int body = ((int) (a * 255) << 24) | 0xffffff;
            out.submitCustomGeometry(pose, RenderTypes.entityTranslucent(GALAXY), (p, b) -> {
                for (float[] e : PARTS) ellipsoid(b, p, e, height * breathe, flip, ex, ey, ez, body, false, t);
            });
            final float glow = mirror == 0 ? alpha : alpha * 0.35f;
            out.submitCustomGeometry(pose, RenderTypes.eyes(GLOW), (p, b) -> {
                for (float[] e : PARTS) ellipsoid(b, p, e, height * breathe * 1.012f, flip, ex, ey, ez, rimColor(glow), true, t);
                float eyeR = height * 0.011f * (1f + 0.15f * (float) Math.sin(t * 0.21));
                for (int side = -1; side <= 1; side += 2)
                    ellipsoid(b, p, new float[]{side * 0.021f, 0.912f, -0.05f, eyeR / height, eyeR / height, eyeR / height}, height, flip, ex, ey, ez, 0xff000000 | scale(0xf4e8ff, glow), false, t);
            });
        }
    }

    static int rimColor(float a) { return 0xff000000 | scale(0xa070ff, a); }

    static int scale(int rgb, float a) {
        int r = (int) (((rgb >> 16) & 255) * a), g = (int) (((rgb >> 8) & 255) * a), bl = (int) ((rgb & 255) * a);
        return (r << 16) | (g << 8) | bl;
    }

    /**
     * One ellipsoid. Body pass: texture from the view direction (a window into space). Rim pass: additive light that
     * grows toward the silhouette (where the surface turns away from you).
     */
    static void ellipsoid(VertexConsumer b, PoseStack.Pose p, float[] e, float h, float flip, float ex, float ey, float ez, int color, boolean rim, float t) {
        float cx = e[0] * h, cy = e[1] * h * flip, cz = e[2] * h, rx = e[3] * h, ry = e[4] * h, rz = e[5] * h;
        float[][] q = new float[4][];
        for (int i = 0; i < LAT; i++) {
            for (int j = 0; j < LON; j++) {
                q[0] = vert(i, j, cx, cy, cz, rx, ry, rz); q[1] = vert(i + 1, j, cx, cy, cz, rx, ry, rz);
                q[2] = vert(i + 1, j + 1, cx, cy, cz, rx, ry, rz); q[3] = vert(i, j + 1, cx, cy, cz, rx, ry, rz);
                float[] u = new float[4], w = new float[4]; int[] c = new int[4];
                float min = 9, max = -9;
                for (int k = 0; k < 4; k++) {
                    float dx = q[k][0] - ex, dy = q[k][1] - ey, dz = q[k][2] - ez;
                    float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-5f;
                    dx /= len; dy /= len; dz /= len;
                    // The galaxy is painted on his body (so he reads as a solid 3D shape) and drifts a little
                    // with your view, so it seems to move inside him as you walk.
                    float px = q[k][0] / h, py = Math.abs(q[k][1]) / h, pz = q[k][2] / h;
                    u[k] = 0.5f + px * 0.9f + pz * 0.45f + dx * 0.07f + t * 0.0004f;
                    w[k] = 0.12f + (1f - py) * 0.76f - dy * 0.05f;
                    min = Math.min(min, u[k]); max = Math.max(max, u[k]);
                    if (rim) {
                        float facing = Math.abs(q[k][3] * dx + q[k][4] * dy + q[k][5] * dz); // 1 facing you, 0 at the edge
                        float edge = (1 - facing); edge = edge * edge * edge;
                        int base = color & 0xffffff;
                        c[k] = 0xff000000 | scale(base, edge);
                    } else {
                        // Light from above and in front, darker on the far sides and underneath: real 3D form.
                        float nx = q[k][3], ny = q[k][4] * flip, nz = q[k][5];
                        float diff = Math.max(0, nx * 0.36f + ny * 0.72f - nz * 0.59f);
                        float facing = Math.abs(nx * dx + ny * dy + nz * dz);
                        float shade = Math.min(1f, 0.18f + 0.62f * diff + 0.32f * facing);
                        c[k] = (color & 0xff000000) | scale(color & 0xffffff, shade);
                    }
                }
                for (int k = 0; k < 4; k++) {
                    float ru = rim ? 0.5f : u[k], rw = rim ? 0.5f : w[k];
                    b.addVertex(p, q[k][0], q[k][1], q[k][2]).setColor(c[k]).setUv(ru, rw).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(0xF000F0).setNormal(p, 0, 1, 0);
                }
            }
        }
    }

    /** A point on the ellipsoid and its outward normal: x, y, z, nx, ny, nz. */
    static float[] vert(int i, int j, float cx, float cy, float cz, float rx, float ry, float rz) {
        double th = Math.PI * i / LAT, ph = 2 * Math.PI * j / LON;
        float sx = (float) (Math.sin(th) * Math.cos(ph)), sy = (float) Math.cos(th), sz = (float) (Math.sin(th) * Math.sin(ph));
        float nx = sx / rx, ny = sy / ry, nz = sz / rz, n = (float) Math.sqrt(nx * nx + ny * ny + nz * nz) + 1e-6f;
        return new float[]{cx + rx * sx, cy + ry * sy, cz + rz * sz, nx / n, ny / n, nz / n};
    }
}
