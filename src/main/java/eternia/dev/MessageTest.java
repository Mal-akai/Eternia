package eternia.dev;

import eternia.text.MessageNet;
import eternia.text.Voice;
import java.util.LinkedHashSet;
import java.util.Set;

/** Listens to every message of the launch tests: none may show its marks, be empty, or be longer than somebody reads. */
public final class MessageTest {
    private MessageTest() {}
    private static final Set<String> SAID = new LinkedHashSet<>(), WRONG = new LinkedHashSet<>();

    static void listen() {
        MessageNet.heard = (p, s) -> {
            String body = s.text().getString(), line = s.voice() + " | " + s.sender() + " | " + s.title() + " | " + body.replace("\n", " / ");
            if (!SAID.add(line)) return;
            String all = s.sender() + s.title() + body;
            if (all.contains("**") || all.contains("{+") || all.contains("{-") || all.contains("SYSTEMUS") || all.contains("null") || all.contains("<key.")) WRONG.add("marks: " + line);
            if (s.title().isBlank() && body.isBlank()) WRONG.add("empty: " + line);
            if (s.title().length() > 60 || body.length() > 420) WRONG.add("too long: " + line);
        };
    }
    static String result() {
        var cut = Voice.SCIENCE.line("{-Radiation sickness.} You have taken **1 sievert**.");
        if (!cut.title().equals("Radiation sickness") || !cut.text().getString().equals("You have taken 1 sievert.")) WRONG.add("a first sentence made no title: " + cut);
        var whole = Voice.SCIENCE.line("**Hold a forged item or a very long thing that you would rather not hold at all** to name it.");
        if (!whole.title().isEmpty()) WRONG.add("a long first sentence became a title: " + whole);
        if (Boolean.getBoolean("eternia.messages")) SAID.forEach(s -> Smoke.LOG.info("SAID {}", s));
        return WRONG.isEmpty() && SAID.size() > 20 ? "messages OK (" + SAID.size() + " different ones heard)" : "messages FAILED: " + SAID.size() + " heard, " + String.join("; ", WRONG);
    }
}
