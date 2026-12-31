package eternia.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import eternia.power.Vfx;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Client-only: the enchantments of a held item, drawn as small glowing pixels that start on the item's own outline, so
 * they fit any sword, bow, tool or dragon weapon without art made for it. Positions come from time alone; nothing is
 * stored or ticked. The Particles video setting halves them (Decreased) or hides them (Minimal).
 */
public final class EnchantHeld {
    private EnchantHeld() {}
    private static final Identifier PIXEL = Identifier.fromNamespaceAndPath("eternia", "textures/fx/pixel.png");
    private static final double RANGE = 40;
    /** The points effects grow from: x, y, z, and how far along the item (0 = grip end, 1 = tip). */
    private record Outline(float[][] all, float[][] blade, Vector3f along) {}
    private static final Map<ItemQuads, Outline> OUTLINES = Collections.synchronizedMap(new WeakHashMap<>());

    /** Mixins expose a render state's layers through these. */
    public interface Layers { ItemStackRenderState.LayerRenderState[] eternia$layers(); }
    public interface Layer { ItemQuads eternia$quads(); Vector3fc[] eternia$extents(); void eternia$place(PoseStack.Pose pose); }

    public static void draw(ItemStack stack, ItemStackRenderState item, PoseStack pose, SubmitNodeCollector out, double distanceSqr) {
        if (item.isEmpty() || distanceSqr > RANGE * RANGE || (!stack.isEnchanted()
                && !stack.has(net.minecraft.core.component.DataComponents.CUSTOM_DATA))) return;
        var mc = Minecraft.getInstance();
        var setting = mc.options.particles().get();
        if (setting == ParticleStatus.MINIMAL || mc.level == null) return;
        var shown = EnchantVisuals.held(stack);
        if (shown.isEmpty()) return;
        var layer = (Layer) ((Layers) item).eternia$layers()[0];
        pose.pushPose();
        layer.eternia$place(pose.last());
        Matrix4f at = new Matrix4f(pose.last().pose());
        pose.popPose();
        var outline = outline(layer);
        boolean whole = stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem;
        float[][] points = whole ? outline.all() : outline.blade();
        if (points.length == 0) return;
        float t = mc.level.getGameTime() % 24000 + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float amount = setting == ParticleStatus.DECREASED ? .5f : 1;
        // Pixels are placed in the space around the item, where up is up however the item is swung.
        out.submitCustomGeometry(new PoseStack(), RenderTypes.entityTranslucentEmissive(PIXEL), (p, b) -> {
            var brush = new Brush(b, p, at, points, outline.along(), t);
            for (int i = 0; i < shown.size(); i++) brush.paint(shown.get(i), i, i == 0 ? amount : amount * .5f);
        });
    }

    private static Outline outline(Layer layer) {
        ItemQuads quads = layer.eternia$quads();
        if (!quads.isEmpty()) return OUTLINES.computeIfAbsent(quads, EnchantHeld::trace);
        // Tridents and other specially drawn items have no quads: use the long axis of the model, whose head is at its low end.
        var lo = new Vector3f(Float.MAX_VALUE); var hi = new Vector3f(-Float.MAX_VALUE);
        for (var v : layer.eternia$extents()) { lo.min(v); hi.max(v); }
        if (lo.x > hi.x) return new Outline(new float[0][], new float[0][], new Vector3f());
        var size = new Vector3f(hi).sub(lo); var mid = new Vector3f(lo).add(hi).mul(.5f);
        int axis = size.maxComponent();
        var butt = new Vector3f(mid).setComponent(axis, hi.get(axis)); var head = new Vector3f(mid).setComponent(axis, lo.get(axis));
        var line = new ArrayList<float[]>();
        for (int i = 0; i < 32; i++) {
            float u = i / 31f;
            var v = new Vector3f(butt).lerp(head, u);
            line.add(new float[]{v.x, v.y, v.z, u});
        }
        return new Outline(line.toArray(float[][]::new), line.stream().filter(v -> v[3] > .5f).toArray(float[][]::new), new Vector3f(head).sub(butt));
    }

