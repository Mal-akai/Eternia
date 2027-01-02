package eternia.race.client;

import eternia.race.DragonLook;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.PlayerModelType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** Puts the half-dragon's horns, wings, tail and scales on player models, in third person and on the first-person arm. */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class HalfDragonClient {
    private HalfDragonClient() {}

    /** What one drawn half-dragon looks like this frame. */
    public record Look(String affinity, boolean slim, boolean wings, boolean tail, boolean horns, boolean hide, String kind, int style, HalfDragonModel.Pose pose) {
        int tint() { return eternia.race.Coat.shade("dragon", style).tint(); }
        Identifier parts() { return texture(affinity); }
        Identifier scales() { return texture(affinity + (hide ? "_hide" : "_scales") + (slim ? "_slim" : "")); }
    }

    static Identifier id(String path) { return Identifier.fromNamespaceAndPath("eternia", path); }
    static Identifier texture(String name) { return id("textures/entity/half_dragon/" + name + ".png"); }

    static final ContextKey<Integer> MUTATION = new ContextKey<>(id("vesper_mutation"));
    static final ContextKey<Integer> STYLE = new ContextKey<>(id("appearance"));
    static final ModelLayerLocation ORNAMENTS = new ModelLayerLocation(id("appearance"), "main");
    static final ContextKey<Look> LOOK = new ContextKey<>(id("half_dragon"));
    static final ModelLayerLocation PARTS = new ModelLayerLocation(id("half_dragon"), "main"),
        BIRTHS = new ModelLayerLocation(id("half_dragon"), "births"), HORNS = new ModelLayerLocation(id("half_dragon"), "horns"), SCALES = new ModelLayerLocation(id("half_dragon_scales"), "main"), SCALES_SLIM = new ModelLayerLocation(id("half_dragon_scales"), "slim"),
        HIDE = new ModelLayerLocation(id("lizardfolk"), "main"), HIDE_SLIM = new ModelLayerLocation(id("lizardfolk"), "slim");
    /** Scales sit just outside the skin's own jacket and sleeve layer (0.25), and inside worn armour. */
    private static final CubeDeformation LIFT = new CubeDeformation(.32f);

    @SubscribeEvent static void shapes(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(PARTS, HalfDragonModel::createLayer);
        e.registerLayerDefinition(ORNAMENTS, Ornaments::create);
        e.registerLayerDefinition(BIRTHS, DragonBirthParts::create);
        e.registerLayerDefinition(HORNS, DragonHorns::createLayer);
        e.registerLayerDefinition(SCALES, () -> LayerDefinition.create(PlayerModel.createMesh(LIFT, false), 64, 64));
        e.registerLayerDefinition(HIDE, () -> hide(false));
        e.registerLayerDefinition(HIDE_SLIM, () -> hide(true));
        e.registerLayerDefinition(SCALES_SLIM, () -> LayerDefinition.create(PlayerModel.createMesh(LIFT, true), 64, 64));
    }

    /** A lizardfolk's hide: the same skin of scales, over the hair, with a snout and a crest. */
    private static LayerDefinition hide(boolean slim) {
        var mesh = PlayerModel.createMesh(LIFT, slim);
        var head = mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(.54f)), PartPose.ZERO);
        head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        head.addOrReplaceChild("snout", CubeListBuilder.create().texOffs(32, 0).addBox(-2.5f, -3.4f, -7.4f, 5, 3, 3), PartPose.ZERO);
        head.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(50, 0).addBox(-.5f, -10.2f, -3, 1, 2, 2).addBox(-.5f, -10.6f, 0, 1, 2, 2).addBox(-.5f, -10, 3, 1, 2, 2), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static final PlayerModel[] ARMS = new PlayerModel[2];

    @SubscribeEvent static void layers(EntityRenderersEvent.AddLayers e) {
        var models = e.getContext().getModelSet();
        for (var type : e.getSkins()) {
            var player = e.getPlayerRenderer(type);
            if (player != null) player.addLayer(new HalfDragonLayer(player, models, type == PlayerModelType.SLIM));
            var mannequin = e.getMannequinRenderer(type);
            if (mannequin != null) mannequin.addLayer(new HalfDragonLayer(mannequin, models, type == PlayerModelType.SLIM));
        }
        ARMS[0] = scaleModel(models.bakeLayer(SCALES), false);
        ARMS[1] = scaleModel(models.bakeLayer(SCALES_SLIM), true);
    }

    /** A player model that shows only its base boxes: the scale texture has no second skin layer. */
    static PlayerModel scaleModel(net.minecraft.client.model.geom.ModelPart root, boolean slim) {
        var m = new PlayerModel(root, slim);
        m.hat.visible = m.jacket.visible = m.leftSleeve.visible = m.rightSleeve.visible = m.leftPants.visible = m.rightPants.visible = false;
        return m;
    }

    // ---- movement ----------------------------------------------------------------------------------------------

    /** Smoothed amounts for one player, moved on by game time whenever they are drawn. */
    private static final class Motion { float open, flap, flat, guard, sweep, last = Float.NaN; }
    private static final Map<Avatar, Motion> MOTION = new WeakHashMap<>();

    @SubscribeEvent static void state(RegisterRenderStateModifiersEvent e) {
        e.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                var mutation=avatar.getExistingDataOrNull(eternia.vesper.Vesper.LOOK);
                if(!state.isSpectator&&mutation!=null&&mutation!=0)state.setRenderData(MUTATION,mutation);
                var style = eternia.folk.client.SelfClient.style(avatar);
                if (!state.isSpectator && style != null && ((style & 3) != 0 || (style & eternia.race.Coat.DEMON) != 0))
                    state.setRenderData(STYLE, style);
                var look = avatar.getExistingDataOrNull(DragonLook.TYPE);
                if (look == null || !look.dragon() || state.isSpectator) return;
                boolean full = look.stage() == DragonLook.FULL;
                if (full && look.winged()) state.showCape = false;   // it would hang through the wings
                state.setRenderData(LOOK, new Look(look.affinity(), state.skin.model() == PlayerModelType.SLIM,
                    full && look.winged() && !state.chestEquipment.has(DataComponents.GLIDER),
                    // A crafted Dragonkind set brings its own wings and tail; any other glider replaces only the wings.
                    look.stage() >= DragonLook.HIDE && !(state.chestEquipment.getItem() instanceof eternia.dragonkind.DragonWings),
                    full && state.headItem.isEmpty() && state.wornHeadType == null,   // not through a carved pumpkin or mob head
                    look.stage() == DragonLook.HIDE || look.kind().equals("kobold") || eternia.race.DragonForm.in(avatar),   // in dragon form only the first-person arm is drawn
                    look.kind(), full && style != null ? style : 0, pose(avatar, state, look.open())));
            }
        });
    }

    private static float toward(float from, float to, float step) { return from + Mth.clamp(to - from, -step, step); }

    private static HalfDragonModel.Pose pose(Avatar who, AvatarRenderState state, boolean open) {
        boolean lying = state.swimAmount > 0 || state.isFallFlying || state.hasPose(Pose.SLEEPING);
        var player = who instanceof net.minecraft.world.entity.player.Player p ? p : null;
        boolean guard = player != null && player.isShiftKeyDown() && !player.isInWater() && eternia.race.NaturalWings.guard(player);
        boolean thrust = player != null && eternia.dragonkind.DragonWings.thrusting(player);
        boolean air = open && !who.onGround() && !lying && !state.isPassenger;
        var m = MOTION.computeIfAbsent(who, k -> new Motion());
        float dt = Float.isNaN(m.last) ? 100 : Mth.clamp(state.ageInTicks - m.last, 0, 100);
        m.last = state.ageInTicks;
        m.open = toward(m.open, open && (!lying || state.isFallFlying) ? 1 : 0, dt / 9);
        m.guard = toward(m.guard, guard ? 1 : 0, dt / 5);
        m.sweep = toward(m.sweep, player != null && eternia.race.NaturalWings.sweeping(player) ? 1 : 0, dt / 5);
        m.flap = toward(m.flap, !guard && (air || thrust) ? 1 : 0, dt / 7);
        m.flat = toward(m.flat, lying ? 1 : air ? .45f : 0, dt / 8);
        return new HalfDragonModel.Pose(m.open, m.flap, state.ageInTicks, state.walkAnimationPos, Math.min(1, state.walkAnimationSpeed),
            Mth.clamp(state.capeLean / 110, 0, 1), Mth.clamp(state.capeLean2 / 10, -2, 2), m.flat, state.isPassenger, m.guard, m.sweep);
    }

    // ---- first person -------------------------------------------------------------------------------------------

    @SubscribeEvent static void arm(RenderArmEvent e) {
        var state = e.getPlayerRenderState().avatarRenderState;
        var look = state == null ? null : state.getRenderData(LOOK);
        var model = look == null ? null : ARMS[look.slim() ? 1 : 0];
        if (model == null) return;
        boolean right = e.getArm() == HumanoidArm.RIGHT;
        var arm = right ? model.rightArm : model.leftArm;
        arm.resetPose();
        arm.zRot = right ? .1f : -.1f;   // the same rest angle as the arm underneath
        e.getSubmitNodeCollector().submitModelPart(arm, e.getPoseStack(), RenderTypes.entityCutout(look.scales()), e.getLightCoords(), OverlayTexture.NO_OVERLAY, null, look.tint(), 0);
    }
}
