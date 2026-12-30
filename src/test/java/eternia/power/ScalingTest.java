package eternia.power;

import eternia.progress.PowerRarity;

public final class ScalingTest {
    public static void main(String[] args) {
        assert Scaling.soul(0) == 0 && Scaling.health(0) == 0 && Scaling.share(0) == 0;
        for (int t = 50; t <= Scaling.FULL; t += 50) {   // more Tao never makes anyone weaker, and health keeps ahead of damage
            assert Scaling.soul(t) > Scaling.soul(t - 50) && Scaling.health(t) > Scaling.health(t - 50) && Scaling.health(t) > Scaling.soul(t) : t;
        }
        assert Scaling.soul(10_000) == 2 && Scaling.health(10_000) == 4 && Scaling.pool(10_000) == 1060;
        assert Scaling.share(10_000) == 1 && Scaling.share(20_000) == 1;
        double last = -1;
        for (var r : new PowerRarity[]{PowerRarity.RARE, PowerRarity.EPIC, PowerRarity.UNIQUE, PowerRarity.LEGENDARY, PowerRarity.MYTHIC, PowerRarity.TRANSCENDENT}) {
            assert Scaling.rarity(r) > last : r;   // a better roll is a stronger one
            last = Scaling.rarity(r);
        }
        assert last == .25 && Scaling.rarity(null) == 0;
        System.out.println("Scaling OK");
    }
}
