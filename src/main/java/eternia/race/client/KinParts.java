package eternia.race.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** The horns of half-dragons and demons among players' relatives, who have a body of their own ({@code eternia.folk.client}). */
public final class KinParts {
    private final ModelPart dragon, ornaments;
    public KinParts(EntityModelSet models) { dragon = models.bakeLayer(HalfDragonClient.HORNS); ornaments = models.bakeLayer(HalfDragonClient.ORNAMENTS); }
    /** {@code marks} is "dragon:fire" or "demon:greed". */
    public void submit(String marks, HumanoidModel<?> body, PoseStack pose, SubmitNodeCollector out, int light, HumanoidRenderState s) {
        if (marks.isEmpty() || s.isInvisible || !s.headItem.isEmpty()) return;
        String[] w = marks.split(":", 2); boolean scaled = w[0].equals("dragon");
        pose.pushPose(); body.head.translateAndRotate(pose);
        out.submitModelPart(scaled ? dragon : ornaments.getChild((w[1].hashCode() & 1) == 0 ? "style4" : "style8"), pose, RenderTypes.entityCutoutCull(scaled ? HalfDragonClient.texture(w[1].isEmpty() ? "fire" : w[1]) : Ornaments.SHEET), light, LivingEntityRenderer.getOverlayCoords(s, 0), null, -1, s.outlineColor);
        pose.popPose();
    }
}
