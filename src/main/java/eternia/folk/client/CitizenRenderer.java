package eternia.folk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import eternia.folk.Citizen;
import eternia.folk.Look;
import eternia.folk.People;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Draws a citizen, and what they say in a bubble over their head. */
final class CitizenRenderer extends HumanoidMobRenderer<Citizen, CitizenModel.State, CitizenModel> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath("eternia", "citizen"), "main");
    private static final int WIDE = 130, PAPER = 0xe8f4ead0, INK = 0xff3a2a1c;
    /** Bubbles are read from close by. */
    private static final double HEARD = 20 * 20, NAMED = 9 * 9, MARKED = 64 * 64;

    CitizenRenderer(EntityRendererProvider.Context c) {
        super(c, new CitizenModel(c.bakeLayer(LAYER)), .45f);
        addLayer(new net.minecraft.client.renderer.entity.layers.RenderLayer<>(this) {   // eyes, hair and marks that shine in the dark
            @Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, CitizenModel.State s, float yRot, float xRot) {
                var glow = s.isInvisible ? null : Wardrobe.glow(s.packed);
                if (glow != null) out.order(1).submitModel(getParentModel(), s, pose, net.minecraft.client.renderer.rendertype.RenderTypes.eyes(glow), light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, s.outlineColor);
            }
        });
        var parts = new eternia.race.client.KinParts(c.getModelSet());
        addLayer(new net.minecraft.client.renderer.entity.layers.RenderLayer<>(this) {   // horns, for children of dragons and demons
            @Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, CitizenModel.State s, float yRot, float xRot) { parts.submit(s.marks, getParentModel(), pose, out, light, s); }
        });
    }

    @EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
    static final class Setup {
        @SubscribeEvent static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) { e.registerLayerDefinition(LAYER, CitizenModel::layer); }
        @SubscribeEvent static void renderers(EntityRenderersEvent.RegisterRenderers e) { e.registerEntityRenderer(People.CITIZEN.get(), c -> { Wardrobe.clear(); return new CitizenRenderer(c); }); }   // also after a resource reload
    }

    @Override public CitizenModel.State createRenderState() { return new CitizenModel.State(); }
    @Override public void extractRenderState(Citizen c, CitizenModel.State s, float dt) {
        super.extractRenderState(c, s, dt);
        s.packed = c.face(); s.look = Look.of(c.look()); s.act = c.act(); s.id = c.getId(); s.marks = c.marks();
        s.child = c.getScale() < .7f;
        String said = c.bubble();
        float spoken = net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof TalkScreen open && open.with(c) ? open.spoken() : said.isEmpty() || (said.hashCode() & 1) == 0 ? -1 : c.tickCount - c.spokeAt + dt;
        s.gesture = once(spoken - 4, 32); s.wave = Math.min(1, once(c.tickCount - c.actAt + dt, Citizen.WAVING) * 1.6f);
        s.bubble = said.isEmpty() || s.distanceToCameraSq > HEARD ? java.util.List.of() : getFont().split(Component.literal(said), WIDE);
        s.isDiscrete = true;
        if (net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof TalkScreen page) {
            s.nameTag = null; s.bubble = java.util.List.of();   // the page says it all
            if (page.with(c) && c.getMainHandItem().isDamageableItem()) { s.rightHandItemState.clear(); s.leftHandItemState.clear(); }   // a hammer or a spear would hide their face in the portrait
        }
        boolean panel = net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof eternia.admin.PanelScreen;
        if (panel) { s.nameTag = null; s.bubble = java.util.List.of(); }   // they stand in the panel's own picture
        if (c.isSleeping()) { s.packed |= Wardrobe.ASLEEP; s.rightHandItemState.clear(); s.leftHandItemState.clear(); }
        var me = net.minecraft.client.Minecraft.getInstance().player;
        s.story = me != null && !panel && s.distanceToCameraSq < MARKED && !(net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof TalkScreen) && (c.made().isEmpty() ? eternia.story.Story.targets(me).stream().anyMatch(id -> eternia.folk.StoryTalk.is(c, id)) : eternia.maker.Quests.marked(me, c.made()));
        if (!s.bubble.isEmpty()) s.nameTag = null;   // one thing at a time over their head
    }
    /** From 0 to 1 and back in this many ticks, without a jerk at either end. */
    private static float once(float age, int ticks) { return age <= 0 || age >= ticks ? 0 : (1 - net.minecraft.util.Mth.cos(age / ticks * net.minecraft.util.Mth.TWO_PI)) / 2; }
    /** Names from close by and never through a wall, or a street would be nothing but names. */
    @Override protected boolean shouldShowName(Citizen c, double far) { return far < NAMED && super.shouldShowName(c, far); }
    @Override public Identifier getTextureLocation(CitizenModel.State s) { return Wardrobe.skin(s.packed); }

    /** Sitting: the hips rest on the seat instead of the feet. */
    @Override public void submit(CitizenModel.State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        pose.pushPose();
        if (s.act == Citizen.SIT) pose.translate(0, -.62 * s.scale, 0);
        super.submit(s, pose, out, camera);
        if (!s.bubble.isEmpty()) bubble(s, pose, out, camera);
        else if (s.story) mark(s, pose, out, camera);
        pose.popPose();
    }
    /** A gold "!" over whoever the player's story waits at, bobbing, and seen through walls. */
    private void mark(CitizenModel.State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0, s.boundingBoxHeight + (s.nameTag == null ? .95 : 1.25) + Math.sin(s.ageInTicks * .12) * .07, 0);
        pose.rotate(camera.orientation);
        pose.scale(.085f, -.085f, .085f);
        var sign = Component.literal("!").withStyle(x -> x.withBold(true)).getVisualOrderText();
        float x = -getFont().width(sign) / 2f;
        out.submitText(pose, x, -4, sign, false, Font.DisplayMode.SEE_THROUGH, LightCoordsUtil.FULL_BRIGHT, 0xa0ffc63d, 0, 0);
        out.submitText(pose, x, -4, sign, false, Font.DisplayMode.NORMAL, LightCoordsUtil.FULL_BRIGHT, 0xffffc63d, 0, 0);
        pose.popPose();
    }
    private void bubble(CitizenModel.State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        int lines = s.bubble.size(), w = 0;
        for (var line : s.bubble) w = Math.max(w, getFont().width(line));
        pose.pushPose();
        pose.translate(0, s.boundingBoxHeight + .42, 0);
        pose.rotate(camera.orientation);
        pose.scale(.02f, -.02f, .02f);
        float x = -w / 2f, y = -lines * 10;
        int light = LightCoordsUtil.FULL_BRIGHT;
        out.submitTextBackground(pose, x - 5, y - 4, x + w + 5, y + lines * 10 + 3, PAPER, Font.DisplayMode.NORMAL, light);
        out.submitTextBackground(pose, -3, 3, 3, 7, PAPER, Font.DisplayMode.NORMAL, light);
        pose.translate(0, 0, .3f);
        for (int i = 0; i < lines; i++) out.submitText(pose, -getFont().width(s.bubble.get(i)) / 2f, y + i * 10, s.bubble.get(i), false, Font.DisplayMode.NORMAL, light, INK, 0, 0);
        pose.popPose();
    }
}
