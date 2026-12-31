package eternia.city.ordel;

import eternia.folk.Cast;
import eternia.folk.Citizen;
import eternia.folk.Folks;
import eternia.folk.People;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Who lives in Ordel and where. The same people as in Veyr, {@link Citizen}s with a day of their own, but another list and
 * other streets. Every place begins with "ordel_", which is how the rest of the mod tells the two cities apart.
 */
public final class Ordelians implements Citizen.Town {
    private Ordelians(Citizen.Town veyr) { this.veyr = veyr; }
    private final Citizen.Town veyr;
    static final String OURS = "ordel_";
    /** A place that one person fills. {@code family} people share a name and a home. Spots are those of the plan. */
    record Slot(String id, String role, int[] home, int[] work, String family, int seat) {}
    private static final int EVERY = 10, AT_ONCE = 4, PATIENCE = 200;
    private static Map<String, Slot> slots;
    private static List<Slot> order;

    static final class Roster extends SavedData {
        static final SavedDataType<Roster> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "ordelians"), Roster::new, CompoundTag.CODEC.xmap(Roster::load, Roster::save), null);
        record Entry(UUID id, BlockPos at) {}
        final Map<String, Entry> all = new HashMap<>();
        final Map<String, Long> missing = new HashMap<>();
        int next;
        static Roster load(CompoundTag t) {
            var r = new Roster();
            for (String k : t.keySet()) { var e = t.getCompoundOrEmpty(k); r.all.put(k, new Entry(new UUID(e.getLongOr("a", 0), e.getLongOr("b", 0)), BlockPos.of(e.getLongOr("at", 0)))); }
            return r;
        }
        CompoundTag save() {
            var t = new CompoundTag();
            all.forEach((k, e) -> { var c = new CompoundTag(); c.putLong("a", e.id.getMostSignificantBits()); c.putLong("b", e.id.getLeastSignificantBits()); c.putLong("at", e.at.asLong()); t.put(k, c); });
            return t;
        }
    }
    private static Roster roster(ServerLevel l) { return l.getServer().overworld().getDataStorage().computeIfAbsent(Roster.TYPE); }

    /** After Veyr's own people, whose town goes on answering for them. */
    public static void register() {
        Citizen.town = new Ordelians(Citizen.town);
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> { if (e.getLevel() instanceof ServerLevel l && l.dimension() == Level.OVERWORLD) tick(l); });
    }

    // ---- the list ----

    private static int[] in(String place) { var p = OrdelPlan.get().places.get(place); if (p == null) throw new IllegalStateException("Ordel has no " + place); return p.in(); }
    private static int[] door(String place) { return OrdelPlan.get().places.get(place).door(); }
    private static int[] beside(String place, int dx, int dz) { var p = in(place); return new int[] {p[0] + dx, p[1] + dz}; }
    private static void one(String id, String role, int[] at) { order.add(new Slot(OURS + id, role, at, at, "", 0)); }
    /** Someone from cast_ordel.json. Those who go about sleep where {@code home} is. */
    private static void named(String id, int[] at, int[] home) { var c = Cast.PEOPLE.get(id); order.add(new Slot(c.slot(), c.role(), home, at, "", 0)); }
    private static void named(String id, int[] at) { named(id, at, at); }

    static synchronized List<Slot> all() {
        if (order != null) return order;
        var plan = OrdelPlan.get(); order = new ArrayList<>();
        // Two grown people in every home and a child in every second one.
        String[] jobs = {"resident", "farmer", "porter", "resident", "farmer", "sailor", "gardener", "resident", "farmer", "resident"};
        int n = 0;
        for (int h = 0; h < plan.homes.size(); h++) {
            String home = plan.homes.get(h), family = OURS + home;
            for (int i = 0; i < 2; i++, n++) order.add(new Slot(family + "_" + i, jobs[n % jobs.length], in(home), job(jobs[n % jobs.length], n), family, i));
            if (h % 2 == 0) order.add(new Slot(family + "_child", "child", in(home), in(home), family, 2));
        }
        // The Commons: the steward, the clerk, the examiner and the magistrate, each at their own table.
        named("damar", beside("commons", 0, 2)); named("edrin", in("registry")); named("rovan", in("treasury")); named("kess", beside("commons", 0, -4)); named("aven", beside("washhouse", 0, -4));
        named("tavia", in("waterwrights")); named("del", in("carriers")); named("jassa", in("seedhouse")); named("brin", in("mill")); named("rysa", in("reserve")); named("halla", in("kitchen"));
        named("vesna", in("clinic")); named("meret", in("college")); named("silas", in("dispensary")); named("cale", in("laboratory")); named("nell", in("mutual")); named("olla", in("bakery"));
        named("leth", in("fish1")); named("una", in("inn")); named("fenrik", in("guild")); named("bren", in("watch")); named("ternwick", door("stage"), in("home20"));
        // Behind the other counters.
        String[] desks = {"bank", "banker", "smithy", "smith", "wagons", "wagoner", "books", "bookseller", "tailor", "tailor", "kiln", "potter", "school", "teacher", "wheelwright", "wheelwright", "boathouse", "boatwright", "ward", "healer",
            "weigh", "weigher", "fish0", "fishmonger", "fish2", "fishmonger", "granary", "porter", "warehouse0", "porter", "warehouse1", "porter",
            "stall0", "greengrocer", "stall1", "fishmonger", "stall2", "baker", "stall3", "tailor", "stall4", "apothecary", "stall5", "dairymaid", "stall6", "potter"};
        for (int i = 0; i < desks.length; i += 2) one(desks[i], desks[i + 1], in(desks[i]));
        for (int i = 0; i < plan.posts.size(); i++) one("post" + i, "guard", plan.posts.get(i));
        for (int i = 0; i < 3; i++) one("patrol" + i, "guard", door("crossing"));
        var map = new LinkedHashMap<String, Slot>();
        for (var s : order) if (map.put(s.id, s) != null) throw new IllegalStateException("two people for " + s.id);
        slots = map;
        return order;
    }
    /** A few steps from the others who go to the same place, still on the street. */
    private static int[] job(String role, int n) {
        var c = OrdelPlan.get().c; int[] at = spot(role, n); int turn = n * 5 % 8;
        for (int i = 0; i < 8; i++) {
            int a = (turn + i) % 8, x = at[0] + new int[] {2, 1, 0, -1, -2, -1, 0, 1}[a], z = at[1] + new int[] {0, 1, 2, 1, 0, -1, -2, -1}[a];
            if (c.street(x, z) && c.free(x, c.ground(x, z) + 1, z) && c.ground(x, z) == c.ground(at[0], at[1])) return new int[] {x, z};
        }
        return at;
    }
    private static int[] spot(String role, int n) {
        var plan = OrdelPlan.get();
        String[] shops = {"market", "bakery", "washhouse", "mutual", "books", "carriers", "stall3", "seedhouse", "wheelwright"}, loads = {"carriers", "granary", "weigh", "warehouse0", "warehouse1", "mill"};
        return switch (role) {
            case "farmer" -> plan.fields.get(n * 7 % plan.fields.size()); case "gardener" -> n % 3 == 0 ? door("ward") : n % 3 == 1 ? door("clinic") : plan.greens.get(n % plan.greens.size());
            case "sailor" -> switch (n / 10 % 4) { case 0 -> door("boathouse"); case 1 -> in("quay"); case 2 -> door("fish0"); default -> door("weigh"); }; case "porter" -> door(loads[n % loads.length]); default -> door(shops[n % shops.length]);
        };
    }

    // ---- keeping them there ----

    private static void tick(ServerLevel l) {
        if (l.getGameTime() % EVERY != 0 || !Ordel.ready(l)) return;
        var list = all(); var r = roster(l);
        for (int i = 0; i < AT_ONCE; i++) {
            if (r.next >= list.size()) r.next = 0;
            var s = list.get(r.next++); var e = r.all.get(s.id);
            if (e != null) {
                if (l.getEntity(e.id) != null || !l.areEntitiesLoaded(ChunkPos.containing(e.at).pack())) { r.missing.remove(s.id); continue; }
                if (l.getGameTime() - r.missing.computeIfAbsent(s.id, k -> l.getGameTime()) < PATIENCE) continue;
            }
            var at = Ordel.stand(l, s.home);
            if (eternia.world.Loaded.at(l, at) && l.areEntitiesLoaded(ChunkPos.containing(at).pack())) move(l, r, s, at);
        }
    }
    static Citizen move(ServerLevel l, Roster r, Slot s, BlockPos at) {
        var c = People.CITIZEN.get().create(l, EntitySpawnReason.EVENT);
        if (c == null) return null;
        Folks.dress(c, l.getSeed(), s.id, s.role, "", s.family, s.seat);
        c.slot = s.id; c.home = at; c.work = Ordel.stand(l, s.work);
        c.addTag("eternia_capital_resident"); c.addTag("eternia_coin_market");   // safe from harm like the people of Veyr
        c.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, 180, 0);
        if (!l.addFreshEntity(c)) return null;
        r.all.put(s.id, new Roster.Entry(c.getUUID(), at)); r.missing.remove(s.id); r.setDirty();
        return c;
    }
    @Override public boolean keeps(ServerLevel l, Citizen c) {
        if (!c.slot.startsWith(OURS)) return veyr.keeps(l, c);
        if (l.dimension() != Level.OVERWORLD || !Ordel.ready(l)) return false;
        all();
        var r = roster(l); var s = slots.get(c.slot); var e = r.all.get(c.slot);
        if (s == null || e == null || !e.id.equals(c.getUUID())) return false;
        if (c.edition != Folks.EDITION) { Folks.dress(c, l.getSeed(), s.id, s.role, "", s.family, s.seat); c.home = Ordel.stand(l, s.home); c.work = Ordel.stand(l, s.work); }
        if (!e.at.closerThan(c.blockPosition(), 8)) { r.all.put(c.slot, new Roster.Entry(e.id, c.blockPosition())); r.setDirty(); }
        return true;
    }

    /** Only the people of Veyr vote for the ruler of Veyr. */
    @Override public List<String[]> voters() { return veyr.voters(); }

    // ---- places ----

    private static int[] around(int[] at, int n, int reach) { return new int[] {at[0] + n / 5 % (reach * 2 + 1) - reach, at[1] + n / 11 % (reach * 2 + 1) - reach}; }
    @Override public BlockPos place(ServerLevel l, Citizen c, String kind, int turn) {
        if (!c.slot.startsWith(OURS)) return veyr.place(l, c, kind, turn);
        if (!Ordel.ready(l)) return null;
        all();
        var plan = OrdelPlan.get(); var s = slots.get(c.slot);
        int n = Math.floorMod(c.slot.hashCode() / 3 + turn * 7, 1 << 20);
        int[] at = switch (kind) {
            case "home" -> s == null ? null : s.home;
            case "work" -> s == null ? null : s.work;
            case "market" -> around(door("market"), n, 6);
            case "inn" -> n % 3 == 0 ? around(in("kitchen"), n, 3) : around(in("inn"), n, 3);
            case "theatre" -> around(door("stage"), n, 3);
            case "garden", "play" -> around(plan.greens.get(n % plan.greens.size()), n, 3);
            case "plaza" -> n % 2 == 0 ? around(door("crossing"), n, 2) : around(new int[] {-34, 68}, n, 2);   // over the river, or by the boats
            case "patrol" -> { var all = List.copyOf(plan.places.values()); yield all.get(n * 31 % all.size()).door(); }
            case "smithy", "commons", "clinic", "guild", "bank", "dispensary", "kitchen", "seedhouse", "mill", "quay" -> in(kind);
            case "mason" -> in("mutual");
            case "wagons" -> Ordel.wagons(l, "Veyr") ? in("wagons") : null;
            default -> {
                if (!kind.startsWith("to_")) yield null;
                var who = Cast.PEOPLE.get(kind.substring(3));
                if (who != null) yield slots.containsKey(who.slot()) ? slots.get(who.slot()).work : null;
                for (var x : order) if (x.role.equals(kind.substring(3))) yield x.work;
                yield null;
            }
        };
        return at == null ? null : Ordel.stand(l, at);
    }
    @Override public List<BlockPos> route(ServerLevel l, BlockPos from, BlockPos to) {
        if (!Ordel.ready(l) || !Ordel.zone(l, from) || !Ordel.zone(l, to)) return veyr.route(l, from, to);
        var out = new ArrayList<BlockPos>(); int ox = Ordel.x(l, 0), oz = Ordel.z(l, 0);
        for (var p : OrdelPlan.get().walk(from.getX() - ox, from.getZ() - oz, to.getX() - ox, to.getZ() - oz)) out.add(Ordel.stand(l, p));
        out.add(to);
        return out;
    }

    // ---- checks ----

    /** Who is there twice, and who with a story is not there, among everyone whose ground is loaded. */
    public static String roll(ServerLevel l) {
        var list = all(); var seen = new HashMap<String, Integer>();
        for (var e : l.getAllEntities()) if (e instanceof Citizen c && c.slot.startsWith(OURS)) seen.merge(c.slot, 1, Integer::sum);
        var twice = seen.entrySet().stream().filter(e -> e.getValue() > 1).map(Map.Entry::getKey).toList();
        var gone = Cast.PEOPLE.values().stream().filter(c -> c.city().equals("ordel") && !seen.containsKey(c.slot())).map(Cast::name).toList();
        return seen.size() + " of " + list.size() + " Ordelians here, twice: " + twice + ", missing: " + gone;
    }
    /** Without a world: everyone has a place in the city and can walk from it to their work. */
    public static String test() {
        var plan = OrdelPlan.get(); var list = all(); var faults = new ArrayList<String>(); int far = 0;
        for (var s : list) {
            for (int[] at : new int[][] {s.home, s.work}) if (!plan.c.in(at[0], at[1]) || OrdelPlan.wet(at[0], at[1]) && !plan.c.street(at[0], at[1])) faults.add(s.id + " stands at " + at[0] + ", " + at[1]);
            var way = plan.walk(s.home[0], s.home[1], s.work[0], s.work[1]); int[] at = s.home;
            if (way.isEmpty() && plan.room(s.home[0], s.home[1]) != plan.room(s.work[0], s.work[1])) faults.add(s.id + " finds no way to work");
            for (var p : way) { far = Math.max(far, Math.abs(p[0] - at[0]) + Math.abs(p[1] - at[1])); at = p; }
        }
        for (var who : Cast.PEOPLE.values()) if (who.city().equals("ordel") && (!slots.containsKey(who.slot()) || !slots.get(who.slot()).role.equals(who.role()))) faults.add(who.name() + " has no place as " + who.role());
        if (far > 46) faults.add("a leg of " + far + " blocks");
        if (!faults.isEmpty()) throw new IllegalStateException(String.join("; ", faults));
        return list.size() + " Ordelians, longest leg " + far;
    }
}
