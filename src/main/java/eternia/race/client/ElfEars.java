package eternia.race.client;

import com.mojang.blaze3d.vertex.PoseStack;
import eternia.race.Birth;
import eternia.race.RaceLook;
import eternia.race.Vampire;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** An elf's or a vampire's long ears, cut from the player's own skin: they take the colour of their cheeks. */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class ElfEars {
    private ElfEars() {}
    private static final ContextKey<Integer> ELF = new ContextKey<>(HalfDragonClient.id("elf"));
    /** Takes the warmth out of a vampire's ears. */
    private static final int PALE = 0xffc4c6d8;
    private static final ModelLayerLocation EARS = new ModelLayerLocation(HalfDragonClient.id("elf"), "ears");

    @SubscribeEvent static void shapes(EntityRenderersEvent.RegisterLayerDefinitions e) { e.registerLayerDefinition(EARS, ElfEars::shape); }

    /** Drawn in the space of the head. The texture is a player skin, so every box points at the lower face. */
    private static LayerDefinition shape() {
        var mesh = new MeshDefinition();
        for (int s : new int[] {-1, 1}) {
            var ear = mesh.getRoot().addOrReplaceChild(s < 0 ? "right" : "left", CubeListBuilder.create().texOffs(9, 12).addBox(-.5f, -1, 0, 1, 2, 2, new CubeDeformation(.05f, .5f, .05f)),
                PartPose.offsetAndRotation(s * 4.5f, -3.8f, -.6f, .3f, s * .5f, 0));
            var middle = ear.addOrReplaceChild("middle", CubeListBuilder.create().texOffs(9, 12).addBox(-.5f, -1, 0, 1, 2, 2), PartPose.offset(0, -.5f, 2));
            middle.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(9, 12).addBox(-.5f, -.5f, 0, 1, 1, 2, new CubeDeformation(-.1f)), PartPose.offset(0, -.5f, 1.8f));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @SubscribeEvent static void layers(EntityRenderersEvent.AddLayers e) {
        var models = e.getContext().getModelSet();
        for (var type : e.getSkins()) {
            var player = e.getPlayerRenderer(type);
            if (player != null) player.addLayer(new Layer(player, models.bakeLayer(EARS)));
            var mannequin = e.getMannequinRenderer(type);
            if (mannequin != null) mannequin.addLayer(new Layer(mannequin, models.bakeLayer(EARS)));
        }
    }

    @SubscribeEvent static void state(RegisterRenderStateModifiersEvent e) {
        e.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                var look = avatar.getExistingDataOrNull(RaceLook.TYPE);
                if (look == null || state.isSpectator) return;
                if (look.equals(Birth.ELF)) state.setRenderData(ELF, -1);
                else if (look.equals(Vampire.VAMPIRE)) state.setRenderData(ELF, PALE);
            }
        });
    }

    private static final class Layer extends RenderLayer<AvatarRenderState, PlayerModel> {
        private final ModelPart ears;
        Layer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, ModelPart ears) { super(parent); this.ears = ears; }

        @Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
            if (state.isInvisible || state.getRenderData(ELF) == null || state.wornHeadType != null) return;
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            out.submitModelPart(ears, pose, RenderTypes.entityCutout(state.skin.body().texturePath()), light, LivingEntityRenderer.getOverlayCoords(state, 0), null, state.getRenderData(ELF), state.outlineColor);
            pose.popPose();
        }
    }
}
