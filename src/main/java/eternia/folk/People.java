package eternia.folk;

import eternia.playtest.TestMenu;
import eternia.text.Emphasis;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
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
        Civic.register(bus);
        Crown.register();
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(CITIZEN.get(), Citizen.attributes().build()));
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToClient(TalkSync.TYPE, TalkSync.CODEC, (m, c) -> eternia.folk.client.TalkScreen.receive(m));
            r.playToClient(HouseSync.TYPE, HouseSync.CODEC, (m, c) -> eternia.folk.client.HouseScreen.receive(m));
            r.playToClient(CrownSync.TYPE, CrownSync.CODEC, (m, c) -> eternia.folk.client.CrownScreen.receive(m));
            r.playToClient(CrownSync.Head.TYPE, CrownSync.Head.CODEC, (m, c) -> eternia.folk.client.CrownLook.receive(m.ruler()));
            r.playToServer(CrownSync.Vote.TYPE, CrownSync.Vote.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) CrownSync.vote(p, m.id()); });
            r.playToServer(HouseSync.Ask.TYPE, HouseSync.Ask.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) Civic.send(p, m.house(), true); });
            r.playToServer(TalkSync.Pick.TYPE, TalkSync.Pick.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) Talk.pick(p, m.entity(), m.option()); });
        });
        TestMenu.add("World", "Meet the people", "One of every trade, in a row in front of you.", "people admin crowd", TestMenu.CLOSE);
        TestMenu.add("World", "Meet the court", "The King, the Great Houses and everyone else with a story, in front of you.", "people admin cast", TestMenu.CLOSE);
        TestMenu.add("World", "Send them away", "Only the rows from the buttons above.", "people admin clear");
        TestMenu.add("World", "Make them my friends", "Everyone within 8 blocks becomes a dear friend.", "people admin friends");
        var game = NeoForge.EVENT_BUS;
        game.addListener(People::commands);
        game.addListener(EventPriority.LOW, People::villager);   // after Folk, which refuses murderers and takes emeralds
        game.addListener((AttackEntityEvent e) -> { if (e.getTarget() instanceof Citizen c && e.getEntity() instanceof ServerPlayer p) c.slapped(p); });
        game.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 8 == 0) Talk.trail(p); });
        game.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) Talk.forget(p); });
        game.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) Talk.forget(p); });
    }

    /** The next one in rows of ten in front of a player. */
    private static void row(ServerPlayer p, int i, String as, String role) {
        var l = p.level(); var ahead = p.getDirection();
        var at = p.blockPosition().relative(ahead, 4 + i / 10 * 2).relative(ahead.getClockWise(), i % 10 * 2 - 9);
        var free = Citizen.clear(l, at);
        PeopleTest.stand(l, as, role, free == null ? at : free, ahead.getOpposite().toYRot());
    }

    /** For operators: /people admin crowd, cast, clear, friends, and roll, which says who is missing in the city. */
    private static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("people").then(Commands.literal("admin").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("crowd").executes(c -> {
                int i = 0;
                for (String role : Lines.at("roles").keySet()) row(c.getSource().getPlayerOrException(), i++, "stand_" + role, role);
                return i;
            }))
            .then(Commands.literal("cast").executes(c -> {
                int i = 0;
                for (var x : Cast.PEOPLE.values()) row(c.getSource().getPlayerOrException(), i++, x.slot(), x.role());
                return i;
            }))
            .then(Commands.literal("heads").executes(c -> {   // the King and the eight Heads side by side, for a picture
                int i = 0;
                for (var x : Cast.PEOPLE.values()) if (x.role().equals("monarch") || x.role().equals("househead")) row(c.getSource().getPlayerOrException(), i++, x.slot(), x.role());
                return i;
            }))
            .then(Commands.literal("roll").executes(c -> { String roll = eternia.city.Citizens.roll(c.getSource().getServer().overworld()); c.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(roll), false); return 1; }))
            .then(Commands.literal("clear").executes(c -> { var all = new java.util.ArrayList<net.minecraft.world.entity.Entity>(); for (var x : c.getSource().getLevel().getAllEntities()) if (x.entityTags().contains("eternia_test_people")) all.add(x); all.forEach(net.minecraft.world.entity.Entity::discard); return all.size(); }))
            .then(Commands.literal("friends").executes(c -> {
                var p = c.getSource().getPlayerOrException();
                var all = p.level().getEntitiesOfClass(AbstractVillager.class, p.getBoundingBox().inflate(8));
                for (var v : all) { String key = Persona.of(v).key(); Bonds.told(p, key, Math.max(0, Bonds.add(p, key, Bonds.MOST))); }
                p.sendSystemMessage(Emphasis.CHAT.of("**" + all.size() + "** people nearby are your dear friends now."));
                return all.size();
            }))));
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
