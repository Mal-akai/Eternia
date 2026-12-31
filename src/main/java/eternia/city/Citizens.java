package eternia.city;

import eternia.city.CityPlan.Lot;
import eternia.folk.Citizen;
import eternia.folk.Folks;
import eternia.folk.People;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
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
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Who lives in Veyr and where. The list follows from {@link CityPlan}, so it moves with the layout: families in every
 * home, a civic house hall in every former manor, a court in the palace, someone behind every counter and guards on every post.
 * People who go missing come back, and one who is no longer on the list leaves.
 */
public final class Citizens implements Citizen.Town {
    private Citizens() {}
    /** A place in the city that one person fills. {@code family} people share a name and a home. */
    public record Slot(String id, String role, String name, int[] home, int[] work, String family, int seat) {}
    private static final int EVERY = 10, AT_ONCE = 4;
    /** How long someone must be missing before another takes their place, in ticks. */
    private static final int PATIENCE = 200;

    private static Map<String, Slot> slots;
    private static List<Slot> order;
    private static Map<Lot, List<int[]>> plots;

    static final class Roster extends SavedData {
        static final SavedDataType<Roster> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "citizens"), Roster::new, CompoundTag.CODEC.xmap(Roster::load, Roster::save), null);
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

    public static void register() {
        Citizen.town = new Citizens();
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel l && l.dimension() == Level.OVERWORLD) {
                tick(l);
                if (Boolean.getBoolean("eternia.veyrCast")) CastRestartTest.tick(l);
            }
        });
        // The first Veyr had villagers who stood still. Whoever still lives there gets a body and a name as well.
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Post e) -> {
            if (e.getEntity() instanceof AbstractVillager v && !(v instanceof Citizen) && v.tickCount == 20 && v.level() instanceof ServerLevel l && v.entityTags().contains(Capital.RESIDENT) && !v.entityTags().contains("eternia_vesper") && Capital.ready(l) && !Capital.modern(l)) replace(l, v);
        });
    }

    // ---- the list ----

    private static synchronized void plan() {
        if (slots != null) return;
        plots = new EnumMap<>(Lot.class);
        for (int b = -8; b < 8; b++) for (int a = -8; a < 8; a++) {
            int x = a * 16 + 8, z = b * 16 + 8;
            if (CityPlan.anchor(x, z)) plots.computeIfAbsent(CityPlan.lot(x, z), k -> new ArrayList<>()).add(new int[] {x, z});
        }
        order = new ArrayList<>();
        // Families: two grown people in every home, and a child in two of three.
        String[] jobs = {"resident", "farmer", "porter", "resident", "gardener", "sailor", "resident", "sweeper", "farmer", "resident", "porter", "sailor"};
        int n = 0, home = 0;
        for (var p : of(Lot.HOME)) {
            String family = "home" + home++;
            int[] at = CityPlan.station(p[0], p[1]);
            for (int i = 0; i < 2; i++, n++) { String job = jobs[n % jobs.length]; order.add(new Slot(family + "_" + i, job, "", at, job(job, n), family, i)); }
            if (home % 3 != 0) order.add(new Slot(family + "_child", "child", "", at, at, family, 2));
        }
        for (var court : CityPlan.HOUSE_COURTS) {
            String id = "house" + court.slot(); // persisted roster & friendship IDs, not family names
            int[] at = CityPlan.station(court.x() + 8, court.z() + 8);
            if (CityPlan.lot(at[0], at[1]) != Lot.MANOR) throw new IllegalStateException("house court " + court.id());
            order.add(staff(id + "_0", "house_head", Folks.principalName(id + "_0"), at));
            order.add(staff(id + "_1", "house_member", Folks.principalName(id + "_1"), new int[] {at[0] + 3, at[1] + 3}));
            // Convert the old hereditary child slots into ordinary adult hall assistants, retaining IDs.
            if (court.slot() % 2 == 1) order.add(staff(id + "_child", "house_member", "", new int[] {at[0] - 3, at[1] + 3}));
        }
        // The court.
        int[] throne = station(Lot.PALACE);
        order.add(staff("king_ilyan", "monarch", "Ilyan", new int[] {0, -102}));
        order.add(staff("seneschal", "seneschal", "Oswin Vale", new int[] {4, -90}));
        order.add(staff("courtmage", "courtmage", "Ivo Whitlock", new int[] {throne[0] - 8, throne[1] + 3}));
        order.add(staff("captain", "captain", "Garrick Wendel", new int[] {throne[0] - 4, throne[1] + 6}));
        order.add(staff("assembly_speaker", "speaker", "Vera Fairweather", new int[] {18, -98}));
        order.add(staff("charter_magistrate", "magistrate", "Thalen Oakhart", new int[] {27, -98}));
        order.add(staff("crown_auditor", "auditor", "Delphine Greaves", new int[] {20, -94}));
        order.add(staff("palace_steward", "steward", "Marigold Barleymow", new int[] {-20, -94}));
        for (int i = 0; i < CityPlan.POSTS.length; i++) order.add(staff("post" + i, i < 6 ? "guard" : "royalguard", "", CityPlan.POSTS[i]));
        for (int i = 0; i < 4; i++) order.add(staff("patrol" + i, "guard", "", new int[] {0, -12}));
        // Behind every counter. Garran and Sera are old friends of the campaign.
        String[] desks = {"GUILD", "registrar", "", "GUILD_YARD", "keeper", "", "BANK", "banker", "", "INN", "innkeeper", "", "BAKERY", "baker", "", "INFIRMARY", "healer", "Sera", "LIBRARY", "archivist", "",
            "FORGE", "smith", "", "TRAINING", "trainer", "Garran", "THEATRE", "storyteller", "", "MARKET", "merchant", ""};
        for (int i = 0; i < desks.length; i += 3) order.add(staff(desks[i].toLowerCase(java.util.Locale.ROOT), desks[i + 1], desks[i + 2], station(Lot.valueOf(desks[i]))));
        for (var p : of(Lot.SHOP)) {
            var kind = CityPlan.shop(p[0], p[1]);
            order.add(staff("shop_" + kind.name().toLowerCase(java.util.Locale.ROOT), switch (kind) { case TAILOR -> "tailor"; case JEWELER -> "jeweller"; case BOOKS -> "bookseller"; case ARMS -> "armourer"; case FLORIST -> "florist"; case FISH -> "fishmonger";
                case POTTER -> "potter"; case BUTCHER -> "butcher"; case MAPS -> "mapmaker"; case TOYS -> "toymaker"; case TEA -> "teaseller"; case LAMPS -> "lampmaker"; }, "", CityPlan.station(p[0], p[1])));
        }
        String[] stalls = {"greengrocer", "fishmonger", "baker", "florist", "butcher", "apothecary", "greengrocer", "tailor"};
        int k = 0;
        for (var p : of(Lot.STALLS)) { var at = CityPlan.stalls(p[0], p[1]); for (int i : new int[] {0, 3}) order.add(staff("stall" + k, stalls[k++ % stalls.length], "", at[i])); }
        for (var p : of(Lot.AVENUE)) order.add(new Slot("ragged" + order.size(), "ragged", "", CityPlan.door(p[0], p[1]), CityPlan.door(p[0], p[1]), "", 0));
        var map = new LinkedHashMap<String, Slot>();
        for (var s : order) if (map.put(s.id, s) != null) throw new IllegalStateException("two people for " + s.id);
        slots = map;
    }
    private static Slot staff(String id, String role, String name, int[] at) { return new Slot(id, role, name, at, at, "", 0); }
    private static List<int[]> of(Lot lot) { return plots.getOrDefault(lot, List.of()); }
    private static int[] station(Lot lot) { var p = of(lot).getFirst(); return CityPlan.station(p[0], p[1]); }
    private static int[] job(String role, int n) {
        var where = switch (role) {
            case "farmer" -> of(Lot.FARM); case "sailor" -> of(Lot.HARBOR); case "gardener" -> join(Lot.PARK, Lot.GREEN, Lot.GARDEN); case "porter" -> join(Lot.WAREHOUSE, Lot.STABLE);
            case "sweeper" -> join(Lot.STALLS, Lot.AVENUE, Lot.SHOP); default -> join(Lot.SHOP, Lot.STALLS, Lot.BAKERY, Lot.INN, Lot.FORGE); };
        var p = where.get(n * 5 % where.size());
        return switch (role) { case "sailor", "sweeper", "resident" -> CityPlan.door(p[0], p[1]); default -> CityPlan.station(p[0], p[1]); };
    }
    private static List<int[]> join(Lot... lots) { var out = new ArrayList<int[]>(); for (var l : lots) out.addAll(of(l)); return out; }
    static List<Slot> all() { plan(); return order; }

    // ---- keeping them there ----

    /** A few places at a time: fills the empty ones whose ground is loaded. */
    private static void tick(ServerLevel l) {
        if (l.getGameTime() % EVERY != 0 || !Capital.ready(l) || !Capital.modern(l)) return;
        plan();
        var r = roster(l);
        for (int i = 0; i < AT_ONCE; i++) {
            if (r.next >= order.size()) r.next = 0;
            var s = order.get(r.next++);
            var e = r.all.get(s.id);
            if (e != null) {
                if (l.getEntity(e.id) != null) { r.missing.remove(s.id); continue; }
                if (!l.areEntitiesLoaded(ChunkPos.containing(e.at).pack())) { r.missing.remove(s.id); continue; }
                long since = r.missing.computeIfAbsent(s.id, k -> l.getGameTime());
                if (l.getGameTime() - since < PATIENCE) continue;
            }
            var at = ground(l, s.home);
            if (l.hasChunkAt(at) && l.areEntitiesLoaded(ChunkPos.containing(at).pack())) move(l, r, s, at);
        }
    }
    /** Test-only snapshot of the authoritative named roster after all city chunks have loaded. */
    static Map<String, UUID> principalSnapshot(ServerLevel l) {
        plan();
        var found = new java.util.TreeMap<String, UUID>();
        var names = new java.util.HashSet<String>();
        for (var e : l.getAllEntities()) if (e instanceof Citizen c && !Folks.principalName(c.slot).isEmpty()) {
            if (!names.add(c.who().name()) || found.put(c.slot, c.getUUID()) != null)
                throw new IllegalStateException("duplicate principal: " + c.slot);
            if (!c.who().name().equals(Folks.principalName(c.slot)) || !c.who().role().equals(slots.get(c.slot).role))
                throw new IllegalStateException("wrong principal profile: " + c.slot);
        }
        for (var s : order) if (!Folks.principalName(s.id).isEmpty()) {
            if (!found.containsKey(s.id)) return Map.of();
            var e = roster(l).all.get(s.id);
            if (e == null || !e.id.equals(found.get(s.id))) throw new IllegalStateException("principal roster mismatch: " + s.id);
        }
        return found;
    }
    static Citizen move(ServerLevel l, Roster r, Slot s, BlockPos at) {
        var c = People.CITIZEN.get().create(l, EntitySpawnReason.EVENT);
        if (c == null) return null;
        Folks.dress(c, l.getSeed(), s.id, s.role, s.name, s.family, s.seat);
        c.slot = s.id; c.home = at; c.work = ground(l, s.work);
        c.addTag(Capital.RESIDENT); c.addTag("eternia_coin_market");
        c.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, 180, 0);
        if (!l.addFreshEntity(c)) return null;
        r.all.put(s.id, new Roster.Entry(c.getUUID(), at)); r.missing.remove(s.id); r.setDirty();
        return c;
    }
    @Override public boolean keeps(ServerLevel l, Citizen c) {
        if (l.dimension() != Level.OVERWORLD || !Capital.modern(l)) return false;
        plan();
        var r = roster(l); var s = slots.get(c.slot); var e = r.all.get(c.slot);
        if (s == null || e == null || !e.id.equals(c.getUUID())) return false;
        // Update older entities in place, preserving their original UUID and player friendship key.
        if (Folks.reconcile(c, l.getSeed(), s.id, s.role, s.name, s.family, s.seat)) {
            c.home = ground(l, s.home); c.work = ground(l, s.work);
        }
        if (!ChunkPos.containing(e.at).equals(ChunkPos.containing(c.blockPosition())) || !e.at.closerThan(c.blockPosition(), 8)) { r.all.put(c.slot, new Roster.Entry(e.id, c.blockPosition())); r.setDirty(); }
        return true;
    }

    private static final Map<String, String> OLD = Map.of("Guild Registrar", "registrar", "Master Smith", "smith", "Archivist", "archivist", "Kennel Keeper", "keeper", "Innkeeper", "innkeeper", "Healer", "healer", "Farmer", "farmer", "Storyteller", "storyteller", "City Banker", "banker", "Capital Provisioner", "merchant");
    public static void replace(ServerLevel l, AbstractVillager v) {
        String was = v.getCustomName() == null ? "" : v.getCustomName().getString(), role = was.equals("Baker") ? "baker" : OLD.getOrDefault(was, "resident");
        var c = People.CITIZEN.get().create(l, EntitySpawnReason.CONVERSION);
        if (c == null) return;
        String id = "old_" + v.getUUID();
        Folks.dress(c, l.getSeed(), id, role, role.equals("healer") ? "Sera" : "", id, 0);
        v.entityTags().forEach(c::addTag);
        c.getPersistentData().putInt("capital_home_x", v.getPersistentData().getIntOr("capital_home_x", v.getBlockX())); c.getPersistentData().putInt("capital_home_z", v.getPersistentData().getIntOr("capital_home_z", v.getBlockZ()));
        c.home = c.work = v.blockPosition();
        c.snapTo(v.getX(), v.getY(), v.getZ(), v.getYRot(), 0);
        if (l.addFreshEntity(c)) v.discard();
    }

    public static int floor(ServerLevel l) { return Capital.floor(l); }

    // ---- places ----

    /** The free spot to stand on here, or the nearest one beside it on the same floor: never the top of a counter. Until the chunk is there, where the street would be. */
    static BlockPos ground(ServerLevel l, int[] at) {
        var p = new BlockPos(at[0], Capital.floor(l) + CityPlan.grade(at[0], at[1]) + 1, at[1]);
        if (!l.hasChunkAt(p)) return p;
        for (int r = 0; r <= 4; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
            var c = p.offset(dx, 0, dz);
            if (l.hasChunkAt(c) && Citizen.clear(l, c) instanceof BlockPos q && q.getY() <= p.getY() + (r == 0 ? 1 : 0)) return q;
        }
        for (int dy = 1; dy <= 6; dy++) if (Citizen.clear(l, p.above(dy)) instanceof BlockPos q) return q;   // on a stage or a dais
        return p;
    }
    @Override public BlockPos place(ServerLevel l, Citizen c, String kind, int turn) {
        if (!Capital.ready(l) || !Capital.modern(l)) return null;
        plan();
        var s = slots.get(c.slot);
        int n = Math.floorMod(c.slot.hashCode() / 3 + turn * 7, 1 << 20);
        int[] at = switch (kind) {
            case "home" -> s == null ? null : s.home;
            case "work" -> s == null ? null : s.work;
            case "market" -> { var p = pick(of(Lot.STALLS), n); yield around(CityPlan.at(p[0], p[1], 8, 8), n, 3); }
            case "inn" -> around(station(Lot.INN), n, 3);
            case "theatre" -> { var p = of(Lot.THEATRE).getFirst(); yield around(CityPlan.at(p[0], p[1], 8, 9), n, 3); }
            case "garden" -> { var p = pick(join(Lot.PARK, Lot.GREEN), n); yield CityPlan.station(p[0], p[1]); }
            case "play" -> { var p = s != null && s.family.startsWith("house") ? pick(of(Lot.AVENUE), n) : pick(of(Lot.GREEN), n); yield around(CityPlan.station(p[0], p[1]), n, 2); }
            case "plaza" -> around(new int[] {n % 2 == 0 ? -9 : 9, n % 3 == 0 ? -9 : 9}, n, 3);
            case "patrol" -> { var all = List.copyOf(Streets.NODES.keySet()); long q = all.get(n * 31 % all.size()); yield new int[] {(int) (q >> 32), (int) q}; }
            case "guild" -> station(Lot.GUILD); case "infirmary" -> station(Lot.INFIRMARY); case "bank" -> station(Lot.BANK); case "forge" -> station(Lot.FORGE);
            case "library" -> station(Lot.LIBRARY); case "training" -> station(Lot.TRAINING); case "palace" -> station(Lot.PALACE);
            default -> null;
        };
        return at == null ? null : ground(l, at);
    }
    private static int[] pick(List<int[]> from, int n) { return from.get(n % from.size()); }
    private static int[] around(int[] at, int n, int reach) { return new int[] {at[0] + n / 5 % (reach * 2 + 1) - reach, at[1] + n / 11 % (reach * 2 + 1) - reach}; }

    @Override public List<BlockPos> route(ServerLevel l, BlockPos from, BlockPos to) {
        var out = new ArrayList<BlockPos>();
        if (Capital.modern(l) && Math.abs(from.getX() - to.getX()) + Math.abs(from.getZ() - to.getZ()) > 14)
            for (var p : Streets.way(from.getX(), from.getZ(), to.getX(), to.getZ())) out.add(ground(l, p));
        out.add(to);
        return out;
    }

    /** The street corners of the city and which of them are joined, read off the plan once. */
    static final class Streets {
        private Streets() {}
        static final Map<Long, List<Long>> NODES = new LinkedHashMap<>();
        static long key(int x, int z) { return (long) x << 32 | z & 0xffffffffL; }
        private static boolean open(int x, int z) { return (CityPlan.road(x, z) || CityPlan.lot(x, z) == Lot.PLAZA) && !CityPlan.water(x, z) && Math.max(Math.abs(x), Math.abs(z)) > 4; }
        static {
            for (int x = -112; x <= 112; x += 16) for (int z = -112; z <= 112; z += 16) if (open(x, z)) NODES.put(key(x, z), new ArrayList<>());
            NODES.forEach((k, near) -> {
                int x = (int) (k >> 32), z = (int) (long) k;
                for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    boolean free = NODES.containsKey(key(x + d[0] * 16, z + d[1] * 16));
                    for (int i = 1; free && i < 16; i++) free = open(x + d[0] * i, z + d[1] * i);
                    if (free) near.add(key(x + d[0] * 16, z + d[1] * 16));
                }
            });
            // Corners nobody can reach from the plaza are no corners.
            var seen = search(key(0, -16), -1).keySet();
            NODES.keySet().removeIf(k -> !seen.contains(k));
        }
        private static Map<Long, Long> search(long from, long to) {
            var came = new HashMap<Long, Long>(); var next = new ArrayDeque<Long>();
            came.put(from, from); next.add(from);
            while (!next.isEmpty() && !came.containsKey(to)) { long k = next.poll(); for (long n : NODES.get(k)) if (came.putIfAbsent(n, k) == null) next.add(n); }
            return came;
        }
        private static long nearest(int x, int z) {
            long best = 0; int far = Integer.MAX_VALUE;
            for (long k : NODES.keySet()) { int d = Math.abs((int) (k >> 32) - x) + Math.abs((int) k - z); if (d < far) { far = d; best = k; } }
            return best;
        }
        /** Out of the door, from corner to corner, and in at the other door. */
        static List<int[]> way(int x, int z, int tx, int tz) {
            var out = new ArrayList<int[]>();
            int[] a = {x, z}, b = {tx, tz};
            if (building(x, z)) out.add(a = CityPlan.door(x, z));
            int[] door = building(tx, tz) ? b = CityPlan.door(tx, tz) : null;
            if (x >= -46 && x <= 45 && z < -64 && z > -112) { out.add(new int[] {0, -64}); a = new int[] {0, -48}; }   // the walk through the royal garden
            long from = nearest(a[0], a[1]), to = nearest(b[0], b[1]);
            boolean court = tx >= -46 && tx <= 45 && tz < -64 && tz > -112;
            if (court) to = nearest(0, -48);
            var came = search(from, to);
            var path = new ArrayList<int[]>();
            if (came.containsKey(to)) for (long k = to; ; k = came.get(k)) { path.add(new int[] {(int) (k >> 32), (int) k}); if (k == from) break; }
            Collections.reverse(path);
            out.addAll(path);
            if (court) { out.add(new int[] {0, -48}); out.add(new int[] {0, -64}); }
            if (door != null) out.add(door);
            return out;
        }
        private static boolean building(int x, int z) {
            return !CityPlan.road(x, z) && switch (CityPlan.lot(x, z)) { case HOME, MANOR, PALACE, SHOP, GUILD, BANK, MARKET, GRIBBLE, FORGE, LIBRARY, INN, BAKERY, INFIRMARY, WAREHOUSE, THEATRE, TRAINING, GUILD_YARD, STABLE -> true; default -> false; };
        }
    }

    /** Checks without a world: everyone has a place, and can walk from it to everywhere they go. */
    public static String test() {
        plan();
        int far = 0;
        var heads = new java.util.HashSet<String>(); var names = new java.util.HashSet<String>();
        for (var s : order) {
            String named = Folks.principalName(s.id);
            if (!named.isEmpty() && !names.add(named)) throw new IllegalStateException("duplicate principal " + named);
            if (s.role.equals("house_head") && !heads.add(Folks.principalHouse(s.id))) throw new IllegalStateException("duplicate house head " + s.id);
        }
        if (heads.size() != 8 || heads.contains("") || !names.containsAll(java.util.Set.of("Ilyan","Rhen Ashdown","Sera","Garran","Oswin Vale","Garrick Wendel","Cerin Ravensworth")))
            throw new IllegalStateException("principal roster " + names);
        for (var s : order) {
            for (int[] at : new int[][] {s.home, s.work}) if (!CityPlan.inside(at[0], at[1]) || CityPlan.water(at[0], at[1])) throw new IllegalStateException(s.id + " stands at " + at[0] + ", " + at[1]);
            var way = Streets.way(s.home[0], s.home[1], s.work[0], s.work[1]);
            int[] at = null;
            for (var p : way) { if (at != null) far = Math.max(far, Math.abs(p[0] - at[0]) + Math.abs(p[1] - at[1])); at = p; }
        }
        if (Streets.NODES.size() < 120 || far > 40) throw new IllegalStateException(Streets.NODES.size() + " corners, longest leg " + far);
        return order.size() + " people, " + Streets.NODES.size() + " corners, longest leg " + far;
    }
}