    /** Every pixel edge of a flat sprite, or points spread over the faces of a 3D model. */
    private static Outline trace(ItemQuads quads) {
        var list = new ArrayList<float[]>();
        for (BakedQuad q : quads.all()) {
            var a = q.position(0); var b = q.position(1); var c = q.position(2); var d = q.position(3);
            float w = a.distance(b), h = b.distance(c);
            if (w > .95f && h > .95f) continue;   // a sprite's front and back: mostly empty texture
            int n = Math.clamp(Math.round(Math.max(w, h) * 16), 1, 16);
            for (int i = 0; i < n; i++) {
                float u = (i + .5f) / n;
                Vector3f v = w >= h ? new Vector3f(a).lerp(b, u).add(new Vector3f(d).lerp(c, u)) : new Vector3f(b).lerp(c, u).add(new Vector3f(a).lerp(d, u));
                v.mul(.5f);
                list.add(new float[]{v.x, v.y, v.z, 0});
            }
        }
        if (list.isEmpty()) return new Outline(new float[0][], new float[0][], new Vector3f());
        // Held tools point from the lower left of their sprite to the upper right.
        float lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE;
        for (var v : list) { lo = Math.min(lo, v[0] + v[1]); hi = Math.max(hi, v[0] + v[1]); }
        for (var v : list) v[3] = (v[0] + v[1] - lo) / Math.max(1e-4f, hi - lo);
        List<float[]> blade = list.stream().filter(v -> v[3] > .42f).toList();
        return new Outline(list.toArray(float[][]::new), blade.toArray(float[][]::new), new Vector3f(1, 1, 0));
    }

    /** Draws one item's pixels for one frame. */
    private static final class Brush {
        final VertexConsumer b; final PoseStack.Pose p; final Matrix4f at; final float[][] points; final float t, px;
        final Vector3f x, y, z, along;
        Brush(VertexConsumer b, PoseStack.Pose p, Matrix4f at, float[][] points, Vector3f along, float t) {
            this.b = b; this.p = p; this.at = at; this.points = points; this.t = t;
            x = at.getColumn(0, new Vector3f()); y = at.getColumn(1, new Vector3f()); z = at.getColumn(2, new Vector3f());
            px = x.length() / 16;                 // one item pixel
            this.along = at.transformDirection(new Vector3f(along)).normalize();
            x.normalize(); y.normalize(); z.normalize();
        }

        static int hash(int a, int b) { int h = a * 0x9E3779B1 ^ b * 0x85EBCA6B; h ^= h >>> 15; h *= 0xC2B2AE35; return (h ^ h >>> 13) & 0x7fffffff; }
        static float rnd(int h, int k) { return (hash(h, k) & 0xffff) / 65535f; }
        Vector3f spot(int h) { var v = points[h % points.length]; return at.transformPosition(new Vector3f(v[0], v[1], v[2])); }
        static int mix(int a, int b, float u) {
            int r = 0;
            for (int s = 0; s <= 16; s += 8) r |= (int) ((a >> s & 255) * (1 - u) + (b >> s & 255) * u) << s;
            return r;
        }

