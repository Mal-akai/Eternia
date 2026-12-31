package eternia.forging;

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
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Original solid Mythril plates. Generated with tools/generate_mythril_3d.py.
 * Forged pieces remain their original leather-backed ItemStacks; only matching model IDs use this geometry.
 * Geometry follows vanilla animated bones, including crouching and walking. Ordinary leather, dyes, and alloys
 * still return the original model. Baby models retain the existing flat-texture fallback.
 */
@EventBusSubscriber(modid="eternia", value=Dist.CLIENT)
public final class MythrilArmor extends Model<HumanoidRenderState> {
    @SubscribeEvent public static void register(RegisterClientExtensionsEvent event) {
        register(event, Items.LEATHER_HELMET, EquipmentSlot.HEAD, "mythril_helmet");
        register(event, Items.LEATHER_CHESTPLATE, EquipmentSlot.CHEST, "mythril_chestplate");
        register(event, Items.LEATHER_LEGGINGS, EquipmentSlot.LEGS, "mythril_leggings");
        register(event, Items.LEATHER_BOOTS, EquipmentSlot.FEET, "mythril_boots");
    }
    private static void register(RegisterClientExtensionsEvent event, Item item, EquipmentSlot slot, String path) {
        String suffix=path.substring("mythril".length());
        var caches=new java.util.HashMap<String,WeakHashMap<Model<?>, MythrilArmor>>();
        event.registerItem(new IClientItemExtensions() {
            @Override public Model getGenericArmorModel(ItemStack stack, EquipmentClientInfo.LayerType type, Model original) {
                boolean correct=slot==EquipmentSlot.LEGS ? type==EquipmentClientInfo.LayerType.HUMANOID_LEGGINGS : type==EquipmentClientInfo.LayerType.HUMANOID;
                if (!correct || !(original instanceof HumanoidModel<?> worn)) return original;
                var selected=stack.get(DataComponents.ITEM_MODEL);
                if(selected==null||!selected.getNamespace().equals("eternia")||!selected.getPath().endsWith(suffix))return original;
                String metal=selected.getPath().substring(0,selected.getPath().length()-suffix.length());
                java.util.function.Function<EquipmentSlot,LayerDefinition> geometry=switch(metal){
                    case "iron"->IronArmor::shape;case "copper"->CopperArmor::shape;case "gold"->GoldArmor::shape;
                    case "mythril"->MythrilArmor::shape;case "pure_mythril"->PureMythrilArmor::shape;
                    case "star_metal"->StarMetalArmor::shape;case "adamantite"->AdamantiteArmor::shape;
                    case "aetherium"->AetheriumArmor::shape;case "nth_metal"->NthMetalArmor::shape;
                    default->null;
                };
                if(geometry==null)return original;
                return caches.computeIfAbsent(metal,key->new WeakHashMap<>()).computeIfAbsent(worn,key->new MythrilArmor(worn,geometry.apply(slot).bakeRoot()));
            }
        },item);
    }
    private final java.lang.ref.WeakReference<HumanoidModel<?>> stand;
    private MythrilArmor(HumanoidModel<?> stand,ModelPart root) {
        super(root,stand.renderType());this.stand=new java.lang.ref.WeakReference<>(stand);
    }
    private static LayerDefinition shape(EquipmentSlot slot) {
        var mesh=new MeshDefinition(); var root=mesh.getRoot();
        switch(slot) {

            case HEAD -> {
                var head=CubeListBuilder.create();
                head.texOffs(0,0).addBox(-4.29963f, -8.29963f, -4.29963f, 9, 2, 9); // coif_top
                head.texOffs(37,0).addBox(-4.29926f, -6.99926f, 3.70074f, 9, 7, 1); // coif_back
                head.texOffs(58,0).addBox(-4.69889f, -6.99889f, -3.69889f, 1, 7, 8); // coif_right
                head.texOffs(77,0).addBox(3.70148f, -6.99852f, -3.69852f, 1, 7, 8); // coif_left
                head.texOffs(96,0).addBox(-4.89815f, -8.99815f, -4.89815f, 10, 3, 10); // crown
                head.texOffs(137,0).addBox(-1.99778f, -9.99778f, -3.99778f, 4, 1, 9); // crown_ridge
                head.texOffs(164,0).addBox(-0.49741f, -10.74741f, -3.49741f, 1, 1, 7); // crest
                head.texOffs(181,0).addBox(-4.99704f, -6.79704f, -5.69704f, 10, 2, 2); // brow
                head.texOffs(206,0).addBox(-4.99667f, -6.89667f, -5.94667f, 10, 1, 1); // visor_edge
                head.texOffs(229,0).addBox(-4.6963f, -5.9963f, 4.1537f, 10, 5, 1); // back_plate
                head.texOffs(0,16).addBox(-4.49593f, -1.39593f, 3.80407f, 9, 2, 2); // nape
                head.texOffs(23,16).addBox(-4.49556f, 0.15444f, 4.10444f, 9, 1, 1); // nape_trim
                head.texOffs(44,16).addBox(-5.49519f, -5.99519f, -4.59519f, 2, 3, 9); // temple_r
                head.texOffs(67,16).addBox(-5.34482f, -3.79482f, -5.09482f, 2, 4, 4); // cheek_r
                head.texOffs(80,16).addBox(-5.34445f, -0.99445f, -5.34445f, 1, 1, 4); // jaw_trim_r
                head.texOffs(91,16).addBox(-5.79408f, -5.79408f, -3.79408f, 1, 4, 7); // side_rail_r
                head.texOffs(108,16).addBox(4.00629f, -5.99371f, -4.59371f, 2, 3, 9); // temple_l
                head.texOffs(131,16).addBox(4.00666f, -3.79334f, -5.09334f, 2, 4, 4); // cheek_l
                head.texOffs(144,16).addBox(4.35703f, -0.99297f, -5.34297f, 1, 1, 4); // jaw_trim_l
                head.texOffs(155,16).addBox(5.2074f, -5.7926f, -3.7926f, 1, 4, 7); // side_rail_l
                head.texOffs(172,16).addBox(-0.49223f, -8.74223f, -5.69223f, 1, 4, 1); // brow_mount_y
                head.texOffs(177,16).addBox(-1.49186f, -7.74186f, -5.71186f, 3, 2, 1); // brow_mount_x
                head.texOffs(186,16).addBox(-0.49149f, -8.24149f, -6.34149f, 1, 3, 1); // brow_gem
                head.texOffs(191,16).addBox(-0.99112f, -7.74112f, -6.39112f, 2, 2, 1); // brow_gem_x
                head.texOffs(198,16).addBox(-0.44075f, -7.99075f, -6.69075f, 1, 1, 1); // brow_spark
                root.addOrReplaceChild("head",head,PartPose.ZERO);
            }
            case CHEST -> {
                var body=CubeListBuilder.create();
                body.texOffs(203,16).addBox(-4.49038f, -0.24038f, -2.49038f, 9, 11, 5); // mail_torso
                body.texOffs(0,33).addBox(-4.49001f, -0.39001f, -2.99001f, 9, 2, 6); // collar
                body.texOffs(31,33).addBox(-3.78964f, -0.83964f, -3.18964f, 8, 1, 6); // collar_trim
                body.texOffs(60,33).addBox(-4.68927f, 1.01073f, -3.98927f, 5, 4, 2); // pectoral_r
                body.texOffs(75,33).addBox(-4.4389f, 0.5611f, -4.3389f, 4, 1, 2); // upper_edge_r
                body.texOffs(88,33).addBox(-3.98853f, 4.91147f, -3.68853f, 4, 2, 2); // rib_r
                body.texOffs(101,33).addBox(-3.83816f, 6.46184f, -3.88816f, 4, 1, 1); // rib_edge_r
                body.texOffs(112,33).addBox(0.06221f, 1.01221f, -3.98779f, 5, 4, 2); // pectoral_l
                body.texOffs(127,33).addBox(0.26258f, 0.56258f, -4.33742f, 4, 1, 2); // upper_edge_l
                body.texOffs(140,33).addBox(0.11295f, 4.91295f, -3.68705f, 4, 2, 2); // rib_l
                body.texOffs(153,33).addBox(0.31332f, 6.46332f, -3.88668f, 4, 1, 1); // rib_edge_l
                body.texOffs(164,33).addBox(-0.73631f, 1.01369f, -4.63631f, 2, 6, 2); // keel
                body.texOffs(173,33).addBox(-0.48594f, 1.51406f, -5.03594f, 1, 5, 1); // gem_socket_v
                body.texOffs(178,33).addBox(-1.48557f, 2.51443f, -5.08557f, 3, 3, 1); // gem_socket_h
                body.texOffs(187,33).addBox(-0.4852f, 2.0148f, -5.6852f, 1, 4, 1); // heart_gem_v
                body.texOffs(192,33).addBox(-0.98483f, 3.01517f, -5.73483f, 2, 2, 1); // heart_gem_h
                body.texOffs(199,33).addBox(-0.43446f, 2.36554f, -5.98446f, 1, 1, 1); // gem_highlight
                body.texOffs(204,33).addBox(-3.73409f, 7.01591f, -3.53409f, 8, 2, 2); // abdomen_0
                body.texOffs(225,33).addBox(-3.73372f, 7.01628f, -3.78372f, 8, 1, 1); // abdomen_trim_0
                body.texOffs(0,42).addBox(-3.53335f, 8.16665f, -3.38335f, 7, 2, 2); // abdomen_1
                body.texOffs(19,42).addBox(-3.53298f, 8.16702f, -3.63298f, 7, 1, 1); // abdomen_trim_1
                body.texOffs(36,42).addBox(-3.33261f, 9.31739f, -3.23261f, 6, 2, 2); // abdomen_2
                body.texOffs(53,42).addBox(-3.33224f, 9.31776f, -3.48224f, 6, 1, 1); // abdomen_trim_2
                body.texOffs(68,42).addBox(-4.58187f, 0.61813f, 2.16813f, 9, 6, 2); // backplate
                body.texOffs(91,42).addBox(-0.7815f, 0.8185f, 4.0185f, 2, 8, 1); // back_ridge
                body.texOffs(98,42).addBox(-3.48113f, 6.51887f, 2.26887f, 7, 2, 2); // back_lame_0
                body.texOffs(117,42).addBox(-3.48076f, 7.11924f, 3.76924f, 7, 1, 1); // back_trim_0
                body.texOffs(134,42).addBox(-3.48039f, 7.86961f, 2.26961f, 7, 2, 2); // back_lame_1
                body.texOffs(153,42).addBox(-3.48002f, 8.46998f, 3.76998f, 7, 1, 1); // back_trim_1
                body.texOffs(170,42).addBox(-3.47965f, 9.22035f, 2.27035f, 7, 2, 2); // back_lame_2
                body.texOffs(189,42).addBox(-3.47928f, 9.82072f, 3.77072f, 7, 1, 1); // back_trim_2
                root.addOrReplaceChild("body",body,PartPose.ZERO);
                var right_arm=CubeListBuilder.create();
                right_arm.texOffs(206,42).addBox(-3.32891f, -2.32891f, -2.32891f, 5, 11, 5); // mail_sleeve
                right_arm.texOffs(227,42).addBox(-4.07854f, -3.07854f, -3.72854f, 6, 4, 8); // pauldron_base
                right_arm.texOffs(0,59).addBox(-4.22817f, -3.62817f, -3.07817f, 6, 3, 7); // pauldron_mid
                right_arm.texOffs(27,59).addBox(-3.7278f, -4.3278f, -2.7278f, 5, 2, 6); // pauldron_crown
                right_arm.texOffs(50,59).addBox(-4.22743f, -3.67743f, -4.07743f, 6, 1, 1); // pauldron_edge
                right_arm.texOffs(65,59).addBox(-4.22706f, -3.67706f, 3.12294f, 6, 1, 1); // pauldron_back
                right_arm.texOffs(80,59).addBox(-5.17669f, -0.67669f, -2.97669f, 2, 2, 6); // outer_lame_0
                right_arm.texOffs(97,59).addBox(-5.32632f, -0.57632f, -2.97632f, 2, 1, 6); // outer_rim_0
                right_arm.texOffs(114,59).addBox(-4.97595f, 0.67405f, -2.72595f, 2, 2, 6); // outer_lame_1
                right_arm.texOffs(131,59).addBox(-5.12558f, 0.77442f, -2.72558f, 2, 1, 6); // outer_rim_1
                right_arm.texOffs(148,59).addBox(-4.77521f, 2.02479f, -2.47521f, 2, 2, 6); // outer_lame_2
                right_arm.texOffs(165,59).addBox(-4.92484f, 2.12516f, -2.47484f, 2, 1, 6); // outer_rim_2
                right_arm.texOffs(182,59).addBox(-3.62447f, 5.12553f, -2.87447f, 5, 4, 6); // bracer
                right_arm.texOffs(205,59).addBox(-3.7241f, 5.0259f, -3.0741f, 6, 1, 6); // bracer_rim
                right_arm.texOffs(230,59).addBox(-3.62373f, 8.62627f, -2.87373f, 5, 1, 6); // bracer_cuff
                root.addOrReplaceChild("right_arm",right_arm,PartPose.ZERO);
                var left_arm=CubeListBuilder.create();
                left_arm.texOffs(0,70).addBox(-1.32336f, -2.32336f, -2.32336f, 5, 11, 5); // mail_sleeve
                left_arm.texOffs(21,70).addBox(-1.57299f, -3.07299f, -3.72299f, 6, 4, 8); // pauldron_base
                left_arm.texOffs(50,70).addBox(-1.72262f, -3.62262f, -3.07262f, 6, 3, 7); // pauldron_mid
                left_arm.texOffs(77,70).addBox(-1.22225f, -4.32225f, -2.72225f, 5, 2, 6); // pauldron_crown
                left_arm.texOffs(100,70).addBox(-1.72188f, -3.67188f, -4.07188f, 6, 1, 1); // pauldron_edge
                left_arm.texOffs(115,70).addBox(-1.72151f, -3.67151f, 3.12849f, 6, 1, 1); // pauldron_back
                left_arm.texOffs(130,70).addBox(3.52886f, -0.67114f, -2.97114f, 2, 2, 6); // outer_lame_0
                left_arm.texOffs(147,70).addBox(3.37923f, -0.57077f, -2.97077f, 2, 1, 6); // outer_rim_0
                left_arm.texOffs(164,70).addBox(3.4296f, 0.6796f, -2.7204f, 2, 2, 6); // outer_lame_1
                left_arm.texOffs(181,70).addBox(3.27997f, 0.77997f, -2.72003f, 2, 1, 6); // outer_rim_1
                left_arm.texOffs(198,70).addBox(3.33034f, 2.03034f, -2.46966f, 2, 2, 6); // outer_lame_2
                left_arm.texOffs(215,70).addBox(3.18071f, 2.13071f, -2.46929f, 2, 1, 6); // outer_rim_2
                left_arm.texOffs(232,70).addBox(-1.61892f, 5.13108f, -2.86892f, 5, 4, 6); // bracer
                left_arm.texOffs(0,87).addBox(-1.71855f, 5.03145f, -3.06855f, 6, 1, 6); // bracer_rim
                left_arm.texOffs(25,87).addBox(-1.61818f, 8.63182f, -2.86818f, 5, 1, 6); // bracer_cuff
                root.addOrReplaceChild("left_arm",left_arm,PartPose.ZERO);
            }
            case LEGS -> {
                var body=CubeListBuilder.create();
                body.texOffs(48,87).addBox(-4.66781f, 10.43219f, -2.96781f, 9, 2, 6); // belt
                body.texOffs(79,87).addBox(-4.76744f, 10.48256f, -3.11744f, 10, 1, 6); // belt_band
                body.texOffs(112,87).addBox(-1.36707f, 10.63293f, -3.46707f, 3, 2, 1); // buckle
                body.texOffs(121,87).addBox(-0.6167f, 10.9333f, -4.0667f, 1, 1, 1); // buckle_gem
                root.addOrReplaceChild("body",body,PartPose.ZERO);
                var right_leg=CubeListBuilder.create();
                right_leg.texOffs(126,87).addBox(-2.16633f, -0.11633f, -2.16633f, 4, 9, 4); // mail_leggings
                right_leg.texOffs(143,87).addBox(-2.16596f, 0.38404f, -2.96596f, 4, 4, 1); // thigh_plate
                right_leg.texOffs(154,87).addBox(-2.21559f, 0.18441f, -3.16559f, 5, 1, 1); // thigh_trim
                right_leg.texOffs(167,87).addBox(-2.86522f, 0.38478f, -2.46522f, 1, 5, 5); // side_tasset
                right_leg.texOffs(180,87).addBox(-3.11485f, 0.53515f, -2.06485f, 1, 4, 4); // tasset_face
                right_leg.texOffs(191,87).addBox(-3.26448f, 3.93552f, -2.06448f, 1, 1, 4); // tasset_lip
                right_leg.texOffs(202,87).addBox(-1.76411f, 4.53589f, -3.21411f, 4, 2, 2); // knee
                right_leg.texOffs(215,87).addBox(-1.96374f, 1.03626f, 2.03626f, 4, 4, 1); // back_thigh
                root.addOrReplaceChild("right_leg",right_leg,PartPose.ZERO);
                var left_leg=CubeListBuilder.create();
                left_leg.texOffs(149,101).addBox(-2.15967f, -0.10967f, -2.15967f, 4, 9, 4); // mail_leggings
                left_leg.texOffs(166,101).addBox(-2.1593f, 0.3907f, -2.9593f, 4, 4, 1); // thigh_plate
                left_leg.texOffs(177,101).addBox(-2.20893f, 0.19107f, -3.15893f, 5, 1, 1); // thigh_trim
                left_leg.texOffs(190,101).addBox(1.74144f, 0.39144f, -2.45856f, 1, 5, 5); // side_tasset
                left_leg.texOffs(203,101).addBox(2.04181f, 0.54181f, -2.05819f, 1, 4, 4); // tasset_face
                left_leg.texOffs(214,101).addBox(2.19218f, 3.94218f, -2.05782f, 1, 1, 4); // tasset_lip
                left_leg.texOffs(225,101).addBox(-1.75745f, 4.54255f, -3.20745f, 4, 2, 2); // knee
                left_leg.texOffs(238,101).addBox(-1.95708f, 1.04292f, 2.04292f, 4, 4, 1); // back_thigh
                root.addOrReplaceChild("left_leg",left_leg,PartPose.ZERO);
            }
            case FEET -> {
                var right_leg=CubeListBuilder.create();
                right_leg.texOffs(226,87).addBox(-2.31337f, 6.73663f, -2.36337f, 5, 5, 5); // boot_sock
                right_leg.texOffs(0,101).addBox(-2.563f, 6.287f, -2.663f, 5, 2, 5); // cuff
                right_leg.texOffs(21,101).addBox(-2.66263f, 6.18737f, -2.81263f, 5, 1, 6); // cuff_trim
                right_leg.texOffs(44,101).addBox(-1.86226f, 7.23774f, -3.01226f, 4, 4, 2); // shin
                right_leg.texOffs(57,101).addBox(-0.51189f, 7.43811f, -3.36189f, 1, 3, 1); // shin_keel
                right_leg.texOffs(62,101).addBox(-2.36152f, 9.43848f, 1.13848f, 5, 2, 2); // heel
                right_leg.texOffs(77,101).addBox(-2.36115f, 10.18885f, -4.06115f, 5, 2, 5); // toe
                right_leg.texOffs(98,101).addBox(-2.36078f, 10.03922f, -4.16078f, 5, 1, 1); // toe_rim
                right_leg.texOffs(111,101).addBox(-2.51041f, 11.53959f, -4.11041f, 5, 1, 7); // sole
                right_leg.texOffs(136,101).addBox(-2.51004f, 11.38996f, -4.21004f, 5, 1, 1); // sole_edge
                root.addOrReplaceChild("right_leg",right_leg,PartPose.ZERO);
                var left_leg=CubeListBuilder.create();
                left_leg.texOffs(0,115).addBox(-2.30671f, 6.74329f, -2.35671f, 5, 5, 5); // boot_sock
                left_leg.texOffs(21,115).addBox(-2.55634f, 6.29366f, -2.65634f, 5, 2, 5); // cuff
                left_leg.texOffs(42,115).addBox(-2.65597f, 6.19403f, -2.80597f, 5, 1, 6); // cuff_trim
                left_leg.texOffs(65,115).addBox(-1.8556f, 7.2444f, -3.0056f, 4, 4, 2); // shin
                left_leg.texOffs(78,115).addBox(-0.50523f, 7.44477f, -3.35523f, 1, 3, 1); // shin_keel
                left_leg.texOffs(83,115).addBox(-2.35486f, 9.44514f, 1.14514f, 5, 2, 2); // heel
                left_leg.texOffs(98,115).addBox(-2.35449f, 10.19551f, -4.05449f, 5, 2, 5); // toe
                left_leg.texOffs(119,115).addBox(-2.35412f, 10.04588f, -4.15412f, 5, 1, 1); // toe_rim
                left_leg.texOffs(132,115).addBox(-2.50375f, 11.54625f, -4.10375f, 5, 1, 7); // sole
                left_leg.texOffs(157,115).addBox(-2.50338f, 11.39662f, -4.20338f, 5, 1, 1); // sole_edge
                root.addOrReplaceChild("left_leg",left_leg,PartPose.ZERO);
            }
            default -> { }
        }
        return LayerDefinition.create(mesh,256,256);
    }
    private void follow(String name,ModelPart part) {
        if(root().hasChild(name))root().getChild(name).loadPose(part.storePose());
    }
    @SuppressWarnings("unchecked")
    @Override public void setupAnim(HumanoidRenderState state) {
        var worn=(HumanoidModel<HumanoidRenderState>)stand.get();
        if(worn==null)return;
        worn.setupAnim(state);
        follow("head",worn.head);follow("body",worn.body);
        follow("right_arm",worn.rightArm);follow("left_arm",worn.leftArm);
        follow("right_leg",worn.rightLeg);follow("left_leg",worn.leftLeg);
    }
}
