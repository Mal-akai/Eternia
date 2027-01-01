package eternia.story;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** The stories as they are written: the one every new player starts with in eternia/registry/story.json, and side stories in {@link #SIDES}. How to add to them is in docs/STORY.md. */
public final class Plot {
    private Plot() {}
    /** What a step asks for: words with someone, a fight, cold spots to follow, a place to reach, a knock on a door, or something of the beginner guide to do ({@code what}, a {@link eternia.guide.Quest} by its id). */
    public static final List<String> KINDS = List.of("talk", "fight", "trail", "go", "knock", "do");
    public record Choice(String id, String label, String reply) {}
    /** One moment of a scene, {@code after} so many ticks: words, a voice from behind the door, or a sound. */
    public record Beat(int after, String say, String voice, String sound) {}
    public record Step(String id, String kind, String goal, String to, String option, List<String> pages, String ask, List<Choice> choices, String done, String reply, String gives,
                       String at, String from, String via, String trace, String foe, String what, int count, List<Beat> scene, String note) {}
    public record Chapter(String id, String title, String city, String about, String deed, String brief, int coins, int guild, String satchel, List<Step> steps) {}
    public record Echo(String after, String pick, String say) {}

    /** A story of its own, at its own pace: the main one, or a side story, which is one chapter that waits at the person of its first step. */
    public record Tale(String id, boolean side, List<Chapter> chapters) {}

    /** A side story is its file in eternia/registry and its name here. Without the name it is gone, and nothing else notices. */
    private static final List<String> SIDES = List.of("story_ordel");
    public static final Tale MAIN;
    /** Every story, the main one first. */
    public static final List<Tale> TALES;
    public static final Map<String, List<Echo>> ECHOES = new LinkedHashMap<>();
    /** What to say when the first story is over. */
    public static final String NEXT;
    static {
        var main = read("story"); NEXT = text(main, "next"); MAIN = new Tale("main", false, chapters(main));
        var tales = new ArrayList<Tale>(); tales.add(MAIN);
        for (String s : SIDES) { var side = chapters(read(s)); tales.add(new Tale(side.getFirst().id(), true, side)); }
        TALES = List.copyOf(tales);
    }
    private static JsonObject read(String file) {
        try (var in = new InputStreamReader(Plot.class.getResourceAsStream("/eternia/registry/" + file + ".json"), StandardCharsets.UTF_8)) { return JsonParser.parseReader(in).getAsJsonObject(); }
        catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }
    private static List<Chapter> chapters(JsonObject all) {
        for (var e : all.getAsJsonObject("echoes").entrySet()) { var said = new ArrayList<>(ECHOES.getOrDefault(e.getKey(), List.of())); said.addAll(list(all.getAsJsonObject("echoes"), e.getKey(), o -> new Echo(text(o, "after"), text(o, "pick"), text(o, "say")))); ECHOES.put(e.getKey(), said); }
        return list(all, "chapters", c -> new Chapter(text(c, "id"), text(c, "title"), text(c, "city"), text(c, "about"), text(c, "deed"), text(c, "brief"), number(c, "coins"), number(c, "guild"), text(c, "satchel"), list(c, "steps", Plot::step)));
    }
    private static Step step(JsonObject o) {
        var pages = new ArrayList<String>();
        if (o.has("pages")) for (var p : o.getAsJsonArray("pages")) pages.add(p.getAsString());
        return new Step(text(o, "id"), text(o, "kind"), text(o, "goal"), text(o, "to"), text(o, "option"), pages, text(o, "ask"), list(o, "choices", c -> new Choice(text(c, "id"), text(c, "label"), text(c, "reply"))),
            text(o, "done"), text(o, "reply"), text(o, "gives"), text(o, "at"), text(o, "from"), text(o, "via"), text(o, "trace"), text(o, "foe"), text(o, "what"), number(o, "count"), list(o, "scene", b -> new Beat(number(b, "wait"), text(b, "say"), text(b, "voice"), text(b, "sound"))), text(o, "note"));
    }
    private static String text(JsonObject o, String key) { return o.has(key) ? o.get(key).getAsString() : ""; }
    private static int number(JsonObject o, String key) { return o.has(key) ? o.get(key).getAsInt() : 0; }
    private static <T> List<T> list(JsonObject o, String key, Function<JsonObject, T> read) {
        return o.has(key) ? o.getAsJsonArray(key).asList().stream().map(JsonElement::getAsJsonObject).map(read).toList() : List.of();
    }
}
