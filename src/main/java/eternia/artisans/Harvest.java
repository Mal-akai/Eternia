package eternia.artisans;

import net.minecraft.nbt.CompoundTag;

/**
 * Anti-farm rule for kill rewards (approved by Noxys, 18 Dec 2026): repeated kills of the same kind of
 * creature give less Tao, recovering gradually over time.
 *
 * Each player keeps a small ledger of "fatigue" per creature type. Every kill adds one unit; fatigue drains
 * steadily back to zero. The first few kills in a row are full value, then each further kill is worth less.
 * Hunting many different creatures, or coming back later, restores full value. This is an interim rule until
 * creatures carry their own native souls; it scales whatever transfer the kill handler computes.
 *
 * PROVISIONAL BALANCE: every constant below is a first playtest value, not canon.
 */
final class Harvest {
    private Harvest() {}

    /** Kills of one type that stay at full value before diminishing starts. */
    static final int FREE_KILLS = 4;
    /** Game ticks for one kill's worth of fatigue to drain (90 s; 20 kills recover in about 30 min). */
    static final int RECOVER_TICKS_PER_KILL = 1800;
    /** How sharply value falls per kill past the free ones: value = 1 / (1 + STEP * excess). */
    static final double STEP = 0.35;
    /** Lowest fraction a kill can be worth, so a hunt is never entirely pointless. */
    static final double FLOOR = 0.05;
    /** Ledger size limit per player; the stalest types are dropped first. Keeps saves small. */
    static final int MAX_TYPES = 64;

    private static final int UNIT = 1000; // fatigue stored in thousandths of a kill

    /**
     * Records one kill of {@code type} at game time {@code now} and returns the share of {@code energy} the
     * killer receives (rounded down, at least 1 when energy is positive).
     */
    static int reward(CompoundTag journal, String type, long now, int energy) {
        if (energy <= 0) return 0;
        CompoundTag ledger = journal.getCompoundOrEmpty("harvest");
        CompoundTag entry = ledger.getCompoundOrEmpty(type);
        int fatigue = drained(entry, now);
        double multiplier = multiplier(fatigue);
        entry.putInt("f", fatigue + UNIT);
        entry.putLong("t", now);
        ledger.put(type, entry);
        prune(ledger, now);
        journal.put("harvest", ledger);
        return Math.max(1, (int) Math.floor(energy * multiplier));
    }

    /** The multiplier the next kill of {@code type} would receive at {@code now}, without recording anything. */
    static double preview(CompoundTag journal, String type, long now) {
        return multiplier(drained(journal.getCompoundOrEmpty("harvest").getCompoundOrEmpty(type), now));
    }

    /** {@code fatigue} is measured before the kill being priced, so the (FREE_KILLS + 1)th kill is the first reduced one. */
    static double multiplier(int fatigue) {
        double excess = Math.max(0.0, fatigue / (double) UNIT - (FREE_KILLS - 1));
        return Math.max(FLOOR, 1.0 / (1.0 + STEP * excess));
    }

    /** Fatigue left after draining from the entry's last update until {@code now}. */
    private static int drained(CompoundTag entry, long now) {
        int fatigue = entry.getIntOr("f", 0);
        long elapsed = Math.max(0L, now - entry.getLongOr("t", now));
        long drain = elapsed * UNIT / RECOVER_TICKS_PER_KILL;
        return (int) Math.max(0L, fatigue - drain);
    }

    /** Removes fully recovered types, then the stalest ones if the ledger is still too large. */
    private static void prune(CompoundTag ledger, long now) {
        for (String key : java.util.List.copyOf(ledger.keySet()))
            if (drained(ledger.getCompoundOrEmpty(key), now) == 0) ledger.remove(key);
        while (ledger.keySet().size() > MAX_TYPES) {
            String oldest = null; long at = Long.MAX_VALUE;
            for (String key : ledger.keySet()) {
                long t = ledger.getCompoundOrEmpty(key).getLongOr("t", 0L);
                if (t < at) { at = t; oldest = key; }
            }
            ledger.remove(oldest);
        }
    }
}
