package eternia.power;

import eternia.progress.PowerRarity;

public final class ScalingTest {
    public static void main(String[] args) {
        assert Scaling.soul(0) == 0 && Scaling.health(0) == 0 && Scaling.share(0) == 0;
        for (int t = 50; t <= Scaling.FULL; t += 50) {   // more Tao never makes anyone weaker, and health keeps ahead of damage
            assert Scaling.soul(t) > Scaling.soul(t - 50) && Scaling.health(t) > Scaling.health(t - 50) && Scaling.health(t) > Scaling.soul(t) : t;
        }
        assert Scaling.soul(10_000) == 2 && Scaling.health(10_000) == 4 && Scaling.pool(10_000) == 5060;
        assert Scaling.share(10_000) == 1 && Scaling.share(20_000) == 1;
        // Leaving the points behind: more training is worth more, and a player with every rank comes out about as strong as they went in.
        assert Scaling.ascended(0) == 100 && Scaling.ascended(60) == 1300 && Scaling.ascended(120) == 2500 && Scaling.ascended(500) == 2500;
        double points = 80 * Scaling.RANK_HEALTH, soul = Scaling.health(Scaling.ascended(Scaling.MOST_RANKS));
        assert soul > points * .8 && soul < points : soul;
        double strike = Scaling.soul(2500) + 10 * Scaling.share(2500) * Scaling.STRENGTH;
        assert strike >= 10 * Scaling.STRENGTH && strike < 15 * Scaling.STRENGTH : strike;
        double last = -1;
        for (var r : new PowerRarity[]{PowerRarity.RARE, PowerRarity.EPIC, PowerRarity.UNIQUE, PowerRarity.LEGENDARY, PowerRarity.MYTHIC, PowerRarity.TRANSCENDENT}) {
            assert Scaling.rarity(r) > last : r;   // a better roll is a stronger one
            last = Scaling.rarity(r);
        }
        assert last == .25 && Scaling.rarity(null) == 0;
        System.out.println("Scaling OK");
    }
}
