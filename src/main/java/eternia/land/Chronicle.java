package eternia.land;

import eternia.text.Voice;
import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The world's memory: the great things players did, and the lands they made. People tell about them, strangers
 * recognise who did them, and whoever walks into such a land is told its name. Saved with the overworld.
 */
public final class Chronicle extends SavedData {
    private static final SavedDataType<Chronicle> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "chronicle"), Chronicle::new, CompoundTag.CODEC.xmap(Chronicle::new, Chronicle::write), null);
    static Chronicle of(ServerLevel l) { return l.getServer().overworld().getDataStorage().computeIfAbsent(TYPE); }
    static final int MOST = 200, LANDS = 256;

    /** One deed. {@code text} is a whole sentence for the page, {@code brief} finishes "the one who …" for people who talk about it. */
    record Deed(String kind, String who, String name, long day, String text, String brief) {}
    static final class Land {
        String name, maker, kind; UUID owner; int x, z, r; long day;
        boolean covers(BlockPos p) { long dx = p.getX() - x, dz = p.getZ() - z; return dx * dx + dz * dz <= (long) r * r; }
    }
    /** What is going on at each machine and rite stone. */
    static final class Work {
        Job job; int side = -1, r = 24, level, cursor, changed, built; String by = ""; UUID owner; BlockPos at; boolean on; double mana, spent; String last = "";
    }
    final List<Deed> deeds = new ArrayList<>();
    final List<Land> lands = new ArrayList<>();
    final java.util.Map<String, Work> works = new java.util.HashMap<>();

    Chronicle() {}
    private Chronicle(CompoundTag t) {
        for (var x : t.getListOrEmpty("deeds")) if (x instanceof CompoundTag c) deeds.add(new Deed(c.getStringOr("kind", ""), c.getStringOr("who", ""), c.getStringOr("name", ""), c.getLongOr("day", 0), c.getStringOr("text", ""), c.getStringOr("brief", "")));
        for (var x : t.getListOrEmpty("lands")) if (x instanceof CompoundTag c) {
            var n = new Land(); n.name = c.getStringOr("name", ""); n.maker = c.getStringOr("maker", ""); n.kind = c.getStringOr("kind", ""); n.owner = id(c.getStringOr("owner", "")); n.x = c.getIntOr("x", 0); n.z = c.getIntOr("z", 0); n.r = c.getIntOr("r", 0); n.day = c.getLongOr("day", 0); lands.add(n);
        }
        var w = t.getCompoundOrEmpty("works");
        for (String k : w.keySet()) {
            var c = w.getCompoundOrEmpty(k); var n = new Work();
            n.job = Job.of(c.getStringOr("job", "")); n.side = c.getIntOr("side", -1); n.r = c.getIntOr("r", 24); n.level = c.getIntOr("level", 0); n.cursor = c.getIntOr("cursor", 0); n.changed = c.getIntOr("changed", 0); n.built = c.getIntOr("built", 0);
            n.by = c.getStringOr("by", ""); n.owner = id(c.getStringOr("owner", "")); n.at = BlockPos.of(c.getLongOr("at", 0)); n.on = c.getBooleanOr("on", false) && n.job != null; n.mana = c.getDoubleOr("mana", 0); n.spent = c.getDoubleOr("spent", 0); n.last = c.getStringOr("last", "");
            works.put(k, n);
        }
    }
    private static UUID id(String s) { try { return s.isEmpty() ? null : UUID.fromString(s); } catch (IllegalArgumentException e) { return null; } }
    CompoundTag write() {
        var t = new CompoundTag(); var d = new ListTag(); var n = new ListTag(); var w = new CompoundTag();
        for (var x : deeds) { var c = new CompoundTag(); c.putString("kind", x.kind); c.putString("who", x.who); c.putString("name", x.name); c.putLong("day", x.day); c.putString("text", x.text); c.putString("brief", x.brief); d.add(c); }
        for (var x : lands) { var c = new CompoundTag(); c.putString("name", x.name); c.putString("maker", x.maker); c.putString("kind", x.kind); c.putString("owner", x.owner == null ? "" : x.owner.toString()); c.putInt("x", x.x); c.putInt("z", x.z); c.putInt("r", x.r); c.putLong("day", x.day); n.add(c); }
        works.forEach((k, x) -> { var c = new CompoundTag();
            c.putString("job", x.job == null ? "" : x.job.name()); c.putInt("side", x.side); c.putInt("r", x.r); c.putInt("level", x.level); c.putInt("cursor", x.cursor); c.putInt("changed", x.changed); c.putInt("built", x.built);
            c.putString("by", x.by); c.putString("owner", x.owner == null ? "" : x.owner.toString()); c.putLong("at", x.at == null ? 0 : x.at.asLong()); c.putBoolean("on", x.on); c.putDouble("mana", x.mana); c.putDouble("spent", x.spent); c.putString("last", x.last); w.put(k, c); });
        t.put("deeds", d); t.put("lands", n); t.put("works", w); return t;
    }
    /** For the launch test: whether everything comes back whole from a save. */
    boolean whole() { return new Chronicle(write()).write().equals(write()); }

    static long day(ServerLevel l) { return l.getServer().overworld().getOverworldClockTime() / 24000 + 1; }
    Work work(BlockPos at) { return works.computeIfAbsent(at.toShortString(), k -> new Work()); }
    void forget(BlockPos at) { if (works.remove(at.toShortString()) != null) setDirty(); }

    // ---- deeds ----

    /** Writes down something great. Everyone online hears of it. The same deed of the same player counts once a day. */
    public static void deed(ServerLevel l, String kind, UUID who, String name, String text, String brief) {
        var c = of(l); long day = day(l); String id = who == null ? "" : who.toString();
        if (c.deeds.stream().anyMatch(d -> d.day == day && d.kind.equals(kind) && d.who.equals(id) && d.text.equals(text))) return;
        c.deeds.add(new Deed(kind, id, name, day, text, brief));
        while (c.deeds.size() > MOST) c.deeds.removeFirst();
        c.setDirty();
        for (var p : l.getServer().getPlayerList().getPlayers()) Voice.WORLD.say("The world remembers", text).to(p);
        eternia.statue.Statues.deed(l, kind, who, name, text, brief, day);
    }
    public static void deed(ServerPlayer p, String kind, String text, String brief) { if (!eternia.dev.Mock.is(p)) deed(p.level(), kind, p.getUUID(), p.getGameProfile().name(), text, brief); }

    /** Only the first player of this world gets the honour. */
    public static void first(ServerPlayer p, String kind, String text, String brief) { if (of(p.level()).deeds.stream().noneMatch(d -> d.kind.equals(kind))) deed(p, kind, text, brief); }

    /** What somebody tells about the deeds of players, or null. New deeds are told more often. */
    public static String gossip(ServerLevel l, RandomSource r) {
        var all = of(l).deeds.stream().filter(d -> !d.name.isEmpty()).toList(); if (all.isEmpty()) return null;
        var d = all.get(all.size() - 1 - (int) (Math.pow(r.nextDouble(), 2) * all.size())); long ago = day(l) - d.day;
        String when = ago <= 0 ? "Today" : ago == 1 ? "Yesterday" : ago + " days ago";
        return new String[] {"Did you hear? " + d.text, when + " it happened: " + d.text, "They still talk about it. " + d.text, "My children play **" + d.name + "** now. You know, the one who " + d.brief + "."}[r.nextInt(4)];
    }
    /** What a passer-by calls out to a player whose deed they know, or null. */
    public static String greet(ServerPlayer p, RandomSource r) {
        String id = p.getStringUUID(); var mine = of(p.level()).deeds.stream().filter(d -> d.who.equals(id)).toList(); if (mine.isEmpty()) return null;
        var d = mine.get(mine.size() - 1 - (int) (Math.pow(r.nextDouble(), 2) * mine.size())); String n = p.getGameProfile().name();
        return new String[] {"Look, that is " + n + ", who " + d.brief + "!", "You're the one who " + d.brief + "!", "Psst. " + n + " " + d.brief + "."}[r.nextInt(3)];
    }

    // ---- lands ----

    private static final String[] FIRST = {"Quiet", "Laughing", "Second", "Stubborn", "Golden", "Wandering", "Patient", "Borrowed", "Humming", "Unlikely", "Generous", "Sleepy", "Bold", "Velvet", "Whistling", "Honest"};
    private static String[] last(String kind) {
        return switch (kind) {
            case "MEADOW" -> new String[] {"Meadow", "Pasture", "Picnic", "Green"}; case "FOREST" -> new String[] {"Wood", "Grove", "Thicket", "Shade"}; case "DESERT" -> new String[] {"Sands", "Dunes", "Hourglass", "Waste"};
            case "MARSH" -> new String[] {"Mire", "Fen", "Puddles", "Reeds"}; case "SNOWFIELD" -> new String[] {"Frost", "Snows", "Blanket", "White"}; case "HILL" -> new String[] {"Hill", "Rise", "Shoulder", "Lookout"};
            case "LAKE" -> new String[] {"Lake", "Mirror", "Mere", "Water"}; case "LEVEL" -> new String[] {"Plain", "Table", "Floor", "Field"}; default -> new String[] {"Promise", "Garden", "Mercy", "Return"}; };
    }
    static String name(String kind, RandomSource r) { var last = last(kind); return "The " + FIRST[r.nextInt(FIRST.length)] + " " + last[r.nextInt(last.length)]; }
    /** A new land, in place of older ones of which the middle now lies in it. */
    Land land(ServerLevel l, Work w) {
        lands.removeIf(x -> { long dx = x.x - w.at.getX(), dz = x.z - w.at.getZ(); return dx * dx + dz * dz < (long) w.r * w.r / 4 && x.r <= w.r; });
        var n = new Land(); n.kind = w.job.name(); n.name = name(n.kind, l.getRandom()); n.maker = w.by; n.owner = w.owner; n.x = w.at.getX(); n.z = w.at.getZ(); n.r = w.r; n.day = day(l);
        lands.add(n); while (lands.size() > LANDS) lands.removeFirst(); setDirty(); return n;
    }
    /** The smallest named land here, or null. */
    Land at(BlockPos p) { Land best = null; for (var x : lands) if (x.covers(p) && (best == null || x.r < best.r)) best = x; return best; }

    private static final java.util.Map<UUID, Land> INSIDE = new java.util.HashMap<>();
    static void clear() { INSIDE.clear(); }
    static void left(ServerPlayer p) { INSIDE.remove(p.getUUID()); }
    /** Once a second: the name of a land for whoever walks in. */
    static void second(ServerLevel l) {
        var c = of(l); if (c.lands.isEmpty() || l.dimension() != Level.OVERWORLD) return;
        for (var p : l.players()) {
            var now = c.at(p.blockPosition()); var was = INSIDE.get(p.getUUID()); if (now == was) continue;
            if (now == null) { INSIDE.remove(p.getUUID()); continue; }
            INSIDE.put(p.getUUID(), now);
            p.sendOverlayMessage(Emphasis.CHAT.of("**" + now.name + "** • " + (now.kind.equals("HEAL") ? "healed" : "made") + " by **" + now.maker + "** on day " + now.day));
        }
    }
}
