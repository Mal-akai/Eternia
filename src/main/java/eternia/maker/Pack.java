package eternia.maker;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import eternia.city.Capital;
import eternia.city.Citizens;
import eternia.folk.Look;
import eternia.folk.MadeFolk;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Ready-made treasure hunts and special items, in eternia/registry/pack.json. One click copies them into {@link Made}, where
 * they are like everything else there: closed until somebody opens them, and free to change. How to add one: docs/STORY_TOOLS.md.
 */
public final class Pack {
    private Pack() {}
    /** {@code veyr}: it has fixed places in the city. Otherwise its places are around whoever adds it. */
    public record Hunt(String id, String title, String hint, String giver, boolean veyr, JsonObject data) {}
    public static final List<Hunt> HUNTS;
    /** Every special item as it is written, without the item itself. */
    public static final Map<String, CompoundTag> THINGS = new LinkedHashMap<>();
    private static final JsonObject ALL;
    static {
        try (var in = new InputStreamReader(Pack.class.getResourceAsStream("/eternia/registry/pack.json"), StandardCharsets.UTF_8)) { ALL = JsonParser.parseReader(in).getAsJsonObject(); }
        catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
        var hunts = new ArrayList<Hunt>();
        for (var e : ALL.getAsJsonArray("hunts")) { var o = e.getAsJsonObject(); hunts.add(new Hunt(text(o, "id"), text(o, "title"), text(o, "hint"), text(o, "giver"), text(o, "where").equals("veyr"), o)); }
        HUNTS = List.copyOf(hunts);
        for (var e : ALL.getAsJsonObject("things").entrySet()) {
            var o = e.getValue().getAsJsonObject(); var t = new CompoundTag(); copy(o, t, "name", "lore"); t.putString("pack", e.getKey());
            t.putInt("color", number(o, "color", 2)); t.putBoolean("tough", yes(o, "tough", false));
            var powers = new CompoundTag(); for (var x : o.getAsJsonObject("powers").entrySet()) powers.putInt(x.getKey(), x.getValue().getAsInt()); t.put("powers", powers);
            THINGS.put(e.getKey(), t);
        }
    }
    private static String text(JsonObject o, String key) { return o.has(key) ? o.get(key).getAsString() : ""; }
    private static int number(JsonObject o, String key, int otherwise) { return o.has(key) ? o.get(key).getAsInt() : otherwise; }
    private static boolean yes(JsonObject o, String key, boolean otherwise) { return o.has(key) ? o.get(key).getAsBoolean() : otherwise; }
    private static void copy(JsonObject from, CompoundTag to, String... keys) { for (String k : keys) if (from.has(k)) to.putString(k, from.get(k).getAsString()); }
    private static JsonArray list(JsonObject o, String key) { return o.has(key) ? o.getAsJsonArray(key) : new JsonArray(); }

    /** The newest copy of this hunt or item that is still there, or "". */
    public static String find(Made made, String kind, String pack) { String last = ""; for (String id : made.ids(kind)) if (made.get(kind, id).getStringOr("pack", "").equals(pack)) last = id; return last; }

