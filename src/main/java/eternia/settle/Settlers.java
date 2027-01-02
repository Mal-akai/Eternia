package eternia.settle;

import eternia.folk.Citizen;
import eternia.folk.Folks;
import eternia.folk.People;
import eternia.world.Loaded;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

/** The people of settlements: the same {@link Citizen}s as in Veyr, with places that change as the settlement grows. Their ids begin with "settle_". */
final class Settlers implements Citizen.Town {
    static final String OURS = "settle_";
    private static final int PATIENCE = 200;
    private final Citizen.Town others;
    private Settlers(Citizen.Town others) { this.others = others; }
    static void register() { Citizen.town = new Settlers(Citizen.town); }

    static String slot(Settlement s, Settlement.Person p) { return OURS + s.id + "_" + p.n; }
    private static Settlement of(ServerLevel l, String slot) { try { return Settlements.byId(l, Integer.parseInt(slot.split("_")[1])); } catch (RuntimeException e) { return null; } }
    private static Settlement.Person person(Settlement s, String slot) { int n = Integer.parseInt(slot.substring(slot.lastIndexOf('_') + 1)); for (var p : s.people) if (p.n == n) return p; return null; }
    /** Their name, also while their body is far away: the same place always makes the same person. */
    static String name(ServerLevel l, Settlement s, Settlement.Person p) {
        var c = People.CITIZEN.get().create(l, EntitySpawnReason.EVENT); if (c == null) return "Someone";
        Folks.dress(c, l.getSeed(), slot(s, p), p.role, "", "", 0); String n = c.who().name(); c.discard(); return n;
    }

    // ---- who does what ----

    /** Work in the order it is filled, one of each trade before the second. */
    private static final List<String> FIRST = List.of("farmer", "woodcutter", "quarrier", "trader", "miner", "guard", "engineer", "mage", "smith", "innkeeper", "official");
    private record Job(String role, int site) {}

    /** Gives everyone a bed and work. Who has both keeps them. */
    static void assign(ServerLevel l, Settlement s) {
        // Beds: real houses before tents.
        var free = new HashMap<Integer, Integer>();
        for (var x : s.sites) if (x.works() && !s.plan(x).beds().isEmpty()) free.put(x.id, s.plan(x).beds().size());
        for (var p : s.people) if (p.home >= 0 && (free.getOrDefault(p.home, 0) < 1 || free.merge(p.home, -1, Integer::sum) < 0)) p.home = -1;
        var houses = s.sites.stream().filter(x -> free.containsKey(x.id)).sorted(java.util.Comparator.comparing(x -> x.plan.equals("tent"))).toList();
        for (var p : s.people) for (var x : houses) {
            var has = s.site(p.home); if (free.get(x.id) < 1 || has != null && (!has.plan.equals("tent") || x.plan.equals("tent"))) continue;
            if (has != null) free.merge(has.id, 1, Integer::sum);
            p.home = x.id; free.merge(x.id, -1, Integer::sum);
        }
        // Work: builders, then every trade in turn.
        var jobs = new ArrayList<Job>(); int most = s.stage().builders();
        jobs.add(new Job("builder", -1));
        for (int round = 0; round < 6; round++) {
            for (String role : FIRST) { int n = 0; for (var x : s.sites) if (x.works() && Rules.KINDS.get(x.plan) instanceof Rules.Kind k) for (String j : k.jobs()) if (j.equals(role) && n++ == round) jobs.add(new Job(role, x.id)); }
            if (round > 0 && round < most) jobs.add(new Job("builder", -1));
        }
        var grown = s.people.stream().filter(p -> !p.child()).toList();
        var open = new ArrayList<>(jobs.subList(0, Math.min(jobs.size(), grown.size())));
        var idle = new ArrayList<Settlement.Person>();
        for (var p : grown) if (!open.remove(new Job(p.role, p.job))) idle.add(p);
        for (var p : idle) { var j = open.isEmpty() ? new Job("resident", -1) : open.removeFirst(); p.role = j.role; p.job = j.site; }
        for (var p : s.people) if (l.getEntity(p.body) instanceof Citizen c) fit(l, s, p, c);
        Settlements.of(l).setDirty();
    }
    /** Everybody thinks again about where to be. */
    static void recall(ServerLevel l, Settlement s) { for (var p : s.people) if (l.getEntity(p.body) instanceof Citizen c) c.recall(); }
    private static void fit(ServerLevel l, Settlement s, Settlement.Person p, Citizen c) {
        if (!c.who().role().equals(p.role) || c.edition != Folks.EDITION) Folks.dress(c, l.getSeed(), c.slot, p.role, "", "", 0);
        c.home = home(l, s, p); c.work = work(l, s, p, 0); c.recall();
    }

