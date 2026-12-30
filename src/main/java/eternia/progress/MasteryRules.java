package eternia.progress;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;

/**
 * The numbers of mastery, with no game objects, so they can be tested on their own ({@code masteryTest}). A skill
 * holds 0 to {@link #MAX} mastery points in the player's soul journal, shown as a level up to {@link #CAP}. Every level
 * helps a little; the {@link #MILESTONES} (GOD/Noxys, 24 Dec 2026) help a lot. PROVISIONAL BALANCE: first playtest values.
 */
public final class MasteryRules {
    private MasteryRules() {}
    /** The highest level, and the points it takes. */
    public static final int CAP = 100, MAX = 1000;
    /** Levels that bring a big buff. */
    public static final int[] MILESTONES = {1, 10, 25, 50, 75, CAP};
    /** Humans learn and master skills this many times faster than other races. */
    public static final int HUMAN = 2;
    /** The big buffs, one per milestone, in percent: stronger, faster recharge, cheaper. */
    static final int[] POWER = {5, 0, 5, 10, 0, 15}, RECHARGE = {0, 5, 0, 5, 5, 0}, COST = {0, 0, 10, 0, 10, 0};
    /** The journal entry that holds each skill's mastery points. */
    static final String KEY = "skillMastery";

    /** Points from one use: more for slow skills (they are used less often), half again in a real fight, double for humans. */
    public static int gain(int cooldownTicks, boolean human, boolean fight) {
        int base = Math.clamp(2 + cooldownTicks / 100, 2, 24);
        return (fight ? base * 3 / 2 : base) * (human ? HUMAN : 1);
    }

    /** Level 0 before the first use, 1 from the first use, 100 at full mastery. */
    public static int level(int points) { return points <= 0 ? 0 : Math.clamp(points * CAP / MAX, 1, CAP); }
    /** The fewest points that give this level. */
    public static int points(int level) { return level == 1 ? 1 : Math.clamp(level, 0, CAP) * MAX / CAP; }
    /** The next milestone above this level, or 0 at the cap. */
    public static int next(int level) { for (int m : MILESTONES) if (m > level) return m; return 0; }
    /** Whether going from one level to another passes a milestone. */
    public static boolean milestone(int before, int after) { return next(before) != next(after); }
    public static boolean mastered(int level) { return level >= CAP; }

    private static int reached(int[] buffs, int level) {
        int sum = 0;
        for (int i = 0; i < MILESTONES.length; i++) if (level >= MILESTONES[i]) sum += buffs[i];
        return sum;
    }
    /** Extra damage, healing and effect duration in percent: 0.25 a level and the milestones; 60 at level 100. */
    public static float power(int level) { return level * 0.25f + reached(POWER, level); }
    /** Percent off the recharge: 0.15 a level and the milestones; 30 at level 100. */
    public static float recharge(int level) { return level * 0.15f + reached(RECHARGE, level); }
    /** Percent off the cost, from milestones only; 20 at level 100. */
    public static int saving(int level) { return reached(COST, level); }

    /** A skill that costs something never becomes free. */
    public static int cost(int base, int level) { return cost(base, level, 0); }
    /** {@code more}: percent that something else takes off, added to what practice does ({@link Buffs}). */
    static int cost(int base, int level, int more) { return base <= 0 ? base : Math.max(1, Math.round(base * (100 - saving(level) - more) / 100f)); }
    public static int cooldown(int baseTicks, int level) { return cooldown(baseTicks, level, 0); }
    static int cooldown(int baseTicks, int level, int more) { return Math.round(baseTicks * (100 - recharge(level) - more) / 100f); }

    /** What a milestone brings, in words. */
    static String buff(int milestone) {
        for (int i = 0; i < MILESTONES.length; i++) if (MILESTONES[i] == milestone) {
            var out = new java.util.ArrayList<String>();
            if (POWER[i] > 0) out.add(POWER[i] + "% stronger");
            if (RECHARGE[i] > 0) out.add(RECHARGE[i] + "% faster recharge");
            if (COST[i] > 0) out.add(COST[i] + "% cheaper");
            return String.join(", ", out);
        }
        return "";
    }

    public static int get(CompoundTag journal, String skill) {
        return Math.clamp(journal.getCompoundOrEmpty(KEY).getIntOr(skill, 0), 0, MAX);
    }
    public static void set(CompoundTag journal, String skill, int points) {
        var all = journal.getCompoundOrEmpty(KEY);
        all.putInt(skill, Math.clamp(points, 0, MAX));
        journal.put(KEY, all);
    }
    /** Every practised skill and its points. */
    public static Map<String, Integer> all(CompoundTag journal) {
        var out = new LinkedHashMap<String, Integer>();
        for (String skill : journal.getCompoundOrEmpty(KEY).keySet()) out.put(skill, get(journal, skill));
        return out;
    }
}
