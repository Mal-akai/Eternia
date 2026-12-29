package eternia.science;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One technology, read from eternia/registry/technologies.json. The key is its branch letter and its age, such as w6. */
public record Tech(String id, String name, String brief, String gives, String science, String mana, String quest, List<String> needs,
                   int minutes, Map<String, Integer> samples, List<Build> builds) {
    /** Something the Research Desk builds once the technology is known. */
    public record Build(String makes, int count, Map<String, Integer> cost) {}
    public record Age(String name, String about) {}
    public static final List<Age> AGES = new ArrayList<>();
    /** Branch letter to name, from top to bottom. */
    public static final Map<String, String> BRANCHES = new LinkedHashMap<>();
    public static final Map<String, Tech> ALL = new LinkedHashMap<>();

    /** Whether the mod can teach this one yet. The rest are shown so players see what is coming. */
    public boolean ready() { return minutes > 0; }
    public int age() { return id.charAt(1) - '0'; }
    public String branch() { return id.substring(0, 1); }

    private static Map<String, Integer> bill(JsonObject o, String key) {
        var out = new LinkedHashMap<String, Integer>();
        if (o.has(key)) for (var e : o.getAsJsonObject(key).entrySet()) out.put(e.getKey(), e.getValue().getAsInt());
        return out;
    }
    static {
        try (var in = new InputStreamReader(Tech.class.getResourceAsStream("/eternia/registry/technologies.json"), StandardCharsets.UTF_8)) {
            var root = JsonParser.parseReader(in).getAsJsonObject();
            for (var e : root.getAsJsonArray("ages")) AGES.add(new Age(e.getAsJsonObject().get("name").getAsString(), e.getAsJsonObject().get("about").getAsString()));
            for (var e : root.getAsJsonArray("branches")) BRANCHES.put(e.getAsJsonObject().get("key").getAsString(), e.getAsJsonObject().get("name").getAsString());
            for (var e : root.getAsJsonArray("technologies")) {
                var o = e.getAsJsonObject();
                var needs = new ArrayList<String>();
                o.getAsJsonArray("needs").forEach(n -> needs.add(n.getAsString()));
                var builds = new ArrayList<Build>();
                if (o.has("builds")) for (var b : o.getAsJsonArray("builds")) {
                    var m = b.getAsJsonObject();
                    builds.add(new Build(m.get("makes").getAsString(), m.get("count").getAsInt(), bill(m, "cost")));
                }
                String id = o.get("id").getAsString();
                ALL.put(id, new Tech(id, o.get("name").getAsString(), o.get("short").getAsString(), o.get("gives").getAsString(),
                    o.get("science").getAsString(), o.get("mana").getAsString(), o.get("quest").getAsString(), List.copyOf(needs),
                    o.has("minutes") ? o.get("minutes").getAsInt() : 0, bill(o, "samples"), List.copyOf(builds)));
            }
        } catch (Exception e) { throw new IllegalStateException("technologies.json", e); }
    }
}
