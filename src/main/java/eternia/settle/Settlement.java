package eternia.settle;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/** One settlement: who founded it, what it has, what stands there and who lives in it. What happens to all that is in {@link Life} and {@link Crew}. */
final class Settlement {
    /** A building, finished or not. {@code at} is the ground at the middle of its front, {@code turn} how often it is turned clockwise from facing south. */
    static final class Site {
        int id, turn, cursor; String plan = ""; BlockPos at = BlockPos.ZERO; boolean done;
        /** Cells a friend took out on purpose: nobody puts those back. */
        final Set<Long> left = new HashSet<>();
        /** What is missing now, as the last look found it. */
        transient Deque<Integer> broken = new ArrayDeque<>();
        /** 0 whole to 1 gone. */
        double damage;
        BlockPos world(BlockPos cell) { return at.offset(cell.rotate(Settlement.turn(turn))); }
        BlockState state(BlockState s) { return s.rotate(Settlement.turn(turn)); }
        boolean works() { return done && damage < .5; }
    }
    static final class Person {
        int n, home = -1, job = -1; String role = "resident"; UUID body = new UUID(0, 0); BlockPos at = BlockPos.ZERO; long missing;
        boolean child() { return role.equals("child"); }
    }

    int id, stage, sold, clock, nextSite = 1, nextPerson; long day;
    UUID owner; String ownerName = "", name = "", land = "meadow";
    BlockPos banner = BlockPos.ZERO;
    final double[] stuff = new double[Stuff.values().length];
    /** What came in during the last minute, for the page. */
    final double[] rate = new double[Stuff.values().length];
    double mood = 65;
    Stuff focus;
    boolean ruined;
    /** 0 fine, 1 damaged, 2 struggling, 3 emptying: the last thing its founder was told. */
    int trouble;
    final List<Site> sites = new ArrayList<>();
    final List<Person> people = new ArrayList<>();
    final Map<UUID, String> friends = new LinkedHashMap<>();
    /** What was announced, in how many seconds it comes and from which side; seconds until the next one; and how many this place has come through. */
    Perils.Kind peril; int perilIn, side, quiet = Perils.FIRST, held, proud;
    /** The city's book: the great days, oldest first, each with its Minecraft day in front. */
    final List<String> book = new ArrayList<>();
    /** Trophies of bosses in the Trophy Hall, as item ids, the strongest boss first. */
    final List<String> trophies = new ArrayList<>();
    /** What the weather leaves of the harvest now. */
    transient double harvest = 1; transient String sky = "";
    /** What happened here, newest first. */
    final List<String> news = new ArrayList<>();
    /** Weeds and webs in a ruin, for whoever clears it. */
    final List<BlockPos> weeds = new ArrayList<>();
    /** Buildings a player drew by copying one of their own. */
    final Map<String, Design> designs = new LinkedHashMap<>();
    record Design(String title, CompoundTag drawn, Plans.Plan plan) {}

    /** Not saved. */
    /** Seconds the builders have been waiting for something, what was asked for last, and when. */
    transient int idle, askedAt, ready; transient Stuff asked;
    transient double labour; transient int scan, stroke, homes; transient Stuff lacks; transient long told;

    static Rotation turn(int n) { return switch (n & 3) { case 1 -> Rotation.CLOCKWISE_90; case 2 -> Rotation.CLOCKWISE_180; case 3 -> Rotation.COUNTERCLOCKWISE_90; default -> Rotation.NONE; }; }

