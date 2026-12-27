package com.eternia.glory.shop;

/** The wheel's promises: coins help, a stack costs more, and nobody can profit from it in the long run. */
public final class UpgradeOddsTest {
    public static void main(String[] args) {
        assert UpgradeOdds.minimum(1) == 1 && UpgradeOdds.minimum(16) == 1 && UpgradeOdds.minimum(17) == 2 && UpgradeOdds.minimum(64) == 4;
        assert UpgradeOdds.chance(64, 64, 1, 0) == 0 && UpgradeOdds.chance(64, 64, 64, 3) == 0 : "too few coins";
        assert UpgradeOdds.chance(0, 64, 1, 5) == 0;
        for (int items : new int[]{1, 16, 40, 64}) for (double worth : new double[]{1, 64, 1024}) for (double target : new double[]{1, 96, 1024, 10624}) {
            double last = 0;
            for (int coins = UpgradeOdds.minimum(items); coins <= UpgradeOdds.maximum(items); coins++) {
                double c = UpgradeOdds.chance(worth, target, items, coins);
                assert c > last : "each coin helps";
                assert c <= UpgradeOdds.CAP + 1e-9 && c * target <= worth : "never profitable";
                last = c;
            }
            assert Math.abs(last - UpgradeOdds.CAP * Math.min(1, worth / target)) < 1e-9 : "the most coins reach the cap";
        }
        for (Object[] row : new Object[][]{{"iron to gold", 64., 96.}, {"iron to diamond", 64., 1024.}, {"diamond to netherite ingot", 1024., 10624.}, {"leaf to netherite ingot", 1., 10624.}}) {
            var line = new StringBuilder(row[0] + ":");
            for (int coins : new int[]{1, 5, 10, 14}) line.append("  ").append(coins).append(" = ").append(UpgradeOdds.percent(UpgradeOdds.chance((double) row[1], (double) row[2], 1, coins)));
            System.out.println(line);
        }
        System.out.println("UpgradeOddsTest passed");
    }
}
