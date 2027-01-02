package eternia.statue.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import eternia.statue.Hero;
import eternia.statue.StatueBlock;
import eternia.statue.StatueEntity;
import eternia.statue.Statues;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The hero on the plinth, their name on the plate, and the flowers at their feet. */
final class StatueRenderer implements BlockEntityRenderer<StatueEntity, StatueRenderer.State> {
    static final class State extends BlockEntityRenderState { Identifier skin; boolean slim; StatueModel.Stance stance; float turn; FormattedCharSequence name; int wide, ink; final List<ItemStackRenderState> flowers = new ArrayList<>(); }
    private static ModelLayerLocation layer(boolean slim) { return new ModelLayerLocation(Identifier.fromNamespaceAndPath("eternia", "hero_statue"), slim ? "slim" : "wide"); }
    /** A little larger than life. */
    private static final float SIZE = 1.08f;
    private final StatueModel wide, slim; private final PlayerSkinRenderCache skins; private final ItemModelResolver items; private final Font font;

    StatueRenderer(BlockEntityRendererProvider.Context c) { wide = new StatueModel(c.bakeLayer(layer(false))); slim = new StatueModel(c.bakeLayer(layer(true))); skins = c.playerSkinRenderCache(); items = c.itemModelResolver(); font = c.font(); StoneSkin.clear(); }

    @EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
    static final class Setup {
        @SubscribeEvent static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) { e.registerLayerDefinition(layer(false), () -> StatueModel.layer(false)); e.registerLayerDefinition(layer(true), () -> StatueModel.layer(true)); }
        @SubscribeEvent static void renderers(EntityRenderersEvent.RegisterRenderers e) { e.registerBlockEntityRenderer(Statues.ENTITY.get(), StatueRenderer::new); }
    }

    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(StatueEntity e, State s, float dt, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay crack) {
        BlockEntityRenderer.super.extractRenderState(e, s, dt, camera, crack);
        var h = e.hero(); var b = e.getBlockState(); s.skin = null; s.name = null; s.flowers.clear(); if (h == null || h.profile == null || b.getValue(StatueBlock.VEILED)) return;
        if (e.getLevel() != null) s.lightCoords = net.minecraft.util.LightCoordsUtil.getLightCoords(e.getLevel(), e.getBlockPos().above());
        var stone = b.getValue(StatueBlock.MATERIAL); s.turn = -b.getValue(StatueBlock.FACING).toYRot(); var look = skins.getOrDefault(h.profile).playerSkin();
        s.skin = StoneSkin.of(look.body().texturePath(), stone); s.slim = look.model() == PlayerModelType.SLIM; s.stance = new StatueModel.Stance(h.pose, h.body);
        if (camera.distanceToSqr(Vec3.atCenterOf(e.getBlockPos())) > 24 * 24) return;
        s.name = Component.literal(h.name).getVisualOrderText(); s.wide = font.width(s.name); s.ink = switch (stone) { case MARBLE -> 0xff2c1404; case SANDSTONE -> 0xff0c2b25; case STONE -> 0xffe9e2cf; default -> 0xfff0cf86; };
        for (int i = 0; i < h.flowers.size(); i++) { var x = new ItemStackRenderState(); items.updateForTopItem(x, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(h.flowers.get(i)))), ItemDisplayContext.FIXED, e.getLevel(), null, i); s.flowers.add(x); }
    }
    @Override public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        if (s.stance == null || s.skin == null && s.name == null) return;
        pose.pushPose(); pose.translate(.5f, 0, .5f); pose.rotateDegrees(Axis.YP, s.turn);
        if (s.skin != null) {
            pose.pushPose(); pose.translate(0, 1, 0); pose.scale(-SIZE, -SIZE, SIZE); pose.translate(0, -1.501f, 0); pose.rotateDegrees(Axis.YP, 180);
            out.submitModel(s.slim ? slim : wide, s.stance, pose, s.skin, s.lightCoords, OverlayTexture.NO_OVERLAY, 0); pose.popPose();
        }
        if (s.name != null) {
            pose.pushPose(); pose.translate(0, .5f, .4475f); float k = Math.min(.0185f, .58f / Math.max(1, s.wide)); pose.scale(k, -k, k);
            out.submitText(pose, -s.wide / 2f, -4, s.name, false, Font.DisplayMode.POLYGON_OFFSET, s.lightCoords, s.ink, 0, 0); pose.popPose();
        }
        for (int i = 0; i < s.flowers.size(); i++) {
            pose.pushPose(); pose.translate(-.3f + i * .2f, 1.02f + i * .004f, .34f); pose.rotateDegrees(Axis.YP, i * 47 - 60); pose.rotateDegrees(Axis.XP, 90); pose.scale(.46f, .46f, .46f);
            s.flowers.get(i).submit(pose, out, s.lightCoords, OverlayTexture.NO_OVERLAY, 0); pose.popPose();
        }
        pose.popPose();
    }
    @Override public AABB getRenderBoundingBox(StatueEntity e) { return new AABB(e.getBlockPos()).inflate(1, 0, 1).expandTowards(0, 3.4, 0); }
}
