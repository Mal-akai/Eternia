package eternia.city;

import eternia.city.CityPlan.Lot;
import eternia.folk.Cast;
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
 * home, a Great House in every manor, the King and his court in the palace, someone behind every counter and guards on every post.
 * People who go missing come back, and one who is no longer on the list leaves.
 */
public final class Citizens implements Citizen.Town {
    private Citizens() {}
    /** A place in the city that one person fills. {@code family} people share a name and a home. */
    public record Slot(String id, String role, String name, int[] home, int[] work, String family, int seat) {}
    private static final int EVERY = 10, AT_ONCE = 4;
    /** How long someone must be missing before another takes their place, in ticks. */
    private static final int PATIENCE = 200;

    private static final Citizens VEYR = new Citizens();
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
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> { if (e.getLevel() instanceof ServerLevel l && l.dimension() == Level.OVERWORLD) tick(l); });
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
        // The Great Houses: the Head in the middle of the hall, then whoever else belongs there, and members up to three.
        for (var p : of(Lot.MANOR)) {
            int[] m = CityPlan.manor(p[0], p[1]);
            String house = CityPlan.court(p[0], p[1]);
            var there = COURTS.get(house);
            for (int i = 0; i < SPOTS.length; i++) {
                int[] at = {m[0] + SPOTS[i][0], m[1] + SPOTS[i][1]};
                order.add(i < there.size() ? named(there.get(i), at) : staff(house + "_" + i, "housefolk", "", at));
            }
        }
        // The court. The King finds the throne by himself.
        int[] throne = station(Lot.PALACE);
        order.add(named("ilyan", new int[] {0, throne[1]}));
        order.add(named("oswin", throne));
        order.add(named("ivo", new int[] {-4, -98}));
        order.add(named("garrick", new int[] {4, -80}));
        order.add(named("vera", new int[] {22, -98}));
        order.add(named("thalen", new int[] {28, -99}));
        order.add(named("delphine", new int[] {17, -95}));
        order.add(named("marigold", new int[] {-26, -93}));
        order.add(named("marin", new int[] {9, -92}));
        // People with a story who are out and about. Marek and Willa rent a room.
        order.add(named("selka", door(Lot.STALLS, 0)));
        order.add(named("runa", station(Lot.WAREHOUSE)));
        order.add(new Slot("marek", "elder", "", home(1), door(Lot.STALLS, 1), "", 0));
        order.add(new Slot("willa", "gardener", "", home(4), job("gardener", 3), "", 0));
        for (int i = 0; i < CityPlan.POSTS.length; i++) order.add(staff("post" + i, i < 6 ? "guard" : "royalguard", "", CityPlan.POSTS[i]));
        for (int i = 0; i < 4; i++) order.add(staff("patrol" + i, "guard", "", new int[] {0, -12}));
        // Behind every counter. Garran and Sera are old friends of the campaign. The cast has names for these places.
        String[] desks = {"GUILD", "registrar", "", "GUILD_YARD", "keeper", "", "BANK", "banker", "", "INN", "innkeeper", "", "BAKERY", "baker", "", "INFIRMARY", "healer", "", "LIBRARY", "archivist", "",
            "FORGE", "smith", "", "TRAINING", "trainer", "", "THEATRE", "storyteller", "", "MARKET", "merchant", ""};
        for (int i = 0; i < desks.length; i += 3) order.add(staff(desks[i].toLowerCase(java.util.Locale.ROOT), desks[i + 1], desks[i + 2], station(Lot.valueOf(desks[i]))));
        for (var p : of(Lot.SHOP)) {
            var kind = CityPlan.shop(p[0], p[1]);
            order.add(staff("shop_" + kind.name().toLowerCase(java.util.Locale.ROOT), switch (kind) { case TAILOR -> "tailor"; case JEWELER -> "jeweller"; case BOOKS -> "bookseller"; case ARMS -> "armourer"; case FLORIST -> "florist"; case FISH -> "fishmonger";
                case POTTER -> "potter"; case BUTCHER -> "butcher"; case MAPS -> "mapmaker"; case TOYS -> "toymaker"; case TEA -> "teaseller"; case LAMPS -> "lampmaker"; }, "", CityPlan.station(p[0], p[1])));
        }
        String[] stalls = {"greengrocer", "fishmonger", "baker", "florist", "butcher", "apothecary", "greengrocer", "tailor"};
        int k = 0;
        for (var p : of(Lot.STALLS)) { var at = CityPlan.stalls(p[0], p[1]); for (int i : new int[] {0, 3}) order.add(staff("stall" + k, stalls[k++ % stalls.length], "", at[i])); }
        order.add(staff("wagons", "wagoner", "", door(Lot.STABLE, 0)));   // the way to Ordel and Keldran
        int ragged = 173 - of(Lot.AVENUE).size();   // the first of them is Jorin; the others have the numbers they had when the city was new, which friendships are kept under
        for (var p : of(Lot.AVENUE)) order.add(new Slot(p == of(Lot.AVENUE).getFirst() ? "jorin" : "ragged" + ragged++, "ragged", "", CityPlan.door(p[0], p[1]), CityPlan.door(p[0], p[1]), "", 0));
        var map = new LinkedHashMap<String, Slot>();
        for (var s : order) if (map.put(s.id, s) != null) throw new IllegalStateException("two people for " + s.id);
        slots = map;
    }
    /** Who is found in which Great House, the Head first. Sera, Garran, Cerin and Marten have work elsewhere. */
    private static final Map<String, List<String>> COURTS = Map.of("bastion", List.of("rhen", "tallis"), "lantern", List.of("maelis", "alden", "neris"), "mercy", List.of("elowen"), "hearth", List.of("nessa", "tansy"),
        "measure", List.of("cosima", "pascal"), "arch", List.of("dorin", "katrin"), "anvil", List.of("brina", "tavren"), "horizon", List.of("quill", "liora", "jessa"));
    private static final int[][] SPOTS = {{15, 9}, {13, 12}, {18, 13}};
    private static Slot named(String id, int[] at) { var c = Cast.PEOPLE.get(id); return new Slot(c.slot(), c.role(), "", at, at, "", 0); }
    private static int[] home(int n) { var p = of(Lot.HOME).get(n); return CityPlan.station(p[0], p[1]); }
    private static int[] door(Lot lot, int n) { var p = of(lot).get(n); return CityPlan.door(p[0], p[1]); }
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
            if (eternia.world.Loaded.column(l, at) && l.areEntitiesLoaded(ChunkPos.containing(at).pack())) move(l, r, s, at);
        }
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
    @Override public boolean taken(Citizen c) { plan(); var s = slots.get(c.slot); return s == null || !s.family.isEmpty() || Cast.at(s.id) != null || Cast.member(s.id) != null; }
    @Override public boolean keeps(ServerLevel l, Citizen c) {
        if (l.dimension() != Level.OVERWORLD || !Capital.modern(l)) return false;
        plan();
        var r = roster(l); var s = slots.get(c.slot); var e = r.all.get(c.slot);
        if (s == null || e == null || !e.id.equals(c.getUUID())) return false;
        // A city from before its people had a story: the same places, but not all of the same people.
        if (c.edition != Folks.EDITION) { Folks.dress(c, l.getSeed(), s.id, s.role, s.name, s.family, s.seat); c.home = ground(l, s.home); c.work = ground(l, s.work); }
        if (!e.at.closerThan(c.blockPosition(), 8)) { r.all.put(c.slot, new Roster.Entry(e.id, c.blockPosition())); r.setDirty(); }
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
        if (!eternia.world.Loaded.column(l, p)) return p;
        for (int r = 0; r <= 4; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
            var c = p.offset(dx, 0, dz);
            if (eternia.world.Loaded.column(l, c) && Citizen.clear(l, c) instanceof BlockPos q && q.getY() <= p.getY() + (r == 0 ? 1 : 0)) return q;
        }
        for (int dy = 1; dy <= 6; dy++) if (Citizen.clear(l, p.above(dy)) instanceof BlockPos q) return q;   // on a stage or a dais
        return p;
    }
    @Override public BlockPos place(ServerLevel l, Citizen c, String kind, int turn) {
        if (!Capital.ready(l) || !Capital.modern(l)) return null;
        plan();
        var s = c == null ? null : slots.get(c.slot);
        int n = c == null ? 0 : Math.floorMod(c.slot.hashCode() / 3 + turn * 7, 1 << 20);
        int[] at = switch (kind) {
            case "home" -> s == null ? null : s.home;
            case "work" -> s == null ? null : s.work;
            case "market" -> { var p = pick(of(Lot.STALLS), n); yield around(CityPlan.at(p[0], p[1], 8, 8), n, 3); }
            case "inn" -> around(station(Lot.INN), n, 3);
            case "theatre" -> { var p = of(Lot.THEATRE).getFirst(); yield around(CityPlan.at(p[0], p[1], 8, 9), n, 3); }
            case "garden" -> { var p = pick(join(Lot.PARK, Lot.GREEN), n); yield CityPlan.station(p[0], p[1]); }
            case "play" -> { var p = pick(of(Lot.GREEN), n); yield around(CityPlan.station(p[0], p[1]), n, 2); }
            case "plaza" -> around(new int[] {n % 2 == 0 ? -9 : 9, n % 3 == 0 ? -9 : 9}, n, 3);
            case "patrol" -> { var all = List.copyOf(Streets.NODES.keySet()); long q = all.get(n * 31 % all.size()); yield new int[] {(int) (q >> 32), (int) q}; }
            case "guild" -> station(Lot.GUILD); case "infirmary" -> station(Lot.INFIRMARY); case "bank" -> station(Lot.BANK); case "forge" -> station(Lot.FORGE);
            case "library" -> station(Lot.LIBRARY); case "training" -> station(Lot.TRAINING); case "palace" -> station(Lot.PALACE);
            case "wagons" -> !eternia.city.town.Town.trips(l, "veyr", "wagoner").isEmpty() ? door(Lot.STABLE, 0) : null;
            default -> {
                // A Great House by its id, or wherever the person with this id or trade works.
                if (kind.startsWith("house_")) { for (var p : of(Lot.MANOR)) if (CityPlan.court(p[0], p[1]).equals(kind.substring(6))) yield CityPlan.station(p[0], p[1]); }
                if (kind.startsWith("to_")) {
                    var who = Cast.PEOPLE.get(kind.substring(3));
                    if (who != null && !who.city().equals("veyr")) yield null;
                    if (who != null) yield slots.get(who.slot()).work;
                    for (var x : order) if (x.role.equals(kind.substring(3))) yield x.work;
                }
                yield null;
            }
        };
        return at == null ? null : ground(l, at);
    }
    /** The same for somebody who does not live here: "library", "to_willa", "house_hearth". Null without the walled Veyr. */
    public static BlockPos spot(ServerLevel l, String kind) { return VEYR.place(l, null, kind, 0); }
    /** The way along the streets of Veyr. */
    public static List<BlockPos> walk(ServerLevel l, BlockPos from, BlockPos to) { return VEYR.route(l, from, to); }
    /** A place to stand as near as can be to this column. */
    public static BlockPos near(ServerLevel l, int x, int z) { return ground(l, new int[] {x, z}); }
    /** Where this person of Veyr is just now: themselves if their ground is loaded, else where they were last seen or work. */
    public static BlockPos whereabouts(ServerLevel l, String id) {
        var who = Cast.PEOPLE.get(id);
        if (who == null || !Capital.ready(l) || !Capital.modern(l)) return null;
        var e = roster(l).all.get(who.slot());
        return e == null ? spot(l, "to_" + id) : l.getEntity(e.id) instanceof Citizen c ? c.blockPosition() : e.at;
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

    /** Who is there twice, and who with a story is not there, among everyone whose ground is loaded. */
    public static String roll(ServerLevel l) {
        plan();
        var seen = new HashMap<String, Integer>();
        for (var e : l.getAllEntities()) if (e instanceof Citizen c && !c.slot.isEmpty() && eternia.city.town.Town.by(c.slot) == null) seen.merge(c.slot, 1, Integer::sum);
        var twice = seen.entrySet().stream().filter(e -> e.getValue() > 1).map(Map.Entry::getKey).toList();
        var gone = Cast.PEOPLE.values().stream().filter(c -> c.city().equals("veyr") && !seen.containsKey(c.slot())).map(Cast::name).toList();
        return seen.size() + " of " + order.size() + " people here, twice: " + twice + ", missing: " + gone;
    }

    /** Checks without a world: everyone has a place, and can walk from it to everywhere they go. */
    public static String test() {
        plan();
        int far = 0;
        for (var s : order) {
            for (int[] at : new int[][] {s.home, s.work}) if (!CityPlan.inside(at[0], at[1]) || CityPlan.water(at[0], at[1])) throw new IllegalStateException(s.id + " stands at " + at[0] + ", " + at[1]);
            var way = Streets.way(s.home[0], s.home[1], s.work[0], s.work[1]);
            int[] at = null;
            for (var p : way) { if (at != null) far = Math.max(far, Math.abs(p[0] - at[0]) + Math.abs(p[1] - at[1])); at = p; }
        }
        // One of each, and one place for each.
        for (var who : Cast.PEOPLE.values()) {
            if (!who.city().equals("veyr")) continue;
            var s = slots.get(who.slot());
            if (s == null || !s.role.equals(who.role())) throw new IllegalStateException(who.name() + " has no place as " + who.role());
        }
        if (!Cast.PEOPLE.containsKey(Cast.MONARCH) || order.stream().filter(s -> s.role.equals("monarch")).count() != 1 || order.stream().filter(s -> s.role.equals("househead")).count() != 8) throw new IllegalStateException("the Crown or a Great House has no head");
        for (var p : of(Lot.MANOR)) if (!Cast.HOUSES.containsKey(CityPlan.court(p[0], p[1]))) throw new IllegalStateException("no house " + CityPlan.court(p[0], p[1]));
        if (of(Lot.MANOR).stream().map(p -> CityPlan.court(p[0], p[1])).distinct().count() != 8) throw new IllegalStateException("two estates for one house");
        if (Streets.NODES.size() < 120 || far > 40) throw new IllegalStateException(Streets.NODES.size() + " corners, longest leg " + far);
        return order.size() + " people, " + Streets.NODES.size() + " corners, longest leg " + far;
    }
}
