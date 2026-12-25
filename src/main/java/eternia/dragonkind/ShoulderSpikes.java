package eternia.dragonkind;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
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
 * Bone spikes that stand out of a worn chestplate's shoulders. They are drawn together with the ordinary armour model,
 * from the strip of the armour sheet that no vanilla part uses (x 56-63, y 16-25), and follow whatever pose the
 * wearer's arms are in, so they work on players, armour stands and mobs alike.
 */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class ShoulderSpikes extends Model<HumanoidRenderState> {
    private static final Map<Model<?>, ShoulderSpikes> WRAPPED = new WeakHashMap<>();

    @SubscribeEvent public static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override public Model getGenericArmorModel(ItemStack stack, EquipmentClientInfo.LayerType type, Model original) {
                return type == EquipmentClientInfo.LayerType.HUMANOID && original instanceof HumanoidModel<?> worn
                    ? WRAPPED.computeIfAbsent(worn, key -> new ShoulderSpikes(worn)) : original;
            }
        }, BuiltInRegistries.ITEM.getValue(Kit.key("inferno_chestplate")));
    }

    private final java.lang.ref.WeakReference<HumanoidModel<?>> armor;
    private final ModelPart right, left;

    private ShoulderSpikes(HumanoidModel<?> armor) { this(armor, shape().bakeRoot()); }

    private ShoulderSpikes(HumanoidModel<?> armor, ModelPart spikes) {
        super(new ModelPart(List.of(), Map.of("armor", armor.root(), "spikes", spikes)), armor.renderType());
        this.armor = new java.lang.ref.WeakReference<>(armor);
        right = spikes.getChild("right");
        left = spikes.getChild("left");
    }

    /** One long spike on top of each shoulder, with a short one before and behind it, all leaning outwards. */
    private static LayerDefinition shape() {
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
        right.loadPose(worn.rightArm.storePose());
        left.loadPose(worn.leftArm.storePose());
    }
}
