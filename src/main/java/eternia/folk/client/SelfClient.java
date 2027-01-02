package eternia.folk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import eternia.folk.Look;
import eternia.look.Self;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** Players in the clothes they chose at the mirror: the skin itself, and what stands off the body: hats, tied hair, skirts and cloaks. */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class SelfClient {
    private SelfClient() {}
    private static final ContextKey<Long> LOOK = new ContextKey<>(Identifier.fromNamespaceAndPath("eternia", "character"));
    /** What the open mirror shows on this player, before anybody else sees it. Null while no mirror is open. */
    static Long trying;
    static int style = -1;
    /** The mirror looks at the face: no hat in front of the hair. */
    static boolean close;
    /** Hair ornaments and horns as the mirror shows them, or as they are. */
    public static Integer style(LivingEntity who) { return style >= 0 && who == Minecraft.getInstance().player ? Integer.valueOf(style) : who.getExistingDataOrNull(eternia.race.RaceLook.STYLE); }

    private static long look(LivingEntity who) { return trying != null && who == Minecraft.getInstance().player ? trying : eternia.race.Face.on(who) instanceof eternia.race.Face f ? f.look() : Self.of(who).face(); }
    /** The skin they chose, or null for their own. */
    public static PlayerSkin skin(LivingEntity who, PlayerSkin own) {
        long look = look(who);
        if (look >= 0) return Wardrobe.player(look, own);
        var face = eternia.race.Face.on(who);   // a borrowed face: the skin of whoever it belongs to, while they are here
        if (face == null || face.who().isEmpty() || Minecraft.getInstance().getConnection() == null) return null;
        var info = Minecraft.getInstance().getConnection().getPlayerInfo(java.util.UUID.fromString(face.who()));
        return info == null ? null : info.getSkin();
    }

    @SubscribeEvent static void state(RegisterRenderStateModifiersEvent e) {
        e.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                long look = look(avatar);
                var face = eternia.race.Face.on(avatar);
                if (face != null && state.nameTag != null) state.nameTag = net.minecraft.network.chat.Component.literal(face.name());
                if (look < 0 || state.isSpectator || eternia.race.DragonForm.in(avatar)) return;
                state.setRenderData(LOOK, look);
                // A step under a long skirt is a short one.
                if (CitizenModel.skirted(Look.SUITS[Look.of((int) look).suit()]) && state.legsEquipment.isEmpty()) state.walkAnimationSpeed *= .6f;
            }
        });
    }
    @SubscribeEvent static void layers(EntityRenderersEvent.AddLayers e) {
        var models = e.getContext().getModelSet();
        for (var type : e.getSkins()) if (type == PlayerModelType.WIDE) {
            var player = e.getPlayerRenderer(type); if (player != null) player.addLayer(new Layer(player, new Extras(models.bakeLayer(CitizenRenderer.LAYER))));
            var doll = e.getMannequinRenderer(type); if (doll != null) doll.addLayer(new Layer(doll, new Extras(models.bakeLayer(CitizenRenderer.LAYER))));
        }
    }

    /** A citizen's body of which only the extra parts are drawn. */
    private static final class Extras extends HumanoidModel<AvatarRenderState> {
        private final ModelPart brim, top, tail, skirt, cloak;
        Extras(ModelPart root) {
            super(root, RenderTypes::entityCutout);
            brim = head.getChild("brim"); top = head.getChild("top"); tail = head.getChild("tail"); skirt = body.getChild("skirt"); cloak = body.getChild("cloak");
            head.skipDraw = body.skipDraw = true;
            hat.visible = body.getChild("jacket").visible = head.getChild("plume").visible = head.getChild("left_ear").visible = head.getChild("right_ear").visible = false;
            leftArm.visible = rightArm.visible = leftLeg.visible = rightLeg.visible = false;
        }
        @Override public void setupAnim(AvatarRenderState s) {
            super.setupAnim(s);
            var look = Look.of((int) (long) s.getRenderDataOrDefault(LOOK, 0L)); String suit = Look.SUITS[look.suit()];
            boolean bare = s.headEquipment.isEmpty() && s.headItem.isEmpty() && s.wornHeadType == null;
            brim.visible = top.visible = bare && !close && (suit.equals("merchant") || suit.equals("farmer"));
            tail.visible = bare && Look.HAIR[look.hair()].equals("tied");
            skirt.visible = CitizenModel.skirted(suit) && s.legsEquipment.isEmpty();
            cloak.visible = (suit.equals("doublet") || suit.equals("hunter")) && s.chestEquipment.isEmpty() && !(s.showCape && s.skin.cape() != null);
            float walk = Math.min(1, s.walkAnimationSpeed), lean = Mth.clamp(s.capeLean / 110, 0, 1);
            tail.xRot = Math.max(0, .12f + walk * .5f - head.xRot);
            cloak.xRot = .08f + Math.max(walk * .5f, lean) + Mth.sin(s.ageInTicks * .06f) * .02f;
            if (s.isPassenger) { skirt.xRot = -1.35f; cloak.xRot = .1f; }
            else { skirt.xRot = Mth.sin(s.walkAnimationPos * .66f) * walk * .12f - body.xRot; skirt.zRot = Mth.cos(s.walkAnimationPos * .66f) * walk * .05f; }
        }
    }
    private static final class Layer extends RenderLayer<AvatarRenderState, PlayerModel> {
        private final Extras extras;
        Layer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, Extras extras) { super(parent); this.extras = extras; }
        @Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState s, float yRot, float xRot) {
            var look = s.getRenderData(LOOK);
            if (look == null || s.isInvisible) return;
            out.submitModel(extras, s, pose, RenderTypes.entityCutout(Wardrobe.skin(look)), light, LivingEntityRenderer.getOverlayCoords(s, 0), s.outlineColor);
            var glow = Wardrobe.playerGlow(look);
            if (glow != null && !"skeleton".equals(s.getRenderData(eternia.race.client.UndeadClient.LOOK))) out.order(1).submitModel(getParentModel(), s, pose, RenderTypes.eyes(glow), light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, s.outlineColor);
        }
    }
}
