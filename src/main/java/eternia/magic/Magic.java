package eternia.magic;

import eternia.artisans.PlayerPoints;
import eternia.progress.Abilities;
import eternia.race.Physiology;
import net.minecraft.server.level.ServerPlayer;

/** A tradition gates structured scroll spells only. Native powers and Words keep their own rules. */
public enum Magic {
    MAGIK("Magik", "universal", 0xffffc36b),
    HIGH_MAGIK("High Magik", "high capacity", 0xff8fe8c4),
    DRACONIC("Draconic Magic", "dragon mana", 0xffff8a5c),
    DEMONIC("Demonic Magic", "demon mana", 0xffe0709a);

    public static final int HIGH_MIN = 200;
    public final String title, people;
    public final int color;
    Magic(String title, String people, int color) {
        this.title = title;
        this.people = people;
        this.color = color;
    }

    public static Magic of(String skill) {
        var j = Abilities.DATA_SKILLS.get(skill);
        return j != null && j.has("magic") ? valueOf(j.get("magic").getAsString()) : null;
    }

    /** Reuse the enhanced cast path for extra output. The server checks the same input before payment. */
    public static boolean overcharge(ServerPlayer p, String id) {
        return of(id) == DRACONIC && p.isShiftKeyDown();
    }

    public int minimum(String id) {
        var j = Abilities.DATA_SKILLS.get(id);
        int capacity = j.has("mana") ? j.get("mana").getAsInt() : 0;
        return this == HIGH_MAGIK ? Math.max(HIGH_MIN, capacity) : capacity;
    }

    public String description(String id) {
        var j = Abilities.DATA_SKILLS.get(id);
        String branch = j.has("branch") ? j.get("branch").getAsString() + " • " : "";
        return branch + people + " • " + minimum(id) + " max Mana required"
            + (this == DRACONIC ? " • Sneak to overcharge for double cost" : "");
    }

    String refusal(int capacity, int minimum, boolean dragon, boolean demon) {
        if (this == DRACONIC && !dragon) return "Requires Draconic Mana.";
        if (this == DEMONIC && !demon) return "Requires Demonic Mana.";
        return capacity < minimum ? "Requires " + minimum + " maximum Mana. You have " + capacity + "." : null;
    }

    public static String blocked(ServerPlayer p, String id) {
        Magic school = of(id);
        if (school == null) return null;
        String race = Physiology.race(p);
        boolean dragon = race.equals("dragon") || race.equals("lizardfolk")
            || eternia.race.DragonBlood.hasMana(p, race) || p.entityTags().contains("eternia_draconic_mana");
        boolean demon = race.equals("demon") || p.entityTags().contains("eternia_demonic_mana");
        return school.refusal(PlayerPoints.manaMax(p), school.minimum(id), dragon, demon);
    }
}
