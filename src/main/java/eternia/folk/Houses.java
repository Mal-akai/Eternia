package eternia.folk;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** What each Great House asks of its members and gives them: eternia/registry/houses.json. The houses themselves are in {@link Cast#HOUSES}. */
record Houses(String id, Lines.Favour trial, List<Lines.Favour> work, String deeds, Map<String, Integer> count, int step, String craft, int[] perk) {
    /** Pieces of work a house hands out in a day. */
    static final int A_DAY = 3;
    static final Map<String, Houses> ALL = read();

    static Lines.Favour task(String id) {
        for (var h : ALL.values()) { if (h.trial.id().equals(id)) return h.trial; for (var w : h.work) if (w.id().equals(id)) return w; }
        return null;
    }
    /** Today's work, the same for everyone in the house, and never the same two days running. */
    List<Lines.Favour> today(long seed, long day) {
        var all = new ArrayList<>(work);
        java.util.Collections.shuffle(all, new Random(seed ^ id.hashCode() * 341873128712L));
        var out = new ArrayList<Lines.Favour>();
        for (int i = 0; i < A_DAY; i++) out.add(all.get((int) Math.floorMod(day * A_DAY + i, (long) all.size())));
        return out;
    }
    /** What membership gives at this rank, in words. */
    String gives(int rank) {
        int n = perk[rank];
        return craft.isEmpty() ? "Quests, favours and house work pay **" + n + "% more coins**" : eternia.progress.Crafts.Kind.valueOf(craft).text(n);
    }

    private static Map<String, Houses> read() {
        var out = new LinkedHashMap<String, Houses>();
        try (var in = Houses.class.getResourceAsStream("/eternia/registry/houses.json")) {
            for (var e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("houses").entrySet()) {
                var o = e.getValue().getAsJsonObject();
                var count = new LinkedHashMap<String, Integer>();
                o.getAsJsonObject("count").entrySet().forEach(c -> count.put(c.getKey(), c.getValue().getAsInt()));
                out.put(e.getKey(), new Houses(e.getKey(), Lines.favour(o.getAsJsonObject("trial")), o.getAsJsonArray("work").asList().stream().map(w -> Lines.favour(w.getAsJsonObject())).toList(),
                    Lines.text(o, "deeds"), count, o.get("step").getAsInt(), Lines.text(o, "craft"), o.getAsJsonArray("perk").asList().stream().mapToInt(JsonElement::getAsInt).toArray()));
            }
        } catch (Exception e) { throw new IllegalStateException("houses.json", e); }
        return out;
    }
}
