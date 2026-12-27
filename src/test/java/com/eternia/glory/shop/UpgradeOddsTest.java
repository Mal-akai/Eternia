package com.eternia.glory.shop;

/** The wheel's promises: coins help, a stack costs more, and nobody can profit from it in the long run. */
public final class UpgradeOddsTest {
    public static void main(String[] args) {
        var odds = UpgradeOdds.DEFAULT;
        assert odds.minimum(1) == 1 && odds.minimum(16) == 1 && odds.minimum(17) == 2 && odds.minimum(64) == 4;
        assert odds.chance(64, 64, 1, 0) == 0 && odds.chance(64, 64, 64, 3) == 0 : "too few coins";
        assert odds.chance(0, 64, 1, 5) == 0;
        for (int items : new int[]{1, 16, 40, 64}) for (double worth : new double[]{1, 64, 1024}) for (double target : new double[]{1, 96, 1024, 10624}) {
            double last = 0;
            for (int coins = odds.minimum(items); coins <= odds.maximum(items); coins++) {
                double c = odds.chance(worth, target, items, coins);
                assert c > last : "each coin helps";
                assert c <= odds.cap() + 1e-9 && c * target <= worth : "never profitable";
                last = c;
            }
            assert Math.abs(last - odds.cap() * Math.min(1, worth / target)) < 1e-9 : "the most coins reach the cap";
        }
        // Whatever an admin sets, it stays a chance and the coin steps stay finite.
        assert new UpgradeOdds(.5, 0, .75, 16).maximum(16) == 1 && new UpgradeOdds(.5, .1, .2, 16).maximum(16) == 1;
        var wild = new UpgradeOdds(9, 9, 9, 0);
        assert wild.chance(1, 1, 1, 1) == 1 && wild.itemsPerCoin() == 1 && new UpgradeOdds(0, 1e-9, 1, 1).maximum(64) == 64 * 10_001;
        for (Object[] row : new Object[][]{{"iron to gold", 64., 96.}, {"iron to diamond", 64., 1024.}, {"diamond to netherite ingot", 1024., 10624.}, {"leaf to netherite ingot", 1., 10624.}}) {
            var line = new StringBuilder(row[0] + ":");
            for (int coins : new int[]{1, 5, 10, 14}) line.append("  ").append(coins).append(" = ").append(UpgradeOdds.percent(odds.chance((double) row[1], (double) row[2], 1, coins)));
            System.out.println(line);
        }
        System.out.println("UpgradeOddsTest passed");
    }
}
