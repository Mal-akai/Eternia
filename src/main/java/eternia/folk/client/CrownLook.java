package eternia.folk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** The narrow gold crown of Veyr on the head of a player who rules. It belongs to the office: no item, no armour, gone with the reign. */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class CrownLook {
    private CrownLook() {}
    private static final Identifier ID = Identifier.fromNamespaceAndPath("eternia", "veyr_crown"), SHEET = Identifier.fromNamespaceAndPath("eternia", "textures/entity/halo.png");
    private static final ContextKey<Boolean> WORN = new ContextKey<>(ID);
    private static final ModelLayerLocation SHAPE = new ModelLayerLocation(ID, "main");
    private static String ruler = "";
    public static void receive(String id) { ruler = id; }

    @SubscribeEvent static void shapes(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(SHAPE, () -> {
            var mesh = new MeshDefinition(); var b = CubeListBuilder.create().texOffs(0, 0);
            float r = 4.75f;
            b.addBox(-r, 0, -r, 2 * r, 1.4f, .6f).addBox(-r, 0, r - .6f, 2 * r, 1.4f, .6f).addBox(-r, 0, -r, .6f, 1.4f, 2 * r).addBox(r - .6f, 0, -r, .6f, 1.4f, 2 * r);
            for (int i = -1; i <= 1; i++) {   // points: the middle one of every side is the tallest
                float up = i == 0 ? 2 : 1.2f, at = i * (r - .6f) - .5f;
                b.addBox(at, -up, -r, 1, up, .6f).addBox(at, -up, r - .6f, 1, up, .6f);
                if (i == 0) b.addBox(-r, -up, at, .6f, up, 1).addBox(r - .6f, -up, at, .6f, up, 1);
            }
            mesh.getRoot().addOrReplaceChild("crown", b, PartPose.ZERO);
            return LayerDefinition.create(mesh, 16, 16);
        });
    }
    @SubscribeEvent static void layers(EntityRenderersEvent.AddLayers e) {
        for (var type : e.getSkins()) { var player = e.getPlayerRenderer(type); if (player != null) player.addLayer(new Layer(player, e.getContext().getModelSet().bakeLayer(SHAPE))); }
    }
    @SubscribeEvent static void state(RegisterRenderStateModifiersEvent e) {
        e.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) { if (!ruler.isEmpty() && !state.isSpectator && avatar.getStringUUID().equals(ruler)) state.setRenderData(WORN, true); }
        });
    }
    private static final class Layer extends RenderLayer<AvatarRenderState, PlayerModel> {
        private final ModelPart crown;
        Layer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, ModelPart crown) { super(parent); this.crown = crown; }
        @Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
            if (state.getRenderData(WORN) == null || state.isInvisible) return;
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            pose.translate(0, -8.2f / 16, 0);
            out.submitModelPart(crown, pose, RenderTypes.entityCutout(SHEET), light, OverlayTexture.NO_OVERLAY, null, 0xfff2c14e, state.outlineColor);
            pose.popPose();
        }
    }
}
