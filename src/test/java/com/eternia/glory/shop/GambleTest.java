package com.eternia.glory.shop;

import java.util.Random;

/** The Den's promises: the odds shown are the odds played, each game gives back what it says, and nothing beats 100%. */
public final class GambleTest {
    public static void main(String[] args) {
        for (Gamble g : new Gamble[]{Gamble.DEFAULT, new Gamble(1, 1, 1, 1, 1, true), new Gamble(.1, .1, .1, 1, 1, true), new Gamble(9, Double.NaN, -4, -1, Integer.MAX_VALUE, true)}) {
            assert g.derby() >= .1 && g.derby() <= 1 && g.heist() >= .1 && g.heist() <= 1 && g.reels() >= .1 && g.reels() <= 1 && g.maxDivine() >= 1 && g.maxCoins() <= Gamble.COIN_LIMIT;
            double all = 0;
            for (int i = 0; i < Gamble.HOUSE; i++) { assert Math.abs(g.racer(i) * Gamble.PAYS[i] - g.derby()) < 1e-9 : "every racer is worth the same"; all += g.racer(i); }
            assert Math.abs(all + g.racer(Gamble.HOUSE) - 1) < 1e-9 && g.racer(Gamble.HOUSE) > -1e-9;
            double alive = 1;
            for (int i = 0; i < Gamble.POT.length; i++) {
                double c = g.grab(i);
                assert c > 0 && c <= 1;
                alive *= c;
                assert Math.abs(alive * Gamble.POT[i] - g.heist()) < 1e-9 : "leaving early or late is worth the same";
            }
            double back = 0, hits = 0;
            for (int i = 0; i <= Gamble.TRIPLE.length; i++) { back += g.line(i) * Gamble.pays(i); hits += g.line(i); }
            assert Math.abs(back - g.reels()) < 1e-9 && hits < 1;
        }
        // Play it: the chances on the page are the ones that happen, and the pictures always agree with the pay.
        var g = Gamble.DEFAULT;
        var dice = new Random(42);
        int n = 2_000_000;
        int[] wins = new int[5], lines = new int[6];
        for (int i = 0; i < n; i++) {
            wins[g.winner(dice.nextDouble())]++;
            int[] shown = g.spin(dice::nextDouble);
            int pays = Gamble.multiple(shown);
            for (int l = 0; l < 6; l++) if (Gamble.pays(l) == pays) lines[l]++;
        }
        for (int i = 0; i < 5; i++) near("racer " + i, wins[i] / (double) n, g.racer(i), n);
        for (int l = 0; l < 6; l++) near("line " + l, lines[l] / (double) n, g.line(l), n);
        System.out.printf("reels hit %.1f%% of spins%n", 100 * java.util.stream.IntStream.range(0, 6).mapToDouble(g::line).sum());
        System.out.println("GambleTest passed");
    }
    private static void near(String what, double got, double wanted, int n) {
        assert Math.abs(got - wanted) < 5 * Math.sqrt(wanted * (1 - wanted) / n) : what + ": " + got + " instead of " + wanted;
    }
}
