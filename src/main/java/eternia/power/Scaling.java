package eternia.power;

import eternia.progress.PowerRarity;

/**
 * How far a character can grow, with no game objects, so it can be tested on its own ({@code scalingTest}). GOD/Noxys,
 * 29 Dec 2026: abilities "need to be able to kill dragons some day", every stat needs a way to grow, and once the
 * Physical and Magika Points are gone "our soul system" must let players "scale super high as well".
 *
 * <p>Two stages share every stat. While Systemus seals a soul, points raise them. Once the seal is lifted the soul's own
 * maximum Tao does it alone: at {@link #FULL} Tao it equals every rank points can buy, and health, strikes and skills
 * keep multiplying far past that. The curves follow the dragons: a soul with the Tao of a dragon's rank can kill it.
 * PROVISIONAL BALANCE: every number.
 */
public final class Scaling {
    private Scaling() {}
    /** The most Tao a soul holds. */
    public static final int FULL = 10_000;
    /** A soul of this much Tao doubles its skills; from there they grow with the square of it. */
    static final double DOUBLE = 750;

    /** How many times harder skills hit and mend: 1 at first, 2.8 at 1,000 Tao, 45 at 5,000, 179 at 10,000. */
    public static double soul(int tao) { return 1 + square(tao) / (DOUBLE * DOUBLE); }
    /** Extra maximum health: 66 at 1,000 Tao, 1,346 at 5,000, 5,196 at 10,000. */
    public static double health(int tao) { return Math.max(0, tao - 200) * .02 + square(tao) / 20_000; }
    /** Extra damage of a plain strike: 20 at 1,000 Tao, 500 at 5,000, 2,000 at 10,000. */
    public static double strength(int tao) { return square(tao) / 50_000; }
    /** What a free soul's Mana and Stamina hold in place of what Systemus lent it. */
    public static int pool(int tao) { return 60 + tao / 4; }
    /** How much of every rank that points can buy the soul gives by itself, 0 to 1. */
    public static double share(int tao) { return Math.clamp(tao / (double) FULL, 0, 1); }
    private static double square(int tao) { return (double) tao * tao; }

    /** How many times harder the skills of an ability hit, by its rarity. */
    public static double rarity(PowerRarity r) {
        return r == null ? 1 : switch (r) {
            case COMMON, RARE -> 1; case EPIC -> 1.25; case UNIQUE -> 1.5; case LEGENDARY -> 2; case MYTHIC -> 2.5; case TRANSCENDENT -> 3;
        };
    }
    /** Against another player a lucky roll counts for no more than this, or the first hit would decide every duel. */
    public static final double DUEL = 1.25;
    /** Stamina skills: this much more damage for each rank of Melee strength. */
    public static final double STRENGTH_SKILL = .06;

    /** Out of a fight a free soul mends this part of its extra health each second. */
    public static final double MEND = .02;
    public static final int MEND_WAIT = 200;
}
