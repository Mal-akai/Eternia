package eternia.mythic;

import eternia.progress.BirthOdds;
import eternia.progress.PowerRarity;
import java.util.EnumMap;
import java.util.EnumSet;

/** The birth roll must follow GOD/Noxys's numbers exactly. Run by the mythicTest Gradle task. */
public final class BirthOddsTest {
    public static void main(String[] args) {
        var seen = new EnumMap<PowerRarity, Integer>(PowerRarity.class);
        for (int d = 1; d <= 100; d++) seen.merge(BirthOdds.on(d), 1, Integer::sum);
        int[] want = {1, 10, 25, 43, 15, 5, 1};
        for (var r : PowerRarity.values()) StrainTest.check(seen.get(r) == want[r.ordinal()], r + " odds");
        var now = EnumSet.of(PowerRarity.RARE, PowerRarity.EPIC, PowerRarity.UNIQUE, PowerRarity.MYTHIC);
        int mythic = 0;
        for (int d = 1; d <= 100; d++) if (BirthOdds.settle(BirthOdds.on(d), now) == PowerRarity.MYTHIC) mythic++;
        StrainTest.check(mythic == 5, "empty tiers never make Mythic more likely");
        StrainTest.check(BirthOdds.settle(PowerRarity.UNIQUE, EnumSet.of(PowerRarity.RARE)) == PowerRarity.RARE, "a lone tier is used");
        StrainTest.check(BirthOdds.settle(PowerRarity.UNIQUE, EnumSet.noneOf(PowerRarity.class)) == null, "nothing to offer");
        System.out.println("Birth odds: passed");
    }
}
