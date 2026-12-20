package eternia.power;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Eternia's combat attributes, given to every living entity. Replaces Tensura and ManasCore attributes
 * (crosswalk #12: magicule pool → Mana, aura → Stamina, spiritual health → Spirit). PROVISIONAL defaults.
 */
public final class Stats {
    private Stats() {}
    public static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(Registries.ATTRIBUTE, "eternia");

    private static DeferredHolder<Attribute, Attribute> stat(String name, double base, double max) {
        return ATTRIBUTES.register(name, () -> new RangedAttribute("attribute.eternia." + name, base, 0, max).setSyncable(true));
    }

    /** Mana: fuel for Magika spells and circuits. */
    public static final DeferredHolder<Attribute, Attribute> MAX_MANA = stat("max_mana", 100, 1e12);
    /** Stamina: fuel for martial arts and Force techniques. */
    public static final DeferredHolder<Attribute, Attribute> MAX_STAMINA = stat("max_stamina", 100, 1e12);
    /** Spirit: how much harm the soul itself can take before it breaks. */
    public static final DeferredHolder<Attribute, Attribute> MAX_SPIRIT = stat("max_spirit", 100, 1e12);
    /** Percent chance to land a hit the target would otherwise dodge. */
    public static final DeferredHolder<Attribute, Attribute> ACCURACY = stat("accuracy", 0, 100);
    /** Percent chance to dodge an incoming dodgeable hit. */
    public static final DeferredHolder<Attribute, Attribute> DODGE = stat("dodge", 0, 100);
    /** Percent chance of a critical hit. */
    public static final DeferredHolder<Attribute, Attribute> CRIT_CHANCE = stat("crit_chance", 0, 100);
    /** Extra damage of a critical hit, as a multiplier. */
    public static final DeferredHolder<Attribute, Attribute> CRIT_DAMAGE = stat("crit_damage", 1.5, 100);
}