    // ---- their bodies ----

    /** Brings back whoever should be here and is not, one a second. New ones walk in from outside. */
    static void tend(ServerLevel l, Settlement s) {
        for (var p : s.people) {
            boolean fresh = p.body.getMostSignificantBits() == 0;
            if (!fresh) {
                if (l.getEntity(p.body) != null || !l.areEntitiesLoaded(ChunkPos.containing(p.at).pack())) { p.missing = 0; continue; }
                if (p.missing == 0) p.missing = l.getGameTime();
                if (l.getGameTime() - p.missing < PATIENCE) continue;
            }
            var at = fresh ? edge(l, s, p.n) : home(l, s, p);
            if (at == null || !Loaded.at(l, at) || !l.areEntitiesLoaded(ChunkPos.containing(at).pack())) continue;
            var c = People.CITIZEN.get().create(l, EntitySpawnReason.EVENT); if (c == null) return;
            c.slot = slot(s, p); Folks.dress(c, l.getSeed(), c.slot, p.role, "", "", 0);
            c.home = home(l, s, p); c.work = work(l, s, p, 0);
            c.addTag("eternia_settler");
            c.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, 180, 0);
            if (l.addFreshEntity(c)) { p.body = c.getUUID(); p.at = at; p.missing = 0; }
            return;
        }
    }
    /** Where newcomers appear: a little way off, so that they walk in. */
    private static BlockPos edge(ServerLevel l, Settlement s, int n) {
        for (int i = 0; i < 8; i++) { double a = (n * 5 + i) * Math.PI / 4; var p = s.banner.offset((int) (Math.cos(a) * 22), 0, (int) (Math.sin(a) * 22)); if (Loaded.column(l, p) && stand(l, p) instanceof BlockPos q && Math.abs(q.getY() - s.banner.getY()) < 8 && l.getFluidState(q.below()).isEmpty()) return q; }
        return stand(l, s.banner.offset(1, 0, 1));
    }
    static void gone(ServerLevel l, Settlement.Person p) { if (l.getEntity(p.body) instanceof Citizen c) { l.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, c.getX(), c.getY() + 1, c.getZ(), 10, .3, .5, .3, .02); c.discard(); } }

    @Override public boolean taken(Citizen c) { return c.slot.startsWith(OURS) || others.taken(c); }
    @Override public boolean keeps(ServerLevel l, Citizen c) {
        if (!c.slot.startsWith(OURS)) return others.keeps(l, c);
        var s = of(l, c.slot); if (s == null || l.dimension() != Level.OVERWORLD) return false;
        var p = person(s, c.slot); if (p == null || !p.body.equals(c.getUUID())) return false;
        p.at = c.blockPosition();
        if (!c.who().role().equals(p.role)) fit(l, s, p, c);
        return true;
    }

    // ---- places ----

    /** The free spot to stand on: here, or close by at the same height, or on top of the land. */
    static BlockPos stand(ServerLevel l, BlockPos p) {
        if (!Loaded.column(l, p)) return p;
        for (int r = 0; r <= 2; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) if (Math.max(Math.abs(dx), Math.abs(dz)) == r && Loaded.at(l, p.offset(dx, 0, dz)) && Citizen.clear(l, p.offset(dx, 0, dz)) instanceof BlockPos q) return q;
        var top = new BlockPos(p.getX(), Ground.top(l, p.getX(), p.getZ()) + 1, p.getZ());
        return Citizen.clear(l, top) instanceof BlockPos q ? q : top;
    }
    static BlockPos out(ServerLevel l, BlockPos p) { return Loaded.column(l, p) ? stand(l, new BlockPos(p.getX(), Ground.top(l, p.getX(), p.getZ()) + 1, p.getZ())) : p; }
    private static BlockPos around(Settlement s, int n, int from, int to) { double a = n * 2.4, r = from + Math.floorMod(n * 7, to - from + 1); return s.banner.offset((int) Math.round(Math.cos(a) * r), 0, (int) Math.round(Math.sin(a) * r)); }

    private static BlockPos home(ServerLevel l, Settlement s, Settlement.Person p) {
        var x = s.site(p.home);
        return x == null ? out(l, around(s, p.n, 3, 6)) : stand(l, x.world(s.plan(x).work()));
    }
    private static BlockPos work(ServerLevel l, Settlement s, Settlement.Person p, int turn) {
        if (p.role.equals("builder")) {
            var x = Crew.busy(s);
            if (x != null) return stand(l, Crew.side(s, x, p.n * 3 + turn));
            var store = s.first("store"); return store == null ? out(l, around(s, p.n, 3, 6)) : stand(l, store.world(s.plan(store).work().offset(p.n % 3 - 1, 0, 1)));
        }
        var x = s.site(p.job);
        if (x != null) { int n = 0; for (var q : s.people) if (q.job == p.job && q.n < p.n) n++; return stand(l, x.world(s.plan(x).work().offset(n % 2, 0, n / 2))); }
        return out(l, around(s, p.n + turn * 3, 12, 22));   // picking up wood and stones round the camp
    }
    private static BlockPos front(ServerLevel l, Settlement s, String plan, int n) { var x = s.first(plan); return x == null ? null : stand(l, x.world(new BlockPos(n % 9 - 4, 1, s.plan(x).high().getZ() + 1 + n / 9 % 3))); }

    @Override public BlockPos place(ServerLevel l, Citizen c, String kind, int turn) {
        if (!c.slot.startsWith(OURS)) return others.place(l, c, kind, turn);
        var s = of(l, c.slot); if (s == null) return null;
        var p = person(s, c.slot); if (p == null) return null;
        if (Perils.hide(s)) return java.util.Set.of("guard", "engineer", "mage").contains(p.role) ? work(l, s, p, turn) : home(l, s, p);
        int n = Math.floorMod(c.slot.hashCode() / 3 + turn * 7, 1 << 16);
        var fire = s.first("store"); BlockPos camp = fire == null ? out(l, around(s, n, 3, 5)) : stand(l, fire.world(new BlockPos(n % 5 - 2, 1, s.plan(fire).high().getZ() - n / 5 % 2)));
        return switch (kind) {
            case "home" -> home(l, s, p);
            case "work" -> work(l, s, p, turn);
            case "inn" -> { var x = s.first("inn"); yield x == null ? camp : stand(l, x.world(s.plan(x).work().offset(n % 7 - 3, 0, 4))); }
            case "garden" -> front(l, s, "garden", n) instanceof BlockPos q ? q : front(l, s, "well", n) instanceof BlockPos w ? w : camp;
            case "plaza" -> front(l, s, "well", n) instanceof BlockPos q ? q : camp;
            case "market" -> n / 27 % 2 == 0 ? camp : front(l, s, "trade", n) instanceof BlockPos q ? q : camp;
            case "play", "patrol" -> out(l, around(s, n, 6, 16));
            case "theatre" -> camp;
            default -> null;
        };
    }
    /** Straight over the land in short legs, and through the front of the buildings at both ends. */
    @Override public List<BlockPos> route(ServerLevel l, BlockPos from, BlockPos to) {
        var s = Settlements.at(l, from, 24);
        if (s == null) return others.route(l, from, to);
        var out = new ArrayList<BlockPos>();
        var a = door(l, s, from); var b = door(l, s, to);
        if (a != null && !a.equals(b)) out.add(a);
        var p = a == null || a.equals(b) ? from : a; var q = b == null || b.equals(a) ? to : b;
        double far = Math.sqrt(p.distSqr(q)); int legs = (int) (far / 10);
        for (int i = 1; i < legs; i++) { double t = i / (double) legs; out.add(out(l, new BlockPos((int) (p.getX() + (q.getX() - p.getX()) * t), p.getY(), (int) (p.getZ() + (q.getZ() - p.getZ()) * t)))); }
        if (b != null && !b.equals(a)) out.add(b);
        out.add(to);
        return out;
    }
    /** The way out of the building this place is in, or null outside. */
    private static BlockPos door(ServerLevel l, Settlement s, BlockPos p) {
        for (var x : s.sites) {
            var plan = s.plan(x); BlockPos a = x.world(plan.low()), b = x.world(plan.high()), low = BlockPos.min(a, b), high = BlockPos.max(a, b);
            if (p.getX() > low.getX() && p.getX() < high.getX() && p.getZ() > low.getZ() && p.getZ() < high.getZ() && Math.abs(p.getY() - x.at.getY()) < 14) return stand(l, x.world(new BlockPos(0, 1, plan.high().getZ() + 1)));
        }
        return null;
    }

    // ---- talk ----

    @Override public List<String[]> asks(ServerPlayer p, Citizen c) {
        if (!c.slot.startsWith(OURS)) return others.asks(p, c);
        var s = of(p.level(), c.slot); if (s == null) return List.of();
        var out = new ArrayList<String[]>();
        if (c.who().role().equals("trader") && s.friend(p.getUUID())) out.add(new String[] {"trade", "Order from Veyr", "wood, stone, food, metal"});
        if (s.friend(p.getUUID())) out.add(new String[] {"page", "Show me the city's page", s.name});
        out.add(new String[] {"mood", "Are you happy here?", ""});
        return out;
    }
    @Override public String answer(ServerPlayer p, Citizen c, String id) {
        if (!c.slot.startsWith(OURS)) return others.answer(p, c, id);
        var s = of(p.level(), c.slot); if (s == null) return null;
        if (id.equals("trade") || id.equals("page")) { if (s.friend(p.getUUID())) Desk.open(p, s, id.equals("trade") ? "trade" : "home"); return null; }
        var who = person(s, c.slot); if (who == null) return "Hm?";
        if (Perils.hide(s)) return "{-Not now, {you}!} **Get inside**, or go and fight!";
        if (s.peril != null) return "I'm scared. {-Something is coming.} Is the **City Store** full?";
        if (s.has(Stuff.FOOD) < 1) return "I'm **hungry**, {you}. {-There is nothing to eat.} We need a **farm**, or bread from Veyr.";
        if (s.site(who.home) == null) return "I'd be happier with **a bed**. {-I sleep next to the fire.} Could you plan a **tent** or a **cottage**?";
        if (s.damage() > .04) return s.lacks != null ? "Look around! Things are {-broken}, and the builders have no **" + s.lacks.id() + "**." : "Something got {-broken}. The builders are on it, though.";
        if (s.site(who.home).plan.equals("tent")) return "It's a fine tent. {-It leaks.} A **cottage** would be something!";
        if (s.first("inn") == null && s.stage > 0) return "Mostly! You know what's missing? **An inn.**";
        if (s.first("well") == null) return "Yes! A **well** would be nice, though. For the gossip.";
        return "{+I love it here.} Best thing I ever did was follow you, {you}.";
    }
    @Override public String news(ServerPlayer p, Citizen c) {
        if (!c.slot.startsWith(OURS)) return others.news(p, c);
        var s = of(p.level(), c.slot); if (s == null || s.news.isEmpty()) return null;
        if (!s.book.isEmpty() && c.getRandom().nextInt(3) == 0) { String b = s.book.get(c.getRandom().nextInt(s.book.size())); return "They wrote it in the city's book: " + b.substring(b.indexOf('|') + 1); }
        return "Have you heard? " + s.news.get(c.getRandom().nextInt(Math.min(4, s.news.size())));
    }

    /** Who is there twice or not at all, among everyone whose ground is loaded. */
    static String roll(ServerLevel l, Settlement s) {
        var seen = new HashMap<UUID, String>(); int here = 0;
        for (var e : l.getAllEntities()) if (e instanceof Citizen c && c.slot.startsWith(OURS + s.id + "_")) { seen.put(c.getUUID(), c.slot); here++; }
        return here + " of " + s.people.size() + " here, " + (here - new java.util.HashSet<>(seen.values()).size()) + " twice";
    }
}
