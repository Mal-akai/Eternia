package eternia.progress;

import static eternia.progress.SkillCategory.*;

public final class SkillCategoryTest {
    public static void main(String[] args) {
        for (var fuel : Ability.Fuel.values()) {
            for (boolean magic : new boolean[]{true, false}) {
                check(of(true, false, magic, fuel), ABILITY);
                check(of(false, true, magic, fuel), ABILITY);
                check(of(true, true, magic, fuel), ABILITY);
            }
            check(of(false, false, true, fuel), SPELL);
        }
        check(of(false, false, false, Ability.Fuel.MANA), SPELL);
        check(of(false, false, false, Ability.Fuel.STAMINA), PHYSICAL);
        check(of(false, false, false, Ability.Fuel.TAO), TAO);
        System.out.println("24 skill classification cases passed");
    }

    private static void check(SkillCategory actual, SkillCategory expected) {
        if (actual != expected) throw new AssertionError(actual + " expected " + expected);
    }
}
