package eternia.folk;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The people of Veyr who have a story, and the eight Great Houses: eternia/registry/cast.json, from docs/lore/VEYR.md.
 * Those of Ordel, which has neither houses nor a crown, are in cast_ordel.json, and every other city has a file of its own too.
 * There is one place in the city for each of them, so there is one of each. An office, a house and a person are three
 * different things: who is king is a line of its own, and nobody's family name says anything about a house.
 */
public record Cast(String id, String slot, String name, String title, String role, String house, String people, String temper, String kin, double size, Look look, String holds, JsonObject lines, String city) {
    public record House(String id, String name, String motto, String about, int dye) {}
    private static final JsonObject ALL = read("cast.json");
    /** The Great Houses by id, in the order they are told. */
    public static final Map<String, House> HOUSES = new LinkedHashMap<>();
    /** Everyone, by their own id. */
    public static final Map<String, Cast> PEOPLE = new LinkedHashMap<>();
    private static final Map<String, Cast> SLOTS = new HashMap<>();
    /** Who wears the crown just now. */
    public static final String MONARCH = Lines.text(ALL, "monarch");
    static {
        for (var e : ALL.getAsJsonObject("houses").entrySet()) {
            var o = e.getValue().getAsJsonObject();
            HOUSES.put(e.getKey(), new House(e.getKey(), Lines.text(o, "name"), Lines.text(o, "motto"), Lines.text(o, "about"), o.get("dye").getAsInt()));
        }
        for (var all : java.util.stream.Stream.concat(java.util.stream.Stream.of(ALL), Lines.CITIES.keySet().stream().map(c -> read("cast_" + c + ".json"))).toList()) for (var e : all.getAsJsonObject("people").entrySet()) {
            String id = e.getKey(); var o = e.getValue().getAsJsonObject();
            String house = Lines.text(o, "house"), people = o.has("people") ? Lines.text(o, "people") : "human";
            var c = new Cast(id, o.has("slot") ? Lines.text(o, "slot") : id, Lines.text(o, "name"), Lines.text(o, "title"), Lines.text(o, "role"), house, people, Lines.text(o, "temper"), Lines.text(o, "kin"),
                o.get("size").getAsDouble(), Look.read(Lines.text(o, "look"), badge(house), people.equals("elf")), Lines.text(o, "holds"), o, Lines.text(all, "city"));
            if (PEOPLE.put(id, c) != null) throw new IllegalStateException("two people called " + id);
            if (SLOTS.put(c.slot, c) != null) throw new IllegalStateException("cast.json: two people for " + c.slot);
        }
    }

    /** The one who fills this place in the city, or null for someone without a story. Friendships are kept under the same name. */
    public static Cast at(String slot) { return SLOTS.get(slot); }
    /** The number of a house's badge, from 1, or 0 for none. */
    static int badge(String house) { return new ArrayList<>(HOUSES.keySet()).indexOf(house) + 1; }
    /** The house of someone who is only one of its many members, such as "bastion_1", or null. */
    public static House member(String slot) { int i = slot.lastIndexOf('_'); return i < 0 ? null : HOUSES.get(slot.substring(0, i)); }
    /** The house of whoever fills this place in the city, by its id, or "". */
    static String houseOf(String slot) { var c = at(slot); if (c != null) return c.house; var h = member(slot); return h == null ? "" : h.id; }
    static boolean named(String name) { return PEOPLE.values().stream().anyMatch(c -> c.name.equals(name)); }

    List<String> own(String key) { return Lines.strings(lines, key); }
    /** What this person can be asked: question and answer. */
    List<List<String>> ask() {
        var out = new ArrayList<List<String>>();
        if (lines.has("ask")) for (var q : lines.getAsJsonArray("ask")) out.add(q.getAsJsonArray().asList().stream().map(com.google.gson.JsonElement::getAsString).toList());
        if (role.equals("househead") || role.equals("deputy")) {
            var h = HOUSES.get(house);
            out.addFirst(List.of("What is " + h.name + "?", "**\"" + h.motto + "\"** " + h.about));
        }
        return out;
    }

    private static JsonObject read(String file) {
        try (var in = Cast.class.getResourceAsStream("/eternia/registry/" + file)) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) { throw new IllegalStateException(file, e); }
    }
}
