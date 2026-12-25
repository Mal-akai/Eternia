package eternia.progress;

import java.util.Set;

/**
 * How likely each rarity is when a new soul rolls its ability (GOD/Noxys, 24 Dec 2026). Low rolls are lame, so they are
 * the rare ones: Unique is what most souls get, and the ladder shown beside the offer makes it look as good as it is.
 */
public final class BirthOdds {
    private BirthOdds() {}

    /**
     * Percent, in ladder order: Common 1, Rare 10, Epic 25, Unique 35, Legendary 15, Mythic 5, Transcendent ("divine") 1.
     * Those add up to 92; PROVISIONAL: the missing 8 go to Unique, so every other number is exactly the one given.
     */
    private static final int[] PERCENT = {1, 10, 25, 35 + 8, 15, 5, 1};

    public static int percent(PowerRarity r) { return PERCENT[r.ordinal()]; }

    /** The rarity for a roll of 1 to 100, highest rarity last. */
    public static PowerRarity on(int d100) {
        for (var r : PowerRarity.values()) { d100 -= percent(r); if (d100 <= 0) return r; }
        return PowerRarity.UNIQUE;
    }

    /**
     * The rarity to offer when the rolled one has no ability to give yet: Unique, so an empty tier never makes Mythic
     * more likely than its own odds. Null only if nothing at all can be offered.
     */
    public static PowerRarity settle(PowerRarity rolled, Set<PowerRarity> available) {
        if (available.contains(rolled)) return rolled;
        for (var r : new PowerRarity[]{PowerRarity.UNIQUE, PowerRarity.EPIC, PowerRarity.RARE, PowerRarity.LEGENDARY, PowerRarity.COMMON, PowerRarity.MYTHIC, PowerRarity.TRANSCENDENT})
            if (available.contains(r)) return r;
        return null;
    }
}
