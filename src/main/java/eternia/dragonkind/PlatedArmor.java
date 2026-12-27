package eternia.dragonkind;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * Dragon armour built from separate moving pieces. Heavy: shoulder guards, a skirt, and a crested helmet
 * with a brim and a flared neck guard. Light: a cloth hood and scarf, a cape and covered shoulders. Each element shapes these its own way. It replaces the ordinary armour boxes, because its sheet is 64x64: the top half keeps
 * the vanilla layout and the bottom half holds the loose pieces. The layout is shared with tools/dragon_heavy_armor_art.py and
 * tools/dragon_light_armor_art.py: change them together. Poses are copied from the armour model it stands in for.
 */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class PlatedArmor extends Model<HumanoidRenderState> {
    @SubscribeEvent public static void register(RegisterClientExtensionsEvent event) {
        for (var piece : Map.of("helmet", EquipmentSlot.HEAD, "chestplate", EquipmentSlot.CHEST, "boots", EquipmentSlot.FEET).entrySet()) {
            var slot = piece.getValue();
            for (String element : BoneSpikes.ELEMENTS) {
                register(event, element + "_heavy_" + piece.getKey(), () -> heavy(slot, BoneSpikes.cut(element)));
                register(event, element + "_light_" + piece.getKey(), () -> light(slot, BoneSpikes.cut(element)));
            }
        }
    }

    private static void register(RegisterClientExtensionsEvent event, String item, Supplier<LayerDefinition> shape) {
        var made = new WeakHashMap<Model<?>, PlatedArmor>();
        event.registerItem(new IClientItemExtensions() {
            @Override public Model getGenericArmorModel(ItemStack stack, EquipmentClientInfo.LayerType type, Model original) {
                return type == EquipmentClientInfo.LayerType.HUMANOID && original instanceof HumanoidModel<?> worn
                    ? made.computeIfAbsent(worn, key -> new PlatedArmor(worn, shape.get().bakeRoot())) : original;
            }
        }, BuiltInRegistries.ITEM.getValue(Kit.key(item)));
    }

    private final java.lang.ref.WeakReference<HumanoidModel<?>> stand;

    private PlatedArmor(HumanoidModel<?> stand, ModelPart root) {
        super(root, stand.renderType());
        this.stand = new java.lang.ref.WeakReference<>(stand);
    }

    private static PartDefinition part(PartDefinition root, String name, CubeListBuilder cubes) {
        return root.addOrReplaceChild(name, cubes, PartPose.ZERO);
    }

    private static LayerDefinition heavy(EquipmentSlot slot, String element) {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var shell = new CubeDeformation(1);
        switch (slot) {
            case HEAD -> {
                var head = part(root, "head", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8, shell));
                head.addOrReplaceChild("brim", CubeListBuilder.create().texOffs(0, 37).addBox(-5.5f, -.5f, -2, 11, 1, 3), PartPose.offsetAndRotation(0, -5.6f, -5, .35f, 0, 0));
                head.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(0, 32).addBox(-6, 0, -.5f, 12, 4, 1), PartPose.offsetAndRotation(0, -3, 5, .45f, 0, 0));
                for (int side = -1; side <= 1; side += 2) {
                    head.addOrReplaceChild(side < 0 ? "cheek_right" : "cheek_left", CubeListBuilder.create().texOffs(26, 32).mirror(side > 0).addBox(-.5f, 0, -3, 1, 4, 8),
                        PartPose.offsetAndRotation(side * 5, -3, 0, 0, 0, side * -.45f));
                    if (!element.equals("inferno")) continue;
                    var crest = head.addOrReplaceChild(side < 0 ? "crest_right" : "crest_left", CubeListBuilder.create().texOffs(44, 32).addBox(-.5f, -3, -.5f, 1, 4, 1),
                        PartPose.offsetAndRotation(side * 1.5f, -7.5f, -5.6f, 0, 0, side * .95f));
                    crest.addOrReplaceChild("point", CubeListBuilder.create().texOffs(44, 32).addBox(-.5f, -4, -.5f, 1, 4, 1), PartPose.offsetAndRotation(0, -2.6f, 0, 0, 0, side * -.75f));
                }
                if (element.equals("light")) {
                    // The light element wears a tall plume and three short sun rays in place of the two horns.
                    head.addOrReplaceChild("plume", CubeListBuilder.create().texOffs(44, 40).addBox(-1, -4, -4, 2, 5, 8), PartPose.offsetAndRotation(0, -9.6f, 1.2f, -.12f, 0, 0));
                    for (int ray = -1; ray <= 1; ray++)
                        head.addOrReplaceChild("ray" + (ray + 1), CubeListBuilder.create().texOffs(44, 32).addBox(-.5f, -5, -.5f, 1, 4, 1), PartPose.offsetAndRotation(0, -7.2f, -5.6f, 0, 0, ray * .8f));
                }
                if (element.equals("glacial")) {
                    // Ice grows in a ridge over the crown of the head, leaning back.
                    float[] tall = {.2f, .9f, .5f, 0};
                    for (int i = 0; i < 4; i++) {
                        var grow = tall[i];
                        head.addOrReplaceChild("ice" + i, CubeListBuilder.create()
                            .texOffs(44, 32).addBox(-.5f, -3.5f, -.5f, 1, 4, 1, new CubeDeformation(.45f, grow, .6f))
                            .texOffs(44, 32).addBox(-.5f, -6 - grow * 2, -.5f, 1, 4, 1, new CubeDeformation(-.05f, 0, .05f)), PartPose.offsetAndRotation(0, -8.8f, -4 + i * 2.8f, -.15f - i * .22f, 0, 0));
                    }
                }
                if (element.equals("earth"))    // ram's horns, curling back and down to the cheek
                    for (int side = -1; side <= 1; side += 2) {
                        var at = head;
                        for (int i = 0; i < 7; i++)
                            at = at.addOrReplaceChild((side < 0 ? "ram_right" : "ram_left") + i, CubeListBuilder.create().texOffs(44, 32).addBox(-.5f, -3, -.5f, 1, 4, 1, new CubeDeformation(.7f - i * .12f, 0, .7f - i * .12f)),
                                i == 0 ? PartPose.offsetAndRotation(side * 5.2f, -7.4f, -2.5f, -.55f, 0, side * .55f) : PartPose.offsetAndRotation(0, -2.5f, 0, -.78f, 0, side * .16f));
                    }
                if (element.equals("tempest"))    // two fans of long feathers, swept back
                    for (int side = -1; side <= 1; side += 2)
                        for (int i = 0; i < 4; i++)
                            head.addOrReplaceChild((side < 0 ? "fan_right" : "fan_left") + i, CubeListBuilder.create()
                                .texOffs(44, 32).addBox(-.5f, -4, -.5f, 1, 4, 1, new CubeDeformation(-.1f, .4f, .45f))
                                .texOffs(44, 32).addBox(-.5f, -7.4f - i * .3f, -.5f, 1, 4, 1, new CubeDeformation(-.2f, .3f + i * .3f, .15f)),
                                PartPose.offsetAndRotation(side * 5.4f, -5.2f - i * .9f, -3 + i * .4f, -1.6f + i * .36f, 0, side * .32f));
                if (element.equals("withered"))    // a crown of old bone, uneven like something broken
                    for (int i = 0; i < 10; i++) {
                        float grow = new float[] {1.6f, -.3f, .6f, .1f, 1, -.6f, .5f, -.4f, .8f, 0}[i];
                        head.addOrReplaceChild("turn" + i, CubeListBuilder.create(), PartPose.offsetAndRotation(0, -8.4f, 0, 0, (float) Math.toRadians(i * 36), 0))
                            .addOrReplaceChild("bone", CubeListBuilder.create().texOffs(44, 32).addBox(-.5f, -4 - grow, -.5f, 1, 4, 1, new CubeDeformation(.12f, grow, .12f)), PartPose.offsetAndRotation(0, 0, -4.9f, .18f, 0, 0));
                    }
                head.addOrReplaceChild("boss", CubeListBuilder.create().texOffs(48, 32).addBox(-1.5f, -1.5f, -.5f, 3, 3, 1), PartPose.offset(0, -7.2f, -5.5f));
            }
            case CHEST -> {
                var body = part(root, "body", CubeListBuilder.create().texOffs(16, 16).addBox(-4, 0, -2, 8, 12, 4, shell));
                skirt(body, element);
                for (int side = -1; side <= 1; side += 2)
                    shoulder(part(root, side < 0 ? "right_arm" : "left_arm", CubeListBuilder.create().texOffs(40, 16).mirror(side > 0).addBox(side < 0 ? -3 : -1, -2, -2, 4, 12, 4, shell)), side, element);
            }
            default -> legs(root);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** A feather, leaf or slab hanging from its root and facing outwards. */
    private static CubeListBuilder blade(int side, float longer, float wider) {
        return CubeListBuilder.create().texOffs(32, 0).mirror(side > 0).addBox(-.5f, 0, -1.5f, 1, 7, 3, new CubeDeformation(0, longer, wider));
    }

    private static CubeListBuilder spike(float longer) {
        return CubeListBuilder.create().texOffs(32, 11).addBox(-.5f, 0, -.5f, 1, 4, 1, new CubeDeformation(0, longer, 0));
    }

    private static CubeListBuilder cap(int side, float wide, float high) {
        return CubeListBuilder.create().texOffs(40, 8).mirror(side > 0).addBox(-2.5f, -2, -2, 5, 4, 4, new CubeDeformation(wide, high, wide));
    }

    private static CubeListBuilder panel(float wider, float longer) {
        return CubeListBuilder.create().texOffs(40, 0).addBox(-2.5f, 0, -.5f, 5, 7, 1, new CubeDeformation(wider, longer, 0));
    }

    /** The shoulder guards of a heavy chestplate. */
    private static void shoulder(PartDefinition arm, int side, String element) {
        switch (element) {
            case "light" -> {    // a gilded cap with a wing opening from it
                arm.addOrReplaceChild("cap", cap(side, 1.15f, .3f), PartPose.offsetAndRotation(side * 1.6f, -2.2f, 0, 0, 0, side * .2f));
                for (int i = 0; i < 4; i++)
                    arm.addOrReplaceChild("feather" + i, blade(side, .8f - i * .6f, .1f), BoneSpikes.hang(side, 3.2f + i * .4f, -3 + i * .8f, 1.4f - i * .5f, 2.6f - i * .42f, .45f));
            }
            case "glacial" -> {    // a frozen cap: shards above, icicles below
                arm.addOrReplaceChild("cap", cap(side, 1.15f, .2f), PartPose.offsetAndRotation(side * 1.6f, -2, 0, 0, 0, side * .2f));
                float[][] shards = {{2.6f, .4f, .4f, .2f}, {3.8f, -1.8f, .8f, -.3f}, {1, 2, .15f, -.2f}};
                for (int i = 0; i < 3; i++)
                    arm.addOrReplaceChild("shard" + i, CubeListBuilder.create().texOffs(52, 0).addBox(-1, -5, -1, 2, 5, 2, new CubeDeformation(shards[i][3], shards[i][3] * 2, shards[i][3])),
                        PartPose.offsetAndRotation(side * shards[i][0], -3, shards[i][1], shards[i][1] * -.1f, 0, side * shards[i][2]));
                float[] drops = {-.3f, .7f, .1f, .5f};
                for (int i = 0; i < 4; i++)
                    arm.addOrReplaceChild("icicle" + i, spike(drops[i]), BoneSpikes.hang(side, 4.5f, .3f, -2.4f + i * 1.6f, .1f, 0));
            }
            case "earth" -> {    // stacked slabs of stone
                arm.addOrReplaceChild("cap", cap(side, 1.5f, 0), PartPose.offsetAndRotation(side * 1.9f, -1.8f, 0, 0, 0, side * .12f));
                arm.addOrReplaceChild("upper", cap(side, .5f, -.6f), PartPose.offsetAndRotation(side * 1.5f, -4.6f, .2f, 0, side * .12f, side * .2f));
                arm.addOrReplaceChild("slab", blade(side, -1, 1.3f), BoneSpikes.hang(side, 4.6f, -1, 0, .12f, 0));
            }
            case "tempest" -> {    // a folded wing: two rows of long feathers under a small cap
                arm.addOrReplaceChild("cap", cap(side, .5f, -.2f), PartPose.offsetAndRotation(side * 1.4f, -3, 0, 0, 0, side * .25f));
                for (int i = -1; i <= 1; i++) {
                    arm.addOrReplaceChild("low" + (i + 1), blade(side, .6f, 0), BoneSpikes.hang(side, 4.2f + i * .15f, -1, i * 2.5f, .22f, i * .12f));
                    arm.addOrReplaceChild("high" + (i + 1), blade(side, -.6f, 0), BoneSpikes.hang(side, 3.4f + i * .15f, -3.4f + i * .1f, i * 2.3f, .7f, i * .2f));
                }
            }
            case "withered" -> {    // a horned skull looking out over a ragged plate
                var skull = arm.addOrReplaceChild("skull", cap(1, .7f, .5f), PartPose.offsetAndRotation(side * 2.2f, -3, -.4f, .12f, side * -.4f, side * .12f));
                for (int horn = -1; horn <= 1; horn += 2)
                    skull.addOrReplaceChild(horn < 0 ? "horn_right" : "horn_left", spike(.4f), PartPose.offsetAndRotation(horn * 2.4f, -1.6f, .4f, 0, 0, horn * -2.4f));
                for (int end = -1; end <= 1; end += 2)
                    arm.addOrReplaceChild(end < 0 ? "rag_front" : "rag_back", blade(side, end * .6f, .2f), BoneSpikes.hang(side, 4.3f + end * .1f, -1, end * 1.6f, .2f, end * .1f));
            }
            default -> arm.addOrReplaceChild("guard", CubeListBuilder.create().texOffs(0, 44).mirror(side > 0).addBox(-.5f, 0, -3, 1, 8, 6), BoneSpikes.hang(side, 4, -3.6f, 0, .3f, 0));
        }
    }

    /** What hangs from the belt of a heavy chestplate. The front and back swing with the legs, so everything there hangs from those two parts. */
    private static void skirt(PartDefinition body, String element) {
        boolean plated = List.of("inferno", "light", "earth").contains(element);
        for (int end = -1; end <= 1; end += 2) {
            var half = body.addOrReplaceChild(end < 0 ? "skirt_front" : "skirt_back", plated ? CubeListBuilder.create().texOffs(14, 44).addBox(-4, 0, -.5f, 8, 6, 1) : CubeListBuilder.create(),
                PartPose.offsetAndRotation(0, 11, end * 3, end * .22f, 0, 0));
            switch (element) {
                case "light" -> half.addOrReplaceChild("tabard", panel(-.2f, 1), PartPose.offset(0, .2f, end * .7f));
                case "earth" -> {
                    for (int side = -1; side <= 1; side += 2)
                        half.addOrReplaceChild("slab" + side, panel(-.4f, -.8f), PartPose.offset(side * 2.4f, .2f, end * .7f));
                }
                case "glacial" -> {
                    for (int side = -1; side <= 1; side += 2)
                        half.addOrReplaceChild("point" + side, panel(0, .4f), PartPose.offsetAndRotation(side * 2.3f, -.2f, 0, 0, 0, side * -.08f));
                }
                case "tempest" -> {
                    for (int i = -1; i <= 1; i++)
                        half.addOrReplaceChild("feather" + (i + 1), panel(-.8f, i == 0 ? 1 : 0), PartPose.offsetAndRotation(i * 2.8f, 0, i == 0 ? end * .5f : 0, 0, 0, i * -.12f));
                }
                case "withered" -> {
                    half.addOrReplaceChild("rag_long", panel(0, .8f), PartPose.offset(end * 2.2f, .3f, 0));
                    half.addOrReplaceChild("rag_short", panel(0, -.9f), PartPose.offset(end * -2.3f, .8f, 0));
                    half.addOrReplaceChild("bone", spike(.8f), PartPose.offset(0, .6f, end * .8f));
                }
                default -> { }
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            if (plated) body.addOrReplaceChild(side < 0 ? "skirt_right" : "skirt_left", CubeListBuilder.create().texOffs(32, 44).mirror(side > 0).addBox(-.5f, 0, -2.5f, 1, 6, 5), BoneSpikes.hang(side, 5, 11, 0, .22f, 0));
            else for (int end = -1; end <= 1; end += 2)
                body.addOrReplaceChild("hip" + side + end, blade(side, element.equals("withered") ? end * .6f : 0, 0), BoneSpikes.hang(side, 4.9f + end * .1f, 11, end * 1.5f, .2f, end * .1f));
        }
    }

    private static void legs(PartDefinition root) {
        for (int side = -1; side <= 1; side += 2)
            part(root, side < 0 ? "right_leg" : "left_leg", CubeListBuilder.create().texOffs(0, 16).mirror(side > 0).addBox(-2, 0, -2, 4, 12, 4, new CubeDeformation(.9f)));
    }

    private static LayerDefinition light(EquipmentSlot slot, String element) {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var shell = new CubeDeformation(1);
        switch (slot) {
            case HEAD -> {
                var head = part(root, "head", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8, shell));
                head.addOrReplaceChild("hem", CubeListBuilder.create().texOffs(0, 32).addBox(-5, -1, -1, 10, 2, 2, new CubeDeformation(.15f)), PartPose.offsetAndRotation(0, -8.1f, -4.9f, .5f, 0, 0));
                head.addOrReplaceChild("fold", CubeListBuilder.create().texOffs(0, 37).addBox(-4.5f, 0, -1, 9, 8, 3), PartPose.offsetAndRotation(0, -8.6f, 4.8f, .2f, 0, 0));
            }
            case CHEST -> {
                var body = part(root, "body", CubeListBuilder.create().texOffs(16, 16).addBox(-4, 0, -2, 8, 12, 4, shell)
                    .texOffs(0, 51).addBox(-5.5f, -1.2f, -3.5f, 11, 3, 7, new CubeDeformation(.2f)));
                body.addOrReplaceChild("cape", CubeListBuilder.create().texOffs(26, 32).addBox(-5, 0, 0, 10, 18, 1), PartPose.offset(0, 1, 3));
                body.addOrReplaceChild("scarf", CubeListBuilder.create().texOffs(48, 32).addBox(-1.5f, 0, -.5f, 3, 8, 1), PartPose.offsetAndRotation(2.4f, 1, -3.7f, 0, 0, -.12f));
                body.addOrReplaceChild("pouch", CubeListBuilder.create().texOffs(48, 42).addBox(-1.5f, 0, -1, 3, 3, 2), PartPose.offsetAndRotation(-3, 9.5f, -3.8f, 0, 0, .08f));
                for (int side = -1; side <= 1; side += 2)
                    part(root, side < 0 ? "right_arm" : "left_arm", CubeListBuilder.create().texOffs(40, 16).mirror(side > 0).addBox(side < 0 ? -3 : -1, -2, -2, 4, 12, 4, new CubeDeformation(.6f)));
                for (int side = -1; side <= 1; side += 2) {
                    var arm = root.getChild(side < 0 ? "right_arm" : "left_arm");
                    // Fire and earth cover the sword arm only; air wears no cap, just feathers.
                    if (side < 0 && !element.equals("tempest") || List.of("light", "glacial", "withered").contains(element)) {
                        var cap = CubeListBuilder.create().texOffs(40, 52).mirror(side > 0).addBox(-3, -1, -3, 6, 3, 6);
                        if (element.equals("light")) cap.texOffs(40, 52).mirror(side > 0).addBox(-3, 1.2f, -3, 6, 3, 6, new CubeDeformation(.6f, 0, .6f));
                        arm.addOrReplaceChild("scale", cap, PartPose.offsetAndRotation(side * 1.6f, -2.4f, 0, 0, 0, side * .25f));
                    }
                    if (element.equals("earth") || element.equals("tempest"))
                        for (int i = -1; i <= 1; i++)
                            arm.addOrReplaceChild("leaf" + (i + 1), blade(side, i == 0 ? 0 : -.6f, 0), BoneSpikes.hang(side, 3.1f + i * .15f, -2.6f, i * 2.2f, .42f, i * .2f));
                    if (element.equals("withered"))
                        for (int i = -1; i <= 1; i++)
                            arm.addOrReplaceChild("bone" + (i + 1), spike(i == 0 ? .6f : 0), BoneSpikes.hang(side, 2.8f, -2.8f, i * 2, 2.5f, i * .3f));
                }
            }
            default -> legs(root);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    private void follow(String name, ModelPart part) {
        if (root().hasChild(name)) root().getChild(name).loadPose(part.storePose());
    }

    @SuppressWarnings("unchecked")
    @Override public void setupAnim(HumanoidRenderState state) {
        var worn = (HumanoidModel<HumanoidRenderState>) stand.get();
        if (worn == null) return;
        worn.setupAnim(state);
        follow("head", worn.head);
        follow("body", worn.body);
        follow("right_arm", worn.rightArm);
        follow("left_arm", worn.leftArm);
        follow("right_leg", worn.rightLeg);
        follow("left_leg", worn.leftLeg);
        if (!root().hasChild("body")) return;
        // Hanging pieces give way to the legs, so walking or sitting never pushes a leg through them.
        var body = root().getChild("body");
        float ahead = Math.min(worn.rightLeg.xRot, worn.leftLeg.xRot) - worn.body.xRot, behind = Math.max(worn.rightLeg.xRot, worn.leftLeg.xRot) - worn.body.xRot;
        if (body.hasChild("skirt_front")) {
            body.getChild("skirt_front").xRot = Math.min(-.22f, ahead * .85f);
            body.getChild("skirt_back").xRot = Math.max(.22f, behind * .85f);
        }
        if (body.hasChild("cape")) {
            float speed = Math.min(1, state.walkAnimationSpeed);
            body.getChild("cape").xRot = Math.max(.1f + speed * .45f + Mth.sin(state.ageInTicks * .09f) * .03f, state.isPassenger ? .1f : behind * .85f);
        }
    }
}
