package eternia.race;

import eternia.evolution.Step;
import java.util.ArrayList;
import java.util.List;

/** How a race is named to its player: the species it belongs to, its subrace, and what else that species can be. */
public final class Lineage {
    private Lineage() {}
    private static final List<String> HUMANKIND = List.of("human", Birth.ELF, Birth.HALFLING);

    public static String species(String race) {
        return switch (race) {
            case "" -> "Unassigned";
            case "dragon" -> "Dragonkind";
            case "demon" -> "Demonkind";
            case Undeath.GHOUL, Undeath.SKELETON -> "Undead";
            default -> "Humankind";
        };
    }

    public static String subrace(String race) {
        return switch (race) {
            case "" -> "Not chosen yet";
            case "dragon" -> "Half-dragon";
            case "demon" -> "Half-demon";
            default -> Character.toUpperCase(race.charAt(0)) + race.substring(1);
        };
    }

    /** Subraces a White Room choice ("human", "demon" or "dragon") can be born as. */
    public static List<String> births(String kind) { return kind.equals("human") ? HUMANKIND : List.of(kind); }

    /** Every form that can be reached from {@code race} during play, nearest first. Forms it can be born as are left out. */
    static List<String> later(String race) {
        var out = new ArrayList<String>();
        out.add(race);
        for (int i = 0; i < out.size(); i++) for (Step s : Step.ALL)
            if (s.from().equals(Step.RACE + out.get(i)) && !out.contains(s.toRace()) && !births(race).contains(s.toRace())) out.add(s.toRace());
        out.removeFirst();
        return out;
    }

    /** The subraces of a White Room choice, for {@link eternia.text.Emphasis}. */
    public static String about(String kind) {
        if (!kind.equals("human")) return "**Subraces:** only " + subrace(kind) + " for now.";
        int human = 100 - 2 * Birth.ODDS;
        var out = new StringBuilder("**SUBRACES YOU CAN BE BORN AS**");
        for (String b : HUMANKIND) out.append("\n**").append(subrace(b)).append("** ").append(b.equals("human") ? human : Birth.ODDS).append("% chance")
            .append(b.equals("human") ? "" : ": " + Birth.traits(b).replace("\n", ", "));
        var common = later("human");
        out.append("\n\n**FORMS YOU CAN TURN INTO LATER**\n").append(String.join(", ", common.stream().map(Lineage::subrace).toList()));
        for (String b : HUMANKIND) for (String r : later(b))
            if (!common.contains(r)) out.append(", ").append(subrace(r)).append(" (").append(subrace(b)).append(" only)");
        return out.toString();
    }
}
