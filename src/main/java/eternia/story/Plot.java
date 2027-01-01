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

/** The main story as it is written: eternia/registry/story.json. How to add to it is in docs/STORY.md. */
public final class Plot {
    private Plot() {}
    /** What a step asks for: words with someone, a fight, cold spots to follow, a place to reach, or a knock on a door. */
    public static final List<String> KINDS = List.of("talk", "fight", "trail", "go", "knock");
    public record Choice(String id, String label, String reply) {}
    /** One moment of a scene, {@code after} so many ticks: words, a voice from behind the door, or a sound. */
    public record Beat(int after, String say, String voice, String sound) {}
    public record Step(String id, String kind, String goal, String to, String option, List<String> pages, String ask, List<Choice> choices, String done, String reply, String gives,
                       String at, String from, String via, String foe, int count, List<Beat> scene, String note) {}
    public record Chapter(String id, String title, String about, int coins, int guild, String satchel, List<Step> steps) {}
    public record Echo(String after, String pick, String say) {}

    public static final List<Chapter> CHAPTERS;
    public static final Map<String, List<Echo>> ECHOES = new LinkedHashMap<>();
    /** What to say after the last chapter there is. */
    public static final String NEXT;
    static {
        try (var in = new InputStreamReader(Plot.class.getResourceAsStream("/eternia/registry/story.json"), StandardCharsets.UTF_8)) {
            var all = JsonParser.parseReader(in).getAsJsonObject();
            CHAPTERS = list(all, "chapters", c -> new Chapter(text(c, "id"), text(c, "title"), text(c, "about"), number(c, "coins"), number(c, "guild"), text(c, "satchel"), list(c, "steps", Plot::step)));
            for (var e : all.getAsJsonObject("echoes").entrySet()) ECHOES.put(e.getKey(), e.getValue().getAsJsonArray().asList().stream().map(JsonElement::getAsJsonObject).map(o -> new Echo(text(o, "after"), text(o, "pick"), text(o, "say"))).toList());
            NEXT = text(all, "next");
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }
    private static Step step(JsonObject o) {
        var pages = new ArrayList<String>();
        if (o.has("pages")) for (var p : o.getAsJsonArray("pages")) pages.add(p.getAsString());
        return new Step(text(o, "id"), text(o, "kind"), text(o, "goal"), text(o, "to"), text(o, "option"), pages, text(o, "ask"), list(o, "choices", c -> new Choice(text(c, "id"), text(c, "label"), text(c, "reply"))),
            text(o, "done"), text(o, "reply"), text(o, "gives"), text(o, "at"), text(o, "from"), text(o, "via"), text(o, "foe"), number(o, "count"), list(o, "scene", b -> new Beat(number(b, "wait"), text(b, "say"), text(b, "voice"), text(b, "sound"))), text(o, "note"));
    }
    private static String text(JsonObject o, String key) { return o.has(key) ? o.get(key).getAsString() : ""; }
    private static int number(JsonObject o, String key) { return o.has(key) ? o.get(key).getAsInt() : 0; }
    private static <T> List<T> list(JsonObject o, String key, Function<JsonObject, T> read) {
        return o.has(key) ? o.getAsJsonArray(key).asList().stream().map(JsonElement::getAsJsonObject).map(read).toList() : List.of();
    }
}
