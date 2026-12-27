package com.eternia.glory.shop;

/**
 * The price and odds of the upgrade wheel. PROVISIONAL numbers (Claude, for GOD/Noxys, 26 Dec 2026: "super low except
 * we give better odds the more god coins you add"). The chance never beats what the item is worth, so nobody can
 * profit from the wheel in the long run, however many coins they add.
 */
public final class UpgradeOdds {
    private UpgradeOdds() {}
    /** One coin covers this many items. A full stack of 64 needs at least 4 coins. */
    public static final int ITEMS_PER_COIN = 16;
    /** Chance of a fair swap (same value in as out) with the least coins, what each further set of coins adds, and the most it can reach. */
    public static final double BASE = 0.10, PER_COIN = 0.05, CAP = 0.75;
    private static final int BEST = 1 + (int) Math.round((CAP - BASE) / PER_COIN);

    public static int minimum(int items) { return Math.max(1, (items + ITEMS_PER_COIN - 1) / ITEMS_PER_COIN); }

    /** More coins than this change nothing. */
    public static int maximum(int items) { return minimum(items) * BEST; }

    /** Chance from 0 to 1. The values are for one item each: as many come out as went in. */
    public static double chance(double worth, double target, int items, int coins) {
        int least = minimum(items);
        if (coins < least || !(worth > 0) || !(target > 0)) return 0;
        double luck = Math.min(CAP, BASE + PER_COIN * ((double) coins / least - 1));
        return luck * Math.min(1, worth / target);
    }

    public static String percent(double chance) {
        double c = chance * 100;
        return c <= 0 ? "0%" : c < 0.01 ? "<0.01%" : String.format(java.util.Locale.ROOT, c < 1 ? "%.2f%%" : c < 10 ? "%.1f%%" : "%.0f%%", c);
    }
}
