package eternia.dragonkind;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;

/** Keeps registry identities and attributes; only the worn texture is redirected. */
class DragonArmor extends ArmorItem {
    final String armorDesign;
    DragonArmor(Holder<ArmorMaterial> material, Type slot, Properties properties, String design) {
        super(material, slot, properties);
        armorDesign = design;
    }
    @Override public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot,
            ArmorMaterial.Layer layer, boolean innerModel) {
        return ResourceLocation.fromNamespaceAndPath(Dragonkind.ID,
            "textures/models/armor/" + armorDesign + "_layer_" + (innerModel ? 2 : 1) + ".png");
    }
}
