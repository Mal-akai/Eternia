package eternia.race;

import java.util.List;
import java.util.Locale;

/**
 * What a demon is born as (GOD/Noxys, 27 Dec 2026). Most are plain Cambions. One in a hundred is a legend: one of the
 * seven Virtues, "born to be true protectors", or of the seven Sins, "born to be true judges". The common blood in
 * between makes wishes, tricks and deals, or runs wild.
 */
public enum DemonKind {
    PLAIN(Family.PLAIN, "Cambion", 0xb06adf, ""),

    HUMILITY(Family.VIRTUE, "Humility", 0xa35cff, "**Lower a creature's stats** down to your own"),
    CHARITY(Family.VIRTUE, "Charity", 0xffcf3f, "**Lend your stats** to another creature"),
    CHASTITY(Family.VIRTUE, "Chastity", 0xff8fc7, "**Barriers** that also stop unwanted changes"),
    KINDNESS(Family.VIRTUE, "Kindness", 0x5fe07a, "**Change what others feel**, and no one can change you"),
    TEMPERANCE(Family.VIRTUE, "Temperance", 0xff9a3c, "**Seal away magic**"),
    PATIENCE(Family.VIRTUE, "Patience", 0xff4a4a, "**See the future**, and how much life is left"),
    DILIGENCE(Family.VIRTUE, "Diligence", 0x4f9dff, "**Speed up and strengthen** those you choose"),

    PRIDE(Family.SIN, "Pride", 0xa35cff, "**Suppress anyone stronger** than you"),
    GREED(Family.SIN, "Greed", 0xffcf3f, "**Steal** stats, energy and blessings"),
    LUST(Family.SIN, "Lust", 0xff8fc7, "**Charm** creatures into fighting for you"),
    ENVY(Family.SIN, "Envy", 0x5fe07a, "**Copy** a creature's body and gifts"),
    GLUTTONY(Family.SIN, "Gluttony", 0xff9a3c, "**Eat magic** and turn it into mana"),
    WRATH(Family.SIN, "Wrath", 0xff4a4a, "**The more you are hurt**, the harder you hit"),
    SLOTH(Family.SIN, "Sloth", 0x4f9dff, "**Slow, delay or stop** creatures"),

    DJINN(Family.COMMON, "Djinn", 0x7fd8ff, "**Wish-maker:** grants three wishes a day"),
    FAE(Family.COMMON, "Fae", 0xc8ff9a, "**Chaotic trickster:** nobody knows what the next prank does"),
    DEVIL(Family.COMMON, "Devil", 0xd8413a, "**Deal maker:** makes soul deals from birth"),
    DIABLO(Family.COMMON, "Diablo", 0x9a5a3a, "**Beastial demon:** a stronger body and a Beast Form");

    public enum Family { PLAIN, VIRTUE, SIN, COMMON }

    /** Out of 100: this many are legends, and this many are each of the four common kinds. */
    static final int LEGEND = 1, COMMON_ODDS = 12;

    public final Family family;
    public final String title, power;
    public final int color;
    DemonKind(Family family, String title, int color, String power) { this.family = family; this.title = title; this.color = color; this.power = power; }

    public String id() { return this == PLAIN ? "" : name().toLowerCase(Locale.ROOT); }
    public boolean virtue() { return family == Family.VIRTUE; }
    public boolean sin() { return family == Family.SIN; }
    public boolean legend() { return virtue() || sin(); }

    /** The pattern of the marks on their skin, one for each family and each common birth. */
    private String marks() {
        return switch (this) {
            case DJINN -> "smoke";
            case FAE -> "vine";
            case DEVIL -> "contract";
            case DIABLO -> "stripes";
            default -> virtue() ? "grace" : sin() ? "thorns" : "cracks";
        };
    }
    /** A Diablo's own brown would vanish on skin, so its stripes are ember. */
    public int markColor() { return this == DIABLO ? 0xff7a35 : color; }
    public String markTexture(int tier, boolean slim) { return "textures/entity/demon_marks/" + marks() + "_" + Math.clamp(tier, 1, 5) + (slim ? "_slim" : "") + ".png"; }

    public static DemonKind of(String id) {
        for (var k : values()) if (k.id().equals(id)) return k;
        return PLAIN;
    }
    static List<DemonKind> family(Family f) { return java.util.Arrays.stream(values()).filter(k -> k.family == f).toList(); }

    /** Which birth a d100 gives; {@code legend} picks among the fourteen when it comes up. */
    static DemonKind born(int d100, int legend) {
        if (d100 > 100 - LEGEND) return values()[1 + Math.floorMod(legend, 14)];
        int common = (d100 - 1) / COMMON_ODDS;
        var kinds = family(Family.COMMON);
        return common < kinds.size() ? kinds.get(common) : PLAIN;
    }

    /** "Virtue of Patience", "Sin of Greed", "Djinn". */
    public String full() { return virtue() ? "Virtue of " + title : sin() ? "Sin of " + title : title; }

    /** "a Virtue of Patience", for sentences. */
    public String named() { return (full().startsWith("I") ? "an " : "a ") + full(); }

    /** The odds in words, for the White Room and the reroll page. */
    public static String odds() {
        int common = family(Family.COMMON).size() * COMMON_ODDS;
        return "**" + (100 - LEGEND - common) + "%** plain Cambion, **" + COMMON_ODDS + "%** each for Djinn, Fae, Devil and Diablo, {+" + LEGEND + "% a Virtue or a Sin}";
    }

    /** What every member of the family has, for {@link eternia.text.Emphasis}. */
    public String shared() {
        return switch (family) {
            case VIRTUE -> "{+Healing +25%}\n{+Exorcism from birth, twice as strong}\n**Death Ward:** nothing near you can die for 10 seconds";
            case SIN -> "{+You can force a possession}\n{+Creatures resist your judgement badly}\n{+Demons resist your commands badly}";
            default -> "";
        };
    }
}
