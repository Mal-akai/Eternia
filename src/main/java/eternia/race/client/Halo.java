package eternia.race.client;

import com.mojang.blaze3d.vertex.PoseStack;
import eternia.race.DemonKind;
import eternia.race.DemonLook;
import net.minecraft.client.Minecraft;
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
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** A Virtue's halo, a Sin's broken one, and the faint aura around a Sin, each in the colour of its kind (GOD/Noxys, 27 Dec 2026). */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class Halo {
    private Halo() {}
    private static final ContextKey<DemonKind> KIND = new ContextKey<>(HalfDragonClient.id("halo"));
    private static final ModelLayerLocation WHOLE = new ModelLayerLocation(HalfDragonClient.id("halo"), "whole"), BROKEN = new ModelLayerLocation(HalfDragonClient.id("halo"), "broken");
    private static final Identifier SHEET = HalfDragonClient.id("textures/entity/halo.png");
    private static final int BRIGHT = 0xF000F0, SIDES = 8;
    private static final float RADIUS = 5;

    @SubscribeEvent static void shapes(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(WHOLE, () -> shape(false));
        e.registerLayerDefinition(BROKEN, () -> shape(true));
    }

    /** Eight bars in a ring. A broken one has lost a bar, another hangs loose and a shard floats in the gap. */
    private static LayerDefinition shape(boolean broken) {
        var mesh = new MeshDefinition();
        float length = 2 * RADIUS * Mth.sin(Mth.PI / SIDES) + .5f;
        for (int i = 0; i < SIDES; i++) {
            if (broken && i == 1) {
                mesh.getRoot().addOrReplaceChild("shard", CubeListBuilder.create().texOffs(0, 0).addBox(-.7f, -.5f, -.5f, 1.4f, 1, 1),
                    PartPose.offsetAndRotation(Mth.sin(i * Mth.TWO_PI / SIDES) * 6.2f, .9f, Mth.cos(i * Mth.TWO_PI / SIDES) * 6.2f, .5f, .9f, .6f));
                continue;
            }
            float a = i * Mth.TWO_PI / SIDES;
            boolean loose = broken && i == 2;
            mesh.getRoot().addOrReplaceChild("bar" + i, CubeListBuilder.create().texOffs(0, 0).addBox(-length / 2, -.5f, -.5f, loose ? length * .7f : length, 1, 1, new CubeDeformation(0)),
                PartPose.offsetAndRotation(Mth.sin(a) * RADIUS, loose ? .8f : 0, Mth.cos(a) * RADIUS, 0, a, loose ? .45f : 0));
        }
        return LayerDefinition.create(mesh, 16, 16);
    }

    @SubscribeEvent static void layers(EntityRenderersEvent.AddLayers e) {
        var models = e.getContext().getModelSet();
        for (var type : e.getSkins()) {
            var player = e.getPlayerRenderer(type);
            if (player != null) player.addLayer(new Layer(player, models.bakeLayer(WHOLE), models.bakeLayer(BROKEN)));
            var mannequin = e.getMannequinRenderer(type);
            if (mannequin != null) mannequin.addLayer(new Layer(mannequin, models.bakeLayer(WHOLE), models.bakeLayer(BROKEN)));
        }
    }

    @SubscribeEvent static void state(RegisterRenderStateModifiersEvent e) {
        e.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                var look = avatar.getExistingDataOrNull(DemonLook.TYPE);
                if (look == null || state.isSpectator) return;
                var kind = DemonKind.of(look.kind());
                if (kind.legend()) state.setRenderData(KIND, kind);
            }
        });
    }

    /** A Sin's aura: a few motes of its colour, rising. Never in the player's own eyes. */
    @SubscribeEvent static void aura(ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused() || mc.level.getGameTime() % 3 != 0) return;
        for (var p : mc.level.getEntitiesOfClass(Avatar.class, mc.player.getBoundingBox().inflate(32))) {
            var look = p.getExistingDataOrNull(DemonLook.TYPE);
            if (look == null || p.isInvisible() || p.isSpectator() || p == mc.player && mc.options.getCameraType().isFirstPerson()) continue;
            var kind = DemonKind.of(look.kind());
            if (!kind.sin()) continue;
            double a = p.getRandom().nextDouble() * Math.PI * 2, r = .45 + p.getRandom().nextDouble() * .2;
            mc.level.addParticle(new DustParticleOptions(kind.color, .7f), p.getX() + Math.cos(a) * r, p.getY() + p.getRandom().nextDouble() * p.getBbHeight(), p.getZ() + Math.sin(a) * r, 0, .03, 0);
        }
    }

    private static final class Layer extends RenderLayer<AvatarRenderState, PlayerModel> {
        private final ModelPart whole, broken;
        Layer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, ModelPart whole, ModelPart broken) { super(parent); this.whole = whole; this.broken = broken; }

        @Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
            var kind = state.getRenderData(KIND);
            if (kind == null || state.isInvisible) return;
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            pose.translate(0, (-11.5f + Mth.sin(state.ageInTicks * .06f) * .35f) / 16, 0);
            if (kind.sin()) pose.rotate(com.mojang.math.Axis.ZP.rotation(.16f));   // worn at a slant
            out.submitModelPart(kind.sin() ? broken : whole, pose, RenderTypes.entityCutout(SHEET), BRIGHT, OverlayTexture.NO_OVERLAY, null, 0xff000000 | kind.color, state.outlineColor);
            pose.popPose();
        }
    }
}