        void paint(EnchantVisuals.Active a, int slot, float amount) {
            var theme = a.look().theme();
            int core = a.color(), glow = theme == Vfx.Theme.FIRE || theme == Vfx.Theme.LIGHTNING ? mix(core, 0xfff6b0, .65f) : theme.glow;
            int level = Math.min(a.level(), 5);
            switch (a.look().held()) {
                // Blue-white needles grow out of the blade, hold, then melt.
                case RIME -> each(slot, (int) (amount * 12), 42, (h, f, v) -> {
                    float s = (float) Math.sin(Math.PI * f);
                    float dz = (h % 2 == 0 ? 1 : -1) * px * s;
                    for (int k = 0; k < 4; k++) {
                        v.fma(dz * .63f, z).fma(px * .28f, along);
                        cube(v, px * s * (1 - .18f * k), mix(0x29baff, 0xf1ffff, k / 3f), .72f);
                    }
                });
                // Two strands spiral up the limbs of a bow.
                case BRAID -> each(slot, (int) (amount * (5 + level)), 24, (h, f, v) -> {
                    float s = (float) Math.sin(Math.PI * f);
                    for (int k = 0; k < 6; k++) {
                        double a0 = f * 9 + k * .42;
                        var q = new Vector3f(v).fma(px * (f * 6 - 3 + k * .5f), along)
                            .fma(px * (float) Math.sin(a0), z).fma(px * (float) Math.cos(a0), x);
                        cube(q, px * .54f * s, k % 2 == 0 ? 0xffe19b : 0xfffcdf, .68f);
                    }
                });
                case FACETS, RUNES, PLATES -> {
                    // Stable anchors keep each inscription attached while the weapon moves.
                    boolean ward = a.look().held() == EnchantVisuals.Held.RUNES;
                    boolean plate = a.look().held() == EnchantVisuals.Held.PLATES;
                    for (int i = 0; i < Math.max(1, (int) (amount * 5)); i++) {
                        var v = spot(hash(i, slot + 17));
                        float pulse = .5f + .5f * (float) Math.cos(t * .14 + i * 1.8);
                        v.fma((i % 2 == 0 ? 1 : -1) * px * 1.2f, z);
                        for (int k = -2; k <= 2; k++) {
                            float rise = plate ? 1 : 2 - Math.abs(k);
                            for (int side = -1; side <= 1; side += 2) {
                                if (rise == 0 && side == 1) continue;
                                var q = new Vector3f(v).fma(px * k * .48f, x).fma(side * rise * px * .5f, y);
                                cube(q, px * .53f, ward ? 0x63e4ff : plate ? 0xffbd59 : 0x9cfff5, .32f + .46f * pulse);
                            }
                        }
                        if (ward) cube(v, px * .69f, 0xffffff, .85f);
                    }
                }
                case PINIONS -> each(slot, (int) (amount * 5), 38, (h, f, v) -> {
                    float s = (float) Math.sin(Math.PI * f);
                    v.add(px * (float) Math.sin(6 * f), -px * 5 * f, 0);
                    for (int k = -2; k <= 2; k++) {
                        var q = new Vector3f(v).add(px * .38f * k, px * .7f * k, 0);
                        cube(q, px * s * (1.2f - .34f * Math.abs(k)), k < 0 ? 0x91dfff : 0xffffff, .73f);
                    }
                });
                case FLAMES -> each(slot, (int) (amount * (19 + 5 * level)), 13, (h, f, v) -> {
                    v.add((rnd(h, 1) - .5f) * px * 2 * f, px * (.2f + 4.2f * f), (rnd(h, 2) - .5f) * px * 2 * f);
                    cube(v, px * (1.06f - .8f * f), f < .22f ? glow : f < .6f ? core : mix(core, 0x8a1408, .65f), .79f - .57f * f);
                });
                case MOTES -> each(slot, (int) (amount * (5 + 2 * level)), 34, (h, f, v) -> {
                    v.add((rnd(h, 1) - .5f) * px * 4, px * 5 * f, (rnd(h, 2) - .5f) * px * 4);
                    float s = (float) Math.sin(Math.PI * f);
                    cube(v, px * .8f * s, f < .5f ? glow : core, .95f);
                });
                case DRIPS -> each(slot, (int) (amount * (6 + 2 * level)), 24, (h, f, v) -> {
                    float fall = Math.max(0, f - .35f) / .65f;      // gather on the edge, then let go
                    v.add(0, -px * 7 * fall * fall, 0);
                    cube(v, px * Math.min(1, f * 4) * (1 - .4f * fall), fall > 0 ? core : mix(core, glow, .5f), .9f);
                });
                case SMOKE -> each(slot, (int) (amount * 16), 30, (h, f, v) -> {
                    v.add((rnd(h, 1) - .5f) * px * 4 * f, px * 6 * f, (rnd(h, 2) - .5f) * px * 4 * f);
                    cube(v, px * (.8f + 1.1f * f), rnd(h, 3) < .7f ? theme.core : theme.glow, .7f * (1 - f));
                });
                case PULL -> each(slot, (int) (amount * (12 + 2 * level)), 20, (h, f, v) -> {
                    float d = px * 6 * (1 - f) * (1 - f);
                    double yaw = rnd(h, 1) * Math.PI * 2 + f * 2, up = rnd(h, 2) * 2 - 1, flat = Math.sqrt(1 - up * up);
                    v.add((float) (Math.cos(yaw) * flat) * d, (float) up * d, (float) (Math.sin(yaw) * flat) * d);
                    cube(v, px * (.45f + .5f * f), f > .7f ? glow : core, Math.min(1, f * 3) * .95f);
                });
                case TWINKLE -> each(slot, (int) (amount * (3 + level)), 26, (h, f, v) -> {
                    float s = (float) Math.sin(Math.PI * Math.min(1, f * 2));
                    if (f >= .5f) return;                          // half the time dark, so it reads as a glint
                    int gold = a.look().theme() == Vfx.Theme.LIGHT ? 0xffd84a : core;
                    cube(v, px * s, 0xffffff, 1);
                    for (int k = -1; k <= 1; k += 2) {
                        cube(new Vector3f(x).mul(px * k * s).add(v), px * .7f * s, gold, .95f);
                        cube(new Vector3f(y).mul(px * k * s).add(v), px * .7f * s, gold, .95f);
                    }
                });
                case GLINT -> {                                    // light running up the edge
                    float head = (t % 44) / 22f * 1.3f;            // then a rest
                    int pale = mix(core, 0xffffff, theme == Vfx.Theme.PHYSICAL ? .8f : .35f);
                    for (var v : points) {
                        float d = Math.abs(v[3] - head - .3f);
                        if (d < .1f) cube(at.transformPosition(new Vector3f(v[0], v[1], v[2])), px * 1.12f, d < .045f ? 0xffffff : pale, .85f * (1 - d * 6));
                    }
                }
                case STREAKS -> each(slot, (int) (amount * (4 + level)), 16, (h, f, v) -> {
                    // Air drawn along the item toward its tip, a little off its surface.
                    var off = new Vector3f(z).mul((rnd(h, 1) - .5f) * px * 5).add(new Vector3f(x).sub(y).mul((rnd(h, 2) - .5f) * px * 3));
                    v.add(off);
                    for (int k = 0; k < 4; k++) {
                        var q = new Vector3f(along).mul(px * (8 * f - 4 - k)).add(v);
                        cube(q, px * .55f, k == 0 ? glow : core, (float) Math.sin(Math.PI * f) * (.85f - .2f * k));
                    }
                });
                case SPARKS -> {                                   // short crooked arcs that jump every other tick
                    int beat = (int) (t / 2);
                    for (int i = 0; i < (int) (amount * (4 + level)); i++) {
                        int h = hash(beat, i * 31 + slot * 977);
                        if (h % 3 == 0) continue;
                        var v = spot(h >> 3);
                        for (int k = 0; k < 6; k++) {
                            cube(v, px * .6f, k < 2 ? 0xffffff : k < 4 ? glow : core, .95f);
                            v.add((rnd(h, k * 3) - .5f) * px * 2.2f, (rnd(h, k * 3 + 1) - .5f) * px * 2.2f, (rnd(h, k * 3 + 2) - .5f) * px * 2.2f);
                        }
                    }
                }
                default -> {}
            }
        }

