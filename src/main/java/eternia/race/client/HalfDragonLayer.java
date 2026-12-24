package eternia.race.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** Draws a half-dragon's scales over their skin, then the wings and tail fixed to their body. */
final class HalfDragonLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private final HalfDragonModel parts;
    private final PlayerModel scales;

    HalfDragonLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, EntityModelSet models, boolean slim) {
        super(parent);
        parts = new HalfDragonModel(models.bakeLayer(HalfDragonClient.PARTS));
        scales = HalfDragonClient.scaleModel(models.bakeLayer(slim ? HalfDragonClient.SCALES_SLIM : HalfDragonClient.SCALES), slim);
    }

    @Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
        var look = state.getRenderData(HalfDragonClient.LOOK);
        if (look == null || state.isInvisible) return;
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        out.submitModel(scales, state, pose, RenderTypes.entityCutout(look.scales()), light, overlay, state.outlineColor);
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        out.submitModel(parts, state, pose, RenderTypes.entityCutoutCull(look.parts()), light, overlay, state.outlineColor);
        pose.popPose();
    }
}
