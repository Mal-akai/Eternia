package eternia.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;

/**
 * A rolling cloud of dust with somebody inside it (GOD/Noxys, 30 Dec 2026): clods that turn round each other and trail
 * behind when it moves, and two slit eyes that glow through on the side they look at.
 */
public final class DustVeil {
    private DustVeil() {}
    private static final int CLODS = 34, HAZE = 9, SAND = 0xead3a2, EYE = 0xff9a1e;

    /**
     * @param veil  how thick the cloud is, 0 to 1
     * @param width of the creature
     * @param back  how the cloud trails: opposite to where it goes, longer when faster
     * @param toCam from its feet to the camera
     * @param eyes  left and right eye from its feet, then which way it looks; null for none
     */
    public static void draw(SubmitNodeCollector out, PoseStack pose, float t, float veil, float width, float height, int light, Vec3 back, Vec3 toCam, Vec3[] eyes) {
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(SpellFxRenderer.tex("tornado")), (p, b) -> clods(b, p, t, veil, width, height, light, back, toCam));
        // Softer, see-through dust round the clods, so that the cloud has no hard edge.
        out.submitCustomGeometry(pose, RenderTypes.entityTranslucent(SpellFxRenderer.tex("tornado")), (p, b) -> {
            for (int n = 0; n < HAZE; n++) {
                float a = n * 2.4f - t * .03f, wide = width * (.5f + n % 3 * .1f) * veil, breathe = .5f + .5f * (float) Math.sin(t * .05f + n * 1.7f);
                Vec3 at = new Vec3(Math.cos(a) * width * .45, height * (.35f + n % 3 * .22f), Math.sin(a) * width * .45).add(back.scale(n * .16));
                quad(b, p, at, toCam.subtract(at).normalize(), wide, wide * .85f, n + t * .006f, n % 2 * .25f + .001f, .5f + n / 2 % 2 * .25f + .001f, .248f, tint(1) & 0xffffff | (int) (veil * (40 + 45 * breathe)) << 24, light);
            }
        });
        if (eyes == null || veil < .5f) return;
        for (int i = 0; i < 2; i++) {
            // An eye sits on the side of the head: it shows from the front and from its own side, never through the skull.
            Vec3 side = eyes[i].subtract(eyes[1 - i]).normalize(), see = toCam.subtract(eyes[i]).normalize();
            float shows = (float) Math.clamp((see.dot(eyes[2]) * .8 + see.dot(side) * .75 + .1) * 4, 0, 1) * (veil * 2 - 1);
            if (shows <= 0) continue;
            float blink = (t + 20) % 90 < 4 ? .15f : 1, slant = see.cross(new Vec3(0, 1, 0)).dot(side) > 0 ? -.4f : .4f;
            Vec3 at = eyes[i].add(see.scale(.75));   // in front of the clods, on the same line of sight
            out.submitCustomGeometry(pose, RenderTypes.eyes(SpellFxRenderer.tex("glow")), (p, b) -> quad(b, p, at, see, .26f, .2f, 0, 0, 0, 1, SpellFxRenderer.argb(EYE, shows * .75f), 0xf000f0));
            out.submitCustomGeometry(pose, RenderTypes.eyes(SpellFxRenderer.tex("glow")), (p, b) -> { quad(b, p, at.add(see.scale(.03)), see, .12f, .05f * blink, slant, 0, 0, 1, SpellFxRenderer.argb(0xfff0b0, shows), 0xf000f0); });
            if (shows > .4f) out.submitCustomGeometry(pose, RenderTypes.entityCutout(SpellFxRenderer.tex("pixel")), (p, b) -> {
                slit(b, p, at, see, .16f * shows, .075f * shows, slant, 0xff4a2408);   // a dark lid, so it reads against pale dust by day
                slit(b, p, at.add(see.scale(.015)), see, .125f * shows, .05f * shows * blink, slant, 0xffffa81e);
            });
        }
    }

    private static void clods(VertexConsumer b, PoseStack.Pose p, float t, float veil, float width, float height, int light, Vec3 back, Vec3 toCam) {
        for (int n = 0; n < CLODS; n++) {
            float age = (t * (.011f + n % 3 * .004f) + n * .371f) % 1, a = n * 2.4f + t * (n % 2 == 0 ? .06f : -.045f);
            float puff = (float) Math.sin(Math.PI * Math.min(1, age * 1.15f + .12f));           // swells, then thins out
            float wide = width * (.19f + n % 4 * .045f) * puff * veil, r = width * (.08f + n % 7 * .09f + age * .16f);
            float y = Math.max(wide * .8f, height * (.08f + n * 7 % 10 * .078f + age * .28f));
            Vec3 at = new Vec3(Math.cos(a) * r, y, Math.sin(a) * r).add(back.scale(n % 3 == 0 ? age * 1.3 : age * .35));
            float shade = .78f + .17f * y / height + n % 3 * .05f; int c = tint(shade);
            quad(b, p, at, toCam.subtract(at).normalize(), wide, wide, (n % 4) * .35f + t * .004f * (n % 2 == 0 ? 1 : -1), n % 2 * .25f + .001f, .5f + n / 2 % 2 * .25f + .001f, .248f, c, light);
        }
    }
    private static int tint(float k) { k = Math.min(1, k); return 0xff000000 | (int) ((SAND >> 16 & 255) * k) << 16 | (int) ((SAND >> 8 & 255) * k) << 8 | (int) ((SAND & 255) * k); }

    /** A flat picture that faces {@code see}, turned by {@code roll}. */
    private static void quad(VertexConsumer b, PoseStack.Pose p, Vec3 at, Vec3 see, float wide, float high, float roll, float u, float v, float span, int c, int light) {
        Vec3 right = new Vec3(0, 1, 0).cross(see); right = right.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : right.normalize(); Vec3 up = see.cross(right);
        Vec3 x = right.scale(Math.cos(roll)).add(up.scale(Math.sin(roll))).scale(wide), y = up.scale(Math.cos(roll)).subtract(right.scale(Math.sin(roll))).scale(high);
        corner(b, p, at.subtract(x).add(y), u, v, c, light); corner(b, p, at.subtract(x).subtract(y), u, v + span, c, light);
        corner(b, p, at.add(x).subtract(y), u + span, v + span, c, light); corner(b, p, at.add(x).add(y), u + span, v, c, light);
    }
    /** A narrow eye, pointed at both ends. */
    private static void slit(VertexConsumer b, PoseStack.Pose p, Vec3 at, Vec3 see, float wide, float high, float roll, int c) {
        Vec3 right = new Vec3(0, 1, 0).cross(see); right = right.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : right.normalize(); Vec3 up = see.cross(right);
        Vec3 x = right.scale(Math.cos(roll)).add(up.scale(Math.sin(roll))).scale(wide), y = up.scale(Math.cos(roll)).subtract(right.scale(Math.sin(roll))).scale(high);
        corner(b, p, at.subtract(x), 0, 0, c, 0xf000f0); corner(b, p, at.subtract(y), 0, 1, c, 0xf000f0); corner(b, p, at.add(x), 1, 1, c, 0xf000f0); corner(b, p, at.add(y), 1, 0, c, 0xf000f0);
    }
    private static void corner(VertexConsumer b, PoseStack.Pose p, Vec3 at, float u, float v, int c, int light) {
        b.addVertex(p, (float) at.x, (float) at.y, (float) at.z).setColor(c).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0, 1, 0);
    }
}
