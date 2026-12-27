package com.eternia.glory.shop;

/**
 * The price and odds of the upgrade wheel. The starting numbers are Claude's, approved by GOD/Noxys (26 Dec 2026:
 * "super low except we give better odds the more god coins you add"); admins change them with /glory odds. The chance
 * never beats what the item is worth, so nobody can profit from the wheel in the long run, however many coins they add.
 *
 * @param base         chance of a fair swap (same value in as out) with the least coins, 0 to 1
 * @param perCoin      what each further set of coins adds
 * @param cap          the most coins can raise it to
 * @param itemsPerCoin one coin covers this many items; with 16, a full stack of 64 needs at least 4 coins
 */
public record UpgradeOdds(double base, double perCoin, double cap, int itemsPerCoin) {
    public static final UpgradeOdds DEFAULT = new UpgradeOdds(0.10, 0.05, 0.75, 16);

    public UpgradeOdds {
        base = Math.clamp(base, 0.0, 1.0); perCoin = Math.clamp(perCoin, 0.0, 1.0); cap = Math.clamp(cap, 0.0, 1.0);
        itemsPerCoin = Math.clamp(itemsPerCoin, 1, 64);
    }

    public int minimum(int items) { return Math.max(1, (items + itemsPerCoin - 1) / itemsPerCoin); }

    /** More coins than this change nothing. */
    public int maximum(int items) {
        double steps = perCoin > 0 && cap > base ? Math.ceil((cap - base) / perCoin - 1e-9) : 0;
        return minimum(items) * (1 + (int) Math.min(steps, 10_000));
    }

    /** Chance from 0 to 1. The values are for one item each: as many come out as went in. */
    public double chance(double worth, double target, int items, int coins) {
        int least = minimum(items);
        if (coins < least || !(worth > 0) || !(target > 0)) return 0;
        double luck = Math.min(cap, base + perCoin * ((double) coins / least - 1));
        return luck * Math.min(1, worth / target);
    }

    public static String percent(double chance) {
        double c = chance * 100;
        return c <= 0 ? "0%" : c < 0.01 ? "<0.01%" : String.format(java.util.Locale.ROOT, c < 1 ? "%.2f%%" : c < 10 ? "%.1f%%" : "%.0f%%", c);
    }
}
