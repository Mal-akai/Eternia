package eternia.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import eternia.model.Assets;
import eternia.model.GeoModel;
import eternia.model.Mesh;
import eternia.model.client.GeoRenderer;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** The sculpted half of boss armour: hats, collars, shoulders and tails, each on the part of the body it belongs to. Only worn by players; anyone else shows the flat half. */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
final class ArmourLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    /** Which boss each slot is from: head, chest, legs, feet. */
    private static final ContextKey<String[]> WORN = new ContextKey<>(Identifier.fromNamespaceAndPath("eternia", "boss_armour"));
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** Bones of the models, the slot they come with, and the pivot of the body part they follow, in its own pixels. */
    private record Bone(String name, int slot, float x, float y) { }
    private static final Bone[] BONES = {new Bone("head", 0, 0, 0), new Bone("body", 1, 0, 0), new Bone("arm_l", 1, 5, 2), new Bone("arm_r", 1, -5, 2), new Bone("waist", 2, 0, 0), new Bone("leg_l", 2, 1.9f, 12), new Bone("leg_r", 2, -1.9f, 12), new Bone("boot_l", 3, 1.9f, 12), new Bone("boot_r", 3, -1.9f, 12)};

    private ArmourLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) { super(parent); }

    @SubscribeEvent static void layers(EntityRenderersEvent.AddLayers e) {
        for (var skin : e.getSkins()) {
            var player = e.getPlayerRenderer(skin); if (player != null) player.addLayer(new ArmourLayer(player));
            var mannequin = e.getMannequinRenderer(skin); if (mannequin != null) mannequin.addLayer(new ArmourLayer(mannequin));
        }
    }
    @SubscribeEvent static void state(RegisterRenderStateModifiersEvent e) {
        e.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                String[] worn = null;
                for (int i = 0; i < 4; i++) if (avatar.getItemBySlot(SLOTS[i]).getItem() instanceof BossArmour.Piece p) { if (worn == null) worn = new String[4]; worn[i] = p.boss.id; }
                state.setRenderData(WORN, state.isSpectator ? null : worn);
            }
        });
    }

    @Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
        String[] worn = state.getRenderData(WORN); if (worn == null) return;
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        for (Bone b : BONES) {
            String id = worn[b.slot]; if (id == null) continue;
            String name = "armour/" + id; GeoModel model = Assets.model("eternia", name); Mesh mesh = Assets.mesh("eternia", name); int bone = model.indexOf(b.name); if (bone < 0) continue;
            pose.pushPose(); part(b).translateAndRotate(pose);
            // The sculpture stands on the floor and has y up; a body part hangs from its joint and has y down.
            pose.translate(-b.x / 16, (24 - b.y) / 16, 0); pose.scale(-1, -1, 1);
            out.submitCustomGeometry(pose, RenderTypes.entityCutout(texture(name, "")), (at, buffer) -> GeoRenderer.bone(mesh, bone, at, buffer, light, overlay));
            if (GLOWS.computeIfAbsent(id, k -> net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(texture(name, "_glow")).isPresent()))
                out.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(texture(name, "_glow")), (at, buffer) -> GeoRenderer.bone(mesh, bone, at, buffer, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY));
            pose.popPose();
        }
    }
    private static final java.util.Map<String, Boolean> GLOWS = new java.util.concurrent.ConcurrentHashMap<>();
    private static Identifier texture(String name, String more) { return Identifier.fromNamespaceAndPath("eternia", "textures/entity/" + name + more + ".png"); }
    private ModelPart part(Bone b) {
        var m = getParentModel();
        return switch (b.name) { case "head" -> m.head; case "arm_l" -> m.leftArm; case "arm_r" -> m.rightArm; case "leg_l", "boot_l" -> m.leftLeg; case "leg_r", "boot_r" -> m.rightLeg; default -> m.body; };
    }
}
