package eternia.codex;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import eternia.dragonkind.InfernoDragon;
import eternia.dragonkind.TaoAffinity;
import eternia.model.client.GeoRenderer;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.slf4j.LoggerFactory;

/**
 * The living model of a creature on a Codex page, or only its shadow while nobody has discovered it. A small one stands
 * still: it is drawn once and the picture is kept while it is on screen, so a page full of them costs next to nothing.
 */
final class Portrait {
    private Portrait() {}

    /** The color everything black is painted in: what makes a shadow. */
    private static final int DARK = 0xff000000;
    private static final float TILT = 12;

    private static final Map<String, float[]> TURNING = new HashMap<>();
    private static ClientLevel world;
    private static final Map<String, LivingEntity> MODELS = new HashMap<>();
    private static final java.util.Set<String> BROKEN = new java.util.HashSet<>();

    /** One creature to stand for its kind, which is never in the world itself. Null if it can't be made here. */
    private static LivingEntity model(String id) {
        var mc = Minecraft.getInstance();
        if (mc.level != world) { MODELS.clear(); BROKEN.clear(); world = mc.level; }
        if (world == null || BROKEN.contains(id)) return null;
        return MODELS.computeIfAbsent(id, k -> {
            try {
                LivingEntity e = k.startsWith("dragon_") ? InfernoDragon.portrait(world, TaoAffinity.find(k.substring(7))) : Bestiary.type(k).create(world, EntitySpawnReason.LOAD);
                if (e != null && mc.player != null) e.snapTo(mc.player.getX(), mc.player.getY(), mc.player.getZ(), 0, 0);
                // Something outside the world has no number yet, and some models ask for it.
                if (e != null) { e.setId(-1000 - MODELS.size()); e.setOnGround(true); return e; }
            } catch (RuntimeException x) { LoggerFactory.getLogger("Eternia").warn("No portrait of {}", k, x); }
            BROKEN.add(k);
            return null;
        });
    }

    /** Draws the creature into this box. A {@code turning} one moves, and turns from side to side. */
    static void draw(GuiGraphicsExtractor g, String id, int x, int y, int w, int h, boolean dark, boolean turning) {
        if (model(id) == null) { var font = Minecraft.getInstance().font; g.text(font, "?", x + (w - font.width("?")) / 2, y + h / 2 - 4, Codex.MUTED, false); return; }
        var pose = new Matrix3x2f(g.pose()); var cut = g.peekScissorStack();
        g.submitPictureInPictureRenderState(new State(id, x, y, x + w, y + h, dark, turning, pose, cut, PictureInPictureRenderState.getBounds(x, y, x + w, y + h, pose, cut)));
    }

    /** Two pictures of the same creature, size and shade are the same picture, wherever they stand. */
    record State(String id, int x0, int y0, int x1, int y1, boolean dark, boolean turning, Matrix3x2fc pose, ScreenRectangle scissorArea, ScreenRectangle bounds) implements PictureInPictureRenderState {
        @Override public float scale() { return 1; }
        private int w() { return x1 - x0; }
        private int h() { return y1 - y0; }
        @Override public boolean equals(Object o) { return o instanceof State s && id.equals(s.id) && dark == s.dark && turning == s.turning && w() == s.w() && h() == s.h(); }
        @Override public int hashCode() { return Objects.hash(id, dark, turning, w(), h()); }
    }

    static void register(net.neoforged.bus.api.IEventBus bus) {
        bus.addListener((net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent e) -> e.register(State.class, Painter::new));
    }

    static final class Painter extends PictureInPictureRenderer<State> {
        private State drawn;

        @Override public Class<State> getRenderStateClass() { return State.class; }
        @Override protected String getTextureLabel() { return "creature portrait"; }
        @Override protected float getTranslateY(int height, int guiScale) { return height / 2f; }
        @Override protected boolean textureIsReadyToBlit(State s) { return !s.turning() && s.equals(drawn); }

        @Override protected void renderToTexture(State s, PoseStack pose, SubmitNodeCollector out) {
            drawn = s;
            var e = model(s.id());
            if (e == null) return;
            var mc = Minecraft.getInstance();
            long now = System.currentTimeMillis() % 100_000_000L;
            e.tickCount = (int) (now / 50);
            float part = s.turning() ? now % 50 / 50f : 0, turned = s.turning() ? 25 + 35 * (float) Math.sin(now / 2400.0) : 30;
            EntityRenderState state;
            try { state = mc.getEntityRenderDispatcher().getRenderer(e).createRenderState(e, part); }
            catch (RuntimeException x) { LoggerFactory.getLogger("Eternia").warn("No portrait of {}", s.id(), x); BROKEN.add(s.id()); return; }
            state.shadowPieces.clear(); state.outlineColor = 0; state.nameTag = null; state.lightCoords = net.minecraft.util.LightCoordsUtil.FULL_BRIGHT;
            // Left, right, bottom and top of what has to fit.
            float[] box;
            if (state instanceof LivingEntityRenderState l) { l.bodyRot = 180 + turned; l.yRot = 0; l.xRot = 0; }
            if (state instanceof GeoRenderer.State made) {
                // While it turns, it has to fit all the way, and must not grow and shrink.
                box = s.turning() ? TURNING.computeIfAbsent(s.id(), k -> {
                    float[] all = GeoRenderer.outline(made, 10);
                    for (float a : new float[]{-7, -25, -43, -60}) { float[] one = GeoRenderer.outline(made, a); for (int i = 0; i < 4; i++) all[i] = i % 2 == 0 ? Math.min(all[i], one[i]) : Math.max(all[i], one[i]); }
                    return all;
                }) : GeoRenderer.outline(made, -turned);
            } else {
                float[] b = BOXES.getOrDefault(s.id(), USUAL); float wide = state.boundingBoxWidth * b[0];
                box = new float[]{-wide, wide, state.boundingBoxHeight * b[1], state.boundingBoxHeight * b[2]};
            }
            float size = .92f * Math.min(s.w() / Math.max(.1f, box[1] - box[0]), s.h() / Math.max(.1f, box[3] - box[2]) * .94f);
            mc.gameRenderer.lighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
            pose.scale(size, size, size);
            pose.rotate(Axis.ZP, (float) Math.PI);
            pose.rotate(Axis.XP, (float) Math.toRadians(-TILT));
            pose.translate(-(box[0] + box[1]) / 2, -(box[2] + box[3]) / 2, 0);
            // The few that don't turn by themselves.
            if (!(state instanceof LivingEntityRenderState)) pose.rotate(Axis.YP, (float) Math.toRadians(-turned));
            mc.getEntityRenderDispatcher().submit(state, new CameraRenderState(), 0, 0, 0, pose, out);
        }

