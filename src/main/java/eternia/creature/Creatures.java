package eternia.creature;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Eternia's creatures, registered under the "eternia" namespace. Client rendering lives in CreaturesClient. */
public final class Creatures {
    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities("eternia");

    public static final DeferredHolder<EntityType<?>, EntityType<RigTest>> RIG_TEST =
        ENTITIES.registerEntityType("rig_test", RigTest::new, MobCategory.CREATURE, b -> b.sized(1.0f, 1.4f));

    public static final DeferredHolder<EntityType<?>, EntityType<GrayboxDragon>> GRAYBOX_DRAGON =
        ENTITIES.registerEntityType("graybox_dragon", GrayboxDragon::new, MobCategory.CREATURE, b -> b.sized(2.4f, 2.2f));

    public Creatures(IEventBus bus) {
        ENTITIES.register(bus);
        eternia.vfx.SpellFx.register(bus);
        bus.addListener(Creatures::attributes);
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) CreaturesClient.install(bus);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(RIG_TEST.get(), RigTest.attributes().build());
        event.put(GRAYBOX_DRAGON.get(), GrayboxDragon.attributes().build());
    }
}