    /** The number of this special item. It is only made once: a second hunt with the same reward uses the one that is there. */
    public static String thing(MinecraftServer s, String id) {
        var made = Made.of(s); String old = find(made, Made.THINGS, id); if (!old.isEmpty()) return old;
        var o = ALL.getAsJsonObject("things").getAsJsonObject(id); var item = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(text(o, "item"))));
        if (o.has("dye")) item.set(DataComponents.DYED_COLOR, new DyedItemColor(number(o, "dye", 0)));
        var t = THINGS.get(id).copy(); t.put("item", Made.write(s, item));
        return made.add(Made.THINGS, t);
    }
    private static CompoundTag reward(MinecraftServer s, String id) { var t = new CompoundTag(); t.putString("thing", thing(s, id)); t.putInt("count", 1); return t; }

    /** Adds a hunt, closed, and gives its number; or says with "!" why it can't be here. */
    public static String add(ServerPlayer p, Hunt h) {
        var s = p.level().getServer(); var l = h.veyr() ? s.overworld() : p.level(); var o = h.data(); var made = Made.of(s);
        if (h.veyr() && Capital.quietDoor(l) == null) return "!The city of Veyr is not in this world.";
        if (!h.veyr() && l.dimensionType().hasCeiling()) return "!This needs the open sky.";
        // Every place first, so that nothing is left half done.
        var steps = list(o, "steps"); var cast = o.has("people") ? o.getAsJsonObject("people") : new JsonObject(); var spots = new HashMap<String, BlockPos>(); var at = new ArrayList<BlockPos>();
        for (var e : cast.entrySet()) { var q = spot(l, p.blockPosition(), h.veyr(), e.getValue().getAsJsonObject().getAsJsonArray("at")); if (q == null) return NO_ROOM; spots.put(e.getKey(), q); }
        for (var e : steps) { var t = e.getAsJsonObject(); var q = t.has("at") ? spot(l, p.blockPosition(), h.veyr(), t.getAsJsonArray("at")) : spots.get(text(t, "who")); if (q == null) return NO_ROOM; at.add(q); }
        var start = h.giver().isEmpty() ? p.blockPosition() : spots.get(h.giver());

        var ids = new HashMap<String, String>();
        for (var e : cast.entrySet()) {
            var c = e.getValue().getAsJsonObject(); var t = new CompoundTag(); var q = spots.get(e.getKey()); copy(c, t, "name", "title", "hello", "call");
            put(t, l, q, h.veyr() ? (float) Math.toDegrees(Math.atan2(q.getX(), -q.getZ())) : p.getYRot()); t.putInt("look", look(c.getAsJsonObject("look"))); if (c.has("size")) t.putDouble("size", c.get("size").getAsDouble());
            for (var x : list(c, "topics")) { var topic = new CompoundTag(); topic.putString("ask", x.getAsJsonArray().get(0).getAsString()); topic.putString("say", x.getAsJsonArray().get(1).getAsString()); Made.list(t, "topics").add(topic); }
            String id = made.add(Made.PEOPLE, t); ids.put(e.getKey(), id); MadeFolk.spawn(s, id);
        }
        var quest = new CompoundTag(); copy(o, quest, "title", "about"); quest.putString("pack", h.id());
        if (!h.giver().isEmpty()) quest.putString("giver", ids.get(h.giver()));
        for (String id : ids.values()) Made.list(quest, "cast").add(StringTag.valueOf(id));
        for (String k : List.of("coins", "guild", "winners", "again")) if (o.has(k)) quest.putInt(k, number(o, k, 0));
        for (var r : list(o, "reward")) Made.list(quest, "reward").add(reward(s, r.getAsString()));
        for (int i = 0; i < steps.size(); i++) {
            var f = steps.get(i).getAsJsonObject(); var t = new CompoundTag(); t.putInt("id", made.number());
            String way = way(i == 0 ? start : at.get(i - 1), at.get(i)), next = i + 1 < at.size() ? way(at.get(i), at.get(i + 1)) : "";
            copy(f, t, "kind", "foe", "goal", "answer", "after"); for (String k : List.of("goal", "after")) if (t.contains(k)) t.putString(k, t.getStringOr(k, "").replace("{way}", way).replace("{next}", next));
            for (var x : list(f, "say")) Made.list(t, "say").add(StringTag.valueOf(x.getAsString().replace("{way}", way).replace("{next}", next)));
            if (f.has("at")) put(t, l, at.get(i), 0);
            if (f.has("who")) t.putString("who", ids.get(text(f, "who")));
            if (f.has("count")) t.putInt("count", number(f, "count", 1));
            for (String k : List.of("light", "warm")) if (f.has(k)) t.putBoolean(k, yes(f, k, true));
            for (String k : List.of("give", "want")) if (f.has(k)) t.put(k, reward(s, text(f, k)));
            Made.list(quest, "steps").add(t);
        }
        return made.add(Made.QUESTS, quest);
    }
    private static final String NO_ROOM = "!There is no room here. Stand on **dry, open land**, outside a city.";

    /** With the quest go the characters that came with it, unless another quest has them by now. */
    public static void away(MinecraftServer s, CompoundTag quest) {
        var made = Made.of(s);
        for (String id : Made.words(quest, "cast")) {
            if (made.person(id) == null || made.ids(Made.QUESTS).stream().map(made::quest).anyMatch(q -> q.getStringOr("giver", "").equals(id) || Made.steps(q).stream().anyMatch(t -> t.getStringOr("who", "").equals(id)))) continue;
            var body = MadeFolk.body(s, id); made.remove(Made.PEOPLE, id); if (body != null) body.discard();
        }
    }

    // ---- places ----

    private static void put(CompoundTag t, ServerLevel l, BlockPos q, float yaw) { t.putString("dim", l.dimension().identifier().toString()); t.putDouble("x", q.getX() + .5); t.putDouble("y", q.getY()); t.putDouble("z", q.getZ() + .5); t.putFloat("yaw", yaw); }
    /** In Veyr the free floor nearest to these columns; elsewhere open land this far from the middle. Null if there is none. */
    public static BlockPos spot(ServerLevel l, BlockPos middle, boolean veyr, JsonArray at) {
        int x = at.get(0).getAsInt(), z = at.get(1).getAsInt();
        if (!veyr) return land(l, middle, middle.getX() + x, middle.getZ() + z);
        l.getChunk(x >> 4, z >> 4);
        return at.size() > 2 ? new BlockPos(x, Capital.quietDoor(l).getY() + 11 + at.get(2).getAsInt(), z) : Citizens.near(l, x, z);
    }
    private static int top(ServerLevel l, int x, int z) { l.getChunk(x >> 4, z >> 4); return l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z); }
    /** Dry, fairly level ground under the sky near this column: not a treetop, a roof in a city or the sea. */
    private static BlockPos land(ServerLevel l, BlockPos middle, int x, int z) {
        for (int r = 0; r <= 12; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
            var q = new BlockPos(x + dx, top(l, x + dx, z + dz), z + dz); var ground = l.getBlockState(q.below());
            if (!l.getFluidState(q).isEmpty() || !l.getFluidState(q.below()).isEmpty() || ground.is(BlockTags.LOGS) || !ground.isFaceSturdy(l, q.below(), Direction.UP) || Math.abs(q.getY() - middle.getY()) > 30 || Capital.zone(l, q)) continue;
            if (!l.getBlockState(q).getCollisionShape(l, q).isEmpty() || !l.getBlockState(q.above()).getCollisionShape(l, q.above()).isEmpty()) continue;
            int level = 0; for (var d : Direction.Plane.HORIZONTAL) if (Math.abs(top(l, q.getX() + d.getStepX(), q.getZ() + d.getStepZ()) - q.getY()) <= 1) level++;
            if (level >= 3) return q;
        }
        return null;
    }
    private static final String[] TO = {"south, with the sunrise on your left", "south-west", "west, away from the sunrise", "north-west", "north, with the sunrise on your right", "north-east", "east, towards the sunrise", "south-east"};
    /** "42 steps east, towards the sunrise". */
    static String way(BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ(), far = (int) Math.round(Math.hypot(dx, dz)); if (far == 0) return "nowhere at all";
        return far + (far == 1 ? " step " : " steps ") + TO[Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(-dx, dz)) / 45), 8)];
    }
    private static int look(JsonObject o) {
        return new Look(number(o, "skin", 0), Math.max(0, Arrays.asList(Look.HAIR).indexOf(text(o, "hair"))), number(o, "colour", 0), number(o, "eyes", 0), Math.max(0, Arrays.asList(Look.BEARDS).indexOf(text(o, "beard"))),
            Math.max(0, Arrays.asList(Look.SUITS).indexOf(text(o, "suit"))), number(o, "dye", 0), yes(o, "ears", false), 0).pack();
    }
    /** Names in the file that mean nothing, for the launch test. */
    public static List<String> wrong() {
        var out = new ArrayList<String>();
        for (var h : HUNTS) {
            var o = h.data();
            if (o.has("people")) for (var e : o.getAsJsonObject("people").entrySet()) { var k = e.getValue().getAsJsonObject().getAsJsonObject("look"); if (!Arrays.asList(Look.HAIR).contains(text(k, "hair")) || !Arrays.asList(Look.SUITS).contains(text(k, "suit")) || k.has("beard") && !Arrays.asList(Look.BEARDS).contains(text(k, "beard"))) out.add(h.id() + ": how " + e.getKey() + " looks"); }
            for (var r : list(o, "reward")) if (!THINGS.containsKey(r.getAsString())) out.add(h.id() + ": " + r);
            for (var e : list(o, "steps")) { var t = e.getAsJsonObject(); if (t.has("foe") && Made.foe(text(t, "foe")) == null) out.add(h.id() + ": " + text(t, "foe")); for (String k : List.of("give", "want")) if (t.has(k) && !THINGS.containsKey(text(t, k))) out.add(h.id() + ": " + text(t, k)); }
        }
        for (var e : ALL.getAsJsonObject("things").entrySet()) {
            if (!BuiltInRegistries.ITEM.containsKey(Identifier.parse(text(e.getValue().getAsJsonObject(), "item")))) out.add(e.getKey() + ": its item");
            var powers = THINGS.get(e.getKey()).getCompoundOrEmpty("powers"); for (String k : powers.keySet()) { var x = Things.power(k); if (x == null || powers.getIntOr(k, 0) > x.most || powers.getIntOr(k, 0) % x.step != 0) out.add(e.getKey() + ": " + k); }
        }
        return out;
    }
}
