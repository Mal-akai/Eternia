package eternia.mimic;

import eternia.creature.Creatures;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Mimics: creatures that hide as an ordinary chest, pot or jukebox. While hidden there is no creature at all, only the
 * real block with a mark on it (see {@link Disguise}), so nothing about it looks or behaves differently.
 * The full rules are in docs/MIMICS.md.
 */
public final class Mimics {
    private Mimics() {}

    public static final Map<Kind, DeferredHolder<EntityType<?>, EntityType<Mimic>>> TYPES = new EnumMap<>(Kind.class);

    /** Must run before Creatures registers its entity and egg lists. */
    public static void install(IEventBus bus) {
        for (Kind k : Kind.values()) {
            var type = Creatures.ENTITIES.<Mimic>registerEntityType(k.id(), (t, level) -> new Mimic(t, level, k), MobCategory.MONSTER,
                b -> b.sized(k.width, k.height).clientTrackingRange(8));
            TYPES.put(k, type);
            Creatures.EGG_ITEMS.add(Creatures.EGGS.registerItem(k.id() + "_spawn_egg", p -> new SpawnEggItem(p.spawnEgg(type.get()))));
        }
        bus.addListener((EntityAttributeCreationEvent e) -> TYPES.forEach((k, t) -> e.put(t.get(), Mimic.attributes(k).build())));
        Disguise.register();
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) MimicsClient.install(bus);
    }
}
