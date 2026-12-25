package eternia.progress;

/**
 * Ability levels, 1 to 100 (GOD/Noxys, 24 Dec 2026): new skills open at the milestones 10, 25, 50 and 75, and at 100
 * the ability is ready to evolve. Levels come from successful casts of the ability's own skills.
 * PROVISIONAL: how many casts each milestone takes.
 */
public final class AbilityLevel {
    private AbilityLevel() {}

    public static final int MAX = 100;
    /** The level each tier of skills opens at (tier 0 at birth). The last milestone is the evolution, not a skill. */
    static final int[] MILESTONES = {1, 10, 25, 50, 75, MAX};
    /** Casts needed for each milestone. The first five are the old unlock counts, so nobody loses a skill. */
    static final int[] CASTS = {0, 25, 100, 250, 500, 1000};

    /** The level reached after this many casts: straight lines between the milestones. */
    public static int of(int casts) {
        if (casts >= CASTS[CASTS.length - 1]) return MAX;
        int i = 0;
        while (casts >= CASTS[i + 1]) i++;
        return MILESTONES[i] + Math.max(0, casts - CASTS[i]) * (MILESTONES[i + 1] - MILESTONES[i]) / (CASTS[i + 1] - CASTS[i]);
    }

    /** The fewest casts that reach this level. */
    static int casts(int level) {
        int casts = 0;
        while (of(casts) < level) casts++;
        return casts;
    }

    /** The skill tier open at this many casts. */
    static int tier(int casts) {
        int level = of(casts), t = 0;
        for (int i = 0; i < MILESTONES.length - 1; i++) if (level >= MILESTONES[i]) t = i;
        return t;
    }
    /** The last tier that opens skills. */
    static final int LAST_TIER = MILESTONES.length - 2;
}
