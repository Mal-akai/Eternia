package eternia.settle;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

/** The numbers of a settlement: eternia/registry/settlements.json for its stages and buildings, and here how fast life goes. */
final class Rules {
    private Rules() {}
    /** What one worker brings in a minute. People without a trade pick up a little of everything. */
    static final Map<String, Double> RATE = Map.of("woodcutter", 9.0, "quarrier", 8.0, "farmer", 5.0, "miner", 2.5);
    static final Map<String, Stuff> BRINGS = Map.of("woodcutter", Stuff.WOOD, "quarrier", Stuff.STONE, "farmer", Stuff.FOOD, "miner", Stuff.METAL);
    static final double HAND_WOOD = 2, HAND_STONE = 1.5, HAND_FOOD = .8, EATS = .5, TOOLS = 1.15, FOCUS = 1.6, REST = .8;
    /** Half speed while nobody is there to see it. */
    static final double AWAY = .5;
    static final int ROOM = 600;
    /** Ticks a builder needs for one block, and how many blocks may wait for somebody to come back and see them go up. */
    static final int STROKE = 10, WAITING = 1500;
    /** Seconds between two people moving in, or out. */
    static final int ARRIVE = 80, LEAVE = 90;
    /** Mood below which nobody new comes, people complain, and people leave. */
    static final int COME = 45, GRUMBLE = 40, GO = 25;
    static final int CALM = 50;
    /** Blocks between two settlements, and what claiming a ruin costs in copper. */
    static final int APART = 220, CLAIM = 100;

    record Stage(String title, int radius, int people, int builders, int crew, Map<String, Integer> needs, String bring, int count) {}
    record Kind(String id, String title, String icon, int stage, List<String> jobs, int mood, int room, String gives, String guard, String way, String asks) {}
    static final List<Stage> STAGES = new ArrayList<>();
    static final Map<String, Kind> KINDS = new LinkedHashMap<>();
    static {
        try (var in = Rules.class.getResourceAsStream("/eternia/registry/settlements.json")) {
            var all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (var e : all.getAsJsonArray("stages")) {
                var o = e.getAsJsonObject(); var needs = new LinkedHashMap<String, Integer>();
                for (var n : o.getAsJsonObject("needs").entrySet()) needs.put(n.getKey(), n.getValue().getAsInt());
                STAGES.add(new Stage(o.get("title").getAsString(), o.get("radius").getAsInt(), o.get("people").getAsInt(), o.get("builders").getAsInt(), num(o, "crew"), needs, o.get("bring").getAsString(), o.get("count").getAsInt()));
            }
            for (var e : all.getAsJsonObject("buildings").entrySet()) {
                var o = e.getValue().getAsJsonObject(); var jobs = new ArrayList<String>();
                if (o.has("jobs")) o.getAsJsonArray("jobs").forEach(j -> jobs.add(j.getAsString()));
                KINDS.put(e.getKey(), new Kind(e.getKey(), o.get("title").getAsString(), o.get("icon").getAsString(), o.get("stage").getAsInt(), List.copyOf(jobs), num(o, "mood"), num(o, "room"), o.get("gives").getAsString(), word(o, "guard"), word(o, "way"), word(o, "asks")));
            }
        } catch (Exception e) { throw new IllegalStateException("settlements.json", e); }
    }
    private static int num(JsonObject o, String key) { return o.has(key) ? o.get(key).getAsInt() : 0; }
    private static String word(JsonObject o, String key) { return o.has(key) ? o.get(key).getAsString() : ""; }
    static Item item(String id) { return BuiltInRegistries.ITEM.getValue(Identifier.parse(id)); }
}
