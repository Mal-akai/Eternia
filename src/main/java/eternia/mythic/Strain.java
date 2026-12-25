package eternia.mythic;

/**
 * The arithmetic of a Mythic ability (GOD/Noxys's D&D sheets for Zero, Aion and Na'Var), kept free of Minecraft so
 * {@code mythicTest} can check it alone. Four charges, a strain meter from 0 to 10, a d20 backlash roll after every
 * use, and overclocking when the charges run out.
 */
public final class Strain {
    private Strain() {}

    public static final int CHARGES = 4, MAX = 10;
    /** Backlash takes this much strain off the meter. */
    public static final int RELIEF = 3;
    /** Each charge you do not have adds this much strain (and costs 1d6 health). */
    public static final int OVERCLOCK = 2;
    /** Uses needed for ranks I to V. PROVISIONAL: the sheets only fix the starting rank. */
    static final int[] RANK_AT = {0, 10, 25, 60, 120};

    /** The highest d20 result that causes backlash: 5% at 0-2, 15% at 3-4, 25% at 5-6, 40% at 7-8, 60% at 9, 100% at 10. */
    public static int backlashOn(int strain) {
        if (strain >= 10) return 20;
        if (strain == 9) return 12;
        if (strain >= 7) return 8;
        if (strain >= 5) return 5;
        if (strain >= 3) return 3;
        return 1;
    }

    public static int backlashPercent(int strain) { return backlashOn(strain) * 5; }

    /** What one use does to the meter, before any malfunction. {@code missing} is how many charges had to be borrowed. */
    public record Use(int charges, int strain, int missing) {
        public boolean overclocked() { return missing > 0; }
    }

    public static Use use(int charges, int strain, int cost, int gain, boolean doubled) {
        int missing = Math.max(0, cost - charges);
        int added = gain + OVERCLOCK * missing;
        if (doubled) added *= 2;
        return new Use(Math.max(0, charges - cost), Math.min(MAX, strain + added), missing);
    }

    /** Overclocking always malfunctions; otherwise the d20 is read against the meter as it stands after the use. */
    public static boolean backlash(Use use, int d20) { return use.overclocked() || d20 <= backlashOn(use.strain()); }

    public static int relieve(int strain, int by) { return Math.max(0, strain - by); }

    /** Rank 1 to 5 for a number of uses. */
    public static int rank(int uses) {
        int r = 1;
        for (int i = 0; i < RANK_AT.length; i++) if (uses >= RANK_AT[i]) r = i + 1;
        return r;
    }

    public static int usesFor(int rank) { return RANK_AT[Math.clamp(rank, 1, RANK_AT.length) - 1]; }

    public static String roman(int rank) { return new String[]{"I", "II", "III", "IV", "V"}[Math.clamp(rank, 1, 5) - 1]; }
}
