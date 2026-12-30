package eternia.race.client;

import com.mojang.blaze3d.vertex.PoseStack;
import eternia.race.DemonKind;
import eternia.race.DemonLook;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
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
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/**
 * The marks on a demon's skin. The pattern and colour tell what they were born as, and every tier spreads them further
 * and makes them glow more, so others can see how strong a demon is. Armour covers them. Pixels are made by
 * tools/generate_demon_marks.py.
 */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class DemonMarks {
    private DemonMarks() {}

    private record Marks(DemonKind kind, int tier) {
        Identifier texture(boolean slim) { return HalfDragonClient.id(kind.markTexture(tier, slim)); }
        int color() { return 0xff000000 | kind.markColor(); }
        /** Never darker than the tier's own glow: a Cambion's marks are faint at night, a Baron's burn. */
        int light(int light) { return light & ~0xf0 | Math.max(light >> 4 & 15, tier * 3) << 4; }
    }

    private static final ContextKey<Marks> MARKS = new ContextKey<>(HalfDragonClient.id("demon_marks"));
    private static final ModelLayerLocation WIDE = new ModelLayerLocation(HalfDragonClient.id("demon_marks"), "main"), SLIM = new ModelLayerLocation(HalfDragonClient.id("demon_marks"), "slim");
    private static final PlayerModel[] ARMS = new PlayerModel[2];

    @SubscribeEvent static void shapes(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(WIDE, () -> shape(false));
        e.registerLayerDefinition(SLIM, () -> shape(true));
    }

    /** Just outside the skin's own second layer: 0.25 on the body, 0.5 on the head. */
    private static LayerDefinition shape(boolean slim) {
        var mesh = PlayerModel.createMesh(new CubeDeformation(.28f), slim);
        mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(.53f)), PartPose.ZERO)
            .addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    @SubscribeEvent static void layers(EntityRenderersEvent.AddLayers e) {
        var models = e.getContext().getModelSet();
        for (var type : e.getSkins()) {
            boolean slim = type == PlayerModelType.SLIM;
            var player = e.getPlayerRenderer(type);
            if (player != null) player.addLayer(new Layer(player, models, slim));
            var mannequin = e.getMannequinRenderer(type);
            if (mannequin != null) mannequin.addLayer(new Layer(mannequin, models, slim));
        }
        ARMS[0] = HalfDragonClient.scaleModel(models.bakeLayer(WIDE), false);
        ARMS[1] = HalfDragonClient.scaleModel(models.bakeLayer(SLIM), true);
    }

    @SubscribeEvent static void state(RegisterRenderStateModifiersEvent e) {
        e.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                var look = avatar.getExistingDataOrNull(DemonLook.TYPE);
                if (look != null && look.tier() > 0 && !state.isSpectator) state.setRenderData(MARKS, new Marks(DemonKind.of(look.kind()), look.tier()));
            }
        });
    }

    private static final class Layer extends RenderLayer<AvatarRenderState, PlayerModel> {
        private final PlayerModel skin;
        private final boolean slim;
        Layer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, EntityModelSet models, boolean slim) {
            super(parent);
            skin = HalfDragonClient.scaleModel(models.bakeLayer(slim ? SLIM : WIDE), slim);
            this.slim = slim;
        }

        @Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
            var marks = state.getRenderData(MARKS);
            if (marks == null || state.isInvisible) return;
            out.submitModel(skin, state, pose, RenderTypes.entityTranslucent(marks.texture(slim)), marks.light(light), LivingEntityRenderer.getOverlayCoords(state, 0), marks.color(), null, state.outlineColor);
        }
    }

    /** The player's own hand in first person. */
    @SubscribeEvent static void arm(RenderArmEvent e) {
        var state = e.getPlayerRenderState().avatarRenderState;
        var marks = state == null ? null : state.getRenderData(MARKS);
        if (marks == null || ARMS[0] == null) return;
        boolean right = e.getArm() == HumanoidArm.RIGHT, slim = state.skin.model() == PlayerModelType.SLIM;
        var arm = right ? ARMS[slim ? 1 : 0].rightArm : ARMS[slim ? 1 : 0].leftArm;
        arm.resetPose();
        arm.zRot = right ? .1f : -.1f;
        // After the skin: whatever is clear in this layer would otherwise hide the arm behind it.
        e.getSubmitNodeCollector().order(1).submitModelPart(arm, e.getPoseStack(), RenderTypes.entityTranslucent(marks.texture(slim)), marks.light(e.getLightCoords()), OverlayTexture.NO_OVERLAY, null, marks.color(), 0);
    }
}
