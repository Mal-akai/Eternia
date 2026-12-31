package eternia.folk;

import eternia.text.Emphasis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The people of Eternia: citizens of Veyr, and talking to them and to every villager. Rules: docs/PEOPLE.md. */
public final class People {
    private People() {}
    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities("eternia");
    public static final DeferredHolder<EntityType<?>, EntityType<Citizen>> CITIZEN =
        ENTITIES.<Citizen>registerEntityType("citizen", Citizen::new, MobCategory.MISC, b -> b.sized(.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(8));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        Bonds.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(CITIZEN.get(), Citizen.attributes().build()));
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToClient(TalkSync.TYPE, TalkSync.CODEC, (m, c) -> eternia.folk.client.TalkScreen.receive(m));
            r.playToServer(TalkSync.Pick.TYPE, TalkSync.Pick.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) Talk.pick(p, m.entity(), m.option()); });
        });
        var game = NeoForge.EVENT_BUS;
        game.addListener(EventPriority.LOW, People::villager);   // after Folk, which refuses murderers and takes emeralds
        game.addListener((AttackEntityEvent e) -> { if (e.getTarget() instanceof Citizen c && e.getEntity() instanceof ServerPlayer p) c.slapped(p); });
        game.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 8 == 0) Talk.trail(p); });
        game.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) Talk.forget(p); });
        game.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) Talk.forget(p); });
    }

    /** Sneak and right-click talks to any villager; one without a trade talks at once. */
    private static void villager(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getTarget() instanceof Villager v) || !(e.getEntity() instanceof ServerPlayer p) || e.getHand() != InteractionHand.MAIN_HAND || !v.isAlive() || v.isTrading() || p.isSpectator()) return;
        if (e.getItemStack().is(Items.NAME_TAG) || e.getItemStack().is(Items.VILLAGER_SPAWN_EGG)) return;
        boolean trades = !v.isBaby() && !v.getOffers().isEmpty();
        if (!p.isShiftKeyDown() && trades) {
            var told = p.getPersistentData().getCompoundOrEmpty(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
            if (!told.getBooleanOr("eternia_told_talk", false)) {
                told.putBoolean("eternia_told_talk", true); p.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, told);
                p.sendSystemMessage(Emphasis.CHAT.of("**Sneak and right-click** a villager to {+talk} to them: news, presents and favours for coins."));
            }
            return;
        }
        Talk.open(p, v);
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
    }
}
