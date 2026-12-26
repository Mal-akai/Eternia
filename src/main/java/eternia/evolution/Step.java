package eternia.evolution;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * One way a creature can change into another form, from eternia/registry/evolutions.json. Forms are plain ids, so a
 * player race can become a form later without changing this class.
 *
 * PROVISIONAL BALANCE: the days and seconds are first playtest values.
 *
 * @param personTo the outcome for undead that used to be people; the same as {@code to} when the file gives none
 * @param days     for {@link When#STARVED}: days without a meal
 * @param meals    for {@link When#FED}: kills eaten since it last had new flesh
 * @param effect   for {@link When#EFFECT}: the potion effect that starts it
 * @param seconds  how long the change takes once it has started
 */
public record Step(String from, String to, String personTo, When when, double days, int meals, String effect, int seconds) {
    public enum When { DEATH, FED, STARVED, EFFECT }

    public static final List<Step> ALL = load();

    public static Optional<Step> of(String from, When when) {
        for (var s : ALL) if (s.when == when && s.from.equals(from)) return Optional.of(s);
        return Optional.empty();
    }

    private static List<Step> load() {
        try (var r = new InputStreamReader(Step.class.getClassLoader().getResourceAsStream("eternia/registry/evolutions.json"), StandardCharsets.UTF_8)) {
            var out = new ArrayList<Step>();
            for (var e : JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("steps")) {
                JsonObject o = e.getAsJsonObject();
                String to = o.get("to").getAsString();
                out.add(new Step(o.get("from").getAsString(), to, o.has("personTo") ? o.get("personTo").getAsString() : to,
                    When.valueOf(o.get("when").getAsString().toUpperCase(java.util.Locale.ROOT)),
                    o.has("days") ? o.get("days").getAsDouble() : 0, o.has("meals") ? o.get("meals").getAsInt() : 0, o.has("effect") ? o.get("effect").getAsString() : "",
                    o.has("seconds") ? o.get("seconds").getAsInt() : 0));
            }
            return List.copyOf(out);
        } catch (Exception e) {
            throw new IllegalStateException("Eternia: invalid evolutions.json", e);
        }
    }
}
