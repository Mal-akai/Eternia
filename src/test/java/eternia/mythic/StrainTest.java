package eternia.mythic;

/** Checks the Mythic rules against the numbers on GOD/Noxys's D&D sheets. Run by the mythicTest Gradle task. */
public final class StrainTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    public static void main(String[] args) {
        int[] percent = {5, 5, 5, 15, 15, 25, 25, 40, 40, 60, 100};
        for (int s = 0; s <= 10; s++) {
            check(Strain.backlashPercent(s) == percent[s], "backlash odds at strain " + s);
            int hits = 0;
            for (int d = 1; d <= 20; d++) if (Strain.backlash(new Strain.Use(1, s, 0), d)) hits++;
            check(hits * 5 == percent[s], "d20 faces that backlash at strain " + s);
        }
        check(Strain.use(4, 0, 1, 1, false).equals(new Strain.Use(3, 1, 0)), "an ordinary use");
        // Zero's own example: Undo (2 charges, +3) with no charges left borrows two charges and adds 7.
        var undo = Strain.use(0, 0, 2, 3, false);
        check(undo.equals(new Strain.Use(0, 7, 2)) && undo.overclocked(), "the sheet's overclocked Undo");
        for (int d = 1; d <= 20; d++) check(Strain.backlash(undo, d), "overclocking always malfunctions");
        check(Strain.use(1, 0, 2, 2, false).equals(new Strain.Use(0, 4, 1)), "one charge short");
        check(Strain.use(4, 0, 2, 3, true).strain() == 6, "Borrowed Time doubles the next strain");
        check(Strain.use(4, 9, 2, 3, false).strain() == 10, "the meter stops at 10");
        check(Strain.relieve(2, Strain.RELIEF) == 0 && Strain.relieve(10, Strain.RELIEF) == 7, "relief stops at 0");
        check(Strain.rank(0) == 1 && Strain.rank(9) == 1 && Strain.rank(25) == 3 && Strain.rank(9999) == 5, "ranks");
        for (int r = 1; r <= 5; r++) check(Strain.rank(Strain.usesFor(r)) == r, "rank thresholds " + r);
        System.out.println("Mythic strain rules: passed");
        BirthOddsTest.main(args);
        eternia.progress.AbilityLevelTest.main(args);
        eternia.progress.SkillCategoryTest.main(args);
    }
}
