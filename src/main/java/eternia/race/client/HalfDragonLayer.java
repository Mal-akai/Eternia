package eternia.race.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** Draws a half-dragon's scales over their skin, then the wings and tail fixed to their body and the horns to their head. */
final class HalfDragonLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private final HalfDragonModel parts;
    private final PlayerModel scales;
    private final ModelPart horns, ornaments, births;
    private final PlayerModel hide;

    HalfDragonLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, EntityModelSet models, boolean slim) {
        super(parent);
        parts = new HalfDragonModel(models.bakeLayer(HalfDragonClient.PARTS));
        hide = HalfDragonClient.scaleModel(models.bakeLayer(slim ? HalfDragonClient.HIDE_SLIM : HalfDragonClient.HIDE), slim);
        ornaments = models.bakeLayer(HalfDragonClient.ORNAMENTS);
        births = models.bakeLayer(HalfDragonClient.BIRTHS);
        horns = models.bakeLayer(HalfDragonClient.HORNS);
        scales = HalfDragonClient.scaleModel(models.bakeLayer(slim ? HalfDragonClient.SCALES_SLIM : HalfDragonClient.SCALES), slim);
    }

    @Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
        Integer style = state.getRenderData(HalfDragonClient.STYLE);
        if (style != null && !state.isInvisible && state.headItem.isEmpty() && state.wornHeadType == null) {
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            for (int bit : new int[]{1,2,4,8}) if ((style & bit) != 0 && (bit < 4 || (style & eternia.race.Coat.DEMON) != 0))
                out.submitModelPart(ornaments.getChild("style"+bit), pose, RenderTypes.entityCutoutCull(Ornaments.SHEET),
                    light, LivingEntityRenderer.getOverlayCoords(state,0), null, -1, state.outlineColor);
            pose.popPose();
        }
        Integer mutation=state.getRenderData(HalfDragonClient.MUTATION);
        if(mutation!=null&&!state.isInvisible) {
            var sheet=HalfDragonClient.id("textures/entity/vesper_mutations.png");
            int overlay=LivingEntityRenderer.getOverlayCoords(state,0);
            if((mutation&1)!=0&&state.headItem.isEmpty()&&state.wornHeadType==null) {
                pose.pushPose(); getParentModel().head.translateAndRotate(pose);
                out.submitModelPart(ornaments.getChild("vesperEars"),pose,RenderTypes.entityCutoutCull(sheet),light,overlay,null,-1,state.outlineColor);
                pose.popPose();
            }
            if((mutation&6)!=0) {
                pose.pushPose(); getParentModel().body.translateAndRotate(pose);
                out.submitModelPart(ornaments.getChild((mutation&4)!=0?"vesperFox":"vesperCotton"),pose,RenderTypes.entityCutoutCull(sheet),light,overlay,null,-1,state.outlineColor);
                pose.popPose();
            }
        }
        var look = state.getRenderData(HalfDragonClient.LOOK);
        if (look == null || state.isInvisible) return;
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        out.submitModel(look.hide() ? hide : scales, state, pose, RenderTypes.entityCutout(look.scales()), light, overlay, look.tint(), null, state.outlineColor);
        String body = "body_" + look.kind(), head = "head_" + look.kind();
        if (births.hasChild(body) && state.chestEquipment.isEmpty()) {   // armour covers what grows from the shoulders
            pose.pushPose();
            getParentModel().body.translateAndRotate(pose);
            out.submitModelPart(births.getChild(body), pose, RenderTypes.entityCutout(look.parts()), light, overlay, null, look.tint(), state.outlineColor);
            pose.popPose();
        }
        if (!look.wings() && !look.tail()) return;
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        out.submitModel(parts, state, pose, RenderTypes.entityCutoutCull(look.parts()), light, overlay, look.tint(), null, state.outlineColor);
        pose.popPose();
        if (!look.horns() || look.hide()) return;   // a hide has a crest already
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        int shape = eternia.race.Coat.shape(look.style());
        if (shape != 0) {   // longer or shorter from where they stand on the head
            float k = shape == 1 ? 1.35f : .65f;
            pose.translate(0, -7 / 16f, 0); pose.scale(look.kind().equals("serpent") ? 1 : 1 + (k - 1) * .6f, k, k); pose.translate(0, 7 / 16f, 0);
        }
        out.submitModelPart(births.hasChild(head) ? births.getChild(head) : horns, pose, RenderTypes.entityCutout(look.parts()), light, overlay, null, look.tint(), state.outlineColor);
        pose.popPose();
    }
}
