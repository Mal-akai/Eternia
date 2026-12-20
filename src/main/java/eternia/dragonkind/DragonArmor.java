package eternia.dragonkind;

import java.util.function.UnaryOperator;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;

/** Dragon armor piece. 26.3 armor is an ordinary item with armor properties; the worn look comes from the material. */
class DragonArmor extends Item {
    final String armorDesign;
    final ArmorType type;
    final ArmorMaterial material;
    DragonArmor(Item.Properties p, ArmorMaterial material, ArmorType type, String design, UnaryOperator<Item.Properties> extra) {
        super(extra.apply(p.humanoidArmor(material, type)));
        this.armorDesign = design; this.type = type; this.material = material;
    }
}