    Rules.Stage stage() { return Rules.STAGES.get(stage); }
    Plans.Plan plan(String id) { var own = designs.get(id); return own != null ? own.plan : Plans.get(id, land); }
    Plans.Plan plan(Site s) { return plan(s.plan); }
    String title(String plan) { var own = designs.get(plan); return own != null ? own.title : Rules.KINDS.get(plan).title(); }
    Site site(int id) { for (var s : sites) if (s.id == id) return s; return null; }
    Site first(String plan) { for (var s : sites) if (s.done && s.plan.equals(plan)) return s; return null; }
    int count(String plan) { int n = 0; for (var s : sites) if (s.done && s.plan.equals(plan)) n++; return n; }
    int beds() { int n = 0; for (var s : sites) if (s.works()) n += plan(s).beds().size(); return n; }
    int room() { int n = Rules.ROOM; for (var s : sites) if (s.works() && Rules.KINDS.get(s.plan) instanceof Rules.Kind k) n += k.room(); return n; }
    double has(Stuff s) { return stuff[s.ordinal()]; }
    void add(Stuff s, double n) { int i = s.ordinal(); stuff[i] = Math.max(0, n > 0 ? Math.max(stuff[i], Math.min(room(), stuff[i] + n)) : stuff[i] + n); }
    boolean near(BlockPos p, int more) { int r = stage().radius() + more; long dx = p.getX() - banner.getX(), dz = p.getZ() - banner.getZ(); return dx * dx + dz * dz <= (long) r * r && Math.abs(p.getY() - banner.getY()) < 90; }
    boolean friend(UUID p) { return p.equals(owner) || friends.containsKey(p); }
    void tell(String line) { news.addFirst(line); while (news.size() > 12) news.removeLast(); }
    /** Writes a great day into the book. */
    void write(net.minecraft.server.level.ServerLevel l, String line) { book.add(l.getOverworldClockTime() / 24000 + "|" + line); if (book.size() > 60) book.remove(1); }
    double damage() { double all = 0; int n = 0; for (var s : sites) if (s.done) { all += s.damage; n++; } return n == 0 ? 0 : all / n; }

    // ---- saving ----

