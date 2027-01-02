package eternia.race.client;

import com.mojang.blaze3d.vertex.PoseStack;
import eternia.race.Undeath;
import eternia.race.RaceLook;
import eternia.race.Vampire;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/**
 * Shows undead players: dead flesh over a ghoul's own skin, and bare bones in place of a skeleton's body.
 * A vampire is not dead, but its pale skin works the same way. Pixels are
 * made by tools/generate_undead_players.py.
 */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class UndeadClient {
    private UndeadClient() {}

    public static final ContextKey<String> LOOK = new ContextKey<>(HalfDragonClient.id("undead_player"));
    private static final ModelLayerLocation FLESH = layer("flesh"), FLESH_SLIM = layer("flesh_slim"), BONES = layer("bones");
    private static ModelLayerLocation layer(String name) { return new ModelLayerLocation(HalfDragonClient.id("undead_player"), name); }
    private static Identifier texture(String name) { return HalfDragonClient.id("textures/entity/undead_player/" + name + ".png"); }

    private static final Identifier SKELETON = texture("skeleton"), GHOUL = texture("ghoul"), GHOUL_SLIM = texture("ghoul_slim"), VAMPIRE = texture("vampire"), VAMPIRE_SLIM = texture("vampire_slim");
    private static Identifier overlay(String look, boolean slim) { return look.equals(Vampire.VAMPIRE) ? slim ? VAMPIRE_SLIM : VAMPIRE : slim ? GHOUL_SLIM : GHOUL; }
    /** An empty skin, so nothing of the living body is drawn around the bones. */
    private static final ClientAsset.Texture NOTHING = new ClientAsset.ResourceTexture(HalfDragonClient.id("entity/undead_player/nothing"), texture("nothing"));

    @SubscribeEvent static void shapes(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(FLESH, () -> flesh(false));
        e.registerLayerDefinition(FLESH_SLIM, () -> flesh(true));
        e.registerLayerDefinition(BONES, UndeadClient::bones);
    }

    /** Just outside the skin's own second layer: 0.25 on the body, 0.5 on the head. */
    private static LayerDefinition flesh(boolean slim) {
        var mesh = PlayerModel.createMesh(new CubeDeformation(.29f), slim);
        var root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(.54f)), PartPose.ZERO)
            .addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        claws(root.getChild("right_arm"), slim ? -2 : -3);
        claws(root.getChild("left_arm"), -1);
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static LayerDefinition bones() {
        var mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        var root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8), PartPose.ZERO)
            .addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4, 0, -2, 8, 12, 4)
            .texOffs(0, 32).addBox(-1, 0, 0, 2, 11, 2).texOffs(8, 32).addBox(-3, 10, -1.5f, 6, 2, 3)
            .texOffs(26, 32).addBox(-3.5f, 9.5f, -2, 7, 5, 4), PartPose.ZERO);
        for (int s : new int[] {-1, 1}) {
            String side = s < 0 ? "right" : "left";
            root.addOrReplaceChild(side + "_arm", limb(40, s > 0, -2), PartPose.offset(5 * s, 2, 0));
            root.addOrReplaceChild(side + "_leg", limb(0, s > 0, 0), PartPose.offset(2 * s, 12, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }
    private static CubeListBuilder limb(int u, boolean mirror, int top) { return CubeListBuilder.create().texOffs(u, 16).mirror(mirror).addBox(-1, top, -1, 2, 12, 2); }

    private static void claws(net.minecraft.client.model.geom.builders.PartDefinition arm, int x) {
        var b = CubeListBuilder.create();
        for (int i = 0; i < 3; i++) b.texOffs(32, 0).addBox(x + 1.2f, 9.2f, -1.6f + i * 1.1f, 1, 3, 1);
        arm.addOrReplaceChild("claws", b, PartPose.ZERO);
    }

    private static final PlayerModel[] ARMS = new PlayerModel[2];
    private static HumanoidModel<AvatarRenderState> bareArms;

    @SubscribeEvent static void layers(EntityRenderersEvent.AddLayers e) {
        var models = e.getContext().getModelSet();
        for (var type : e.getSkins()) {
            boolean slim = type == PlayerModelType.SLIM;
            var player = e.getPlayerRenderer(type);
            if (player != null) player.addLayer(new Layer(player, models, slim));
            var mannequin = e.getMannequinRenderer(type);
            if (mannequin != null) mannequin.addLayer(new Layer(mannequin, models, slim));
        }
        ARMS[0] = HalfDragonClient.scaleModel(models.bakeLayer(FLESH), false);
        ARMS[1] = HalfDragonClient.scaleModel(models.bakeLayer(FLESH_SLIM), true);
        bareArms = new HumanoidModel<>(models.bakeLayer(BONES));
    }

    @SubscribeEvent static void state(RegisterRenderStateModifiersEvent e) {
        e.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                var look = avatar.getExistingDataOrNull(RaceLook.TYPE);
                if (look == null || !Undeath.undead(look) && !look.equals(Vampire.VAMPIRE) || state.isSpectator) return;
                state.setRenderData(LOOK, look);
                if (look.equals(Undeath.SKELETON)) state.skin = new PlayerSkin(NOTHING, state.skin.cape(), state.skin.elytra(), state.skin.model(), state.skin.secure());
            }
        });
    }

    private static final class Layer extends RenderLayer<AvatarRenderState, PlayerModel> {
        private final PlayerModel flesh;
        private final HumanoidModel<AvatarRenderState> bones;
        private final boolean slim;

        Layer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, EntityModelSet models, boolean slim) {
            super(parent);
            flesh = HalfDragonClient.scaleModel(models.bakeLayer(slim ? FLESH_SLIM : FLESH), slim);
            bones = new HumanoidModel<>(models.bakeLayer(BONES));
            this.slim = slim;
        }

        @Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
            var look = state.getRenderData(LOOK);
            if (look == null || state.isInvisible) return;
            int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
            if (look.equals(Undeath.SKELETON)) out.submitModel(bones, state, pose, RenderTypes.entityCutout(SKELETON), light, overlay, state.outlineColor);
            else out.submitModel(flesh, state, pose, RenderTypes.entityTranslucent(overlay(look, slim)), light, overlay, state.outlineColor);
        }
    }

    // ---- first person ------------------------------------------------------------------------------------------

    @SubscribeEvent static void arm(RenderArmEvent e) {
        var state = e.getPlayerRenderState().avatarRenderState;
        var look = state == null ? null : state.getRenderData(LOOK);
        if (look == null || bareArms == null) return;
        boolean right = e.getArm() == HumanoidArm.RIGHT, slim = state.skin.model() == PlayerModelType.SLIM;
        ModelPart arm;
        RenderType type;
        if (look.equals(Undeath.SKELETON)) {
            arm = right ? bareArms.rightArm : bareArms.leftArm;
            type = RenderTypes.entityCutout(SKELETON);
            e.setCanceled(true);
        } else {
            var model = ARMS[slim ? 1 : 0];
            arm = right ? model.rightArm : model.leftArm;
            type = RenderTypes.entityTranslucent(overlay(look, slim));
        }
        arm.resetPose();
        arm.zRot = right ? .1f : -.1f;
        // After the living arm, which the clear parts of a see-through layer would otherwise hide.
        e.getSubmitNodeCollector().order(1).submitModelPart(arm, e.getPoseStack(), type, e.getLightCoords(), OverlayTexture.NO_OVERLAY, null);
    }
}
