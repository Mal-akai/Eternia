package eternia.settle;

import eternia.text.Voice;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import eternia.playtest.TestMenu;
import eternia.text.Emphasis;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Settlements: cities that players found, whose people gather and build by themselves. Rules: docs/SETTLEMENTS.md. */
public final class Settle {
    private Settle() {}
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("eternia");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("eternia");
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "eternia");
    private static BlockBehaviour.Properties firm() { return BlockBehaviour.Properties.of().strength(-1, 3600000).noLootTable().noOcclusion().sound(SoundType.WOOD); }
    static final DeferredBlock<Block> BANNER = BLOCKS.registerBlock("city_banner", p -> new BannerBlock(p, true), Settle::firm);
    static final DeferredBlock<Block> STORE = BLOCKS.registerBlock("city_store", p -> new BannerBlock(p, false), Settle::firm);
    static final DeferredItem<BlockItem> BANNER_ITEM = ITEMS.registerItem("city_banner", p -> new BlockItem(BANNER.get(), p) {
        @Override public void appendHoverText(ItemStack s, TooltipContext c, net.minecraft.world.item.component.TooltipDisplay d, java.util.function.Consumer<Component> out, net.minecraft.world.item.TooltipFlag f) {
            for (String line : java.util.List.of("**Plant it on open, flat ground** and four settlers come.", "They {+gather and build by themselves}. You choose what comes next.", "{-One settlement each}, away from other cities.")) out.accept(Emphasis.CHAT.of(line));
        }
    }, p -> p.useBlockDescriptionPrefix().stacksTo(1));
    static final DeferredItem<BlockItem> STORE_ITEM = ITEMS.registerSimpleBlockItem(STORE);
    public static final DeferredItem<Wand> WAND = ITEMS.registerItem("builders_wand", Wand::new, p -> p.stacksTo(1));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus); ITEMS.register(bus);
        TABS.register("settlements", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.eternia.settlements")).icon(() -> new ItemStack(BANNER_ITEM.get())).displayItems((p, out) -> { out.accept(BANNER_ITEM.get()); out.accept(WAND.get()); }).build());
        TABS.register(bus);
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToClient(SettleSync.TYPE, SettleSync.CODEC, (m, c) -> eternia.settle.client.SettleScreen.receive(m));
            r.playToServer(SettleSync.Act.TYPE, SettleSync.Act.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) SettleSync.act(p, m); });
        });
        Settlers.register();
        var game = NeoForge.EVENT_BUS;
        game.addListener((LevelTickEvent.Post e) -> { if (e.getLevel() instanceof ServerLevel l && l.dimension() == Level.OVERWORLD) Life.tick(l); });
        game.addListener((net.neoforged.neoforge.event.entity.EntityJoinLevelEvent e) -> { if (e.loadedFromDisk() && !e.getLevel().isClientSide() && Perils.stray(e.getEntity())) e.setCanceled(true); });
        game.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> Perils.clear());
        game.addListener((BreakBlockEvent e) -> {
            if (!(e.getPlayer() instanceof ServerPlayer p) || p.level().dimension() != Level.OVERWORLD) return;
            var s = Settlements.at(p.level(), e.getPos(), 8); if (s == null) return;
            if (e.getState().is(BANNER.get()) || e.getState().is(STORE.get())) { e.setCanceled(true); Wand.say(p, "{-It stays.} To give up the settlement, use its **page**."); return; }
            if (s.ruined || Stuff.of(e.getState()) == null) return;
            if (s.friend(p.getUUID())) Crew.taken(s, e.getPos());
            // The store pays to put it back, so a stranger can break it but not carry it off.
            else if (!p.isCreative() && Crew.mends(s, e.getPos(), e.getState())) { e.setCanceled(true); p.level().destroyBlock(e.getPos(), false, p); Wand.say(p, "This belongs to **" + s.name + "**. {-You get nothing for it.}"); }
        });
        game.addListener((net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) -> {
            if (e.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND && e.getEntity() instanceof ServerPlayer p && p.level().dimension() == Level.OVERWORLD && !p.isSpectator() && Trophies.click(p, e.getPos(), e.getItemStack())) { e.setCanceled(true); e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS); }
        });
        game.addListener(Settle::commands);
        TestMenu.add("World", "Found a settlement", "Plants a City Banner where you stand. Pick a flat, open place.", "settlement admin found", TestMenu.CLOSE);
        TestMenu.add("World", "Fill my City Store", "As much of everything as fits.", "settlement admin fill");
        TestMenu.add("World", "Finish what is planned", "Every building on your list stands at once.", "settlement admin finish", TestMenu.CLOSE);
        TestMenu.add("World", "Grow my settlement", "The next stage, whatever is still missing, and people for it.", "settlement admin grow", TestMenu.CLOSE);
        TestMenu.add("World", "Damage my settlement", "Every tenth block goes. Watch them mend it.", "settlement admin hurt", TestMenu.CLOSE);
        TestMenu.add("World", "Raiders for my settlement", "They come in 10 seconds. It has to be a Village.", "settlement admin peril raid", TestMenu.CLOSE);
        TestMenu.add("World", "Earthquake for my settlement", "The ground shakes in 10 seconds.", "settlement admin peril quake", TestMenu.CLOSE);
        TestMenu.add("World", "Storm for my settlement", "Thunder in 10 seconds.", "settlement admin peril storm", TestMenu.CLOSE);
        TestMenu.add("World", "Trophies for my settlement", "20 trophies of bosses. Build a Trophy Hall to see them.", "settlement admin trophies", TestMenu.CLOSE);
        TestMenu.add("World", "Let it fall to ruin", "Everyone leaves. Click the banner to claim it back.", "settlement admin ruin", TestMenu.CLOSE | TestMenu.CONFIRM);
    }

    /** The world's own earthquakes reach the settlements too. */
    public static void quaked(ServerLevel l, BlockPos center, int magnitude) { Perils.quaked(l, center, magnitude); }
    /** Why nobody may change the land here because of a settlement, or null. */
    public static String keeps(ServerPlayer p, BlockPos mid, int r) {
        for (var s : Settlements.of(p.level()).all) if (!s.ruined && !s.friend(p.getUUID()) && s.near(mid, r)) return "{-Too close to " + s.name + ".} Only its own people may change the land there.";
        return null;
    }
    /** Whether this block is a City Store. */
    public static boolean store(net.minecraft.world.level.block.state.BlockState s) { return s.is(STORE.get()); }
    /** A machine brings something to a City Store. Returns how many it takes; it only takes them when {@code really}, and never touches the stack. */
    public static int deliver(ServerLevel l, BlockPos at, ItemStack x, boolean really) {
        for (var s : Settlements.of(l).all) if (!s.ruined && s.near(at, 0)) {
            var k = Stuff.of(x); if (k == null) return 0;
            int each = Stuff.value(x), n = (int) Math.min(x.getCount(), Math.max(0, s.room() - s.has(k)) / each);
            if (really && n > 0) { s.add(k, n * each); Settlements.of(l).setDirty(); }
            return n;
        }
        return 0;
    }
    /** What people in other places tell about a settlement of players, or null when there is nothing to tell. */
    public static String gossip(ServerLevel l, net.minecraft.util.RandomSource r) {
        var all = Settlements.of(l).all.stream().filter(s -> !s.book.isEmpty()).toList(); if (all.isEmpty()) return null;
        var s = all.get(r.nextInt(all.size())); String b = s.book.get(r.nextInt(3) > 0 ? s.book.size() - 1 : r.nextInt(s.book.size()));
        return "Have you heard of **" + s.name + "**" + (s.ownerName.isEmpty() ? "" : ", where " + s.ownerName + " settled") + "? " + b.substring(b.indexOf('|') + 1);
    }
    /** The settlement, a Village or more, that is proud of this player as its founder or a friend: its number and its name. Null if there is none. */
    public static java.util.Map.Entry<Integer, String> proud(ServerLevel l, java.util.UUID player) { for (var s : Settlements.of(l).all) if (!s.ruined && s.stage > 0 && s.friend(player)) return java.util.Map.entry(s.id, s.name); return null; }
    /** How far this player's own settlement has come: 0 a camp to 3 a city, or -1 without one. */
    public static int stage(ServerPlayer p) { var s = Settlements.owned(p.level(), p.getUUID()); return s == null ? -1 : s.stage; }

    private interface Order { String run(ServerPlayer p, ServerLevel l, Settlement s); }
    private static int run(com.mojang.brigadier.context.CommandContext<net.minecraft.commands.CommandSourceStack> c, Order o) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var p = c.getSource().getPlayerOrException(); var s = Settlements.mine(p.level(), p.getUUID(), p.blockPosition());
        String said = s == null ? "{-You have no settlement yet.} Craft a **City Banner** and plant it on open, flat ground." : o.run(p, p.level(), s);
        if (!said.isEmpty()) Voice.CITY.line(said).to(p);
        return s == null ? 0 : 1;
    }
    private static void commands(RegisterCommandsEvent e) {
        var admin = Commands.literal("admin").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("found").executes(c -> { var p = c.getSource().getPlayerOrException(); return found(p, p.blockPosition()) == null ? 1 : 0; }))
            .then(Commands.literal("fill").executes(c -> run(c, (p, l, s) -> { for (var k : Stuff.values()) s.add(k, s.room()); return "The City Store is full."; })))
            .then(Commands.literal("finish").executes(c -> run(c, (p, l, s) -> { finish(l, s); return ""; })))
            .then(Commands.literal("grow").executes(c -> run(c, (p, l, s) -> { if (s.stage < Rules.STAGES.size() - 1) s.stage++; while (s.people.size() < Math.min(s.beds(), s.stage().people())) Life.arrive(l, s); Settlers.assign(l, s); return "**" + s.name + "** is a **" + s.stage().title() + "** now."; })))
            .then(Commands.literal("hurt").executes(c -> run(c, (p, l, s) -> { hurt(l, s, 10); return ""; })))
            .then(Commands.literal("peril").then(Commands.argument("kind", StringArgumentType.word()).executes(c -> run(c, (p, l, s) -> { for (var k : Perils.Kind.values()) if (k != Perils.Kind.HARVEST && k.name().equalsIgnoreCase(StringArgumentType.getString(c, "kind"))) { if (s.stage == 0) return "It has to be a **Village** first."; if (Perils.now(s) != null) return "One thing at a time."; Perils.announce(l, s, k); s.perilIn = 11; return ""; } return "raid, quake or storm."; }))))
            .then(Commands.literal("trophies").executes(c -> run(c, (p, l, s) -> { int n = Trophies.fill(l, s, 20); return "**" + s.name + "** has **" + n + " trophies** now."; })))
            .then(Commands.literal("ruin").executes(c -> run(c, (p, l, s) -> { Life.fall(l, s); return ""; })))
            .then(Commands.literal("roll").executes(c -> run(c, (p, l, s) -> Settlers.roll(l, s))))
            .then(Commands.literal("plan").then(Commands.argument("building", StringArgumentType.word()).executes(c -> run(c, (p, l, s) -> { String id = StringArgumentType.getString(c, "building"); return !Plans.has(id) ? "No such plan." : Desk.pitch(l, s, id) ? "Planned." : "{-No room.}"; }))))
            .then(Commands.literal("show").then(Commands.argument("land", StringArgumentType.word()).executes(c -> { show(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "land")); return 1; })));
        e.getDispatcher().register(Commands.literal("settlement").executes(c -> run(c, (p, l, s) -> { Desk.open(p, s, "home"); return ""; }))
            .then(Commands.literal("name").then(Commands.argument("name", StringArgumentType.greedyString()).executes(c -> run(c, (p, l, s) -> {
                String n = StringArgumentType.getString(c, "name").replaceAll("[*{}§\\p{Cntrl}]", "").strip();
                if (!p.getUUID().equals(s.owner)) return "Only **" + s.ownerName + "** can do that.";
                if (n.isEmpty() || n.length() > 24) return "{-A name has 1 to 24 letters.}";
                s.name = n; Settlements.of(l).setDirty(); return "It is called **" + n + "** now.";
            }))))
            .then(Commands.literal("friend").then(Commands.argument("player", StringArgumentType.word()).suggests((c, b) -> {
                var names = new java.util.TreeSet<>(c.getSource().getOnlinePlayerNames());
                if (c.getSource().getEntity() instanceof ServerPlayer p && Settlements.owned(p.level(), p.getUUID()) instanceof Settlement s) names.addAll(s.friends.values());
                return net.minecraft.commands.SharedSuggestionProvider.suggest(names, b);
            }).executes(c -> run(c, (p, l, s) -> friend(p, s, StringArgumentType.getString(c, "player"))))))
            .then(admin));
    }

    /** Adds a friend who is in the game, or removes one, who need not be. */
    static String friend(ServerPlayer p, Settlement s, String name) {
        if (!p.getUUID().equals(s.owner)) return "Only **" + s.ownerName + "** can add friends.";
        var old = s.friends.entrySet().stream().filter(x -> x.getValue().equalsIgnoreCase(name)).findFirst().orElse(null);
        var q = p.level().getServer().getPlayerList().getPlayerByName(name);
        if (q == p) return "You already lead it.";
        if (old == null && q == null) return "{-Nobody called " + name + " is here.} A new friend has to be in the game.";
        boolean had = old != null ? s.friends.remove(old.getKey()) != null : s.friends.remove(q.getUUID()) != null;
        if (!had) s.friends.put(q.getUUID(), q.getGameProfile().name());
        Settlements.of(p.level()).setDirty();
        return "**" + (old != null ? old.getValue() : q.getGameProfile().name()) + "** " + (had ? "{-can no longer give orders here.}" : "{+can give orders here now.}");
    }
    static String found(ServerPlayer p, BlockPos at) {
        var l = p.level(); l.setBlock(at, BANNER.get().defaultBlockState(), 3);
        String no = Desk.found(l, p, at); if (no != null) { l.removeBlock(at, false); Voice.CITY.line(no).to(p); }
        return no;
    }
    /** Everything on the list, at once and for free. */
    static void finish(ServerLevel l, Settlement s) {
        for (int i = 0; i < 60000 && Crew.busy(s) instanceof Settlement.Site x; i++) { for (var k : Stuff.values()) if (s.has(k) < 50) s.stuff[k.ordinal()] = 50; if (!Crew.step(l, s, x)) break; }
    }
    static void hurt(ServerLevel l, Settlement s, int each) {
        for (var x : s.sites) { if (!x.done || !Crew.loaded(l, s, x)) continue; for (var c : s.plan(x).cells()) if (Crew.counts(c.state()) && c.at().getY() > 0 && l.getRandom().nextInt(each) == 0) l.setBlock(x.world(c.at()), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS); Crew.look(l, s, x); }
    }
    /** Every building side by side, in the materials of one kind of land, for a picture. */
    private static void show(ServerPlayer p, String land) {
        var s = new Settlement(); s.land = land; var l = p.level(); int x = 0, z = 0;
        for (String id : Plans.ids()) {
            var plan = Plans.get(id, land); var site = new Settlement.Site(); site.plan = id;
            if (x + plan.wide() > 84) { x = 0; z += 34; }
            site.at = p.blockPosition().offset(x + plan.wide() / 2 - 40, -1, 20 + z); x += plan.wide() + 5; s.sites.add(site);
        }
        finish(l, s);
    }
}
