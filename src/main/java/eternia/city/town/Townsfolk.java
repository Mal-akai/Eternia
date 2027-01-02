package eternia.city.town;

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
 * Who lives in a drawn city and where. The same people as in Veyr, {@link Citizen}s with a day of their own, but another list
 * and other streets. Every place begins with the city's id, such as "ordel_", which is how the rest of the mod tells them apart.
 */
public final class Townsfolk {
    private final Town town; private final String ours; private final SavedDataType<Roster> type;
    Townsfolk(Town town) {
        this.town = town; ours = town.id + "_";
        type = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", town.id + "ians"), Roster::new, CompoundTag.CODEC.xmap(Roster::load, Roster::save), null);
    }
    /** A place that one person fills. {@code family} people share a name and a home. Spots are those of the plan. */
    record Slot(String id, String role, int[] home, int[] work, String family, int seat) {}
    private static final int EVERY = 10, AT_ONCE = 4, PATIENCE = 200;
    private Map<String, Slot> slots;
    private List<Slot> order;

    static final class Roster extends SavedData {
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
    private Roster roster(ServerLevel l) { return l.getServer().overworld().getDataStorage().computeIfAbsent(type); }

    /** After Veyr's own people, whose town goes on answering for them. */
    static void register() {
        var veyr = Citizen.town;
        Citizen.town = new Citizen.Town() {
            @Override public BlockPos place(ServerLevel l, Citizen c, String kind, int turn) { var t = Town.by(c.slot); return t == null ? veyr.place(l, c, kind, turn) : t.folk.place(l, c, kind, turn); }
            @Override public List<BlockPos> route(ServerLevel l, BlockPos from, BlockPos to) { var t = Town.at(l, from); return t == null || !t.ready(l) || !t.zone(l, to) ? veyr.route(l, from, to) : t.folk.route(l, from, to); }
            @Override public boolean taken(Citizen c) { var t = Town.by(c.slot); return t == null ? veyr.taken(c) : t.folk.taken(c); }
            @Override public boolean keeps(ServerLevel l, Citizen c) { var t = Town.by(c.slot); return t == null ? veyr.keeps(l, c) : t.folk.keeps(l, c); }
        };
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> { if (e.getLevel() instanceof ServerLevel l && l.dimension() == Level.OVERWORLD) for (var t : Town.ALL) t.folk.tick(l); });
    }

    // ---- the list ----

    /** What a city writes its people into: who has which place, by the names of the plan. */
    public final class Book {
        private final Plan plan = town.plan();
        public int[] in(String place) { return get(place).in(); }
        public int[] door(String place) { return get(place).door(); }
        private Plan.Place get(String place) { var p = plan.places.get(place); if (p == null) throw new IllegalStateException(town.name + " has no " + place); return p; }
        public int[] beside(String place, int dx, int dz) { var p = in(place); return new int[] {p[0] + dx, p[1] + dz}; }
        public void one(String id, String role, int[] at) { order.add(new Slot(ours + id, role, at, at, "", 0)); }
        /** Pairs of a place and the trade that stands in it. */
        public void desks(String... all) { for (int i = 0; i < all.length; i += 2) one(all[i], all[i + 1], in(all[i])); }
        /** Someone with a story from the city's cast. Those who go about sleep where {@code home} is. */
        public void named(String id, int[] at, int[] home) { var c = Cast.PEOPLE.get(id); if (c == null) throw new IllegalStateException("nobody is called " + id); order.add(new Slot(c.slot(), c.role(), home, at, "", 0)); }
        public void named(String id, int[] at) { named(id, at, at); }
        /** Two grown people in every home and a child in every second one, with these trades in turn. */
        public void homes(String[] jobs, java.util.function.BiFunction<String, Integer, int[]> work) {
            int n = 0;
            for (int h = 0; h < plan.homes.size(); h++) {
                String home = plan.homes.get(h), family = ours + home;
                for (int i = 0; i < 2; i++, n++) { String job = jobs[n % jobs.length]; order.add(new Slot(family + "_" + i, job, in(home), apart(work.apply(job, n), n), family, i)); }
                if (h % 2 == 0) order.add(new Slot(family + "_child", "child", in(home), in(home), family, 2));
            }
        }
        /** A few steps from the others who go to the same place, still on the street. */
        private int[] apart(int[] at, int n) {
            var c = plan.c; int turn = n * 5 % 8;
            for (int i = 0; i < 8; i++) {
                int a = (turn + i) % 8, x = at[0] + new int[] {2, 1, 0, -1, -2, -1, 0, 1}[a], z = at[1] + new int[] {0, 1, 2, 1, 0, -1, -2, -1}[a];
                if (c.street(x, z) && c.free(x, c.ground(x, z) + 1, z) && c.ground(x, z) == c.ground(at[0], at[1])) return new int[] {x, z};
            }
            return at;
        }
    }
    synchronized List<Slot> all() {
        if (order != null) return order;
        order = new ArrayList<>(); town.people(new Book());
        var map = new LinkedHashMap<String, Slot>();
        for (var s : order) if (map.put(s.id, s) != null) throw new IllegalStateException("two people for " + s.id);
        slots = map;
        return order;
    }

