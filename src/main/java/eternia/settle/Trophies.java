package eternia.settle;

import eternia.boss.BossSpec;
import eternia.boss.Spoils;
import eternia.world.Loaded;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Trophy Hall of a settlement: one trophy of every boss its people have beaten. It makes them proud and raiders
 * careful. The settlement only remembers which trophies were given; what hangs in the hall is a picture of that, so it
 * can't be taken, dropped or doubled. PROVISIONAL BALANCE: every number.
 */
final class Trophies {
    private Trophies() {}
    static final String PLAN = "trophies", MARK = "eternia_trophy";
    /** Mood for the first trophy, for each further one and at most; the part of raiders that one trophy keeps away, and all together. */
    static final int FIRST = 3, EACH = 1, MOST = 12; static final double SCARE = .03, SCARED = .45;

    // ---- the building ----
    private static final int W = 12, D = 14;
    /** The same cell in the drawing and in the finished plan: how far {@link Plans} moved it. */
    private static final BlockPos WORK = new BlockPos(4, 1, 8);
    /** Where a trophy hangs, as cells of the drawing before it is put in place: the best one first, over the dais at the back. */
    private static final List<Vec3> SPOTS = spots();
    private static List<Vec3> spots() {
        var out = new ArrayList<Vec3>(); out.add(new Vec3(6, 3.7, 2));
        for (int z = 3; z <= 11; z += 2) { out.add(new Vec3(2, 2.5, z)); out.add(new Vec3(10, 2.5, z)); }
        for (int z = 2; z <= 12; z += 2) { out.add(new Vec3(1.1, 4.65, z)); out.add(new Vec3(10.9, 4.65, z)); }
        return out;
    }
    static void draw(Map<String, Consumer<Draft>> to) {
        to.put(PLAN, d -> {
            var x = Direction.Axis.X; var y = Direction.Axis.Y;
            d.floor(0, 0, W, D, true); d.walls(0, 0, W, D, 1, 6, true); d.braces(0, 0, W, D); d.gable(0, 0, W, D, 6, true);
            for (int i : new int[] {0, W}) for (int z : new int[] {5, 9}) d.window(i, 3, z, i == 0 ? Direction.WEST : Direction.EAST);
            for (int i : new int[] {2, 10}) d.window(i, 3, D, Direction.SOUTH);
            d.door(6, D, Direction.SOUTH); d.porch(6, D, 4);
            for (int i : new int[] {4, 8}) { d.set(i, 4, D + 1, Draft.face(d.p.cloth() + "_wall_banner", Direction.SOUTH)); d.set(i, 1, D + 1, d.wall()); d.set(i, 0, D + 1, d.stone(i, 0, D + 1)); d.set(i, 2, D + 1, "lantern"); }
            // Pedestals along the carpet, brackets on the walls over them, and the dais for the best of all.
            for (int z = 3; z <= 11; z += 2) for (int i : new int[] {2, 10}) { d.set(i, 1, z, "chiseled_stone_bricks"); }
            for (int z = 2; z <= 12; z += 2) for (int i : new int[] {1, W - 1}) d.set(i, 4, z, Draft.b(d.p.edge() + "_trapdoor").setValue(BlockStateProperties.HORIZONTAL_FACING, i == 1 ? Direction.EAST : Direction.WEST).setValue(BlockStateProperties.HALF, net.minecraft.world.level.block.state.properties.Half.BOTTOM));
            for (int z = 4; z <= D - 1; z++) for (int i = 5; i <= 7; i++) d.set(i, 1, z, i == 6 ? d.p.cloth() + "_carpet" : "white_carpet");
            for (int i = 4; i <= 8; i++) for (int z = 1; z <= 3; z++) d.set(i, 1, z, z == 3 ? d.stair(d.p.stone(), Direction.NORTH, false) : Draft.b("stone_bricks"));
            d.set(6, 2, 2, "chiseled_stone_bricks"); for (int i : new int[] {4, 8}) { d.set(i, 2, 1, d.wall()); d.set(i, 3, 1, "lantern"); }
            for (int i : new int[] {5, 7}) d.set(i, 4, 1, Draft.face(d.p.cloth() + "_wall_banner", Direction.SOUTH));
            for (int z : new int[] {4, 8, 12}) { for (int i = 1; i < W; i++) d.set(i, 6, z, d.beam(x)); for (int i : new int[] {3, 9}) d.set(i, 5, z, Draft.hung("lantern")); }
            d.work = WORK;
        });
    }
    private static Vec3 spot(Settlement s, Settlement.Site x, int n) {
        var cell = SPOTS.get(n); var work = s.plan(x).work();
        var at = new Vec3(cell.x - WORK.getX() + work.getX(), cell.y, cell.z - WORK.getZ() + work.getZ());
        for (int i = 0; i < (x.turn & 3); i++) at = new Vec3(-at.z, at.y, at.x);
        return Vec3.atLowerCornerOf(x.at).add(at.x + .5, at.y, at.z + .5);
    }

