package eternia.progress;

/** Milestones land exactly where they should and levels never go down. Run by the mythicTest Gradle task. */
public final class AbilityLevelTest {
    public static void main(String[] args) {
        for (int i = 0; i < AbilityLevel.CASTS.length; i++) {
            check(AbilityLevel.of(AbilityLevel.CASTS[i]) == AbilityLevel.MILESTONES[i], "milestone " + AbilityLevel.MILESTONES[i]);
            if (i > 0) check(AbilityLevel.of(AbilityLevel.CASTS[i] - 1) < AbilityLevel.MILESTONES[i], "not early " + AbilityLevel.MILESTONES[i]);
            check(AbilityLevel.tier(AbilityLevel.CASTS[i]) == Math.min(i, AbilityLevel.LAST_TIER), "tier " + i);
        }
        for (int c = 1; c < 1200; c++) check(AbilityLevel.of(c) >= AbilityLevel.of(c - 1) && AbilityLevel.of(c) <= 100, "steady at " + c);
        System.out.println("Ability levels: passed");
    }
    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }
}
