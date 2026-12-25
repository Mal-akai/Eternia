package eternia.dragonkind;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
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
 * The bone that stands out of worn dragon-scale armour: spikes on a chestplate's shoulders, horns on a helmet. It is
 * drawn together with the ordinary armour model, from the strip of the armour sheet that no vanilla part uses
 * (x 56-63, y 16-25), and follows the wearer's own pose, so it works on players, armour stands and mobs alike.
 * The colours of that strip come from tools/dragon_armor_art.py.
 */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class BoneSpikes extends Model<HumanoidRenderState> {
    @SubscribeEvent public static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new Extension(false), BuiltInRegistries.ITEM.getValue(Kit.key("inferno_chestplate")));
        event.registerItem(new Extension(true), BuiltInRegistries.ITEM.getValue(Kit.key("inferno_helmet")));
    }

    private static final class Extension implements IClientItemExtensions {
        private final Map<Model<?>, BoneSpikes> wrapped = new WeakHashMap<>();
        private final boolean helmet;
        Extension(boolean helmet) { this.helmet = helmet; }
        @Override public Model getGenericArmorModel(ItemStack stack, EquipmentClientInfo.LayerType type, Model original) {
            return type == EquipmentClientInfo.LayerType.HUMANOID && original instanceof HumanoidModel<?> worn
                ? wrapped.computeIfAbsent(worn, key -> new BoneSpikes(worn, (helmet ? horns() : shoulders()).bakeRoot())) : original;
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

    /** One long spike on top of each shoulder, with a short one before and behind it, all leaning outwards. */
    private static LayerDefinition shoulders() {
        var mesh = new MeshDefinition();
        for (int side = -1; side <= 1; side += 2) {
            var arm = mesh.getRoot().addOrReplaceChild(side < 0 ? "right" : "left", CubeListBuilder.create(), PartPose.ZERO);
            arm.addOrReplaceChild("long", CubeListBuilder.create()
                .texOffs(56, 16).addBox(-1, -3, -1, 2, 4, 2)
                .texOffs(56, 22).addBox(side < 0 ? 0 : -1, -5, -.5f, 1, 3, 1), PartPose.offsetAndRotation(side * 2.6f, -3, 0, 0, 0, side * .65f));
            for (int end = -1; end <= 1; end += 2)
                arm.addOrReplaceChild(end < 0 ? "front" : "back", CubeListBuilder.create()
                    .texOffs(60, 22).addBox(-.5f, -2, -.5f, 1, 3, 1), PartPose.offsetAndRotation(side * 3, -3, end * 2.1f, end * -.3f, 0, side * .8f));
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