    // ---- what it does ----
    static Settlement.Site hall(Settlement s) { for (var x : s.sites) if (x.works() && x.plan.equals(PLAN)) return x; return null; }
    /** How many trophies count now: none without a hall that stands. */
    static int count(Settlement s) { return hall(s) == null ? 0 : s.trophies.size(); }
    static int mood(Settlement s) { int n = count(s); return n == 0 ? 0 : Math.min(MOST, FIRST + EACH * (n - 1)); }
    /** What is left of a band of raiders once they hear what hangs here. */
    static int raiders(Settlement s, int band) { return (int) Math.max(1, Math.round(band * (1 - Math.min(SCARED, SCARE * count(s))))); }
    private static BossSpec boss(String item) { return Spoils.boss(stack(item)); }
    private static ItemStack stack(String item) { return new ItemStack(Rules.item(item)); }

    /** Gives the trophy in this hand to the settlement. False when it is no trophy, so that the click does something else. */
    static boolean give(ServerPlayer p, Settlement s, ItemStack held) {
        if (!Spoils.trophy(held) || s.ruined || !s.friend(p.getUUID())) return false;
        var hall = hall(s); var b = Spoils.boss(held); String id = BuiltInRegistries.ITEM.getKey(held.getItem()).toString(), name = held.getHoverName().getString();
        if (hall == null) { Wand.say(p, s.stage < Rules.KINDS.get(PLAN).stage() ? "A **Village** can build a **Trophy Hall** for this." : "Build a **Trophy Hall** for this first."); return true; }
        if (s.trophies.contains(id)) { Wand.say(p, "A trophy of **" + b.name + "** hangs here already. Keep this one for a **forged weapon**."); return true; }
        int coins = 20 + 2 * b.level(); held.consume(1, p); s.trophies.add(id); s.trophies.sort(Comparator.comparingInt((String t) -> -boss(t).level()));
        String line = "**" + p.getGameProfile().name() + "** hung up **" + name + "**, from **" + b.name + "**, level " + b.level() + ".";
        s.write(p.level(), line); s.tell(line); eternia.economy.Money.reward(p, coins);
        for (var q : Life.players(p.level(), s)) eternia.text.Voice.CITY.say("A new trophy!", line + " {+Mood +" + mood(s) + "}, and {+" + (int) Math.round(100 * Math.min(SCARED, SCARE * count(s))) + "% fewer raiders}." + (q == p ? " Your people collected {+" + eternia.economy.Money.format(coins) + "} for you." : "")).from(s.name).to(q);
        p.level().playSound(null, hall.at, SoundEvents.VILLAGER_CELEBRATE, SoundSource.NEUTRAL, 1, 1); p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.PLAYERS, 1, .8f);
        show(p.level(), s); Settlements.of(p.level()).setDirty(); return true;
    }
    /** A click anywhere in the hall with a trophy in hand hangs it up. */
    static boolean click(ServerPlayer p, BlockPos at, ItemStack held) {
        if (!Spoils.trophy(held)) return false;
        for (var s : Settlements.of(p.level()).all) for (var x : s.sites) if (x.done && x.plan.equals(PLAN) && s.near(at, 20) && box(s, x).contains(Vec3.atCenterOf(at))) return give(p, s, held);
        return false;
    }
    private static AABB box(Settlement s, Settlement.Site x) {
        var plan = s.plan(x); BlockPos a = x.world(plan.low()), b = x.world(plan.high()), lo = BlockPos.min(a, b), hi = BlockPos.max(a, b);
        return new AABB(lo.getX(), lo.getY(), lo.getZ(), hi.getX() + 1, hi.getY() + 1, hi.getZ() + 1);
    }

    /** Makes what hangs in the halls match what the settlement remembers. Once a second while somebody is near. */
    static void show(ServerLevel l, Settlement s) {
        var main = hall(s);
        for (var x : s.sites) {
            if (!x.plan.equals(PLAN) || !Crew.loaded(l, s, x) || !l.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.containing(x.at).pack())) continue;
            var box = box(s, x); if (!l.hasNearbyAlivePlayer(x.at.getX(), x.at.getY(), x.at.getZ(), 64)) continue;
            var there = new java.util.HashMap<String, Display.ItemDisplay>();
            for (var e : l.getEntitiesOfClass(Display.ItemDisplay.class, box, e -> e.entityTags().contains(MARK))) { String t = e.entityTags().stream().filter(k -> k.startsWith(MARK + ":")).findFirst().orElse(""); if (there.putIfAbsent(t, e) != null) e.discard(); }
            if (x == main) for (int i = 0; i < Math.min(SPOTS.size(), s.trophies.size()); i++) { String t = MARK + ":" + i + ":" + s.trophies.get(i); if (there.remove(t) == null) hang(l, spot(s, x, i), s.trophies.get(i), i == 0 ? 1.3f : .8f, t); }
            there.values().forEach(Display::discard);
        }
    }
    /** Takes the pictures down, when a hall is taken off the list. */
    static void clear(ServerLevel l, Settlement s, Settlement.Site x) { if (x.plan.equals(PLAN) && Loaded.column(l, x.at)) for (var e : l.getEntitiesOfClass(Display.ItemDisplay.class, box(s, x), e -> e.entityTags().contains(MARK))) e.discard(); }
    private static void hang(ServerLevel l, Vec3 at, String item, float size, String tag) {
        var d = EntityTypes.ITEM_DISPLAY.create(l, EntitySpawnReason.EVENT); if (d == null) return;
        try {
            var t = net.minecraft.nbt.TagParser.parseCompoundFully("{billboard:\"vertical\",brightness:{sky:12,block:12},view_range:0.5f,transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[" + size + "f," + size + "f," + size + "f]}}");
            t.put("item", ItemStack.CODEC.encodeStart(l.registryAccess().createSerializationContext(NbtOps.INSTANCE), stack(item)).getOrThrow());
            d.load(TagValueInput.create(ProblemReporter.DISCARDING, l.registryAccess(), t));
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException bad) { throw new IllegalStateException(bad); }
        d.setUUID(java.util.UUID.randomUUID()); d.addTag(MARK); d.addTag(tag); d.setPos(at.x, at.y, at.z); l.addFreshEntity(d);
    }
    /** Playtest: one trophy of so many bosses, spread over the ladder. */
    static int fill(ServerLevel l, Settlement s, int n) {
        var all = new ArrayList<String>(); for (var b : BossSpec.all()) for (var i : b.loot()) if (Spoils.trophy(new ItemStack(i))) all.add(BuiltInRegistries.ITEM.getKey(i).toString());
        for (int i = 0; i < Math.min(n, all.size()); i++) { String t = all.get(i * all.size() / Math.min(n, all.size())); if (!s.trophies.contains(t)) s.trophies.add(t); }
        s.trophies.sort(Comparator.comparingInt((String t) -> -boss(t).level())); show(l, s); return s.trophies.size();
    }

    static void test(ServerLevel l, ServerPlayer p, ServerPlayer stranger, Settlement s, BlockPos mid) {
        check(Spoils.trophy(stack("eternia:toll_box")) && !Spoils.trophy(stack("eternia:troll_hide")), "what a trophy is");
        var box = stack("eternia:toll_box"); check(give(p, s, box) && box.getCount() == 1 && s.trophies.isEmpty(), "a trophy without a hall is gone");
        check(Desk.pitch(l, s, PLAN), "no room for the Trophy Hall"); while (Crew.busy(s) instanceof Settlement.Site x) { for (var k : Stuff.values()) s.stuff[k.ordinal()] = 600; check(Crew.step(l, s, x), "the Trophy Hall is stuck at " + s.plan(x).cells().get(Math.min(x.cursor, s.plan(x).cells().size() - 1))); }
        var hall = hall(s); check(hall != null && count(s) == 0 && mood(s) == 0 && raiders(s, 12) == 12, "an empty hall does something"); l.waitForEntities(net.minecraft.world.level.ChunkPos.containing(hall.at), 2);
        p.snapTo(hall.at.getX() + .5, hall.at.getY() + 1, hall.at.getZ() + .5);
        check(!give(stranger, s, box), "a stranger gives"); check(click(p, hall.world(new BlockPos(0, 1, -6)), box) && box.isEmpty() && count(s) == 1 && mood(s) == FIRST, "the trophy was not hung up");
        var again = stack("eternia:toll_box"); give(p, s, again); check(again.getCount() == 1 && count(s) == 1, "one boss counts twice");
        give(p, s, stack("eternia:graduation_cap")); check(s.trophies.getFirst().equals("eternia:graduation_cap"), "the best is not first");
        for (int i = 0; i < 3; i++) show(l, s); int hang = l.getEntitiesOfClass(Display.ItemDisplay.class, box(s, hall), e -> e.entityTags().contains(MARK)).size(); check(hang == 2, hang + " pictures of 2 trophies");
        fill(l, s, 99); check(s.trophies.size() > 40 && mood(s) == MOST && raiders(s, 20) == 11 && raiders(s, 1) == 1, s.trophies.size() + " trophies give " + mood(s) + " and leave " + raiders(s, 20) + " of 20 raiders");
        for (int i = 0; i < SPOTS.size(); i++) { var at = BlockPos.containing(spot(s, hall, i)); check(box(s, hall).contains(spot(s, hall, i)) && l.getBlockState(at).getCollisionShape(l, at).isEmpty() || l.getBlockState(at).is(net.minecraft.tags.BlockTags.TRAPDOORS), "trophy " + i + " hangs inside " + l.getBlockState(at)); }
        Crew.look(l, s, hall); check(hall.damage == 0, "the hall lacks something"); hall.damage = 1; check(count(s) == 0, "a ruined hall counts"); show(l, s); check(l.getEntitiesOfClass(Display.ItemDisplay.class, box(s, hall), e -> e.entityTags().contains(MARK)).isEmpty(), "trophies hang in the air"); hall.damage = 0;
        clear(l, s, hall); Crew.drop(s, hall); s.trophies.clear(); p.snapTo(mid.getX() + .5, mid.getY(), mid.getZ() + 2.5);
    }
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
}
