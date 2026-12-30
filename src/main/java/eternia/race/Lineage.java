package eternia.race;

import eternia.evolution.Step;
import java.util.ArrayList;
import java.util.List;

/** How a race is named to its player: the species it belongs to, its subrace, and what else that species can be. */
public final class Lineage {
    private Lineage() {}
    private static final List<String> HUMANKIND = List.of("human", Birth.ELF, Birth.HALFLING);

    public static String species(String race) {
        return switch (base(race)) {
            case "" -> "Unassigned";
            case "dragon" -> "Dragonkind";
            case "demon" -> "Demonkind";
            case Undeath.GHOUL, Undeath.SKELETON -> "Undead";
            default -> "Humankind";
        };
    }

    /** The race id without a demon's tier and birth ("demon:3:greed"). */
    public static String base(String race) { int at = race.indexOf(':'); return at < 0 ? race : race.substring(0, at); }
    private static String[] parts(String race) { return (race + ":1:").split(":", -1); }
    private static int tier(String race) { return Integer.parseInt(parts(race)[1]); }
    private static DemonKind kind(String race) { return DemonKind.of(parts(race)[2]); }

    public static String subrace(String race) {
        if (race.startsWith("demon:0:")) { String s = parts(race)[2]; return Character.toUpperCase(s.charAt(0)) + s.substring(1); }   // a birth in a list, without a tier
        if (base(race).equals("demon")) {
            var kind = kind(race);
            return Demon.NAMES[tier(race)] + (kind == DemonKind.PLAIN ? "" : ", " + kind.full());
        }
        return switch (race) {
            case "" -> "Not chosen yet";
            case "dragon" -> "Half-dragon";
            default -> Character.toUpperCase(race.charAt(0)) + race.substring(1);
        };
    }

    /** The subrace in a few letters, for the Codex sidebar: a born demon shows its birth, a plain one its tier. */
    public static String brief(String race) { var kind = kind(race); return base(race).equals("demon") && kind != DemonKind.PLAIN ? kind.full() : subrace(race); }

    /** What a demon's birth and tier give, or nothing for other races. */
    public static String demon(String race) {
        if (!base(race).equals("demon")) return "";
        var kind = kind(race);
        return "**Mana is your life:** {-at 0 you die}\n**Marks on your skin** show your tier: higher tiers have more\n" + (kind == DemonKind.PLAIN ? "" : kind.power + "\n" + (kind.shared().isEmpty() ? "" : kind.shared() + "\n"));
    }

    /** Subraces a White Room choice ("human", "demon" or "dragon") can be born as. */
    public static List<String> births(String kind) { return kind.equals("human") ? HUMANKIND : kind.equals("demon") ? DEMONKIND : List.of(kind); }
    private static final List<String> DEMONKIND = List.of("demon", "demon:0:djinn", "demon:0:fae", "demon:0:devil", "demon:0:diablo", "demon:0:virtue", "demon:0:sin");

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
        if (kind.equals("demon")) {
            var out = new StringBuilder("**WHAT YOU CAN BE BORN AS**\n").append(DemonKind.odds());
            for (var k : DemonKind.family(DemonKind.Family.COMMON)) out.append("\n").append(k.power);
            for (var f : List.of(DemonKind.Family.VIRTUE, DemonKind.Family.SIN))
                out.append("\n**The 7 ").append(f == DemonKind.Family.SIN ? "Sins" : "Virtues").append(":** ").append(String.join(", ", DemonKind.family(f).stream().map(k -> k.title).toList()));
            out.append("\n\n**TIERS YOU RISE THROUGH BY KILLING**");
            for (int t = Demon.CAMBION; t <= Demon.BARON; t++) out.append("\n**").append(t).append(" ").append(Demon.NAMES[t]).append(":** ").append(Demon.GAINS[t].replace("**", ""));
            return out.toString();
        }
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
