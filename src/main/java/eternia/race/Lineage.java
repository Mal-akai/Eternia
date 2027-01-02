package eternia.race;

import eternia.evolution.Step;
import java.util.ArrayList;
import java.util.List;

/** How a race is named to its player: the species it belongs to, its subrace, and what else that species can be. */
public final class Lineage {
    private Lineage() {}

    public static String species(String race) {
        return switch (base(race)) {
            case "" -> "Unassigned";
            case "dragon" -> "Dragonkind";
            case "demon" -> "Demonkind";
            case "beast" -> "Beastkind";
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
        if (race.startsWith("dragon:")) return dragonKind(race).title;
        if (race.startsWith("beast:")) return beastKind(race).title;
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
        return "**Mana is your life:** {-at 0 you die}\n**Marks on your skin** show your tier: higher tiers have more\n" + (kind == DemonKind.PLAIN ? "" : kind.power + "\n" + (kind.shared().isEmpty() ? "" : kind.shared() + "\n")) + HumanKind.active(Demon.own(kind)) + "\n";
    }

    private static DragonKind dragonKind(String race) { return DragonKind.of(parts(race)[2]); }
    /** What a Dragonkind birth gives, or nothing for plain half-dragons and other races. */
    public static String dragon(String race) { return base(race).equals("dragon") ? dragonKind(race).traits() : ""; }

    private static BeastKind beastKind(String race) { var k = BeastKind.of(parts(race)[2]); return k == null ? BeastKind.WEREWOLF : k; }
    /** What a Beastkind birth gives, or nothing for other races. */
    public static String beast(String race) { return base(race).equals("beast") ? beastKind(race).traits() : ""; }

    /** The skill that comes with being born as this ("elf", "demon:1:greed"). */
    public static String skill(String race) {
        var human = HumanKind.of(race);
        return human != null ? human.skill : switch (base(race)) { case "demon" -> Demon.own(kind(race)); case "dragon" -> dragonKind(race).own(); case "beast" -> beastKind(race).skills.getFirst(); default -> ""; };
    }

    /** Subraces a White Room choice ("human", "demon", "dragon" or "beast") can be born as. */
    public static List<String> births(String kind) { return kind.equals("human") ? List.copyOf(Births.chances("human").keySet()) : kind.equals("demon") ? DEMONKIND : kind.equals("beast") ? Births.chances(kind).keySet().stream().map(id -> BeastKind.of(id).shown()).toList() : Births.chances("dragon").keySet().stream().map(id -> DragonKind.of(id).shown()).toList(); }
    private static final List<String> DEMONKIND = List.of("demon", "demon:0:djinn", "demon:0:fae", "demon:0:devil", "demon:0:diablo", "demon:0:virtue", "demon:0:sin");

    /** One part of the wheel a new soul spins: where it starts and how wide it is, out of 100. */
    public record Slice(String name, int from, int percent, int color) {}

    /** The wheel of a White Room choice, at the real odds of {@link Births} and {@link DemonKind}. */
    public static List<Slice> wheel(String kind) {
        var out = new ArrayList<Slice>();
        if (kind.equals("human")) for (var e : Births.chances(kind).entrySet()) { var k = HumanKind.of(e.getKey()); add(out, k.title(), e.getValue(), k.color); }
        else if (kind.equals("demon")) {
            add(out, "Virtue or Sin", DemonKind.LEGEND, 0xffffd75a);
            add(out, "Djinn", DemonKind.COMMON_ODDS, 0xff5f9fb5);
            add(out, "Fae", DemonKind.COMMON_ODDS, 0xff7f9f4f);
            add(out, "Devil", DemonKind.COMMON_ODDS, 0xffb03a34);
            add(out, "Diablo", DemonKind.COMMON_ODDS, 0xffb5703a);
            add(out, "Cambion", 100 - DemonKind.LEGEND - 4 * DemonKind.COMMON_ODDS, 0xff7a5590);
        } else if (kind.equals("beast")) for (var e : Births.chances(kind).entrySet()) { var k = BeastKind.of(e.getKey()); add(out, k.title, e.getValue(), k.color); }
        else for (var e : Births.chances("dragon").entrySet()) { var k = DragonKind.of(e.getKey()); add(out, k.title, e.getValue(), k.color); }
        return out;
    }
    private static void add(List<Slice> out, String name, int percent, int color) {
        out.add(new Slice(name, out.stream().mapToInt(Slice::percent).sum(), percent, color));
    }

    /** The part of the wheel that stands for this race ("elf", "demon:1:greed"). */
    public static Slice slice(String race) {
        String base = base(race);
        var wheel = wheel(Birth.humankind(base) ? "human" : base);
        var kind = kind(race);
        String name = !base.equals("demon") ? subrace(race) : kind == DemonKind.PLAIN ? "Cambion" : kind.legend() ? "Virtue or Sin" : kind.title;
        return wheel.stream().filter(s -> s.name().equals(name)).findFirst().orElse(wheel.getFirst());   // one that was switched off a moment ago
    }

    /** Every form that can be reached from {@code race} during play, nearest first. Forms it can be born as are left out. */
    static List<String> later(String race) {
        var out = new ArrayList<String>();
        out.add(race);
        for (int i = 0; i < out.size(); i++) for (Step s : Step.ALL)
            if (Step.takes(out.get(i), s) && !out.contains(s.toRace()) && !births(race).contains(s.toRace())) out.add(s.toRace());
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
        if (kind.equals("beast")) {
            var out = new StringBuilder("**WHAT YOU CAN BE BORN AS**\n").append(BeastKind.odds());
            for (String id : Births.chances(kind).keySet()) { var k = BeastKind.of(id); out.append("\n**").append(k.title).append(":** ").append(k.power).append(". {-").append(k.weakness).append("}. ").append(HumanKind.active(k.skills.getFirst())); }
            return out.toString();
        }
        if (!kind.equals("human")) {
            var out = new StringBuilder("**WHAT YOU CAN BE BORN AS**\n").append(DragonKind.odds());
            for (String id : Births.chances("dragon").keySet()) { var k = DragonKind.of(id); out.append("\n**").append(k.title).append(":** ").append(k.power).append(k.weakness.isEmpty() ? ". " : ". {-" + k.weakness + "}. ").append(HumanKind.active(k.own())); }
            return out.toString();
        }
        var out = new StringBuilder("**WHAT YOU CAN BE BORN AS**\n").append(Birth.odds());
        for (String b : births("human")) out.append("\n**").append(subrace(b)).append(":** ").append(Birth.traits(b).replace("\n", ", "));
        var common = later("human");
        out.append("\n\n**FORMS YOU CAN TURN INTO LATER**\n").append(String.join(", ", common.stream().map(Lineage::subrace).toList()));
        for (String b : births("human")) for (String r : later(b))
            if (!common.contains(r)) out.append(", ").append(subrace(r)).append(" (").append(subrace(b)).append(" only)");
        return out.toString();
    }
}
