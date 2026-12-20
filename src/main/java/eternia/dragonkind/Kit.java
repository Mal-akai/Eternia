package eternia.dragonkind;

import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

/** 26.3 gear building blocks: armor materials and base weapon stats as data, not item subclasses. */
final class Kit {
    private Kit() {}
    static Identifier key(String path) { return Identifier.fromNamespaceAndPath(Dragonkind.ID, path); }

    /**
     * Dragon armor material. Original species- and weight-specific native equipment textures.
     * Repairs with the local dragon scale tag {@code eternia_dragonkind:dragon_repair/<id>}.
     */
    static ArmorMaterial armor(String id, int helmet, int chest, int legs, int boots, float toughness, float knockback, boolean heavy) {
        return new ArmorMaterial(37, Map.of(ArmorType.HELMET, helmet, ArmorType.CHESTPLATE, chest,
            ArmorType.LEGGINGS, legs, ArmorType.BOOTS, boots, ArmorType.BODY, chest), 25,
            SoundEvents.ARMOR_EQUIP_NETHERITE, toughness, knockback,
            TagKey.create(Registries.ITEM, key("dragon_repair/" + id)),
            net.minecraft.resources.ResourceKey.create(EquipmentAssets.ROOT_ID, key("dragon_armor/" + id)));
    }

    /** Base melee stats in the old netherite-tier style: damage includes the tier's +4 bonus. */
    static ItemAttributeModifiers melee(double damage, double speed) {
        return ItemAttributeModifiers.builder()
            .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(key("base_damage"), damage + 4, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
            .add(Attributes.ATTACK_SPEED, new AttributeModifier(key("base_speed"), speed, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
            .build();
    }

    /** Vanilla-style knockback without the 26.3 damage-source overload: strength, direction from (x, z). */
    static void knock(net.minecraft.world.entity.LivingEntity e, double strength, double x, double z) {
        strength *= 1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        if (strength <= 0 || x * x + z * z < 1e-10) return;
        var v = e.getDeltaMovement();
        var d = new net.minecraft.world.phys.Vec3(x, 0, z).normalize().scale(strength);
        e.setDeltaMovement(v.x / 2 - d.x, e.onGround() ? Math.min(0.4, v.y / 2 + strength) : v.y, v.z / 2 - d.z);
        e.needsSync = true;
    }

    /** Server-side damage that reports whether it landed (26.3's plain hurt() returns nothing). */
    static boolean hurt(net.minecraft.world.entity.Entity e, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return e.level() instanceof net.minecraft.server.level.ServerLevel w && e.hurtServer(w, source, amount);
    }

    /** A vanilla block by id; used for blocks 26.3 groups into collections (copper and its oxidised forms). */
    static net.minecraft.world.level.block.Block block(String id) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(id));
    }
    static final net.minecraft.world.level.block.Block COPPER = block("copper_block"), CUT_COPPER = block("cut_copper"), OXIDIZED_COPPER = block("oxidized_copper");
}