        interface Pixel { void at(int seed, float age, Vector3f from); }
        /** {@code n} pixels that each live {@code life} ticks, staggered, and start somewhere new every time. */
        void each(int slot, int n, int life, Pixel pixel) {
            for (int i = 0; i < n; i++) {
                float clock = t / life + rnd(i, 7 + slot);
                int h = hash((int) clock, i * 131 + slot * 7919);
                pixel.at(h, clock - (int) clock, spot(h >> 3));
            }
        }

        /** A glowing cube turned with the item, like one more of its own pixels. */
        void cube(Vector3f c, float size, int rgb, float alpha) {
            if (size <= 1e-5f || alpha <= .02f) return;
            int color = (int) (Math.min(1, alpha) * 255) << 24 | Glow.vivid(rgb & 0xffffff);
            float s = size / 2;
            face(c, x, y, z, s, color); face(c, y, x, z, -s, color);
            face(c, y, z, x, s, color); face(c, z, y, x, -s, color);
            face(c, z, x, y, s, color); face(c, x, z, y, -s, color);
        }
        void face(Vector3f c, Vector3f u, Vector3f v, Vector3f n, float s, int color) {
            float r = Math.abs(s);
            corner(c, u, v, n, -r, -r, s, 0, 1, color); corner(c, u, v, n, r, -r, s, 1, 1, color);
            corner(c, u, v, n, r, r, s, 1, 0, color); corner(c, u, v, n, -r, r, s, 0, 0, color);
        }
        void corner(Vector3f c, Vector3f u, Vector3f v, Vector3f n, float a, float d, float s, float tu, float tv, int color) {
            SpellFxRenderer.v(b, p, c.x + u.x * a + v.x * d + n.x * s, c.y + u.y * a + v.y * d + n.y * s, c.z + u.z * a + v.z * d + n.z * s, tu, tv, color);
        }
    }
}
