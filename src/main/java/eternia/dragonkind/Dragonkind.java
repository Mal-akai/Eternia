package eternia.dragonkind;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

/** Dragonkind module, started by Eternia's main class (one mod, one JAR). Keeps its own registry namespace. */
public final class Dragonkind {
    public static final String ID = "eternia_dragonkind";
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    public static final DeferredHolder<EntityType<?>, EntityType<InfernoDragon>> INFERNO = ENTITIES.register("inferno_dragon", () ->
        EntityType.Builder.of(InfernoDragon::new, MobCategory.MONSTER).sized(3.8F, 3.0F).clientTrackingRange(12).updateInterval(2).build(net.minecraft.resources.ResourceKey.create(Registries.ENTITY_TYPE, net.minecraft.resources.Identifier.fromNamespaceAndPath(ID, "inferno_dragon"))));
    public Dragonkind(IEventBus bus) {
        ENTITIES.register(bus);
        Ecology.register(bus);
        for(String species:Profiles.LEGACY) Arsenal.register(species);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Arsenal::strike);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Arsenal::awaken);
        Engine.register(bus);
        Lair.register();
        bus.addListener(WingFlap::register);
        bus.addListener(this::common);
        bus.addListener(this::attributes);
    }
    private void common(net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((eternia.power.SpiritDamageEvent e) -> {
                if(e.victim() instanceof InfernoDragon dragon && e.amount()>0)
                    e.setAmount(dragon.limitSoulDamage((float)e.amount()));
                if(e.victim() instanceof net.minecraft.server.level.ServerPlayer player&&e.amount()>0&&WingAbilities.wrapped(player))
                    e.setAmount(e.amount()*WingBalance.taken(DragonWings.affinity(player)));
            });
        });
    }
    private void attributes(EntityAttributeCreationEvent event) { event.put(INFERNO.get(), InfernoDragon.attributes().build()); }
}
