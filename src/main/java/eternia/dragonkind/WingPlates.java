package eternia.dragonkind;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.player.PlayerModelType;

/**
 * Chest and shoulder plates of a worn Dragonkind wing set: a scaled suit with breast and belly plates and a belt on the
 * body, and three overlapping plates with a spike on each shoulder. Looks only. The texture layout is shared with tools/generate_wing_suits.py: change both together.
 */
final class WingPlates {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(Dragonkind.ID, "wing_plates"), "main");

    private final ModelPart body, right, left;

    WingPlates(ModelPart root) {
        body = root.getChild("body");
        right = root.getChild("right");
        left = root.getChild("left");
    }

    static LayerDefinition createLayer() {
        var mesh = new MeshDefinition();
        // Outside the skin's jacket (0.25), a half-dragon's scales (0.32) and the waist of worn leggings (0.5).
        var body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
            .texOffs(0, 0).addBox(-4, 0, -2, 8, 10, 4, new CubeDeformation(.6f))
            .texOffs(0, 14).addBox(-4, 10, -2, 8, 2, 4, new CubeDeformation(.8f)), PartPose.ZERO);
        for (int s = -1; s <= 1; s += 2)
            body.addOrReplaceChild(s < 0 ? "breast_right" : "breast_left", CubeListBuilder.create().texOffs(24, 0).mirror(s > 0)
                .addBox(s < 0 ? -4 : 0, 0, -1, 4, 4, 1, new CubeDeformation(.1f)), PartPose.offsetAndRotation(s * .1f, .9f, -2.5f, -.1f, s * -.14f, 0));
        // Each belly plate tucks under the one above it.
        for (int i = 0; i < 3; i++) {
            boolean last = i == 2;
            body.addOrReplaceChild("belly" + i, CubeListBuilder.create().texOffs(34, last ? 3 : 0)
                .addBox(last ? -2 : -3, 0, -1, last ? 4 : 6, 2, 1), PartPose.offsetAndRotation(0, 4.8f + i * 1.75f, -2.45f, -.16f, 0, 0));
        }
        for (int s = -1; s <= 1; s += 2) {
            var arm = mesh.getRoot().addOrReplaceChild(s < 0 ? "right" : "left", CubeListBuilder.create(), PartPose.ZERO);
            // Bottom plate first; the ones above it are wider and flare out over it.
            shoulder(arm, s, "low", 24, 14, 4, 2, .8f, .35f, .04f);
            shoulder(arm, s, "middle", 44, 6, 5, 2, -.95f, .25f, .1f);
            shoulder(arm, s, "top", 24, 6, 5, 3, -2.9f, .3f, .2f);
            arm.addOrReplaceChild("spike", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-1, -2.5f, -1, 2, 3, 2, new CubeDeformation(-.1f))
                .texOffs(56, 0).addBox(-.5f, -5, -.4f, 1, 3, 1, new CubeDeformation(-.12f, 0, -.12f)), PartPose.offsetAndRotation(s * 2.6f, -3, 0, -.35f, 0, s * .75f));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static void shoulder(net.minecraft.client.model.geom.builders.PartDefinition arm, int side, String name, int u, int v, int w, int h, float y, float grow, float flare) {
        // Hinged at the neck side of the arm, so the outer edge lifts.
        arm.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v).mirror(side > 0)
            .addBox(side < 0 ? -w : 0, 0, -2.5f, w, h, 5, new CubeDeformation(grow)), PartPose.offsetAndRotation(side * -1, y, 0, 0, 0, side * flare));
    }

    void submit(PoseStack pose, SubmitNodeCollector out, PlayerModel wearer, AvatarRenderState state, String set, int light, int overlay) {
        draw(pose, out, wearer, state, RenderTypes.entityCutout(WingLayer.sheet(set, "plates")), light, overlay);
        draw(pose, out, wearer, state, RenderTypes.entityTranslucentEmissive(WingLayer.sheet(set, "plates_glow")), LightCoordsUtil.FULL_BRIGHT, overlay);
    }

    private void draw(PoseStack pose, SubmitNodeCollector out, PlayerModel wearer, AvatarRenderState state,
                      net.minecraft.client.renderer.rendertype.RenderType type, int light, int overlay) {
        // Slim arms are a pixel narrower on the outside.
        float in = state.skin.model() == PlayerModelType.SLIM ? .5f / 16 : 0;
        part(pose, out, wearer.body, body, 0, type, light, overlay);
        part(pose, out, wearer.rightArm, right, in, type, light, overlay);
        part(pose, out, wearer.leftArm, left, -in, type, light, overlay);
    }

    private static void part(PoseStack pose, SubmitNodeCollector out, ModelPart limb, ModelPart plates, float shift,
                             net.minecraft.client.renderer.rendertype.RenderType type, int light, int overlay) {
        pose.pushPose();
        limb.translateAndRotate(pose);
        pose.translate(shift, 0, 0);
        out.submitModelPart(plates, pose, type, light, overlay, null);
        pose.popPose();
    }
}
