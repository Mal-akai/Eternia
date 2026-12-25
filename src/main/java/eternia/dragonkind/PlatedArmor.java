package eternia.dragonkind;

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
 * Dragon armour built from separate moving pieces. Heavy: hanging shoulder guards, a plated skirt, and a crested helmet
 * with a brim and a flared neck guard. Light: a cloth hood and scarf, one scaled shoulder and a torn cape. It replaces the ordinary armour boxes, because its sheet is 64x64: the top half keeps
 * the vanilla layout and the bottom half holds the loose pieces. The layout is shared with tools/dragon_heavy_armor_art.py and
 * tools/dragon_light_armor_art.py: change them together. Poses are copied from the armour model it stands in for.
 */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class PlatedArmor extends Model<HumanoidRenderState> {
    @SubscribeEvent public static void register(RegisterClientExtensionsEvent event) {
        for (var piece : Map.of("helmet", EquipmentSlot.HEAD, "chestplate", EquipmentSlot.CHEST, "boots", EquipmentSlot.FEET).entrySet()) {
            var slot = piece.getValue();
            for (String element : BoneSpikes.ELEMENTS) {
                register(event, element + "_heavy_" + piece.getKey(), () -> heavy(slot, element));
                register(event, element + "_light_" + piece.getKey(), () -> light(slot));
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
                for (int end = -1; end <= 1; end += 2)
                    body.addOrReplaceChild(end < 0 ? "skirt_front" : "skirt_back", CubeListBuilder.create().texOffs(14, 44).addBox(-4, 0, -.5f, 8, 6, 1),
                        PartPose.offsetAndRotation(0, 11, end * 3, end * .22f, 0, 0));
                for (int side = -1; side <= 1; side += 2) {
                    body.addOrReplaceChild(side < 0 ? "skirt_right" : "skirt_left", CubeListBuilder.create().texOffs(32, 44).mirror(side > 0).addBox(-.5f, 0, -2.5f, 1, 6, 5),
                        PartPose.offsetAndRotation(side * 5, 11, 0, 0, 0, side * -.22f));
                    var arm = part(root, side < 0 ? "right_arm" : "left_arm", CubeListBuilder.create().texOffs(40, 16).mirror(side > 0).addBox(side < 0 ? -3 : -1, -2, -2, 4, 12, 4, shell));
                    arm.addOrReplaceChild("guard", CubeListBuilder.create().texOffs(0, 44).mirror(side > 0).addBox(-.5f, 0, -3, 1, 8, 6),
                        PartPose.offsetAndRotation(side * 4, -3.6f, 0, 0, 0, side * -.3f));
                }
            }
            default -> legs(root);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void legs(PartDefinition root) {
        for (int side = -1; side <= 1; side += 2)
            part(root, side < 0 ? "right_leg" : "left_leg", CubeListBuilder.create().texOffs(0, 16).mirror(side > 0).addBox(-2, 0, -2, 4, 12, 4, new CubeDeformation(.9f)));
    }

    private static LayerDefinition light(EquipmentSlot slot) {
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
                root.getChild("right_arm").addOrReplaceChild("scale", CubeListBuilder.create().texOffs(40, 52).addBox(-3, -1, -3, 6, 3, 6), PartPose.offsetAndRotation(-1.6f, -2.4f, 0, 0, 0, -.25f));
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
