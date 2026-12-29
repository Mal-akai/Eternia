package eternia.science;

import eternia.artisans.Ambient;
import eternia.text.Emphasis;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Eternia's technology: Mana as a force of nature, the research tree, and what it lets players build. Rules: docs/SCIENCE.md. */
public final class Science {
    private Science() {}
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("eternia");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("eternia");
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "eternia");
    static final DeferredBlock<Block> DESK = BLOCKS.registerBlock("research_desk", Block::new,
        () -> BlockBehaviour.Properties.of().strength(2.5f).sound(SoundType.WOOD).noOcclusion());
    static final DeferredBlock<BarMagnet> MAGNET = BLOCKS.registerBlock("bar_magnet", BarMagnet::new,
        () -> BlockBehaviour.Properties.of().strength(3f, 6f).sound(SoundType.METAL).noOcclusion());
    static final DeferredItem<BlockItem> DESK_ITEM = ITEMS.registerSimpleBlockItem(DESK), MAGNET_ITEM = ITEMS.registerSimpleBlockItem(MAGNET);
    private static BlockBehaviour.Properties wood() { return BlockBehaviour.Properties.of().strength(2f).sound(SoundType.WOOD).noOcclusion(); }
    private static BlockBehaviour.Properties metal() { return BlockBehaviour.Properties.of().strength(3f, 6f).sound(SoundType.METAL).noOcclusion(); }
    static final DeferredBlock<Machines.Shaft> SHAFT = BLOCKS.registerBlock("drive_shaft", Machines.Shaft::new, Science::metal);
    static final DeferredBlock<Block> GEARBOX = BLOCKS.registerBlock("gearbox", Block::new, Science::wood);
    static final DeferredBlock<Machines.Wheel> WIND = BLOCKS.registerBlock("wind_wheel", p -> new Machines.Wheel(p, false), Science::wood);
    static final DeferredBlock<Machines.Wheel> WATER = BLOCKS.registerBlock("water_wheel", p -> new Machines.Wheel(p, true), Science::wood);
    static final DeferredBlock<Machines.Boiler> BOILER = BLOCKS.registerBlock("steam_boiler", Machines.Boiler::new, Science::metal);
    static final DeferredBlock<Machines.Pump> PUMP = BLOCKS.registerBlock("mana_pump", Machines.Pump::new, Science::metal);
    static final DeferredBlock<Machines.Lathe> LATHE = BLOCKS.registerBlock("lathe", Machines.Lathe::new, Science::metal);
    static final DeferredBlock<Block> WARD = BLOCKS.registerBlock("iron_ward", Block::new,
        () -> BlockBehaviour.Properties.of().strength(5f, 9f).sound(SoundType.METAL));
    static final DeferredBlock<Machines.Hoist> HOIST = BLOCKS.registerBlock("hoist", Machines.Hoist::new, Science::metal);
    static final DeferredBlock<Machines.Cannon> CANNON = BLOCKS.registerBlock("cannon", Machines.Cannon::new, Science::metal);
    static final DeferredBlock<net.minecraft.world.level.block.RailBlock> RAIL = BLOCKS.registerBlock("fast_rail", net.minecraft.world.level.block.RailBlock::new,
        () -> BlockBehaviour.Properties.of().noCollision().strength(.7f).sound(SoundType.METAL));
    static final DeferredItem<Item> BOLT = ITEMS.registerSimpleItem("iron_bolt"), IRON_SHOT = ITEMS.registerSimpleItem("iron_shot"), COPPER_SHOT = ITEMS.registerSimpleItem("copper_shot"),
        BALL = ITEMS.registerSimpleItem("cannonball", () -> new Item.Properties().stacksTo(16));
    static final DeferredItem<Guns.Repeater> REPEATER = ITEMS.registerItem("repeating_crossbow", p -> new Guns.Repeater(p.durability(500)));
    static final DeferredItem<Guns.Rifle> RIFLE = ITEMS.registerItem("rifle", p -> new Guns.Rifle(p.durability(400)));
    static final DeferredItem<Airship.Kit> AIRSHIP_ITEM = ITEMS.registerItem("airship", p -> new Airship.Kit(p.stacksTo(1)));
    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities("eternia");
    static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<Airship>> AIRSHIP =
        ENTITIES.<Airship>registerEntityType("airship", Airship::new, net.minecraft.world.entity.MobCategory.MISC, b -> b.sized(2.6f, 1.1f).clientTrackingRange(12).updateInterval(2));
    private static final java.util.List<DeferredItem<BlockItem>> MACHINES = java.util.stream.Stream.of(SHAFT, GEARBOX, WIND, WATER, BOILER, PUMP, LATHE, WARD, HOIST, RAIL, CANNON).map(ITEMS::registerSimpleBlockItem).toList();
    static final DeferredItem<Item> PARTS = ITEMS.registerSimpleItem("machine_parts");
    static final DeferredItem<Item> LENS = ITEMS.registerSimpleItem("scholars_lens", () -> new Item.Properties().stacksTo(1));
    static final DeferredItem<Item> GAUGE = ITEMS.registerSimpleItem("mana_gauge", () -> new Item.Properties().stacksTo(1));

    public static void register(IEventBus bus) {
        TABS.register("science", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.eternia.science"))
            .icon(() -> new ItemStack(GAUGE.get())).displayItems((params, out) -> {
                out.accept(DESK_ITEM.get()); out.accept(PARTS.get()); out.accept(MAGNET_ITEM.get()); MACHINES.forEach(m -> out.accept(m.get())); out.accept(LENS.get()); out.accept(GAUGE.get());
                for (var i : java.util.List.of(REPEATER, BOLT, RIFLE, IRON_SHOT, COPPER_SHOT, BALL, AIRSHIP_ITEM)) out.accept(i.get());
            }).build());
        BLOCKS.register(bus); ITEMS.register(bus); TABS.register(bus); ENTITIES.register(bus);
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) ScienceClient.install(bus);
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToClient(ScienceSync.TYPE, ScienceSync.CODEC, (m, c) -> eternia.codex.SciencePanel.receive(m));
            r.playToServer(ScienceSync.Ask.TYPE, ScienceSync.Ask.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) Research.ask(p, m); });
        });
        var game = NeoForge.EVENT_BUS;
        game.addListener(Research::tick);
        game.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && !eternia.dev.Mock.is(p)) Research.sync(p, false); });
        game.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel l && l.getGameTime() % ManaField.STEP == 0) ManaField.of(l).step(l, l.getGameTime());
            if (e.getLevel() instanceof ServerLevel l) Shots.tick(l);
        });
        game.addListener(Wards::hurt);
        game.addListener(Guns::hurt);
        game.addListener(Guns::gone);
        game.addListener(Transport::cart);
        game.addListener((net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.isAlive() && e.getSource().getEntity() instanceof net.minecraft.world.entity.monster.Creeper && !eternia.dev.Mock.is(p)) Research.quest(p, "w2");
        });
        game.addListener((net.neoforged.neoforge.event.RegisterCommandsEvent e) -> ScienceCommand.register(e.getDispatcher()));
        game.addListener((net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) -> {
            if (e.getSource().getEntity() instanceof ServerPlayer p && !eternia.dev.Mock.is(p) && net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getEntity().getType()).toString().equals("eternia:steam_mephit"))
                Research.quest(p, "p2");
            if (e.getSource().getEntity() instanceof ServerPlayer p && !eternia.dev.Mock.is(p) && e.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow a
                && (a.getPersistentData().getBooleanOr("eterniaBolt", false) || a.getWeaponItem() != null && a.getWeaponItem().is(net.minecraft.world.item.Items.CROSSBOW)) && p.distanceTo(e.getEntity()) >= 30)
                Research.quest(p, "w1");
        });
        game.addListener(Science::use);
        game.addListener(Science::look);
        game.addListener(Science::air);
    }

    private static void tell(ServerPlayer p, String text) { p.sendOverlayMessage(Emphasis.CHAT.of(text)); }
    private static String number(double n) { return n < 10 && n > 0 ? String.format(java.util.Locale.ROOT, "%.1f", n) : Long.toString(Math.round(n)); }

    private static void use(PlayerInteractEvent.RightClickBlock e) {
        if (e.getHand() != InteractionHand.MAIN_HAND) return;
        var l = e.getLevel();
        var at = e.getPos();
        var state = l.getBlockState(at);
        var held = e.getItemStack();
        boolean desk = state.is(DESK.get()) && !e.getEntity().isShiftKeyDown(), tool = held.is(LENS.get()) || held.is(GAUGE.get());
        boolean drink = held.isEmpty() && e.getEntity().isShiftKeyDown() && Metals.capacity(state) > 0;
        // An empty hand asks a machine how it is doing. A boiler also takes a bucket of water. Anything else is placed as usual.
        var machine = state.getBlock() instanceof Machines.Working w && (held.isEmpty() || w instanceof Machines.Boiler && held.is(net.minecraft.world.item.Items.WATER_BUCKET)) ? w : null;
        if (!desk && !tool && !drink && machine == null) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (!(e.getEntity() instanceof ServerPlayer p) || p.isSpectator()) return;
        if (machine != null) { tell(p, Machines.use(p, machine, state, at)); return; }
        if (desk) { Research.sync(p, true); return; }
        if (held.is(LENS.get())) { tell(p, metal(p.level(), at)); return; }
        if (held.is(GAUGE.get())) { tell(p, Metals.capacity(state) > 0 ? charge(p.level(), at) : land(p)); return; }
        int got = ManaField.of(p.level()).drink(p, at);
        if (got > 0) tell(p, "{+You drew " + got + " Mana} from the iron.");
        else if (ManaField.held(p.level(), at) >= 1) tell(p, "Your **Mana is full**.");
    }

    /** What a lens sees in a block. */
    static String metal(ServerLevel l, BlockPos at) {
        var s = l.getBlockState(at);
        double cap = Metals.capacity(s), good = Metals.conducts(s);
        if (cap > 0) return "**Ferromagnetic.** Holds up to **" + number(cap) + " Mana** and leaks it slowly. " + (ManaField.held(l, at) >= .5 ? "{+It is glowing.}" : "It is dark.");
        if (good > 0) return "**Conductor.** Carries arcana and stores none. **" + Math.round(good * 100) + "%** as good as copper.";
        if (s.getBlock() instanceof BarMagnet) return "**Magnet.** The **white end (−)** pulls Mana in. The **red end (+)** pushes it away.";
        return "This does **nothing** with Mana.";
    }
    static String charge(ServerLevel l, BlockPos at) {
        double cap = Metals.capacity(l.getBlockState(at)), held = ManaField.held(l, at), pull = ManaField.pull(l, at);
        String why = Metals.hot(l, at) ? "{-Too hot to hold any.}" : pull > .05 ? "{+A south pole is filling it.}" : pull < -.05 ? "{-A north pole is emptying it.}" : held > 0 ? "It is leaking." : "It is empty.";
        return "**" + number(held) + " of " + number(cap) + " Mana.** " + why;
    }
    private static String land(ServerPlayer p) {
        String out = "The land here holds **" + Ambient.land(p.level(), p.blockPosition()) + " of " + Ambient.landCap() + " Mana**.";
        var to = ManaField.of(p.level()).strongest(p.blockPosition());
        if (to == null) return out;
        int dx = to.getX() - p.getBlockX(), dz = to.getZ() - p.getBlockZ();
        String way = (Math.abs(dz) * 2 < Math.abs(dx) ? "" : dz > 0 ? "south" : "north") + (Math.abs(dx) * 2 < Math.abs(dz) ? "" : dx > 0 ? "east" : "west");
        return out + " The needle points **" + (dx == 0 && dz == 0 ? to.getY() > p.getBlockY() ? "up" : "down" : way) + "**.";
    }
    private static void air(PlayerInteractEvent.RightClickItem e) {
        if (!e.getItemStack().is(GAUGE.get())) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getEntity() instanceof ServerPlayer p) tell(p, land(p));
    }
    private static void look(PlayerInteractEvent.EntityInteract e) {
        if (!e.getItemStack().is(LENS.get()) || !(e.getTarget() instanceof LivingEntity seen)) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getEntity() instanceof ServerPlayer p)
            tell(p, "**" + seen.getName().getString() + "** • **" + number(seen.getHealth()) + " of " + number(seen.getMaxHealth()) + " health** • " + seen.getArmorValue() + " armour");
    }
}
