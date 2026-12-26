package eternia.magic;

import eternia.progress.Abilities;
import eternia.progress.Ability;
import eternia.race.Physiology;
import net.minecraft.server.level.ServerPlayer;

/**
 * The four kinds of magic (GOD/Noxys, 26 Dec 2026): each belongs to a people. A spell is a data skill in
 * {@code eternia/registry/spells.json} with {@code "magic"} naming one of these. How to add one: docs/SPELLS.md.
 *
 * <p>PROVISIONAL: anyone can learn any spell from its scroll, as structured spells are not bound to an affinity, and
 * a people's own magic costs them less.
 */
public enum Magic {
    MAGIK("Magik", "human magic", 0xffffc36b),
    HIGH_MAGIK("High Magik", "elf magic", 0xff8fe8c4),
    DRACONIC("Draconic Magic", "dragon magic", 0xffff8a5c),
    DEMONIC("Demonic Magic", "demon magic", 0xffe0709a);

    /** Percent off the mana of your own people's magic. */
    public static final int KIN = 25;
    public final String title, people;
    public final int color;
    Magic(String title, String people, int color) { this.title = title; this.people = people; this.color = color; }

    /** The magic a skill belongs to, or null if it is no spell of a people. */
    public static Magic of(String skill) {
        var j = Abilities.DATA_SKILLS.get(skill);
        return j != null && j.has("magic") ? valueOf(j.get("magic").getAsString()) : null;
    }

    /** The magic a race is born to, or null before a race is chosen. What someone turned into counts, not what they were. */
    public static Magic ofRace(String race) {
        return switch (race) {
            case "" -> null;
            case "elf", "vampire" -> HIGH_MAGIK;
            case "dragon", "lizardfolk" -> DRACONIC;
            case "demon" -> DEMONIC;
            default -> MAGIK;
        };
    }

    /** What a skill costs this caster before mastery. */
    public static int cost(ServerPlayer p, Ability a) { return cost(ofRace(Physiology.race(p)), a); }
    public static int cost(Magic own, Ability a) {
        return own != null && of(a.id()) == own ? Math.max(1, a.cost() * (100 - KIN) / 100) : a.cost();
    }
}
