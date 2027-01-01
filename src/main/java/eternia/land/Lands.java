package eternia.land;

import eternia.text.Voice;
import eternia.artisans.Ambient;
import eternia.artisans.PlayerPoints;
import eternia.playtest.TestMenu;
import eternia.text.Emphasis;
import eternia.world.Influences;
import eternia.world.Shaping;
import eternia.world.Volcanoes;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Changing the land for good. Three machines do it with the great power plants ({@code science/Landworks}), one stone
 * does it with Mana, gifts and spells ({@link RiteStone}). Both work through a {@link Chronicle.Work} that is saved, so a
 * job goes on after a restart. What was made gets a name, and the {@link Chronicle} remembers who made it.
 */
public final class Lands {
    private Lands() {}
    /** Joules a machine needs for one column, the fewest watts a Weather Machine works with, and how far it reaches. */
    public static final double COLUMN = 40e3, SHAPER = 800e3, WEATHER = 300e3;
    static final int REACH = 128, SMALL = 24, LARGE = 48, RITE = 20, RITE_REACH = 80, SPELLS = 3, TAP = 48;
    static final String[] SIDES = {"North", "East", "South", "West"};

    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("eternia");
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("eternia");
    static final DeferredBlock<RiteStone> STONE = BLOCKS.registerBlock("rite_stone", RiteStone::new, () -> BlockBehaviour.Properties.of().strength(3f, 60f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE).noOcclusion().lightLevel(s -> 7).pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE));
    public static final DeferredItem<BlockItem> STONE_ITEM = ITEMS.registerSimpleBlockItem(STONE);

    public static void register(IEventBus bus) {
        BLOCKS.register(bus); ITEMS.register(bus);
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToClient(LandSync.TYPE, LandSync.CODEC, (m, c) -> eternia.land.client.LandScreen.receive(m));
            r.playToServer(LandSync.Act.TYPE, LandSync.Act.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) act(p, m); });
        });
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e) -> { if (e.getTabKey() == net.minecraft.world.item.CreativeModeTabs.FUNCTIONAL_BLOCKS) e.accept(STONE_ITEM.get()); });
        var game = NeoForge.EVENT_BUS;
        game.addListener((LevelTickEvent.Post e) -> { if (e.getLevel() instanceof ServerLevel l && l.getGameTime() % 20 == 7) Chronicle.second(l); });
        game.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> Chronicle.clear());
        game.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) Chronicle.left(p); });
        game.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) -> { if (!e.isCanceled() && e.getSource().getEntity() instanceof ServerPlayer p) slain(p, e.getEntity()); });
        game.addListener((net.neoforged.neoforge.event.RegisterCommandsEvent e) -> {
            e.getDispatcher().register(Commands.literal("chronicle").executes(c -> { var p = c.getSource().getPlayerOrException(); send(p, BlockPos.ZERO, "chronicle", ""); return 1; }));
            e.getDispatcher().register(Commands.literal("land").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("finish").executes(c -> { var p = c.getSource().getPlayerOrException(); int n = finish(p); Voice.SCIENCE.say(n > 0 ? "Finished" : "Nothing is being shaped near you", "").to(p); return n; }))
                .then(Commands.literal("shape").then(Commands.argument("what", com.mojang.brigadier.arguments.StringArgumentType.word()).suggests((c, b) -> { for (var j : Job.values()) if (j.shape != null) b.suggest(j.name().toLowerCase(Locale.ROOT)); return b.buildFuture(); })
                    .then(Commands.argument("radius", com.mojang.brigadier.arguments.IntegerArgumentType.integer(8, 60)).executes(c -> {
                        var p = c.getSource().getPlayerOrException(); var j = Job.of(com.mojang.brigadier.arguments.StringArgumentType.getString(c, "what").toUpperCase(Locale.ROOT)); if (j == null || j.shape == null || p.level().dimension() != Level.OVERWORLD) return 0;
                        var l = p.level(); var w = new Chronicle.Work(); w.job = j; w.on = true; w.r = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "radius"); w.by = p.getGameProfile().name(); w.owner = p.getUUID(); w.at = p.blockPosition().atY(Shaping.ground(l, p.getBlockX(), p.getBlockZ()) + 1);
                        w.level = j == Job.LAKE ? Shaping.bank(l, w.at, w.r) : w.at.getY() - 1; for (int i = 0; i < 4000 && w.on && shape(l, w.at, w, 5000) > 0; i++) { }
                        return w.changed; })))));
        });
        TestMenu.add("World", "Give me a Rite Stone", "In survival you need **3 spells**: Max everything under Me teaches them.", "give @s eternia:rite_stone");
        for (var x : new String[] {"Forest", "Desert", "Snowfield", "Lake", "Hill"}) TestMenu.add("World", x + " here", "Shapes 60 blocks of land around you at once.", "land shape " + x.toLowerCase(Locale.ROOT) + " 30", TestMenu.CLOSE);
        TestMenu.add("World", "Give me the land machines", "Land Shaper, Weather Machine, Volcano Tap, and a Star Engine with mirrors and copper to run them.", "give @s eternia:land_shaper\ngive @s eternia:weather_machine\ngive @s eternia:volcano_tap\ngive @s eternia:star_engine\ngive @s eternia:sun_mirror 40\ngive @s copper_block 64");
        TestMenu.add("World", "Give me the mining machines", "Drill Rig, Blower, Air Tubes, Arc Furnace and Assembler, and a Star Engine to run them.", "give @s eternia:drill_rig\ngive @s eternia:blower 2\ngive @s eternia:air_tube 32\ngive @s eternia:arc_furnace\ngive @s eternia:assembler\ngive @s eternia:star_engine\ngive @s eternia:sun_mirror 40\ngive @s copper_block 32\ngive @s barrel 8");
        TestMenu.add("World", "Finish shaping the land", "Every machine and rite within 100 blocks is done at once.", "land finish", TestMenu.CLOSE);
        TestMenu.add("World", "Open the Chronicle", "What the world remembers.", "chronicle", TestMenu.CLOSE);
    }

    private static void slain(ServerPlayer p, net.minecraft.world.entity.LivingEntity e) {
        boolean dragon = e instanceof eternia.dragonkind.InfernoDragon;
        if (!dragon && !(e instanceof eternia.mythical.MythicalBeast) && !(e instanceof eternia.boss.Rentfree)) return;
        String what = e.getType().getDescription().getString(), n = p.getGameProfile().name();
        if (dragon) what = "a dragon, " + what;
        Chronicle.deed(p, "slain", "**" + n + "** defeated **" + what + "**.", "defeated " + what);
    }

    // ---- where and whether ----

    static boolean rite(ServerLevel l, BlockPos at) { return l.getBlockState(at).getBlock() instanceof RiteStone; }
    /** What this machine offers. The names are the ones of its block. */
    static List<Job> jobs(String kind) {
        return switch (kind) {
            case "rite_stone" -> List.of(Job.values()); case "weather_machine" -> List.of(Job.WARM, Job.COOL, Job.RAIN, Job.DRY);
            case "land_shaper" -> java.util.Arrays.stream(Job.values()).filter(j -> j.shape != null).toList(); default -> List.of(); };
    }
    static String kind(ServerLevel l, BlockPos at) { return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(l.getBlockState(at).getBlock()).getPath(); }
    /** The middle of the land a job is about. */
    static BlockPos middle(BlockPos at, int side, int r) { return side < 0 ? at : switch (side) { case 0 -> at.north(r + 4); case 1 -> at.east(r + 4); case 2 -> at.south(r + 4); default -> at.west(r + 4); }; }

    /** Why this can't be done, or null. */
    static String refuse(ServerPlayer p, BlockPos at, Chronicle.Work w, Job j, boolean rite) {
        var l = p.level();
        if (l.dimension() != Level.OVERWORLD) return "This only works in the **Overworld**.";
        if (j.shape != null) {
            int side = w.side < 0 && (j == Job.HILL || j == Job.LAKE) ? 0 : w.side; var mid = middle(at, side, w.r);
            if (eternia.city.town.Town.near(l, mid, w.r + 8)) return "{-Too close to a city.} Its wards hold the land as it is.";
            String no = eternia.settle.Settle.keeps(p, mid, w.r); if (no != null) return no;
            if (!eternia.world.Loaded.at(l, mid)) return "{-Too far away.}";
        }
        if (j == Job.LULL) { var v = Volcanoes.seen(l, at, REACH); if (v == null) return "{-No volcano within 128 blocks.}"; if (v.erupting()) return "{-It is erupting.} Wait until it is quiet."; }
        if (!rite || p.isCreative()) return null;
        long knows = PlayerPoints.skills(p).stream().filter(x -> x.startsWith("spell_")).count();
        if (knows < SPELLS) return "Learn **" + SPELLS + " spells** first. You know **" + knows + "**.";
        int has = gifts(p, j); return has < j.gifts ? "Bring **" + j.gifts + " " + gift(j) + "**. You have **" + has + "**." : null;
    }
    static boolean gift(Job j, ItemStack s) { return j.gift.equals("#sapling") ? s.is(ItemTags.SAPLINGS) : net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(j.gift); }
    static String gift(Job j) { return j.gift.equals("#sapling") ? "Saplings of any kind" : new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(j.gift))).getHoverName().getString(); }
    private static int gifts(ServerPlayer p, Job j) { int n = 0; for (int i = 0; i < p.getInventory().getContainerSize(); i++) { var s = p.getInventory().getItem(i); if (gift(j, s)) n += s.getCount(); } return n; }

    // ---- beginning and stopping ----

    static String begin(ServerPlayer p, BlockPos at, Job j) {
        var l = p.level(); var c = Chronicle.of(l); var w = c.work(at); boolean rite = rite(l, at);
        if (!jobs(kind(l, at)).contains(j)) return "";
        if (w.on && w.job.shape != null) return "{-One thing at a time.} Stop this first.";
        if (rite && w.on) return "{-One rite at a time.} Stop this first.";
        if (rite) w.r = RITE;
        String no = refuse(p, at, w, j, rite); if (no != null) return no;
        if (rite && !p.isCreative()) { int left = j.gifts; for (int i = 0; i < p.getInventory().getContainerSize() && left > 0; i++) { var s = p.getInventory().getItem(i); if (gift(j, s)) { int n = Math.min(left, s.getCount()); s.shrink(n); left -= n; } } }
        if (w.side < 0 && (j == Job.HILL || j == Job.LAKE)) w.side = 0;
        w.job = j; w.on = true; w.owner = p.getUUID(); w.by = p.getGameProfile().name(); w.cursor = w.changed = w.built = 0; w.spent = 0; w.at = middle(at, w.side, w.r); w.last = "";
        w.level = j == Job.LAKE ? Shaping.bank(l, w.at, w.r) : at.getY() - 1;
        c.setDirty(); l.playSound(null, at, rite ? SoundEvents.RESPAWN_ANCHOR_CHARGE : SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.5f, .8f);
        return rite ? "{+The rite begins.} Now give it **Mana**." : "{+Started:} **" + j.title + "**.";
    }
    static String stop(ServerPlayer p, BlockPos at) {
        var c = Chronicle.of(p.level()); var w = c.work(at); if (!w.on) return "";
        if (!p.getUUID().equals(w.owner) && !p.isCreative()) return "Only **" + w.by + "** can stop it.";
        w.on = false; w.last = "Stopped."; Influences.remove(p.level(), key(at)); c.setDirty(); return "{-Stopped.} What is done stays.";
    }
    /** Places are kept by where they are in the Overworld. Anywhere else these blocks do nothing. */
    static boolean elsewhere(ServerLevel l) { return l.dimension() != Level.OVERWORLD; }
    private static String key(BlockPos at) { return "land:" + at.toShortString(); }
    /** The block is gone. */
    public static void gone(ServerLevel l, BlockPos at) { if (elsewhere(l)) return; Influences.remove(l, key(at)); Chronicle.of(l).forget(at); }

    // ---- working, once a second ----

    /** Does up to this many columns, for at most a few milliseconds. Returns how many it did. */
    static int shape(ServerLevel l, BlockPos at, Chronicle.Work w, int most) {
        var order = Shaping.order(w.r); long until = System.nanoTime() + 5_000_000L; int n = 0;
        while (n < most && w.cursor < order.length && System.nanoTime() < until) {
            int got = Shaping.column(l, w.at, w.r, w.job.shape, w.level, order[w.cursor]);
            if (got == Shaping.AWAY) break;
            w.cursor++; n++;
            if (got == Shaping.DONE) w.changed++; else if (got == Shaping.BUILT) w.built++;
        }
        if (n > 0) Chronicle.of(l).setDirty();
        if (w.cursor >= order.length) done(l, at, w);
        return n;
    }
    /** The machine that shapes: takes what it needs of these joules and says how much. */
    public static double shaper(ServerLevel l, BlockPos at, double have) {
        if (elsewhere(l)) return 0;
        var w = Chronicle.of(l).work(at); if (!w.on || w.job.shape == null) return 0;
        return shape(l, at, w, (int) Math.min(SHAPER / COLUMN, have / COLUMN)) * COLUMN;
    }
    /** The machine that makes weather. Below a third of its power it stops working. */
    public static double weather(ServerLevel l, BlockPos at, double have) {
        if (elsewhere(l)) return 0;
        var w = Chronicle.of(l).work(at); if (!w.on || !w.job.weather()) return 0;
        double used = Math.min(have, WEATHER); float share = (float) (used / WEATHER);
        if (share >= .33f) Influences.sustain(l, key(at), "Weather Machine: " + w.job.title.toLowerCase(Locale.ROOT), at, REACH, w.job.heat() * share, w.job.wet() * share, 5000);
        return used;
    }
    /** A rite drinks from the land and spends what players gave it. */
    static void rite(ServerLevel l, BlockPos at, Chronicle.Work w) {
        if (!w.on) return; var c = Chronicle.of(l);
        if (w.mana + w.spent < w.job.mana && Ambient.land(l, at) > Ambient.landCap() / 2) { w.mana += Ambient.takeLand(l, at, 2); c.setDirty(); }
        if (w.job.shape != null) {
            int all = Shaping.order(w.r).length; double each = (double) w.job.mana / all;
            int n = shape(l, at, w, (int) Math.min(6, (w.mana + 1e-6) / each)); w.mana = Math.max(0, w.mana - n * each); w.spent += n * each; return;
        }
        if (w.mana < w.job.mana) return;
        w.mana -= w.job.mana; c.setDirty(); done(l, at, w);
    }
    static String give(ServerPlayer p, BlockPos at) {
        var c = Chronicle.of(p.level()); var w = c.work(at); if (!w.on || !rite(p.level(), at)) return "Choose a rite first.";
        int most = (int) Math.ceil(w.job.mana - w.spent - w.mana), n = Math.min(most, PlayerPoints.mana(p));
        if (most <= 0) return "{+It has all the Mana it needs.}"; if (n <= 0 || !PlayerPoints.payMana(p, n)) return "{-You have no Mana left.}";
        w.mana += n; c.setDirty(); p.level().sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT, at.getX() + .5, at.getY() + 1.6, at.getZ() + .5, 40, .4, .5, .4, .4);
        return "{+You gave " + n + " Mana.}" + (most - n > 0 ? " **" + (most - n) + "** to go. Friends can help." : "");
    }

    private static void done(ServerLevel l, BlockPos at, Chronicle.Work w) {
        var c = Chronicle.of(l); w.on = false; var j = w.job; boolean rite = rite(l, at);
        if (j.weather()) { Influences.sustain(l, key(at), "Rite: " + j.title.toLowerCase(Locale.ROOT), at, RITE_REACH, j.heat(), j.wet(), 60 * 60_000L); w.last = j.title + " lies over the land for an hour."; tell(l, w, "{+The rite is done.} **" + j.title + "** lies over the land for **1 hour**."); }
        else if (j == Job.LULL) { Volcanoes.lull(l, at, REACH, 40); w.last = "The volcano sleeps."; calmed(l, w.owner, w.by); }
        else if (w.changed * 20 < w.cursor && j != Job.HEAL) { w.last = "Nothing could be changed here."; tell(l, w, "{-Hardly anything could be changed there.} Builds, water and dungeons stay as they are."); }
        else {
            int cured = j == Job.HEAL ? eternia.science.Cleaning.done(l, w.at, w.r) : 0;
            if (j == Job.HEAL && cured == 0 && w.changed * 20 < w.cursor) { w.last = "The land was healthy already."; tell(l, w, "{+The land there is healthy.}"); c.setDirty(); return; }
            var n = c.land(l, w); w.last = n.name + " is finished.";
            String made = j == Job.HEAL ? "healed the land" : j == Job.LEVEL ? "levelled a plain" : "made a " + j.title.toLowerCase(Locale.ROOT) + (rite ? " with a rite" : " with a machine");
            Chronicle.deed(l, "land", w.owner, w.by, "**" + w.by + "** " + made + ": **" + n.name + "**.", made);
            for (var p : l.players()) if (p.getUUID().equals(w.owner)) eternia.fun.Fun.cheer(p, n.name.toUpperCase(Locale.ROOT), "{+Your land is finished.} The world will remember it.", 0x9fe08a);
        }
        l.playSound(null, at, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 2, 1); c.setDirty();
    }
    private static void tell(ServerLevel l, Chronicle.Work w, String text) { for (var p : l.players()) if (p.getUUID().equals(w.owner)) Voice.SCIENCE.line(text).from("The land").to(p); }
    static void calmed(ServerLevel l, java.util.UUID who, String name) { Chronicle.deed(l, "volcano", who, name, "**" + name + "** put a **volcano** to sleep.", "put a volcano to sleep"); }

    /** Watts out of the ground here, 0 without a volcano. More of these on one mountain share its heat. */
    public static double tap(ServerLevel l, BlockPos at) {
        if (elsewhere(l)) return 0;
        var v = Volcanoes.seen(l, at, TAP); if (v == null || v.erupting()) return 0;
        var c = Chronicle.of(l); var w = c.work(at); boolean was = w.cursor == 1; Volcanoes.vented(l, at, TAP);
        if (was && !v.awake()) calmed(l, w.owner, w.by.isEmpty() ? "Somebody" : w.by);
        if (v.awake() != was) { w.cursor = v.awake() ? 1 : 0; c.setDirty(); }
        long others = c.works.entrySet().stream().filter(e -> e.getValue().at != null && e.getValue().last.equals("tap") && e.getValue().at.closerThan(v.at(), TAP * 2)).count();
        return (v.awake() ? 1e6 : 500e3) * (.5 + v.size() * .1) / Math.max(1, others);
    }
    public static void tapped(ServerLevel l, BlockPos at, java.util.UUID who, String name) { if (elsewhere(l)) return; var c = Chronicle.of(l); var w = c.work(at); w.at = at.immutable(); w.last = "tap"; w.owner = who; w.by = name; c.setDirty(); }

    /** For operators and tests. */
    static int finish(ServerPlayer p) {
        var l = p.level(); int n = 0;
        for (var e : java.util.Map.copyOf(Chronicle.of(l).works).entrySet()) { var w = e.getValue(); if (!w.on || w.job.shape == null || !w.at.closerThan(p.blockPosition(), 100)) continue; n++; for (int i = 0; i < 2000 && w.on && shape(l, w.at, w, 5000) > 0; i++) { } }
        return n;
    }

    // ---- the page ----

    public static void open(ServerPlayer p, BlockPos at) { if (elsewhere(p.level())) p.sendOverlayMessage(Emphasis.CHAT.of("{-The land here does not listen.} This only works in the **Overworld**.")); else send(p, at, "work", ""); }
    private static void send(ServerPlayer p, BlockPos at, String tab, String said) { PacketDistributor.sendToPlayer(p, new LandSync(page(p, at, tab, said))); }

    static void act(ServerPlayer p, LandSync.Act a) {
        var l = p.level(); boolean book = a.at().equals(BlockPos.ZERO); if (p.isSpectator() || !p.isAlive()) return;
        if (!book && (elsewhere(l) || !eternia.world.Loaded.at(l, a.at()) || !a.at().closerThan(p.blockPosition(), 9) || jobs(kind(l, a.at())).isEmpty())) return;
        var c = Chronicle.of(l); String said = "";
        if (a.what().equals("rename")) { for (var x : c.lands) if (id(x).equals(a.with()) && p.getUUID().equals(x.owner)) { String was = x.name; x.name = Chronicle.name(x.kind, l.getRandom()); c.deeds.replaceAll(d -> d.who().equals(p.getStringUUID()) && d.text().contains(was) ? new Chronicle.Deed(d.kind(), d.who(), d.name(), d.day(), d.text().replace(was, x.name), d.brief()) : d); c.setDirty(); said = "It is called **" + x.name + "** now."; } }
        else if (!book) {
            var w = c.work(a.at());
            said = switch (a.what()) {
                case "begin" -> Job.of(a.with()) == null ? "" : begin(p, a.at(), Job.of(a.with())); case "stop" -> stop(p, a.at()); case "give" -> give(p, a.at());
                case "side" -> { if (!w.on) { w.side = w.side >= 3 ? -1 : w.side + 1; c.setDirty(); } yield ""; }
                case "size" -> { if (!w.on && !rite(l, a.at())) { w.r = w.r == SMALL ? LARGE : SMALL; c.setDirty(); } yield ""; }
                case "show" -> { ring(p, middle(a.at(), w.side, rite(l, a.at()) ? RITE : w.r), rite(l, a.at()) ? RITE : w.r); yield "{+Look around:} the lights show the edge."; }
                default -> ""; };
        }
        var page = page(p, a.at(), book ? "chronicle" : "work", said); page.putBoolean("reply", true); PacketDistributor.sendToPlayer(p, new LandSync(page));
    }
    private static String id(Chronicle.Land x) { return x.x + "," + x.z + "," + x.r; }
    private static void ring(ServerPlayer p, BlockPos mid, int r) {
        var l = p.level();
        for (int i = 0; i < 90; i++) { int x = mid.getX() + (int) Math.round(r * Math.cos(i * Math.PI / 45)), z = mid.getZ() + (int) Math.round(r * Math.sin(i * Math.PI / 45)); int y = eternia.world.Loaded.at(l, new BlockPos(x, mid.getY(), z)) ? Shaping.ground(l, x, z) : Integer.MIN_VALUE; if (y != Integer.MIN_VALUE) for (int up = 1; up < 5; up++) l.sendParticles(p, net.minecraft.core.particles.ParticleTypes.END_ROD, true, true, x + .5, y + up, z + .5, 1, 0, 0, 0, 0); }
    }

    static CompoundTag page(ServerPlayer p, BlockPos at, String tab, String said) {
        var l = p.level(); var c = Chronicle.of(l); var t = new CompoundTag(); boolean book = at.equals(BlockPos.ZERO);
        t.putLong("at", at.asLong()); t.putString("tab", tab); t.putString("said", said); t.putBoolean("book", book);
        if (!book) {
            String kind = kind(l, at); boolean rite = kind.equals("rite_stone"); var w = c.work(at); int r = rite ? RITE : w.r;
            t.putString("kind", kind); t.putString("title", l.getBlockState(at).getBlock().getName().getString()); t.putBoolean("rite", rite); t.putBoolean("on", w.on); t.putString("side", w.side < 0 ? "Around here" : SIDES[w.side]); t.putInt("size", r * 2); t.putString("last", w.last);
            boolean shapes = jobs(kind).stream().anyMatch(j -> j.shape != null); t.putBoolean("shapes", shapes);
            double watts = rite ? 0 : eternia.science.Science.running(l, at), wants = kind.equals("weather_machine") ? WEATHER : SHAPER; t.putInt("kw", (int) (watts / 1000)); t.putInt("most", (int) (wants / 1000));
            if (w.on) {
                t.putString("job", w.job.name()); t.putString("doing", w.job.title); t.putString("by", w.by);
                int all = w.job.shape == null ? 1 : Shaping.order(w.r).length; t.putInt("done", w.job.shape == null ? 0 : 100 * w.cursor / all); t.putInt("mana", (int) (w.mana + w.spent)); t.putInt("cost", w.job.mana);
                t.putString("state", rite ? w.mana < 1 && w.spent < w.job.mana ? "{-It waits for Mana.} Give it some, or let it drink from the land." : "{+The rite goes on.}"
                    : watts < 1000 ? "{-No power.} Join it to a big power plant with **solid copper blocks**. Thin cable burns most of it up."
                    : kind.equals("weather_machine") ? watts < WEATHER * .33 ? "{-Too little power.} It needs at least **100 kW**." : "{+It works} within **128 blocks**." : "{+It works.} About **" + Math.max(1, (int) Math.ceil((all - w.cursor) / Math.min(SHAPER / COLUMN, watts / COLUMN) / 60)) + " min** left.");
            }
            var list = new ListTag();
            for (var j : jobs(kind)) { var x = new CompoundTag(); x.putString("id", j.name()); x.putString("title", j.title); x.putString("text", j.text); x.putString("icon", j.icon); if (rite) x.putString("cost", "**" + j.mana + " Mana** and **" + j.gifts + " " + gift(j) + "**"); String no = refuse(p, at, w, j, rite); x.putString("no", no == null ? "" : no); list.add(x); }
            t.put("jobs", list);
        }
        var deeds = new ListTag(); for (int i = c.deeds.size() - 1; i >= Math.max(0, c.deeds.size() - 40); i--) { var d = c.deeds.get(i); var x = new CompoundTag(); x.putLong("day", d.day()); x.putString("text", d.text()); deeds.add(x); } t.put("deeds", deeds);
        var lands = new ListTag(); for (int i = c.lands.size() - 1; i >= Math.max(0, c.lands.size() - 40); i--) { var d = c.lands.get(i); var x = new CompoundTag(); x.putString("id", id(d)); x.putString("name", d.name); x.putString("maker", d.maker); x.putString("where", d.x + ", " + d.z); x.putBoolean("mine", p.getUUID().equals(d.owner)); lands.add(x); } t.put("lands", lands);
        return t;
    }
}
