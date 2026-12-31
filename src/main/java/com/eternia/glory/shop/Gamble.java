package com.eternia.glory.shop;

import java.util.function.DoubleSupplier;

/**
 * The rules and true odds of Goldie's Den, the gambling page of /glory shop. Numbers are Claude's, admins change them
 * with /glory gamble. Coins are earned by playing and nothing here touches real money. What a game gives back never
 * passes 100%, so the Den cannot be farmed, and every chance used here is the one the player is shown.
 *
 * @param derby     what the Critter Derby gives back in the long run, 0.1 to 1 (0.95 is 95 of every 100 coins)
 * @param heist     the same for the Dragon Heist
 * @param reels     the same for the Lucky Reels
 * @param maxDivine the largest bet in God Coins
 * @param maxCoins  the largest bet in ordinary money, in copper
 * @param open      false closes the Den
 */
public record Gamble(double derby, double heist, double reels, int maxDivine, int maxCoins, boolean open) {
    public static final int DIVINE_LIMIT = 1000, COIN_LIMIT = 1_000_000;
    public static final Gamble DEFAULT = new Gamble(.95, .95, .95, 10, 1000, true);

    public Gamble {
        derby = share(derby); heist = share(heist); reels = share(reels);
        maxDivine = Math.clamp(maxDivine, 1, DIVINE_LIMIT); maxCoins = Math.clamp(maxCoins, 1, COIN_LIMIT);
    }
    private static double share(double s) { return s >= 0 ? Math.clamp(s, .10, 1) : .95; }   // also catches NaN

    public int max(boolean divine) { return divine ? maxDivine : maxCoins; }

    // ---- Critter Derby: pick who wins. Better pay, smaller chance. When none of them does, the House crab wins.
    /** What a coin on each racer pays. The shares add up to exactly 1, so the House's chance is what the Den keeps. */
    static final int[] PAYS = {2, 4, 6, 12};
    static final int HOUSE = PAYS.length;

    double racer(int i) { return i == HOUSE ? 1 - derby : derby / PAYS[i]; }

    int winner(double roll) {
        for (int i = 0; i < HOUSE; i++) if ((roll -= racer(i)) < 0) return i;
        return HOUSE;
    }

    // ---- Dragon Heist: each grab makes the pot bigger, or wakes the dragon. Leave whenever you like.
    /** The pot after each grab, in bets. */
    static final int[] POT = {2, 3, 5, 8, 12, 20, 35, 50};

    /** Chance that the dragon sleeps through the grab after {@code done} others. Only the first keeps a share; the rest are fair. */
    double grab(int done) { return done == 0 ? heist / POT[0] : POT[done - 1] / (double) POT[done]; }

    // ---- Lucky Reels
    static final int PIG = 0, SHROOM = 1, COIN = 2, GEM = 3, EGG = 4;
    /** How many of the 20 places on each reel a picture has. */
    static final int[] PLACES = {6, 5, 4, 3, 2};
    /** Three of a kind pays this; two pigs pay {@link #PAIR}. */
    static final int[] TRIPLE = {5, 8, 15, 25, 100};
    static final int PAIR = 2;

    /** Lines of the pay table: 0 is two pigs, then three of each picture. */
    static int pays(int line) { return line == 0 ? PAIR : TRIPLE[line - 1]; }
    private static double plain(int line) {
        double p = PLACES[line == 0 ? PIG : line - 1] / 20.0;
        return line == 0 ? 3 * p * p * (1 - p) : p * p * p;
    }
    double line(int line) {
        double all = 0;
        for (int i = 0; i <= TRIPLE.length; i++) all += plain(i) * pays(i);
        return plain(line) * reels / all;
    }

    static int multiple(int[] shown) {
        if (shown[0] == shown[1] && shown[1] == shown[2]) return TRIPLE[shown[0]];
        int pigs = 0;
        for (int s : shown) if (s == PIG) pigs++;
        return pigs == 2 ? PAIR : 0;
    }

    /** The first roll decides the line, the others only which pictures show it. A miss shows an ordinary losing spin, never a staged near miss. */
    int[] spin(DoubleSupplier roll) {
        double at = roll.getAsDouble();
        for (int i = 0; i <= TRIPLE.length; i++) if ((at -= line(i)) < 0) {
            if (i > 0) return new int[]{i - 1, i - 1, i - 1};
            int[] pair = {PIG, PIG, PIG};
            pair[Math.min(2, (int) (roll.getAsDouble() * 3))] = picture(6 + roll.getAsDouble() * 14);
            return pair;
        }
        for (int tries = 0; tries < 200; tries++) {
            int[] out = {picture(roll.getAsDouble() * 20), picture(roll.getAsDouble() * 20), picture(roll.getAsDouble() * 20)};
            if (multiple(out) == 0) return out;
        }
        return new int[]{SHROOM, COIN, GEM};
    }
    private static int picture(double place) {
        for (int i = 0; i < PLACES.length; i++) if ((place -= PLACES[i]) < 0) return i;
        return EGG;
    }
}