    // ---- keeping them there ----

    private void tick(ServerLevel l) {
        if (l.getGameTime() % EVERY != 0 || !town.ready(l)) return;
        var list = all(); var r = roster(l);
        for (int i = 0; i < AT_ONCE; i++) {
            if (r.next >= list.size()) r.next = 0;
            var s = list.get(r.next++); var e = r.all.get(s.id);
            if (e != null) {
                if (l.getEntity(e.id) != null || !l.areEntitiesLoaded(ChunkPos.containing(e.at).pack())) { r.missing.remove(s.id); continue; }
                if (l.getGameTime() - r.missing.computeIfAbsent(s.id, k -> l.getGameTime()) < PATIENCE) continue;
            }
            var at = town.stand(l, s.home);
            if (eternia.world.Loaded.at(l, at) && l.areEntitiesLoaded(ChunkPos.containing(at).pack())) move(l, r, s, at);
        }
    }
    private Citizen move(ServerLevel l, Roster r, Slot s, BlockPos at) {
        var c = People.CITIZEN.get().create(l, EntitySpawnReason.EVENT);
        if (c == null) return null;
        Folks.dress(c, l.getSeed(), s.id, s.role, "", s.family, s.seat);
        c.slot = s.id; c.home = at; c.work = town.stand(l, s.work);
        c.addTag("eternia_capital_resident"); c.addTag("eternia_coin_market");   // safe from harm like the people of Veyr
        c.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, 180, 0);
        if (!l.addFreshEntity(c)) return null;
        r.all.put(s.id, new Roster.Entry(c.getUUID(), at)); r.missing.remove(s.id); r.setDirty();
        return c;
    }
    private boolean taken(Citizen c) { all(); var s = slots.get(c.slot); return s == null || !s.family.isEmpty() || eternia.folk.Cast.at(s.id) != null; }
    private boolean keeps(ServerLevel l, Citizen c) {
        if (l.dimension() != Level.OVERWORLD || !town.ready(l)) return false;
        all();
        var r = roster(l); var s = slots.get(c.slot); var e = r.all.get(c.slot);
        if (s == null || e == null || !e.id.equals(c.getUUID())) return false;
        if (c.edition != Folks.EDITION) { Folks.dress(c, l.getSeed(), s.id, s.role, "", s.family, s.seat); c.home = town.stand(l, s.home); c.work = town.stand(l, s.work); }
        if (!e.at.closerThan(c.blockPosition(), 8)) { r.all.put(c.slot, new Roster.Entry(e.id, c.blockPosition())); r.setDirty(); }
        return true;
    }

    // ---- places ----

    /** Somewhere within {@code reach} of this spot, another one for everybody. */
    public static int[] around(int[] at, int n, int reach) { return new int[] {at[0] + n / 5 % (reach * 2 + 1) - reach, at[1] + n / 11 % (reach * 2 + 1) - reach}; }
    /** Where the person with this id is just now: themselves if their ground is loaded, else where they were last seen or work. */
    BlockPos whereabouts(ServerLevel l, String id) {
        var who = Cast.PEOPLE.get(id); if (who == null || !town.ready(l)) return null;
        var e = roster(l).all.get(who.slot());
        return e == null ? place(l, null, "to_" + id, 0) : l.getEntity(e.id) instanceof Citizen c ? c.blockPosition() : e.at;
    }
    BlockPos place(ServerLevel l, Citizen c, String kind, int turn) {
        if (!town.ready(l)) return null;
        all();
        var s = c == null ? null : slots.get(c.slot);
        int n = c == null ? 0 : Math.floorMod(c.slot.hashCode() / 3 + turn * 7, 1 << 20);
        int[] at = switch (kind) {
            case "home" -> s == null ? null : s.home;
            case "work" -> s == null ? null : s.work;
            case "garden", "play" -> around(town.plan().greens.get(n % town.plan().greens.size()), n, 3);
            case "patrol" -> { var all = List.copyOf(town.plan().places.values()); yield all.get(n * 31 % all.size()).door(); }
            default -> {
                var own = town.spot(kind, n); if (own != null || !kind.startsWith("to_")) yield own;
                var who = Cast.PEOPLE.get(kind.substring(3));
                if (who != null) yield slots.containsKey(who.slot()) ? slots.get(who.slot()).work : null;
                for (var x : order) if (x.role.equals(kind.substring(3))) yield x.work;
                yield null;
            }
        };
        return at == null ? null : town.stand(l, at);
    }
    List<BlockPos> route(ServerLevel l, BlockPos from, BlockPos to) {
        var out = new ArrayList<BlockPos>(); var s = town.state(l);
        for (var p : town.plan().walk(s.px(from.getX(), from.getZ()), s.pz(from.getX(), from.getZ()), s.px(to.getX(), to.getZ()), s.pz(to.getX(), to.getZ()))) out.add(town.stand(l, p));
        out.add(to);
        return out;
    }

    // ---- checks ----

    /** Who is there twice, and who with a story is not there, among everyone whose ground is loaded. */
    String roll(ServerLevel l) {
        var list = all(); var seen = new HashMap<String, Integer>();
        for (var e : l.getAllEntities()) if (e instanceof Citizen c && c.slot.startsWith(ours)) seen.merge(c.slot, 1, Integer::sum);
        var twice = seen.entrySet().stream().filter(e -> e.getValue() > 1).map(Map.Entry::getKey).toList();
        var gone = Cast.PEOPLE.values().stream().filter(c -> c.city().equals(town.id) && !seen.containsKey(c.slot())).map(Cast::name).toList();
        return seen.size() + " of " + list.size() + " people of " + town.name + " here, twice: " + twice + ", missing: " + gone;
    }
    /** Without a world: everyone has a place in the city and can walk from it to their work. */
    String test() {
        var plan = town.plan(); var list = all(); var faults = new ArrayList<String>(); int far = 0;
        for (var s : list) {
            for (int[] at : new int[][] {s.home, s.work}) if (!plan.c.in(at[0], at[1]) || plan.wet(at[0], at[1]) && !plan.c.street(at[0], at[1])) faults.add(s.id + " stands at " + at[0] + ", " + at[1]);
            var way = plan.walk(s.home[0], s.home[1], s.work[0], s.work[1]); int[] at = s.home;
            if (way.isEmpty() && plan.room(s.home[0], s.home[1]) != plan.room(s.work[0], s.work[1])) faults.add(s.id + " finds no way to work");
            for (var p : way) { far = Math.max(far, Math.abs(p[0] - at[0]) + Math.abs(p[1] - at[1])); at = p; }
        }
        for (var who : Cast.PEOPLE.values()) if (who.city().equals(town.id) && (!slots.containsKey(who.slot()) || !slots.get(who.slot()).role.equals(who.role()))) faults.add(who.name() + " has no place as " + who.role());
        if (far > 46) faults.add("a leg of " + far + " blocks");
        if (!faults.isEmpty()) throw new IllegalStateException(String.join("; ", faults));
        return list.size() + " people, longest leg " + far;
    }
}
