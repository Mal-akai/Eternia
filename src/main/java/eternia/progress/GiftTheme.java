package eternia.progress;

import java.util.Set;

/**
 * What the three abilities of one roll have in common (GOD/Noxys, 27 Dec 2026: "the 3 options dont seem related to
 * eachoher"). Every Word that can be rolled belongs to one theme, and each theme has at least three Words with an ability
 * at every rarity, so any mix of rarities fits in it. PROVISIONAL: which Word sits where.
 */
public enum GiftTheme {
    FIRE("Fire and forge", "burn, melt and harden", "KINDLE", "HEAT", "TEMPER", "INSULATE"),
    COLD("Ice and stillness", "slow, freeze and hold still", "FREEZE", "COOL", "STILL"),
    SKY("Sky and sea", "wind, storm, water and flight", "LIFT", "DISPERSE", "BREATHE", "GLIDE", "EXHALE", "THUNDER", "SURGE"),
    FORCE("Push and pull", "throw foes away or drag them in", "PUSH", "PULL", "GATHER", "REPEL", "QUAKE", "mythic_personal_space"),
    MOTION("Speed and momentum", "move first and never get caught", "HASTEN", "RELEASE", "PROPEL", "CUSHION", "PIVOT", "mythic_deja_vu"),
    BODY("A stronger body", "take hits, change shape and stay standing", "ENDURE", "SHAPE", "BALANCE", "ABSORB"),
    PROTECTION("Shields and walls", "keep yourself and your friends safe", "GUARD", "WARD", "SHELTER", "FORTIFY", "REFLECT"),
    LIFE("Life and healing", "heal, cleanse and grow", "MEND", "PURIFY", "GROW", "RESTORE", "NOURISH", "BLOOM"),
    CURSE("Curses and chains", "weaken, corrode and tie foes down", "WEAKEN", "CORRODE", "BIND", "SEAL", "SLOW", "DISSOLVE"),
    SHADOW("Shadows and tricks", "hide, slip away and confuse", "HIDE", "SILENCE", "SHRINK", "LURE", "mythic_bullshit"),
    LIGHT("Light and sight", "shine, reveal and see everything", "REVEAL", "EMIT", "UNCOVER", "RADIATE"),
    HUNT("The hunt", "sense, mark and chase down a target", "SENSE", "MARK", "GUIDE", "HUNT"),
    BLADE("Blades and precision", "cut clean and strike true", "SEVER", "SPLIT", "FOCUS", "PIERCE"),
    SOUND("Sound and rhythm", "shake, echo and interrupt", "RESONATE", "ECHO", "DISRUPT", "ROAR");

    public final String title, about;
    /** Words, and the ids of Mythic abilities, which have no Word. */
    private final Set<String> members;
    GiftTheme(String title, String about, String... members) { this.title = title; this.about = about; this.members = Set.of(members); }

    /** What the offer belongs to: its Word, or a Mythic ability's own id. */
    static String source(Packages.Offer o) { return o.pack() != null ? o.pack().word() : o.mythic().id(); }

    public static GiftTheme of(Packages.Offer o) {
        for (var t : values()) if (t.members.contains(source(o))) return t;
        return null;
    }

    /** The theme every one of these offers shares, or null. */
    public static GiftTheme shared(java.util.List<Packages.Offer> hand) {
        var first = hand.isEmpty() ? null : of(hand.getFirst());
        return first != null && hand.stream().allMatch(o -> of(o) == first) ? first : null;
    }

    /** One line above the three choices, for {@link eternia.text.Emphasis}. Empty if they share nothing. */
    public static String line(java.util.List<Packages.Offer> hand) {
        var t = shared(hand);
        return t == null ? "" : "**Theme: " + t.title + "**\nWhat they do: " + t.about + ".";
    }
}
