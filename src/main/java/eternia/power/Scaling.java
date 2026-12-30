package eternia.power;

import eternia.progress.PowerRarity;

/**
 * How far a character can grow, with no game objects, so it can be tested on its own ({@code scalingTest}). GOD/Noxys,
 * 30 Dec 2026: percentages instead of multipliers, planned around fights between players first; bosses and dragons are
 * fitted to the players afterwards.
 *
 * <p>Every bonus is a part of the written number and they are added up, never multiplied with each other: +50% and +25%
 * make +75%. While Systemus seals a soul, points give the bonuses. Once the seal is lifted the soul gives them by its own
 * maximum Tao. Health grows faster than damage, so a fight between equals gets longer as they grow, not shorter.
 * PROVISIONAL BALANCE: every number.
 */
public final class Scaling {
    private Scaling() {}
    /** The most Tao a soul holds. */
    public static final int FULL = 10_000;

    /** What a free soul adds to skills, healing, shields and strikes: 1% for every 50 Tao, +200% at 10,000. */
    public static double soul(int tao) { return tao / 5_000.0; }
    /** What a free soul adds to maximum health: +100% at once, for the points it lost, and 3% for every 100 Tao, +400% at 10,000. */
    public static double health(int tao) { return tao <= 0 ? 0 : 1 + tao * 3 / 10_000.0; }
    /** Every rank of the body, in any stat, adds this much maximum health; all 80 make +200%. */
    public static final double RANK_HEALTH = .025;
    /** What a free soul's Mana and Stamina hold in place of what Systemus lent it. */
    public static int pool(int tao) { return 60 + tao / 2; }
    /** How much of every rank that points can buy the soul gives by itself, 0 to 1. */
    public static double share(int tao) { return Math.clamp(tao / (double) FULL, 0, 1); }

    // ---- Ascension: leaving Systemus and its points for the soul (eternia.progress.Ascension). ----
    /** Trained ranks and great deeds that make somebody more than Systemus can hold. */
    public static final int ASCEND_RANKS = 60, ASCEND_DEEDS = 3;
    /** All 80 body ranks and 40 circuit ranks. Points past them add nothing. */
    public static final int MOST_RANKS = 120;
    /** The Tao a soul begins with once its ranks are boiled down into it: 1,300 with 60 ranks, 2,500 with all. */
    public static int ascended(int ranks) { return 100 + 20 * Math.clamp(ranks, 0, MOST_RANKS); }
    /** What training is worth after that: a Physical or Magika Point becomes this much energy, and 20 make 1 maximum Tao. */
    public static final int POINT_ENERGY = 10;

    /** What the rarity of an ability adds to its own skills. */
    public static double rarity(PowerRarity r) {
        return r == null ? 0 : switch (r) {
            case COMMON, RARE -> 0; case EPIC -> .05; case UNIQUE -> .10; case LEGENDARY -> .15; case MYTHIC -> .20; case TRANSCENDENT -> .25;
        };
    }
    /** Each rank of Melee strength, on strikes and Stamina skills. */
    public static final double STRENGTH = .05;
    /** Each rank of the Power circuit, on Mana skills and magic. */
    public static final double MAGIKA = .08;
    /** The part of a skill's damage that reaches another player, so that no skill ends a duel in one or two blows. */
    public static final double DUEL = .35;
    /** The most one gunshot, cannonball or car may take from a player, as a part of their full health. */
    public static final double SHOT = .45;
    public static double shot(double damage, double health) { return Math.min(damage, SHOT * health); }

    /** Out of a fight a free soul mends this part of its extra health each second. */
    public static final double MEND = .02;
    public static final int MEND_WAIT = 200;
}
