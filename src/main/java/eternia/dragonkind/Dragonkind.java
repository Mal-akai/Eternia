package eternia.dragonkind;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

@Mod(Dragonkind.ID)
public final class Dragonkind {
    public static final String ID = "eternia_dragonkind";
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    public static final DeferredHolder<EntityType<?>, EntityType<InfernoDragon>> INFERNO = ENTITIES.register("inferno_dragon", () ->
        EntityType.Builder.of(InfernoDragon::new, MobCategory.MONSTER).sized(3.8F, 3.0F).clientTrackingRange(12).updateInterval(2).build(ID + ":inferno_dragon"));
    public Dragonkind(IEventBus bus) {
        ENTITIES.register(bus);
        Ecology.register(bus);
        for(String species:Profiles.LEGACY) Arsenal.register(species);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Arsenal::strike);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Arsenal::awaken);
        Engine.register(bus);
        bus.addListener(WingFlap::register);
        bus.addListener(this::common);
        bus.addListener(this::attributes);
    }
    private void common(net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            io.github.manasmods.tensura.event.TensuraEntityEvents.SPIRITUAL_HURT_EVENT.register((victim,attacker,raw,pierce,damage,source) -> {
                if(victim instanceof InfernoDragon dragon && damage.isPresent() && damage.get()>0)
                    damage.set(dragon.limitSoulDamage(damage.get()));
                if(victim instanceof net.minecraft.server.level.ServerPlayer player&&damage.isPresent()&&damage.get()>0&&WingAbilities.wrapped(player))
                    damage.set(damage.get()*WingBalance.taken(DragonWings.affinity(player)));
                return dev.architectury.event.EventResult.pass();
            });
        });
    }
    private void attributes(EntityAttributeCreationEvent event) { event.put(INFERNO.get(), InfernoDragon.attributes().build()); }
}
