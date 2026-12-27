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
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * The pieces that stand out of worn dragon-scale armour: spikes, feathers, shards, bark or claws on a chestplate's shoulders, and horns, antlers, feathers, a sun halo or a crown of ice on a helmet. It is
 * drawn together with the ordinary armour model, from the strip of the armour sheet that no vanilla part uses
 * (x 56-63, y 16-25, and the corners beside the top of the helmet), and follows the wearer's own pose, so it works on players, armour stands and mobs alike.
 * Their colours come from tools/dragon_armor_art.py.
 */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class BoneSpikes extends Model<HumanoidRenderState> {
    /** Every element that has armour. Matches tools/dragon_themes.py. */
    static final List<String> ELEMENTS = Profiles.TYPES;
    static String cut(String element) {
        return switch(element) {
            case "psychic" -> "withered"; case "lightning" -> "light";
            case "water" -> "glacial"; case "thunder" -> "tempest";
            case "acid" -> "inferno"; case "poison" -> "earth";
            default -> element;
        };
    }

    @SubscribeEvent public static void register(RegisterClientExtensionsEvent event) {
        for (String element : ELEMENTS) {
            event.registerItem(new Extension(() -> shoulders(cut(element))), BuiltInRegistries.ITEM.getValue(Kit.key(element + "_chestplate")));
            event.registerItem(new Extension(helmet(cut(element))), BuiltInRegistries.ITEM.getValue(Kit.key(element + "_helmet")));
        }
    }

    private static Supplier<LayerDefinition> helmet(String element) {
        return switch (element) {
            case "light" -> BoneSpikes::halo;
            case "glacial" -> BoneSpikes::crown;
            case "earth" -> BoneSpikes::antlers;
            case "tempest" -> BoneSpikes::feathers;
            case "withered" -> BoneSpikes::fourHorns;
            default -> BoneSpikes::horns;
        };
    }

    private static final class Extension implements IClientItemExtensions {
        private final Map<Model<?>, BoneSpikes> wrapped = new WeakHashMap<>();
        private final Supplier<LayerDefinition> shape;
        Extension(Supplier<LayerDefinition> shape) { this.shape = shape; }
        @Override public Model getGenericArmorModel(ItemStack stack, EquipmentClientInfo.LayerType type, Model original) {
            return type == EquipmentClientInfo.LayerType.HUMANOID && original instanceof HumanoidModel<?> worn
                ? wrapped.computeIfAbsent(worn, key -> new BoneSpikes(worn, shape.get().bakeRoot())) : original;
        }
    }

    private final java.lang.ref.WeakReference<HumanoidModel<?>> armor;
    private final ModelPart spikes;

    private BoneSpikes(HumanoidModel<?> armor, ModelPart spikes) {
        super(new ModelPart(List.of(), Map.of("armor", armor.root(), "spikes", spikes)), armor.renderType());
        this.armor = new java.lang.ref.WeakReference<>(armor);
        this.spikes = spikes;
    }

    /** A horn on each temple: out to the side first, then bending up to a point. */
    private static LayerDefinition horns() {
        var mesh = new MeshDefinition();
        var head = mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            var root = head.addOrReplaceChild(side < 0 ? "right" : "left", CubeListBuilder.create()
                .texOffs(56, 16).addBox(-1, -3, -1, 2, 4, 2), PartPose.offsetAndRotation(side * 4.8f, -6.5f, -1, 0, 0, side * 1.15f));
            var middle = root.addOrReplaceChild("middle", CubeListBuilder.create()
                .texOffs(56, 16).addBox(-1, -3, -1, 2, 4, 2, new CubeDeformation(-.2f)), PartPose.offsetAndRotation(0, -2.8f, 0, -.15f, 0, side * -.6f));
            middle.addOrReplaceChild("tip", CubeListBuilder.create()
                .texOffs(56, 22).addBox(-.5f, -3, -.5f, 1, 3, 1), PartPose.offsetAndRotation(0, -2.5f, 0, -.1f, 0, side * -.4f));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** A sun behind the head: most of a ring, open at the neck, with a ray on every other piece. */
    private static LayerDefinition halo() {
        var mesh = new MeshDefinition();
        var head = mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        for (int i = -4; i <= 4; i++) {
            float turn = (float) Math.toRadians(i * 30);
            var piece = CubeListBuilder.create().texOffs(56, 18).addBox(-1.5f, -7.6f, -.5f, 3, 1, 1, new CubeDeformation(.35f, .1f, 0));
            if (i % 2 == 0) piece.texOffs(56, 22).addBox(-.5f, -10.6f, -.5f, 1, 3, 1);
            head.addOrReplaceChild("piece" + (i + 4), piece, PartPose.offsetAndRotation(0, -5.5f, 5.8f, 0, 0, turn));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** Seven ice shards round the front and sides of the head, tallest over the brow. */
    private static LayerDefinition crown() {
        var mesh = new MeshDefinition();
        var head = mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        for (int i = -3; i <= 3; i++) {
            float round = (float) Math.toRadians(i * 38), grow = i == 0 ? .3f : Math.abs(i) == 2 ? 0 : -.35f;
            var turn = head.addOrReplaceChild("turn" + (i + 3), CubeListBuilder.create(), PartPose.offsetAndRotation(0, -7.4f, 0, 0, round, 0));
            turn.addOrReplaceChild("shard", CubeListBuilder.create()
                .texOffs(56, 16).addBox(-1, -3, -1, 2, 4, 2, new CubeDeformation(grow - .1f))
                .texOffs(56, 22).addBox(-.5f, -5.6f - grow, -.5f, 1, 3, 1, new CubeDeformation(grow * .5f)), PartPose.offsetAndRotation(0, 0, -5.1f, .3f, 0, 0));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static CubeListBuilder thick(float grow) { return CubeListBuilder.create().texOffs(56, 16).addBox(-1, -3, -1, 2, 4, 2, new CubeDeformation(grow)); }
    private static CubeListBuilder thin() { return CubeListBuilder.create().texOffs(56, 22).addBox(-.5f, -3, -.5f, 1, 3, 1); }

    /** A stag's antlers: a bent beam on each side with one tine forward and two outward. */
    private static LayerDefinition antlers() {
        var mesh = new MeshDefinition();
        var head = mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            var beam = head.addOrReplaceChild(side < 0 ? "right" : "left", thick(-.1f), PartPose.offsetAndRotation(side * 3.6f, -8.6f, -1, -.2f, 0, side * .95f));
            beam.addOrReplaceChild("brow", thin(), PartPose.offsetAndRotation(0, -1, -.8f, 1.1f, 0, 0));
            var middle = beam.addOrReplaceChild("middle", thick(-.3f), PartPose.offsetAndRotation(0, -2.9f, 0, 0, 0, side * -.75f));
            middle.addOrReplaceChild("low", thin(), PartPose.offsetAndRotation(side * .4f, -.6f, 0, .1f, 0, side * 1.05f));
            var top = middle.addOrReplaceChild("top", thin(), PartPose.offsetAndRotation(0, -2.5f, 0, -.1f, 0, side * -.35f));
            top.addOrReplaceChild("high", thin(), PartPose.offsetAndRotation(0, -.4f, 0, 0, 0, side * .95f));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** Three feathers on each temple, swept back and fanned upwards. */
    private static LayerDefinition feathers() {
        var mesh = new MeshDefinition();
        var head = mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2)
            for (int i = 0; i < 3; i++)
                head.addOrReplaceChild((side < 0 ? "right" : "left") + i, CubeListBuilder.create()
                    .texOffs(56, 16).addBox(-1, -3, -1, 2, 4, 2, new CubeDeformation(-.65f, .3f + i * .4f, .1f))
                    .texOffs(56, 22).addBox(-.5f, -6 - i * .8f, -.5f, 1, 3, 1, new CubeDeformation(-.2f, .2f, .2f)),
                    PartPose.offsetAndRotation(side * 5.3f, -5 - i * 1.1f, -2 + i * .5f, -1.65f + i * .42f, 0, side * .3f));
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** Two long horns swept back over the head and two short ones curving forward from the jaw. */
    private static LayerDefinition fourHorns() {
        var mesh = new MeshDefinition();
        var head = mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            String name = side < 0 ? "right" : "left";
            var high = head.addOrReplaceChild(name, thick(.1f), PartPose.offsetAndRotation(side * 3.2f, -8.6f, -2.5f, -.35f, 0, side * .5f));
            var bend = high.addOrReplaceChild("bend", thick(-.15f), PartPose.offsetAndRotation(0, -2.9f, 0, -.55f, 0, 0));
            bend.addOrReplaceChild("tip", thin(), PartPose.offsetAndRotation(0, -2.7f, 0, .45f, 0, side * -.15f));
            var low = head.addOrReplaceChild(name + "_jaw", thick(-.3f), PartPose.offsetAndRotation(side * 5, -2.6f, 0, 0, 0, side * 1.9f));
            low.addOrReplaceChild("tip", thin(), PartPose.offsetAndRotation(0, -2.4f, 0, 1.1f, 0, side * -.3f));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** A feather or leaf hanging from its root and facing outwards, from the corner of the sheet beside the top of the helmet. */
    private static CubeListBuilder plate(int side, float longer) {
        return CubeListBuilder.create().texOffs(24, 0).mirror(side > 0).addBox(-.5f, 0, -1.5f, 1, 5, 3, new CubeDeformation(-.1f, longer, .2f));
    }

    /** Where a hanging piece sits on a shoulder. It turns outwards by `lift`: 0 hangs down, half a turn stands up. `back` sweeps it backwards. */
    static PartPose hang(int side, float x, float y, float z, float lift, float back) {
        return PartPose.offsetAndRotation(side * x, y, z, back, 0, side * -lift);
    }

    /** What stands on the shoulders of a chestplate; it follows the arms. */
    private static LayerDefinition shoulders(String element) {
        var mesh = new MeshDefinition();
        for (int side = -1; side <= 1; side += 2) {
            var arm = mesh.getRoot().addOrReplaceChild(side < 0 ? "right" : "left", CubeListBuilder.create(), PartPose.ZERO);
            switch (element) {
                case "light" -> {    // a small wing, swept up and back
                    for (int i = 0; i < 3; i++)
                        arm.addOrReplaceChild("feather" + i, plate(side, 1.2f - i * .5f), hang(side, 2.6f + i * .4f, -3.2f + i * .6f, .6f - i * .4f, 2.6f - i * .5f, .4f));
                }
                case "glacial" -> {    // a cluster of shards
                    float[][] shards = {{2.4f, -2.6f, .6f, .35f, .1f, .3f}, {3.4f, -2.2f, -1.7f, .7f, -.25f, -.2f}, {3.6f, -2, 2.2f, .75f, -.3f, -.4f}, {.6f, -2.8f, -1.2f, .05f, -.35f, -.3f}};
                    for (int i = 0; i < shards.length; i++) {
                        var at = shards[i];
                        arm.addOrReplaceChild("shard" + i, CubeListBuilder.create()
                            .texOffs(0, 0).addBox(-1, -4, -1, 2, 5, 2, new CubeDeformation(at[4], at[5], at[4]))
                            .texOffs(56, 22).addBox(-.5f, -6 - at[5] * 2, -.5f, 1, 3, 1), PartPose.offsetAndRotation(side * at[0], at[1], at[2], at[2] * -.12f, 0, side * at[3]));
                    }
                }
                case "earth" -> {    // two rounds of bark with leaves growing from under them
                    arm.addOrReplaceChild("bark", CubeListBuilder.create()
                        .texOffs(40, 16).mirror(side > 0).addBox(-2, -1.5f, -2, 4, 3, 4, new CubeDeformation(1.7f, .3f, 1.6f))
                        .texOffs(40, 16).mirror(side > 0).addBox(-2, -3.6f, -2, 4, 3, 4, new CubeDeformation(.8f, -.3f, .8f)), PartPose.offsetAndRotation(side * 1.5f, -2.2f, 0, 0, 0, side * .18f));
                    for (int i = -1; i <= 1; i++)
                        arm.addOrReplaceChild("leaf" + (i + 1), plate(side, i == 0 ? 0 : -.5f), hang(side, 4.2f + i * .15f, -1.4f, i * 2.3f, .5f, i * .3f));
                    arm.addOrReplaceChild("twig", thin(), PartPose.offsetAndRotation(side * 2, -5, 1, -.3f, 0, side * .5f));
                }
                case "tempest" -> {    // two rows of feathers folded over the arm
                    for (int i = -1; i <= 1; i++) {
                        arm.addOrReplaceChild("low" + (i + 1), plate(side, .5f), hang(side, 4 + i * .15f, -1.2f, i * 2.3f, .28f, i * .16f));
                        arm.addOrReplaceChild("high" + (i + 1), plate(side, 0), hang(side, 2.6f + i * .15f, -3.6f + i * .15f, i * 2, .85f, i * .22f));
                    }
                }
                case "withered" -> {    // two claws hooked in over the shoulder
                    for (int end = -1; end <= 1; end += 2) {
                        var root = arm.addOrReplaceChild(end < 0 ? "front" : "back", thick(end < 0 ? .1f : -.1f), PartPose.offsetAndRotation(side * 3.6f, -2, end * 1.7f, end * -.25f, 0, side * 1.1f));
                        var bend = root.addOrReplaceChild("bend", thick(-.2f), PartPose.offsetAndRotation(0, -2.8f, 0, 0, 0, side * -.75f));
                        bend.addOrReplaceChild("tip", thin(), PartPose.offsetAndRotation(0, -2.6f, 0, 0, 0, side * -.8f));
                    }
                }
                default -> {    // one long spike with a short one before and behind it, all leaning outwards
                    arm.addOrReplaceChild("long", CubeListBuilder.create()
                        .texOffs(56, 16).addBox(-1, -3, -1, 2, 4, 2)
                        .texOffs(56, 22).addBox(side < 0 ? 0 : -1, -5, -.5f, 1, 3, 1), PartPose.offsetAndRotation(side * 2.6f, -3, 0, 0, 0, side * .65f));
                    for (int end = -1; end <= 1; end += 2)
                        arm.addOrReplaceChild(end < 0 ? "front" : "back", CubeListBuilder.create()
                            .texOffs(60, 22).addBox(-.5f, -2, -.5f, 1, 3, 1), PartPose.offsetAndRotation(side * 3, -3, end * 2.1f, end * -.3f, 0, side * .8f));
                }
            }
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @SuppressWarnings("unchecked")
    @Override public void setupAnim(HumanoidRenderState state) {
        var worn = (HumanoidModel<HumanoidRenderState>) armor.get();
        if (worn == null) return;
        worn.setupAnim(state);
        if (spikes.hasChild("head")) spikes.getChild("head").loadPose(worn.head.storePose());
        else {
            spikes.getChild("right").loadPose(worn.rightArm.storePose());
            spikes.getChild("left").loadPose(worn.leftArm.storePose());
        }
    }
}