        @Override protected void blitTexture(State s, GuiRenderState gui) {
            // The base class paints in white and keeps its picture to itself, so a shadow is painted over by hand.
            if (!s.dark()) { super.blitTexture(s, gui); return; }
            var all = new Shade(gui);
            super.blitTexture(s, all);
        }
    }

    /** Hands the picture on with everything in it turned black. */
    private static final class Shade extends GuiRenderState {
        private final GuiRenderState to;
        Shade(GuiRenderState to) { this.to = to; }
        @Override public void addBlitToCurrentLayer(BlitRenderState b) {
            to.addBlitToCurrentLayer(new BlitRenderState(RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA, b.textureSetup(), b.pose(), b.x0(), b.y0(), b.x1(), b.y1(), b.u0(), b.u1(), b.v0(), b.v1(), DARK, b.scissorArea(), b.bounds()));
        }
    }

    /** For creatures that are longer or taller than their hit box: half the width, the bottom and the top, in hit boxes. */
    private static final float[] USUAL = {.95f, 0, 1.12f};
    private static final Map<String, float[]> BOXES = Map.ofEntries(
        Map.entry("ender_dragon", new float[]{0.5f, -0.1f, 0.8f}), Map.entry("ghast", new float[]{0.75f, -0.75f, 1.15f}), Map.entry("happy_ghast", new float[]{0.75f, -0.45f, 1.15f}),
        Map.entry("squid", new float[]{0.95f, -1.25f, 1.3f}), Map.entry("glow_squid", new float[]{0.95f, -1.25f, 1.3f}), Map.entry("guardian", new float[]{1.25f, -0.25f, 1.35f}),
        Map.entry("elder_guardian", new float[]{1.25f, -0.25f, 1.35f}), Map.entry("fox", new float[]{1.35f, 0f, 1.35f}), Map.entry("rabbit", new float[]{1.3f, 0f, 1.45f}),
        Map.entry("nautilus", new float[]{1.2f, -0.15f, 1.3f}), Map.entry("zombie_nautilus", new float[]{1.2f, -0.15f, 1.3f}), Map.entry("sniffer", new float[]{1.05f, -0.05f, 1.2f}),
        Map.entry("mooshroom", new float[]{1.05f, 0f, 1.5f}), Map.entry("ravager", new float[]{1.05f, 0f, 1.25f}), Map.entry("frog", new float[]{1.3f, -0.05f, 1.3f}),
        Map.entry("bee", new float[]{1.05f, -0.05f, 1.45f}), Map.entry("sulfur_cube", new float[]{1f, -0.1f, 1.25f}), Map.entry("chicken", new float[]{1f, 0f, 1.5f}),
        Map.entry("copper_golem", new float[]{1f, 0f, 1.35f}), Map.entry("cave_spider", new float[]{1.15f, 0f, 1.2f}), Map.entry("panda", new float[]{1.05f, 0f, 1.25f}),
        Map.entry("polar_bear", new float[]{1.05f, -0.05f, 1.25f}), Map.entry("zoglin", new float[]{0.95f, 0f, 1.3f}), Map.entry("hoglin", new float[]{0.95f, 0f, 1.3f}),
        Map.entry("zombie_horse", new float[]{0.95f, 0f, 1.25f}), Map.entry("horse", new float[]{0.95f, 0f, 1.25f}), Map.entry("goat", new float[]{0.95f, 0f, 1.3f}),
        Map.entry("magma_cube", new float[]{1.05f, -0.05f, 1.25f}), Map.entry("slime", new float[]{1.05f, -0.05f, 1.25f}), Map.entry("allay", new float[]{1.2f, 0f, 1.2f}),
        Map.entry("llama", new float[]{0.95f, 0f, 1.2f}), Map.entry("trader_llama", new float[]{0.95f, 0f, 1.2f}), Map.entry("shulker", new float[]{1f, -0.1f, 1.25f}),
        Map.entry("ocelot", new float[]{1.1f, 0f, 1.3f}));
}
