package eternia.word;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Says what a data skill does, in plain words with its real numbers, straight from the steps it runs
 * ({@link SpecPowers}). A description made this way can't fall behind the skill.
 */
public final class SkillText {
    private SkillText() {}

    /** Whom it reaches and what happens to them, then what happens to the user. Empty if it has no steps to read. */
    public static String of(JsonObject skill) {
        if (!skill.has("do")) return "";
        String target = SpecPowers.str(skill, "target", "self");
        String range = number(SpecPowers.num(skill, "range", 16)), radius = number(SpecPowers.num(skill, "radius", 5));
        String who = switch (target) {
            case "aimed" -> "One creature within " + range + " blocks";
            case "area" -> "Every foe within " + radius + " blocks";
            case "cone" -> "Every foe in front of you, up to " + radius + " blocks";
            case "allies" -> "You and players within " + radius + " blocks";
            case "aimed_area" -> "Every creature within " + radius + " blocks of where you look";
            case "line" -> "Every foe in a line of " + range + " blocks";
            default -> "";
        };
        var them = new ArrayList<String>();
        var you = new ArrayList<String>();
        for (var el : skill.getAsJsonArray("do")) {
            var s = el.getAsJsonArray();
            boolean own = who.isEmpty() || List.of("self", "selfheal", "shield", "stamina", "forget", "gather", "dash", "blink").contains(s.get(0).getAsString());
            String text = step(s);
            if (text.isEmpty()) return "";   // a step this class can't put in words: keep the written description
            // On a group that includes the user, "self" repeats what the group already gets.
            if (own && them.contains(text)) continue;
            (own ? you : them).add(text);
        }
        var out = new ArrayList<String>();
        if (!them.isEmpty()) out.add(who + ": " + String.join(", ", them) + ".");
        if (!you.isEmpty()) out.add("You: " + String.join(", ", you) + ".");
        return String.join(" ", out);
    }

    /** A written description, with the facts added if it gives no numbers itself. */
    static String with(String written, JsonObject skill) {
        String facts = written.chars().anyMatch(Character::isDigit) ? "" : of(skill);
        return facts.isEmpty() ? written : written + " " + facts;
    }

    private static String step(JsonArray s) {
        double n = s.size() > 1 && s.get(1).getAsJsonPrimitive().isNumber() ? s.get(1).getAsDouble() : 0;
        return switch (s.get(0).getAsString()) {
            case "damage" -> {
                String element = s.size() > 2 ? s.get(2).getAsString() : "NONE";
                yield number(n) + (element.equals("NONE") ? "" : " " + element.toLowerCase(Locale.ROOT)) + " damage"
                    + (s.size() > 3 && s.get(3).getAsString().equals("attack") ? " plus your weapon's" : "");
            }
            case "effect", "self" -> effect(s.get(1).getAsString(), s.get(2).getAsDouble(), s.size() > 3 ? s.get(3).getAsInt() : 0);
            case "push" -> n < 0 ? "pulled toward you" : n >= 2 ? "thrown far back" : "pushed back";
            case "lift" -> "thrown into the air";
            case "fire" -> "set on fire for " + seconds(n);
            case "freeze" -> "frozen through for " + seconds(n);
            case "heal", "selfheal" -> "heal " + number(n) + " health";
            case "shield" -> "gain a shield worth " + number(n) + " health";
            case "cleanse" -> "harmful effects removed";
            case "stamina" -> "regain " + number(n) + " Stamina";
            case "forget" -> "hunters within " + number(n) + " blocks lose track of you";
            case "gather" -> "dropped items within " + number(n) + " blocks fly to you";
            case "dash" -> n < 0 ? "leap backward" : "dash forward";
            case "blink" -> "teleport up to " + number(n) + " blocks ahead";
            default -> "";
        };
    }

    private static String effect(String id, double seconds, int level) {
        String name = id.substring(id.indexOf(':') + 1), much = level > 0 ? "much " : "";
        String text = switch (name) {
            case "slowness" -> "slowed by " + 15 * (level + 1) + "%";
            case "speed" -> "+" + 20 * (level + 1) + "% speed";
            case "resistance" -> 20 * (level + 1) + "% less damage taken";
            case "weakness" -> much + "weaker melee hits";
            case "strength" -> much + "stronger melee hits";
            case "haste" -> much + "faster digging and swings";
            case "mining_fatigue" -> much + "slower digging and swings";
            case "regeneration" -> (level > 0 ? "fast " : "") + "healing over time";
            case "glowing" -> "glowing through walls";
            case "fire_resistance" -> "immune to fire";
            case "slow_falling" -> "slow, safe falls";
            case "night_vision" -> "sight in the dark";
            case "invisibility" -> "invisible";
            case "blindness" -> "blinded";
            case "darkness" -> "sight dimmed";
            case "nausea" -> "dizzy";
            case "poison" -> "poisoned";
            case "wither" -> "withering";
            case "water_breathing" -> "breathing underwater";
            case "dolphins_grace" -> "faster swimming";
            case "jump_boost" -> "higher jumps";
            case "levitation" -> "floating upward";
            case "paralysis" -> "unable to move";
            case "exposed" -> "taking extra damage";
            case "saturation" -> "";
            default -> name.replace('_', ' ') + (level > 0 ? " " + (level + 1) : "");
        };
        return text.isEmpty() ? "hunger refilled" : text + " for " + seconds(seconds);
    }

    private static String seconds(double n) { return number(n) + (n == 1 ? " second" : " seconds"); }
    private static String number(double n) { return BigDecimal.valueOf(n).stripTrailingZeros().toPlainString(); }
}
