package eternia.power;

import eternia.progress.PowerRarity;

public final class ScalingTest {
    public static void main(String[] args) {
        assert Scaling.soul(0) == 1 && Scaling.health(0) == 0 && Scaling.strength(0) == 0 && Scaling.share(0) == 0;
        double soul = 0, health = -1, strength = -1;
        for (int t = 0; t <= Scaling.FULL; t += 50) {   // more Tao never makes anyone weaker
            assert Scaling.soul(t) > soul && Scaling.health(t) >= health && Scaling.strength(t) > strength : t;
            soul = Scaling.soul(t); health = Scaling.health(t); strength = Scaling.strength(t);
        }
        assert Math.abs(Scaling.soul(750) - 2) < 1e-9;
        assert Math.round(Scaling.soul(10_000)) == 179 && Math.round(Scaling.health(10_000)) == 5196 && Math.round(Scaling.strength(10_000)) == 2000;
        assert Scaling.share(10_000) == 1 && Scaling.share(20_000) == 1 && Scaling.pool(10_000) == 2560;
        double last = 0;
        for (var r : new PowerRarity[]{PowerRarity.RARE, PowerRarity.EPIC, PowerRarity.UNIQUE, PowerRarity.LEGENDARY, PowerRarity.MYTHIC, PowerRarity.TRANSCENDENT}) {
            assert Scaling.rarity(r) > last : r;   // a better roll is a stronger one
            last = Scaling.rarity(r);
        }
        assert last == 3 && Scaling.rarity(null) == 1;
        System.out.println("Scaling OK");
    }
}
