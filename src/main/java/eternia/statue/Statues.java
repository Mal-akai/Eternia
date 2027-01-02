package eternia.statue;

import com.mojang.brigadier.arguments.StringArgumentType;
import eternia.city.Capital;
import eternia.city.town.Town;
import eternia.playtest.TestMenu;
import eternia.settle.Settle;
import eternia.text.Emphasis;
import eternia.text.Voice;
import eternia.world.Loaded;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Cities put up statues of players who did something great. {@link eternia.land.Chronicle} tells {@link #deed} of every deed.
 * A city of the world carves the hero and unveils the statue the next morning; the people of a player's own settlement hand
 * the statue over as an item. No city plan is changed: {@code /statues off} puts back what stood there. See docs/STATUES.md.
 */
public final class Statues extends SavedData {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("eternia");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("eternia");
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "eternia");
    public static final DeferredBlock<StatueBlock> BLOCK = BLOCKS.registerBlock("hero_statue", StatueBlock::new, () -> BlockBehaviour.Properties.of().strength(3f, 1200f).sound(SoundType.STONE).noOcclusion().noLootTable().pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE));
    public static final DeferredItem<BlockItem> ITEM = ITEMS.registerSimpleBlockItem(BLOCK, p -> p.stacksTo(1).rarity(Rarity.RARE));
    public static final java.util.function.Supplier<BlockEntityType<StatueEntity>> ENTITY = ENTITIES.register("hero_statue", () -> new BlockEntityType<>(StatueEntity::new, BLOCK.get()));

    /** A place in a city: x and z on its plan, and where the hero looks (0 north, 1 east, 2 south, 3 west) before the plan is turned. */
    record Spot(int x, int z, int face) {}
    record City(Hero.Material material, String where, List<Spot> spots) {}
    /** Lawns beside the squares, found with tools/StatueSpots.java. In Veyr the heroes take the place of the four knights on the plaza. */
    static final Map<String, City> CITIES = Map.of(
        "veyr", new City(Hero.Material.MARBLE, "on the plaza", List.of(new Spot(-10, -10, 1), new Spot(9, -10, 3), new Spot(-10, 9, 1), new Spot(9, 9, 3))),
        "ordel", new City(Hero.Material.BRONZE, "by the market", List.of(new Spot(-27, -32, 2), new Spot(-44, -32, 3), new Spot(-48, -8, 1), new Spot(8, -22, 3))),
        "thessa", new City(Hero.Material.SANDSTONE, "above the harbour", List.of(new Spot(-10, -6, 1), new Spot(10, -6, 3), new Spot(-21, -13, 2), new Spot(21, -13, 2))),
        "keldran", new City(Hero.Material.IRON, "by the forge square", List.of(new Spot(-8, -16, 2), new Spot(8, -16, 3), new Spot(-5, 20, 1), new Spot(5, 32, 3))),
        "harth", new City(Hero.Material.OAK, "by the crossroads", List.of(new Spot(-24, -1, 1), new Spot(24, -1, 3), new Spot(-7, -23, 2), new Spot(7, -23, 2))),
        "serevan", new City(Hero.Material.SLATE, "by the square", List.of(new Spot(-7, 3, 0), new Spot(10, 3, 0), new Spot(-6, -31, 2), new Spot(25, -11, 3))));
    /** What a city of the world needs to hear before it lifts a hammer. One's own people are easier to impress. */
    static final int GREAT = 3;
    private static final long DAY = 24000;

    /** A statue in a city of the world. */
    static final class Stand {
        String city = ""; int spot; Hero hero; boolean veiled = true, gone; long ready, since;
        /** What stood there before, from the ground up, and the hedge in front of the plate if there was one. */
        List<BlockState> was = new ArrayList<>();
    }
    final List<Stand> stands = new ArrayList<>();
    /** Heroes of players' settlements: "number of the settlement:player". The statue itself may stand anywhere. */
    final Map<String, Hero> own = new java.util.TreeMap<>();
    /** Statues that wait for a player who was away. */
    final Map<UUID, List<CompoundTag>> waiting = new java.util.HashMap<>();
    boolean off;

    private static final SavedDataType<Statues> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "statues"), Statues::new, CompoundTag.CODEC.xmap(Statues::load, Statues::save), null);
    static Statues of(ServerLevel l) { return l.getServer().overworld().getDataStorage().computeIfAbsent(TYPE); }
    private static Statues load(CompoundTag t) {
        var o = new Statues(); o.off = t.getBooleanOr("off", false);
        for (var x : t.getListOrEmpty("stands")) if (x instanceof CompoundTag c && CITIES.get(c.getStringOr("city", "")) instanceof City city && c.getIntOr("spot", 0) < city.spots.size()) {
            var s = new Stand(); s.city = c.getStringOr("city", ""); s.spot = c.getIntOr("spot", 0); s.hero = Hero.load(c.getCompoundOrEmpty("hero")); s.veiled = c.getBooleanOr("veiled", false); s.gone = c.getBooleanOr("gone", false); s.ready = c.getLongOr("ready", 0); s.since = c.getLongOr("since", 0);
            for (var b : c.getListOrEmpty("was")) s.was.add(BlockState.CODEC.parse(NbtOps.INSTANCE, b).result().orElse(Blocks.AIR.defaultBlockState()));
            o.stands.add(s);
        }
        var own = t.getCompoundOrEmpty("own"); for (String k : own.keySet()) o.own.put(k, Hero.load(own.getCompoundOrEmpty(k)));
        var w = t.getCompoundOrEmpty("waiting"); for (String k : w.keySet()) { var all = new ArrayList<CompoundTag>(); for (var x : w.getListOrEmpty(k)) if (x instanceof CompoundTag c) all.add(c); o.waiting.put(UUID.fromString(k), all); }
        return o;
    }
    CompoundTag save() {
        var t = new CompoundTag(); t.putBoolean("off", off); var a = new ListTag();
        for (var s : stands) {
            var c = new CompoundTag(); c.putString("city", s.city); c.putInt("spot", s.spot); c.put("hero", s.hero.save()); c.putBoolean("veiled", s.veiled); c.putBoolean("gone", s.gone); c.putLong("ready", s.ready); c.putLong("since", s.since);
            var was = new ListTag(); for (var b : s.was) BlockState.CODEC.encodeStart(NbtOps.INSTANCE, b).result().ifPresent(was::add); c.put("was", was); a.add(c);
        }
        t.put("stands", a);
        var o = new CompoundTag(); own.forEach((k, h) -> o.put(k, h.save())); t.put("own", o);
        var w = new CompoundTag(); waiting.forEach((k, v) -> { var x = new ListTag(); x.addAll(v); w.put(k.toString(), x); }); t.put("waiting", w);
        return t;
    }
    /** For the launch test: whether everything comes back whole from a save. */
    boolean whole() { return load(save()).save().equals(save()); }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus); ITEMS.register(bus); ENTITIES.register(bus);
        var game = NeoForge.EVENT_BUS;
        game.addListener((ServerTickEvent.Post e) -> { if (e.getServer().getTickCount() % 20 == 13) second(e.getServer().overworld()); });
        game.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && !eternia.dev.Mock.is(p)) hand(p); });
        game.addListener((BreakBlockEvent e) -> {
            if (!(e.getPlayer() instanceof ServerPlayer p) || p.isCreative() || !(StatueBlock.entity(p.level(), e.getPos()) instanceof StatueEntity s) || s.keeper(p.getUUID())) return;
            e.setCanceled(true); p.sendOverlayMessage(Emphasis.CHAT.of("Only **" + (s.hero() == null ? "its owner" : s.hero().name) + "** or whoever put it here can take this statue."));
        });
        game.addListener(Statues::commands);
        TestMenu.add("World", "Put up a statue of me", "The nearest city carves you, as if you had defeated a dragon.", "statues raise @s sword defeated a dragon", TestMenu.CLOSE);
        TestMenu.add("World", "Unveil every statue", "No waiting for the next morning.", "statues unveil", TestMenu.CLOSE);
        TestMenu.add("World", "Give me a statue of myself", "To place anywhere.", "statues give @s banner built all this", TestMenu.CLOSE);
    }

    // ---- deeds ----

    /** How great a deed is: 0 deserves no statue, {@link #GREAT} and more one in a city of the world. */
    static int rank(String kind, String text) {
        return switch (kind.contains(":") ? kind.substring(0, kind.indexOf(':')) : kind) {
            case "boss" -> { int n = eternia.boss.BossSpec.levelOf(kind.substring(kind.indexOf(':') + 1)); yield n >= 70 ? 5 : n >= 35 ? 3 : 2; }
            case "slain" -> text.contains("a dragon") ? 4 : 5; case "volcano", "grown" -> 4; case "study" -> 3; case "raid" -> 2; case "city", "land" -> 1; default -> 0; };
    }
    static Hero.Pose pose(String kind) {
        return switch (kind.contains(":") ? kind.substring(0, kind.indexOf(':')) : kind) {
            case "volcano" -> Hero.Pose.STAFF; case "grown", "city" -> Hero.Pose.BANNER; case "study" -> Hero.Pose.BOOK; case "raid" -> Hero.Pose.SHIELD; case "land" -> Hero.Pose.SAPLING; case "story" -> Hero.Pose.LANTERN; default -> Hero.Pose.SWORD; };
    }
    public static void deed(ServerLevel l, String kind, UUID who, String name, String text, String brief, long day) {
        int rank = rank(kind, text); if (who == null || rank == 0 || of(l).off) return;
        var p = l.getServer().getPlayerList().getPlayer(who); if (p != null && eternia.dev.Mock.is(p)) return;
        if (Settle.proud(l, who) instanceof Map.Entry<Integer, String> home) proud(l, home, p, who, name, pose(kind), rank, text, brief, day);
        if (rank >= GREAT) carve(l, p, new Hero(p, who, name, pose(kind), rank, text, brief, day), null);
    }

    /** The cities that stand, the nearest to this player first. */
    private static List<String> near(ServerLevel l, ServerPlayer p) {
        var at = p != null && p.level() == l.getServer().overworld() ? p.blockPosition() : BlockPos.ZERO;
        return CITIES.keySet().stream().filter(c -> place(l, c, 0) != null).sorted(Comparator.comparingDouble(c -> place(l, c, 0).distSqr(at))).toList();
    }
    /** Where a statue stands; null until the city does. */
    static BlockPos place(ServerLevel l, String city, int spot) {
        if (TEST != null) return city.equals("veyr") ? TEST.east(spot * 3) : null;
        var s = CITIES.get(city).spots.get(spot); var o = l.getServer().overworld(); var t = Town.of(city);
        return t == null ? Capital.over(o, s.x, s.z) : t.over(o, s.x, s.z);
    }
    /** The launch test has no cities: it says where Veyr's places are. */
    static BlockPos TEST;
    private static Direction face(ServerLevel l, String city, int spot) { var t = Town.of(city); return Direction.from2DDataValue(CITIES.get(city).spots.get(spot).face + 2 + (t == null ? 0 : t.turned(l)) & 3); }

    /** The nearest city that has no statue of this hero yet puts one up. Returns where, or null. With {@code only}, that city and no other. */
    static Stand carve(ServerLevel l, ServerPlayer p, Hero h, String only) {
        var all = of(l); var towns = only == null ? near(l, p) : List.of(only); if (towns.isEmpty()) return null;
        for (String city : towns) {
            if (all.stands.stream().anyMatch(s -> s.city.equals(city) && h.id.equals(s.hero.id) && !s.gone)) continue;
            Stand to = null;
            for (int i = 0; i < CITIES.get(city).spots.size() && to == null; i++) { int n = i; if (all.stands.stream().noneMatch(s -> s.city.equals(city) && s.spot == n)) { to = new Stand(); to.city = city; to.spot = i; all.stands.add(to); } }
            if (to == null) to = victim(all, city, h); if (to == null) continue;
            to.hero = h; to.gone = false; veil(l, to); all.setDirty();
            if (p != null) Voice.CITY.say(Town.called(city) + " will not forget", "The masons are carving **a statue of you**. It is unveiled {+tomorrow morning}, " + CITIES.get(city).where + ".").from("City of " + Town.called(city)).to(p);
            return to;
        }
        // They stand everywhere already: the nearest plate gets another line, or the statue a better pose.
        for (var s : all.stands) if (s.city.equals(towns.getFirst()) && h.id.equals(s.hero.id) && !s.gone) {
            int was = s.hero.rank; if (!s.hero.also(h.pose, h.rank, h.text, h.brief, h.day)) return s; s.hero.look(p); if (was != s.hero.rank) veil(l, s); all.setDirty(); sync(l, s);
            if (p != null) Voice.CITY.say("A new line on your statue", "**" + Town.called(s.city) + "** wrote it down: " + h.text).from("City of " + Town.called(s.city)).to(p);
            return s;
        }
        return null;
    }
    /** A full city makes room: first a hero who stands in other cities too, then the smallest deed, then the oldest. */
    private static Stand victim(Statues all, String city, Hero h) {
        java.util.function.ToLongFunction<Stand> many = s -> Math.min(2, all.stands.stream().filter(x -> x.hero.id != null && x.hero.id.equals(s.hero.id) && !x.gone).count());
        long mine = all.stands.stream().filter(x -> h.id.equals(x.hero.id) && !x.gone).count();
        return all.stands.stream().filter(s -> s.city.equals(city)).filter(s -> s.gone || mine == 0 && many.applyAsLong(s) > 1 || s.hero.rank < h.rank || mine == 0 && s.hero.rank == h.rank)
            .min(Comparator.comparingInt((Stand s) -> s.gone ? 0 : 1).thenComparing(Comparator.comparingLong(many).reversed()).thenComparingInt(s -> s.hero.rank).thenComparingLong(s -> s.hero.day)).orElse(null);
    }
    private static void veil(ServerLevel l, Stand s) { long now = l.getServer().overworld().getOverworldClockTime(); s.veiled = true; s.ready = (now / DAY + 1) * DAY; s.since = l.getServer().overworld().getGameTime(); }

    /** The hero's own people carve too, and hand it over. */
    private static void proud(ServerLevel l, Map.Entry<Integer, String> home, ServerPlayer p, UUID who, String name, Hero.Pose pose, int rank, String text, String brief, long day) {
        var all = of(l); String key = home.getKey() + ":" + who; var h = all.own.get(key); all.setDirty();
        if (h != null) { h.also(pose, rank, text, brief, day); h.look(p); return; }
        h = new Hero(p, who, name, pose, rank, text, brief, day); all.own.put(key, h);
        all.waiting.computeIfAbsent(who, k -> new ArrayList<>()).add(h.save());
        if (p != null) { Voice.CITY.say("Your people carved you in stone", "**" + home.getValue() + "** is proud of you. {+Place the statue wherever you like.}").from(home.getValue()).to(p); hand(p); }
    }
    /** Gives a player the statues that wait for them. */
    private static void hand(ServerPlayer p) {
        var all = of(p.level()); var mine = all.waiting.remove(p.getUUID()); if (mine == null) return; all.setDirty();
        for (var t : mine) { var x = item(Hero.load(t)); p.getInventory().placeItemBackInInventory(x, net.minecraft.util.Prediction.SERVER_ONLY); }
    }
    static ItemStack item(Hero h) {
        var x = new ItemStack(ITEM.get()); if (h == null) return x;
        var t = new CompoundTag(); t.put("hero", h.save()); x.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(ENTITY.get(), t));
        x.set(DataComponents.ITEM_NAME, Component.literal("Statue of " + h.name)); x.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(Component.literal("who " + h.brief).withStyle(net.minecraft.ChatFormatting.GRAY))));
        return x;
    }

    // ---- what stands in the cities ----

    private static void second(ServerLevel l) {
        var all = of(l); if (all.stands.isEmpty()) return; long now = l.getOverworldClockTime(), real = l.getGameTime();
        for (var s : List.copyOf(all.stands)) {
            if (s.veiled && !s.gone && place(l, s.city, s.spot) != null && (now >= s.ready || real - s.since >= DAY)) unveil(l, s);
            sync(l, s);
        }
    }
    static void unveil(ServerLevel l, Stand s) {
        s.veiled = false; of(l).setDirty(); var at = place(l, s.city, s.spot); var h = s.hero; if (at == null) return;
        if (Loaded.at(l, at)) {
            l.sendParticles(ParticleTypes.CLOUD, at.getX() + .5, at.getY() + 2, at.getZ() + .5, 40, .5, .9, .5, .05); l.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + .5, at.getY() + 2, at.getZ() + .5, 24, .9, 1, .9, 0);
            l.playSound(null, at, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 1.5f, .7f); l.playSound(null, at, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2, 1);
        }
        for (var p : l.getServer().getPlayerList().getPlayers()) {
            boolean me = p.getUUID().equals(h.id); if (!me && (p.level() != l || p.blockPosition().distSqr(at) > 96 * 96)) continue;
            Voice.CITY.say(me ? "Your statue is unveiled!" : "A statue of " + h.name + " is unveiled", h.text + " It stands **" + CITIES.get(s.city).where + "** of " + Town.called(s.city) + ", at **" + at.getX() + ", " + at.getZ() + "**.").from("City of " + Town.called(s.city)).to(p);
        }
    }
    /** Brings the blocks in line with what should stand there, once somebody is near enough for the land to be loaded. */
    static void sync(ServerLevel l, Stand s) {
        var at = place(l, s.city, s.spot); if (at == null || !Loaded.at(l, at) || !Loaded.at(l, at.relative(face(l, s.city, s.spot)))) return; int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
        if (s.gone) {
            var front = at.relative(face(l, s.city, s.spot)); if (s.was.size() > 3 && l.getBlockState(front).isAir()) l.setBlock(front, s.was.get(3), flags);
            if (l.getBlockState(at).is(BLOCK.get())) for (int i = 2; i >= 0; i--) l.setBlock(at.above(i), i < s.was.size() ? s.was.get(i) : Blocks.AIR.defaultBlockState(), flags);
            of(l).stands.remove(s); of(l).setDirty(); return;
        }
        var want = BLOCK.get().defaultBlockState().setValue(StatueBlock.MATERIAL, CITIES.get(s.city).material).setValue(StatueBlock.FACING, face(l, s.city, s.spot)).setValue(StatueBlock.VEILED, s.veiled);
        if (!l.getBlockState(at).is(BLOCK.get())) { s.was = new ArrayList<>(); for (int i = 0; i < 3; i++) s.was.add(l.getBlockState(at.above(i))); of(l).setDirty(); }
        var front = at.relative(face(l, s.city, s.spot)); var hedge = l.getBlockState(front);   // the gardener makes way for the plate
        if (BuiltInRegistries.BLOCK.getKey(hedge.getBlock()).getPath().equals("trimmed_hedge")) { if (s.was.size() == 3) s.was.add(hedge); l.setBlock(front, Blocks.AIR.defaultBlockState(), flags); of(l).setDirty(); }
        for (int i = 0; i < 3; i++) { var b = want.setValue(StatueBlock.PART, i); if (l.getBlockState(at.above(i)) != b) l.setBlock(at.above(i), b, flags); }
        if (l.getBlockEntity(at) instanceof StatueEntity e && (e.hero() == null || !e.city() || !e.hero().save().equals(s.hero.save()))) e.show(Hero.load(s.hero.save()), true);
    }

    // ---- what players do with them ----

    private static Stand stand(ServerLevel l, BlockPos foot) { for (var s : of(l).stands) if (foot.equals(place(l, s.city, s.spot))) return s; return null; }
    static void read(ServerPlayer p, StatueEntity e) {
        var h = e.hero(); var l = p.level();
        if (h == null) { p.sendOverlayMessage(Emphasis.CHAT.of("**An empty plinth.** Statues are made for great deeds: **/statues** tells more.")); return; }
        if (e.getBlockState().getValue(StatueBlock.VEILED)) { Voice.CITY.line("**A sheet covers it.** It is unveiled {+tomorrow morning}. Somebody did something great.").to(p); return; }
        if (!e.city()) for (var now : of(l).own.entrySet()) {   // their own people keep adding to the plate
            if (!now.getKey().endsWith(":" + h.id) || !now.getValue().text.equals(h.text) && !now.getValue().more.contains(h.text)) continue;
            var fresh = Hero.load(now.getValue().save()); fresh.flowers.clear(); fresh.flowers.addAll(h.flowers); if (!fresh.save().equals(h.save())) e.show(fresh, false); break;
        }
        h = e.hero(); Voice.CITY.say(h.name, h.story() + (h.flowers.isEmpty() && !p.getUUID().equals(h.id) ? "\n**Bring a flower** for a little luck." : "")).from("Carved in the plate").to(p);
    }
    /** A flower for a hero: a little luck once a day, and the hero hears of it. */
    static void flower(ServerPlayer p, StatueEntity e, ItemStack x) {
        var h = e.hero(); var l = p.level(); if (h == null) return;
        if (p.getUUID().equals(h.id)) { p.sendOverlayMessage(Emphasis.CHAT.of("Flowers for yourself? **Everybody is looking.**")); return; }
        var all = p.getPersistentData(); var kept = all.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG); long day = l.getServer().overworld().getGameTime() / DAY + 1;
        if (kept.getLongOr("eternia_statue_flower", 0) == day) { p.sendOverlayMessage(Emphasis.CHAT.of("One flower a day is enough.")); return; }
        kept.putLong("eternia_statue_flower", day); all.put(Player.PERSISTED_NBT_TAG, kept);
        String flower = BuiltInRegistries.ITEM.getKey(x.getItem()).toString(); if (!p.isCreative()) x.shrink(1);
        if (e.city() && stand(l, e.getBlockPos()) instanceof Stand s) { s.hero.flower(flower); of(l).setDirty(); sync(l, s); } else { h.flower(flower); e.changed(); }
        p.addEffect(new MobEffectInstance(MobEffects.LUCK, 20 * 600)); var at = e.getBlockPos();
        l.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + .5, at.getY() + 1.2, at.getZ() + .5, 10, .5, .2, .5, 0); l.playSound(null, at, SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.BLOCKS, 1, 1);
        p.sendOverlayMessage(Emphasis.CHAT.of("You lay it at **" + h.name + "'s** feet. {+A little luck for 10 minutes.}"));
        var hero = l.getServer().getPlayerList().getPlayer(h.id); if (hero != null) Voice.FOLK.line("**I left a flower at your statue.** People still remember that you " + h.brief + ".").by(p).to(hero);
    }
    /** What somebody in this city says about the statues there, or null. */
    public static String gossip(ServerLevel l, String city, RandomSource r) {
        var here = of(l).stands.stream().filter(s -> s.city.equals(city) && !s.gone).toList(); if (here.isEmpty()) return null;
        var s = here.get(r.nextInt(here.size())); String n = "**" + s.hero.name + "**", where = CITIES.get(city).where;
        if (s.veiled) return new String[] {"The masons are at it again, " + where + ". **A new statue!** They won't say who it is, but I saw the nose.", "Don't lift the sheet! They unveil it **tomorrow morning**."}[r.nextInt(2)];
        return new String[] {"Have you seen the statue of " + n + "? It stands " + where + ". That is the one who " + s.hero.brief + ".", "I wipe the pigeon off " + n + "'s head every morning. An honour, they told me.", "My boy stood next to " + n + "'s statue all day yesterday, pulling the same face.",
            "We meet at " + n + ", as always. The statue, I mean. " + where.substring(0, 1).toUpperCase(Locale.ROOT) + where.substring(1) + ".", "Lay a flower at " + n + "'s feet before you travel. **It brings luck.** My aunt swears by it."}[r.nextInt(5)];
    }

    // ---- commands ----

    private static String list(ServerLevel l) {
        var all = of(l); if (all.off) return "**The cities put up no statues** in this world.";
        var out = new StringBuilder();
        for (var s : all.stands) { var at = place(l, s.city, s.spot); if (at == null || s.gone) continue; out.append("\n**").append(Town.called(s.city)).append("**, at ").append(at.getX()).append(", ").append(at.getZ()).append(": ").append(s.veiled ? "{+a new one, still covered}" : "**" + s.hero.name + "**, who " + s.hero.brief); }
        return (out.isEmpty() ? "**No statue stands yet.**" : "**Statues of heroes**" + out) + "\nDefeat a **dragon** or a **mythical beast**, calm a **volcano**, build a **City** or be the **first** to understand a late technology, and the nearest city carves you.";
    }
    private static void commands(RegisterCommandsEvent e) {
        var who = Commands.argument("player", EntityArgument.player());
        com.mojang.brigadier.suggestion.SuggestionProvider<net.minecraft.commands.CommandSourceStack> poses = (c, b) -> { for (var p : Hero.Pose.values()) b.suggest(p.name().toLowerCase(Locale.ROOT)); return b.buildFuture(); };
        e.getDispatcher().register(Commands.literal("statues").executes(c -> { String said = list(c.getSource().getLevel()); c.getSource().sendSuccess(() -> Emphasis.CHAT.of(said), false); return 1; })
            .then(admin("raise").then(Commands.argument("player", EntityArgument.player()).then(Commands.argument("pose", StringArgumentType.word()).suggests(poses).then(Commands.argument("did", StringArgumentType.greedyString()).executes(c -> {
                var h = honour(c); if (h == null) { c.getSource().sendFailure(Component.literal("No such pose.")); return 0; }
                var l = c.getSource().getLevel(); var s = of(l).off ? null : carve(l, EntityArgument.getPlayer(c, "player"), h, null);
                if (s == null) { c.getSource().sendFailure(Component.literal("No city can put it up. Use /statues give for one you place yourself.")); return 0; }
                sync(l.getServer().overworld(), s); var at = place(l, s.city, s.spot); c.getSource().sendSuccess(() -> Emphasis.CHAT.of("**" + Town.called(s.city) + "** carves **" + h.name + "**, at " + at.getX() + ", " + at.getZ() + ". **/statues unveil** shows it at once."), true); return 1;
            })))))
            .then(admin("give").then(who.then(Commands.argument("pose", StringArgumentType.word()).suggests(poses).then(Commands.argument("did", StringArgumentType.greedyString()).executes(c -> {
                var h = honour(c); if (h == null) { c.getSource().sendFailure(Component.literal("No such pose.")); return 0; }
                var p = c.getSource().getPlayer() != null ? c.getSource().getPlayer() : EntityArgument.getPlayer(c, "player"); var x = item(h); p.getInventory().placeItemBackInInventory(x, net.minecraft.util.Prediction.SERVER_ONLY); return 1;
            })))))
            .then(admin("unveil").executes(c -> { var l = c.getSource().getServer().overworld(); int n = 0; for (var s : List.copyOf(of(l).stands)) if (s.veiled && !s.gone) { unveil(l, s); sync(l, s); n++; } int m = n; c.getSource().sendSuccess(() -> Component.literal(m + " unveiled."), true); return n; }))
            .then(admin("remove").executes(c -> {
                var l = c.getSource().getServer().overworld(); var at = BlockPos.containing(c.getSource().getPosition());
                var s = of(l).stands.stream().filter(x -> !x.gone && place(l, x.city, x.spot) instanceof BlockPos q && q.distSqr(at) < 100).min(Comparator.comparingDouble(x -> place(l, x.city, x.spot).distSqr(at))).orElse(null);
                if (s == null) { c.getSource().sendFailure(Component.literal("Stand beside the statue, within 10 blocks.")); return 0; }
                s.gone = true; sync(l, s); c.getSource().sendSuccess(() -> Component.literal("The statue of " + s.hero.name + " is gone."), true); return 1; }))
            .then(admin("off").executes(c -> { var l = c.getSource().getServer().overworld(); var all = of(l); all.off = true; all.setDirty(); for (var s : List.copyOf(all.stands)) { s.gone = true; sync(l, s); } c.getSource().sendSuccess(() -> Emphasis.CHAT.of("**No more statues.** The ones in the cities go as soon as somebody comes near. **/statues on** brings new ones."), true); return 1; }))
            .then(admin("on").executes(c -> { var all = of(c.getSource().getLevel()); all.off = false; all.setDirty(); c.getSource().sendSuccess(() -> Component.literal("Great deeds get statues again."), true); return 1; })));
    }
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> admin(String name) { return Commands.literal(name).requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)); }
    /** A hero by order of whoever runs the world: "won the first tournament". */
    private static Hero honour(com.mojang.brigadier.context.CommandContext<net.minecraft.commands.CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var p = EntityArgument.getPlayer(c, "player"); var pose = Hero.Pose.of(StringArgumentType.getString(c, "pose")); String did = StringArgumentType.getString(c, "did").replaceAll("[*{}§\\p{Cntrl}]", "").strip(); if (pose == null || did.isEmpty()) return null;
        if (did.length() > 120) did = did.substring(0, 120);
        return new Hero(p, p.getUUID(), p.getGameProfile().name(), pose, 9, "**" + p.getGameProfile().name() + "** " + did + (did.matches(".*[.!?]") ? "" : "."), did, p.level().getServer().overworld().getOverworldClockTime() / DAY + 1);
    }
}
