package eternia.progress;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;

/**
 * The numbers of skill mastery, with no game objects, so they can be tested on their own ({@code masteryTest}).
 * Every skill holds 0 to {@link #MAX} mastery in the player's soul journal. PROVISIONAL BALANCE: first playtest values.
 */
public final class MasteryRules {
    private MasteryRules() {}
    /** Full mastery: the skill evolves. */
    public static final int MAX = 1000;
    public static final String[] RANKS = {"Novice", "Practised", "Skilled", "Expert", "Mastered"};
    static final int[] RANK_AT = {0, 200, 450, 700, MAX};
    /** Humans learn and master skills this many times faster than other races. */
    public static final int HUMAN = 2;
    /** An evolved skill's damage, healing and effect durations. */
    public static final float EVOLVED_POWER = 1.5f;
    /** The journal entry that holds each skill's mastery. */
    static final String KEY = "skillMastery";

    /** Mastery from one use: more for slow skills (they are used less often), half again in a real fight, double for humans. */
    public static int gain(int cooldownTicks, boolean human, boolean fight) {
        int base = Math.clamp(2 + cooldownTicks / 100, 2, 24);
        return (fight ? base * 3 / 2 : base) * (human ? HUMAN : 1);
    }

    public static int rank(int mastery) {
        int r = 0;
        while (r + 1 < RANK_AT.length && mastery >= RANK_AT[r + 1]) r++;
        return r;
    }
    public static boolean evolved(int mastery) { return mastery >= MAX; }

    /** Each rank takes 5% off the cost. A skill that costs something never becomes free. */
    public static int cost(int base, int mastery) {
        return base <= 0 ? base : Math.max(1, Math.round(base * (100 - 5 * rank(mastery)) / 100f));
    }
    /** Each rank takes 5% off the recharge; an evolved skill recharges 30% faster. */
    public static int cooldown(int baseTicks, int mastery) {
        return Math.round(baseTicks * (evolved(mastery) ? 70 : 100 - 5 * rank(mastery)) / 100f);
    }

    public static int get(CompoundTag journal, String skill) {
        return Math.clamp(journal.getCompoundOrEmpty(KEY).getIntOr(skill, 0), 0, MAX);
    }
    public static void set(CompoundTag journal, String skill, int mastery) {
        var all = journal.getCompoundOrEmpty(KEY);
        all.putInt(skill, Math.clamp(mastery, 0, MAX));
        journal.put(KEY, all);
    }
    /** Every practised skill and its mastery. */
    public static Map<String, Integer> all(CompoundTag journal) {
        var out = new LinkedHashMap<String, Integer>();
        for (String skill : journal.getCompoundOrEmpty(KEY).keySet()) out.put(skill, get(journal, skill));
        return out;
    }
}