    CompoundTag save() {
        var t = new CompoundTag();
        t.putInt("id", id); t.putInt("stage", stage); t.putInt("sold", sold); t.putInt("clock", clock); t.putInt("nextSite", nextSite); t.putInt("nextPerson", nextPerson); t.putLong("day", day);
        if (owner != null) t.putString("owner", owner.toString());
        t.putString("ownerName", ownerName); t.putString("name", name); t.putString("land", land); t.putLong("banner", banner.asLong());
        for (var s : Stuff.values()) t.putDouble("has_" + s.id(), has(s));
        t.putDouble("mood", mood); t.putString("focus", focus == null ? "" : focus.id()); t.putBoolean("ruined", ruined); t.putInt("trouble", trouble);
        var a = new ListTag();
        for (var s : sites) {
            var o = new CompoundTag(); o.putInt("id", s.id); o.putInt("turn", s.turn); o.putInt("cursor", s.cursor); o.putString("plan", s.plan); o.putLong("at", s.at.asLong()); o.putBoolean("done", s.done); o.putDouble("damage", s.damage);
            o.putLongArray("left", s.left.stream().mapToLong(Long::longValue).toArray()); a.add(o);
        }
        t.put("sites", a);
        var b = new ListTag();
        for (var p : people) { var o = new CompoundTag(); o.putInt("n", p.n); o.putInt("home", p.home); o.putInt("job", p.job); o.putString("role", p.role); o.putString("body", p.body.toString()); o.putLong("at", p.at.asLong()); b.add(o); }
        t.put("people", b);
        var c = new CompoundTag(); friends.forEach((k, v) -> c.putString(k.toString(), v)); t.put("friends", c);
        var d = new ListTag(); news.forEach(s -> d.add(StringTag.valueOf(s))); t.put("news", d);
        t.putString("peril", peril == null ? "" : peril.name()); t.putInt("perilIn", perilIn); t.putInt("side", side); t.putInt("quiet", quiet); t.putInt("held", held); t.putInt("proud", proud);
        var f = new ListTag(); book.forEach(s -> f.add(StringTag.valueOf(s))); t.put("book", f);
        var tr = new ListTag(); trophies.forEach(k -> tr.add(StringTag.valueOf(k))); t.put("trophies", tr);
        t.putLongArray("weeds", weeds.stream().mapToLong(BlockPos::asLong).toArray());
        var e = new CompoundTag(); designs.forEach((k, v) -> { var o = v.drawn.copy(); o.putString("title", v.title); e.put(k, o); }); t.put("designs", e);
        return t;
    }
    static Settlement load(CompoundTag t) {
        var s = new Settlement();
        s.id = t.getIntOr("id", 0); s.stage = Math.clamp(t.getIntOr("stage", 0), 0, Rules.STAGES.size() - 1); s.sold = t.getIntOr("sold", 0); s.clock = t.getIntOr("clock", 0); s.nextSite = t.getIntOr("nextSite", 1); s.nextPerson = t.getIntOr("nextPerson", 0); s.day = t.getLongOr("day", 0);
        String owner = t.getStringOr("owner", ""); s.owner = owner.isEmpty() ? null : UUID.fromString(owner);
        s.ownerName = t.getStringOr("ownerName", ""); s.name = t.getStringOr("name", ""); s.land = t.getStringOr("land", "meadow"); s.banner = BlockPos.of(t.getLongOr("banner", 0));
        for (var x : Stuff.values()) s.stuff[x.ordinal()] = t.getDoubleOr("has_" + x.id(), 0);
        s.mood = t.getDoubleOr("mood", 65); s.focus = Stuff.of(t.getStringOr("focus", "")); s.ruined = t.getBooleanOr("ruined", false); s.trouble = t.getIntOr("trouble", 0);
        var designs = t.getCompoundOrEmpty("designs");
        for (String k : designs.keySet()) { var o = designs.getCompoundOrEmpty(k); s.designs.put(k, new Design(o.getStringOr("title", "My building"), o, Copies.read(k, o))); }
        for (var x : t.getListOrEmpty("sites")) {
            var o = (CompoundTag) x; var a = new Site();
            a.id = o.getIntOr("id", 0); a.turn = o.getIntOr("turn", 0); a.cursor = o.getIntOr("cursor", 0); a.plan = o.getStringOr("plan", ""); a.at = BlockPos.of(o.getLongOr("at", 0)); a.done = o.getBooleanOr("done", false); a.damage = o.getDoubleOr("damage", 0);
            for (long n : o.getLongArray("left").orElse(new long[0])) a.left.add(n);
            if (Plans.has(a.plan) || s.designs.containsKey(a.plan)) s.sites.add(a);
        }
        for (var x : t.getListOrEmpty("people")) {
            var o = (CompoundTag) x; var p = new Person();
            p.n = o.getIntOr("n", 0); p.home = o.getIntOr("home", -1); p.job = o.getIntOr("job", -1); p.role = o.getStringOr("role", "resident"); p.body = UUID.fromString(o.getStringOr("body", new UUID(0, 0).toString())); p.at = BlockPos.of(o.getLongOr("at", 0));
            s.people.add(p);
        }
        var friends = t.getCompoundOrEmpty("friends"); for (String k : friends.keySet()) s.friends.put(UUID.fromString(k), friends.getStringOr(k, ""));
        for (var x : t.getListOrEmpty("news")) x.asString().ifPresent(s.news::add);
        String peril = t.getStringOr("peril", ""); s.peril = peril.isEmpty() ? null : Perils.Kind.valueOf(peril); s.perilIn = t.getIntOr("perilIn", 0); s.side = t.getIntOr("side", 0); s.quiet = t.getIntOr("quiet", Perils.FIRST); s.held = t.getIntOr("held", 0); s.proud = t.getIntOr("proud", 0);
        for (var x : t.getListOrEmpty("book")) x.asString().ifPresent(s.book::add);
        for (var x : t.getListOrEmpty("trophies")) x.asString().ifPresent(k -> { if (eternia.boss.Spoils.boss(new net.minecraft.world.item.ItemStack(Rules.item(k))) != null) s.trophies.add(k); });
        for (long n : t.getLongArray("weeds").orElse(new long[0])) s.weeds.add(BlockPos.of(n));
        return s;
    }
}
