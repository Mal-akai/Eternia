package eternia.race.client;

import com.mojang.blaze3d.vertex.PoseStack;
import eternia.race.BeastKind;
import eternia.race.Coat;
import eternia.race.RaceLook;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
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
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/**
 * The animal half of Beastkind: ears, tails, horns, paws and wings on top of the player's own skin. Every part points at
 * pixels of Minecraft's own animal textures, so it looks like the animal, follows resource packs and needs no art of ours.
 */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class BeastParts {
    private BeastParts() {}
    private static final ContextKey<BeastKind> KIND = new ContextKey<>(HalfDragonClient.id("beast"));
    /** A werewolf's beast, or open wings. */
    private static final ContextKey<Boolean> FORM = new ContextKey<>(HalfDragonClient.id("beast_form"));

    /** The look they chose: coat and shape of the ears ({@link Coat}). */
    private static final ContextKey<Integer> STYLE = new ContextKey<>(HalfDragonClient.id("beast_style"));

    /** How large the animal's texture is. Which one it is: {@link Coat}. */
    private static int[] sheet(BeastKind k) {
        return switch (k) { case WEREWOLF, CATFOLK -> new int[] {64, 32}; case BEARFOLK -> new int[] {128, 64}; case FOXFOLK -> new int[] {48, 32}; default -> new int[] {64, 64}; };
    }
    private static Identifier texture(Coat.Shade s) { return Identifier.withDefaultNamespace("textures/entity/" + s.sheet() + ".png"); }
    private static final int SHAPES = 3;
    /** An ear, horn or fin in one of the three shapes a birth can choose from. */
    private static PartPose ear(BeastKind k, int shape, int s, PartPose p) {
        if (shape == 0) return p;
        boolean furred = k == BeastKind.WEREWOLF || k == BeastKind.CATFOLK || k == BeastKind.FOXFOLK, fold = shape == 2 && furred;
        if (k == BeastKind.RABBITFOLK) return shape == 2 && s < 0 ? p : turned(p, 0, 0, s * 2.5f, 1, s * 1.9f);
        if (furred && shape == 1) return new PartPose(p.x() + s * .55f, p.y(), p.z(), p.xRot(), p.yRot(), p.zRot() + s * .1f, p.xScale() * 1.22f, p.yScale() * 1.28f, p.zScale());   // further out, or they meet in the middle; never so tall that they are a rabbit's
        return fold ? turned(p, -.35f, 0, s * 1.15f, .95f, s * .6f) : turned(p, 0, 0, 0, shape == 1 ? 1.35f : .68f, 0);
    }
    private static PartPose turned(PartPose p, float x, float y, float z, float scale, float out) {
        return new PartPose(p.x() + out, p.y() + (out == 0 ? 0 : .5f), p.z(), p.xRot() + x, p.yRot() + y, p.zRot() + z, p.xScale() * scale, p.yScale() * scale, p.zScale() * scale);
    }
    private static ModelLayerLocation layer(BeastKind k, int shape) { return new ModelLayerLocation(HalfDragonClient.id("beast"), k.id() + (shape == 0 ? "" : shape)); }

    // ---- shapes ------------------------------------------------------------------------------------------------

    @SubscribeEvent static void shapes(EntityRenderersEvent.RegisterLayerDefinitions e) { for (var k : BeastKind.values()) for (int i = 0; i < SHAPES; i++) { int n = i; e.registerLayerDefinition(layer(k, n), () -> shape(k, n)); } }

    private static CubeListBuilder cube(int s, int u, int v, float x, float y, float z, int w, int h, int d, float grow) {
        var b = CubeListBuilder.create().texOffs(u, v);
        return s > 0 ? b.addBox(x, y, z, w, h, d, new CubeDeformation(grow)) : b.mirror().addBox(-x - w, y, z, w, h, d, new CubeDeformation(grow));
    }
    /** An arm's worth of fur, drawn over the sleeve: the lower nine pixels. */
    private static void sleeves(PartDefinition root, String prefix, int u, int v) {
        for (int s : new int[] {1, -1}) root.addOrReplaceChild(prefix + "arm" + s, cube(s, u, v, -1, 1.2f, -2, 4, 9, 4, .32f), PartPose.ZERO);
    }

    private static LayerDefinition shape(BeastKind k, int which) {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var empty = CubeListBuilder.create();
        var head = root.addOrReplaceChild("head", empty, PartPose.ZERO);
        var body = root.addOrReplaceChild("body", empty, PartPose.ZERO);
        // Where a tail grows: the small of the back.
        PartPose tail = PartPose.offsetAndRotation(0, 10.4f, 1.8f, .75f, 0, 0);
        for (int s : new int[] {1, -1}) switch (k) {
            case WEREWOLF -> {
                head.addOrReplaceChild("ear" + s, cube(s, 16, 14, -1, -2, -.5f, 2, 2, 1, 0), ear(k, which, s, PartPose.offsetAndRotation(s * 2.7f, -7.7f, -.5f, 0, s * -.15f, s * .12f).withScale(1.6f)));
            }
            case MERFOLK -> {
                head.addOrReplaceChild("fin" + s, cube(s, 48, 20, -.5f, -4, 0, 1, 4, 7, -.1f), ear(k, which, s, PartPose.offsetAndRotation(s * 4.1f, -2.4f, -1, .55f, s * .75f, 0).withScale(.75f)));
            }
            case CATFOLK -> head.addOrReplaceChild("ear" + s, cube(s, 0, 10, -.5f, -1, -1, 1, 1, 2, 0), ear(k, which, s, PartPose.offsetAndRotation(s * 2.6f, -7.8f, .2f, 0, 0, s * .1f).withScale(2.4f)));
            case BEARFOLK -> head.addOrReplaceChild("ear" + s, cube(s, 26, 0, -1, -1, -.5f, 2, 2, 1, 0), ear(k, which, s, PartPose.offsetAndRotation(s * 3.6f, -8, -.3f, 0, 0, s * .25f).withScale(1.45f)));
            case HAWKFOLK -> {
                for (int i = 0; i < 2; i++) head.addOrReplaceChild("tuft" + i + s, cube(s, 20 + i * 4, 14, -1, -3, 0, 2, 3, 0, 0), ear(k, which, s, PartPose.offsetAndRotation(s * (3.6f + i * .5f), -6.6f + i * 1.6f, 1 + i, -.9f, 0, s * (.35f + i * .25f))));
                wing(body, s);
            }
            case FOXFOLK -> head.addOrReplaceChild("ear" + s, CubeListBuilder.create().texOffs(s > 0 ? 15 : 8, 1).addBox(-1, -2, -.5f, 2, 2, 1), ear(k, which, s, PartPose.offsetAndRotation(s * 2.6f, -7.6f, -.6f, 0, 0, s * .12f).withScale(1.8f)));
            case RABBITFOLK -> head.addOrReplaceChild("ear" + s, CubeListBuilder.create().texOffs(s > 0 ? 32 : 26, 0).addBox(-1, -5, -.5f, 2, 5, 1), ear(k, which, s, PartPose.offsetAndRotation(s * 1.9f, -7.7f, .3f, -.18f, 0, s * .16f).withScale(1.5f)));
            case MINOTAUR -> {
                var horn = head.addOrReplaceChild("horn" + s, cube(s, 27, 0, 0, -1, -1, 4, 2, 2, 0), ear(k, which, s, PartPose.offsetAndRotation(s * 3.8f, -6.6f, -.6f, 0, 0, s * -.2f)));
                horn.addOrReplaceChild("tip", cube(s, 39, 0, 0, -2, -1, 2, 2, 2, 0), PartPose.offset(s * 2, -1, 0));
                root.addOrReplaceChild("leg" + s, cube(s, 0, 16, -2, 0, -2, 4, 12, 4, .3f), PartPose.ZERO);
            }
        }
        switch (k) {
            case WEREWOLF -> {
                body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(9, 18).addBox(-1, 0, -1, 2, 8, 2), tail.withScale(1.25f));
                // The beast: a muzzle, a mane over the chest, and fur on every limb.
                var beast = root.addOrReplaceChild("form_head", empty, PartPose.ZERO);
                beast.addOrReplaceChild("skull", CubeListBuilder.create().texOffs(0, 0).addBox(-3, -3, -2, 6, 6, 4), PartPose.offset(0, -4.4f, -2.2f).withScale(1.5f));
                beast.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(21, 0).addBox(-4, -3, -3.5f, 8, 6, 7, new CubeDeformation(.6f, 1.4f, .5f)), PartPose.offset(0, -4, 1));
                beast.addOrReplaceChild("muzzle", CubeListBuilder.create().texOffs(0, 10).addBox(-1.5f, -1.5f, -4, 3, 3, 4), PartPose.offset(0, -2.2f, -5).withScale(1.35f));
                var fur = root.addOrReplaceChild("form_body", empty, PartPose.ZERO);
                fur.addOrReplaceChild("mane", CubeListBuilder.create().texOffs(24, 3).addBox(-4, 0, -2, 8, 6, 4, new CubeDeformation(.8f)), PartPose.ZERO);
                fur.addOrReplaceChild("belly", CubeListBuilder.create().texOffs(24, 3).addBox(-4, 6, -2, 8, 6, 4, new CubeDeformation(.4f)), PartPose.ZERO);
                sleeves(root, "form_", 18, 16);
                for (int s : new int[] {1, -1}) {
                    root.addOrReplaceChild("form_shoulder" + s, cube(s, 24, 3, -1, -2, -2, 4, 5, 4, .55f), PartPose.ZERO);
                    root.addOrReplaceChild("form_leg" + s, cube(s, 18, 16, -2, 2.6f, -2, 4, 9, 4, .3f), PartPose.ZERO);
                }
            }
            case MERFOLK -> {
                body.addOrReplaceChild("sail", CubeListBuilder.create().texOffs(51, 0).addBox(-.5f, 0, 0, 1, 4, 5), PartPose.offsetAndRotation(0, 3.2f, 1.4f, -.52f, 0, 0));
                var t = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 19).addBox(-2, -2.5f, 0, 4, 5, 11), PartPose.offsetAndRotation(0, 10, .6f, -.95f, 0, 0).withScale(.85f));
                t.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(19, 20).addBox(-5, -.5f, 0, 10, 1, 6), PartPose.offsetAndRotation(0, 0, 9.5f, .5f, 0, 0));
            }
            case CATFOLK -> {
                var t = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 15).addBox(-.5f, 0, -.5f, 1, 8, 1), tail.withScale(1.35f));
                t.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(4, 15).addBox(-.5f, 0, -.5f, 1, 8, 1), PartPose.offsetAndRotation(0, 7.6f, 0, .9f, 0, 0));
            }
            case BEARFOLK -> {
                body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(12, 30).addBox(-1.5f, -1.5f, 0, 3, 3, 2), PartPose.offset(0, 10, 1.9f));
                sleeves(root, "", 4, 30);
            }
            case HAWKFOLK -> {
                var t = body.addOrReplaceChild("tail", empty, PartPose.offsetAndRotation(0, 10.4f, 1.9f, .6f, 0, 0));
                for (int i = -1; i <= 1; i++) feather(t, "feather" + i, 1, 44 + i * 4, 9, PartPose.offsetAndRotation(0, 0, .1f * i * i, 0, 0, i * -.28f));
            }
            case FOXFOLK -> body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(30, 0).addBox(-2, 0, -2.5f, 4, 9, 5), tail.withScale(1.1f));
            case RABBITFOLK -> body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(20, 16).addBox(-2, -2, 0, 4, 4, 4), PartPose.offset(0, 9.6f, 1.6f).withScale(.85f));
            case MINOTAUR -> {
                var t = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(4, 20).addBox(-.5f, 0, -.5f, 1, 9, 1), tail);
                t.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(20, 20).addBox(-1, 0, -1, 2, 3, 2), PartPose.offset(0, 8.5f, 0));
                sleeves(root, "", 42, 18);
            }
        }
        return LayerDefinition.create(mesh, sheet(k)[0], sheet(k)[1]);
    }

    /** One long feather hanging down from its joint, ending in a point. */
    private static void feather(PartDefinition on, String name, int s, int u, int length, PartPose at) {
        var f = on.addOrReplaceChild(name, cube(s, u, 15, -1.5f, 0, 0, 3, length, 0, 0), at);
        f.addOrReplaceChild("point", cube(s, u + 1, 15 + length, -.5f, 0, 0, 1, 2, 0, 0), PartPose.offset(0, length, 0));
    }
    private static final int FEATHERS = 7;
    /** Where each feather is cut from the cow's flank: around the udder. */
    private static final int[] PLUMES = {18, 21, 24, 42, 46, 50, 55};
    /** A wing of two bones with long feathers along them and a row of short ones on top. */
    private static void wing(PartDefinition body, int s) {
        var wing = body.addOrReplaceChild("wing" + s, cube(s, 18, 14, 0, -1, -.5f, 7, 2, 1, .2f), PartPose.offset(s * 1.6f, 2.4f, 2.5f));
        var hand = wing.addOrReplaceChild("hand", cube(s, 18, 14, 0, -1, -.5f, 8, 2, 1, .1f), PartPose.offset(s * 7, 0, 0));
        for (int i = 0; i < FEATHERS; i++) {
            boolean outer = i >= 3; var on = outer ? hand : wing; int at = outer ? i - 3 : i;
            feather(on, "long" + i, s, PLUMES[i], outer ? 11 + Math.min(i - 2, 3) : 9 + i, PartPose.offsetAndRotation(s * (outer ? 1 + at * 2.2f : 1.2f + at * 2.3f), .4f, .12f * (i % 3), 0, 0, s * (outer ? -.12f - at * .2f : -.02f * i)));
            on.addOrReplaceChild("short" + i, cube(s, PLUMES[i], 24, -1.5f, 0, 0, 3, 5, 0, 0), PartPose.offsetAndRotation(s * (outer ? 1 + at * 2.1f : 1.2f + at * 2.3f), 0, .5f + .05f * (i % 2), 0, 0, s * (outer ? -.1f - at * .15f : 0)));
        }
    }

    // ---- movement ----------------------------------------------------------------------------------------------

    /** What moves: the tail and the wings, drawn in the space of the body. */
    private static final class Body extends EntityModel<AvatarRenderState> {
        private final BeastKind kind;
        private final ModelPart tail, left, right;
        Body(ModelPart root, BeastKind kind) {
            super(root, RenderTypes::entityCutout);
            this.kind = kind;
            tail = root.getChild("tail");
            left = root.hasChild("wing1") ? root.getChild("wing1") : null; right = left == null ? null : root.getChild("wing-1");
        }
        @Override public void setupAnim(AvatarRenderState s) {
            super.setupAnim(s);
            float stride = Math.min(1, s.walkAnimationSpeed), time = s.ageInTicks;
            boolean lying = s.swimAmount > 0 || s.isFallFlying;
            if (kind != BeastKind.BEARFOLK && kind != BeastKind.RABBITFOLK) {
                tail.yRot = Mth.sin(time * .09f) * .16f + Mth.sin(s.walkAnimationPos * .6662f) * .3f * stride;
                tail.xRot += stride * (kind == BeastKind.MERFOLK ? .1f : .35f) - (s.isPassenger ? -.4f : 0);
                if (lying) tail.xRot = kind == BeastKind.MERFOLK ? -Mth.HALF_PI + Mth.sin(time * .35f) * .35f : .12f;
                if (tail.hasChild("tip")) {
                    var tip = tail.getChild("tip");
                    if (kind == BeastKind.MERFOLK) tip.xRot += lying ? Mth.sin(time * .35f - .8f) * .4f - .5f : 0; else tip.yRot = Mth.sin(time * .09f - .9f) * .35f;
                }
            }
            if (left == null) return;
            boolean open = Boolean.TRUE.equals(s.getRenderData(FORM));
            float beat = open && !s.isFallFlying ? Mth.sin(time * .42f) : 0, late = open && !s.isFallFlying ? Mth.sin(time * .42f - .8f) : 0;
            for (int side : new int[] {1, -1}) {
                var w = side > 0 ? left : right; var hand = w.getChild("hand");
                // Folded: the arm points down along the back and the hand comes back up beside it, so the feathers lie flat.
                w.zRot = side * (open ? -.35f + beat * .35f : 1.15f);
                w.yRot = -side * (open ? .25f + beat * .3f : .5f + stride * .06f);
                hand.zRot = side * (open ? .25f + late * .25f : .35f);
                hand.yRot = -side * (open ? late * .2f : .25f);
                for (int i = 3; i < FEATHERS; i++) if (!open) hand.getChild("long" + i).zRot = side * (-1.45f + (i - 3) * .04f);
                for (int i = 0; i < 3; i++) if (!open) w.getChild("long" + i).zRot = side * (-1.1f - i * .06f);
                for (int i = 0; i < FEATHERS; i++) if (!open) (i < 3 ? w : hand).getChild("short" + i).zRot = side * (i < 3 ? -1.05f : -1.4f);
            }
        }
    }

    // ---- drawing -----------------------------------------------------------------------------------------------

    @SubscribeEvent static void layers(EntityRenderersEvent.AddLayers e) {
        var models = e.getContext().getModelSet();
        for (var type : e.getSkins()) {
            var player = e.getPlayerRenderer(type);
            if (player != null) player.addLayer(new Layer(player, models));
            var mannequin = e.getMannequinRenderer(type);
            if (mannequin != null) mannequin.addLayer(new Layer(mannequin, models));
        }
    }

    @SubscribeEvent static void state(RegisterRenderStateModifiersEvent e) {
        e.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                var look = avatar.getExistingDataOrNull(RaceLook.TYPE);
                if (look == null || state.isSpectator || !look.startsWith("beast:")) return;
                String[] w = look.split(":");
                var kind = BeastKind.of(w[1]);
                if (kind == null) return;
                state.setRenderData(KIND, kind);
                state.setRenderData(FORM, w.length > 2);
                var style = eternia.folk.client.SelfClient.style(avatar);
                state.setRenderData(STYLE, style == null ? 0 : style);
                if (kind == BeastKind.HAWKFOLK) state.showCape = false;   // it would hang through the wings
            }
        });
    }

    /** The ears or horns of a relative who has a body of their own, in the space of the head. */
    static void relative(EntityModelSet models, String kind, PoseStack pose, SubmitNodeCollector out, int light, int overlay, int outline) {
        var k = BeastKind.of(eternia.race.Blood.element(kind));
        if (k == null) return;
        var coat = Coat.shade(k.shown(), eternia.race.Blood.coat(kind) << Coat.COAT);
        out.submitModelPart(EARS.computeIfAbsent(k, x -> models.bakeLayer(layer(x, 0)).getChild("head")), pose, RenderTypes.entityCutout(texture(coat)), light, overlay, null, coat.tint(), outline);
    }
    private static final Map<BeastKind, ModelPart> EARS = new EnumMap<>(BeastKind.class);

    private static final class Layer extends RenderLayer<AvatarRenderState, PlayerModel> {
        private final Map<BeastKind, ModelPart[]> parts = new EnumMap<>(BeastKind.class);
        private final Map<BeastKind, Body> bodies = new EnumMap<>(BeastKind.class);
        Layer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, EntityModelSet models) {
            super(parent);
            for (var k : BeastKind.values()) {
                var roots = new ModelPart[SHAPES];
                for (int i = 0; i < SHAPES; i++) roots[i] = models.bakeLayer(layer(k, i));
                parts.put(k, roots); bodies.put(k, new Body(roots[0].getChild("body"), k));
            }
        }

        @Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
            var kind = state.getRenderData(KIND);
            if (kind == null || state.isInvisible) return;
            int style = state.getRenderDataOrDefault(STYLE, 0);
            var roots = parts.get(kind); var root = roots[0]; var look = Coat.shade(kind.shown(), style); var model = getParentModel();
            var type = RenderTypes.entityCutout(texture(look));
            int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
            boolean form = kind == BeastKind.WEREWOLF && Boolean.TRUE.equals(state.getRenderData(FORM));
            boolean bare = state.headItem.isEmpty() && state.wornHeadType == null && state.headEquipment.isEmpty();
            if (bare) part(roots[Math.min(Coat.shape(style), SHAPES - 1)], "head", model.head, pose, out, type, light, overlay, look.tint(), state.outlineColor);
            if (bare && form) part(root, "form_head", model.head, pose, out, type, light, overlay, look.tint(), state.outlineColor);
            if (form && state.chestEquipment.isEmpty()) part(root, "form_body", model.body, pose, out, type, light, overlay, look.tint(), state.outlineColor);
            for (int s : new int[] {1, -1}) {
                var arm = s > 0 ? model.leftArm : model.rightArm; var leg = s > 0 ? model.leftLeg : model.rightLeg;
                if (state.chestEquipment.isEmpty()) for (String n : form ? new String[] {"form_arm", "form_shoulder"} : new String[] {"arm"}) part(root, n + s, arm, pose, out, type, light, overlay, look.tint(), state.outlineColor);
                if (state.legsEquipment.isEmpty() && state.feetEquipment.isEmpty()) part(root, (form ? "form_leg" : "leg") + s, leg, pose, out, type, light, overlay, look.tint(), state.outlineColor);
            }
            pose.pushPose();
            model.body.translateAndRotate(pose);
            out.submitModel(bodies.get(kind), state, pose, type, light, overlay, look.tint(), null, state.outlineColor);
            pose.popPose();
        }
        private static void part(ModelPart root, String name, ModelPart on, PoseStack pose, SubmitNodeCollector out, net.minecraft.client.renderer.rendertype.RenderType type, int light, int overlay, int tint, int outline) {
            if (!root.hasChild(name)) return;
            pose.pushPose();
            on.translateAndRotate(pose);
            out.submitModelPart(root.getChild(name), pose, type, light, overlay, null, tint, outline);
            pose.popPose();
        }
    }
}
