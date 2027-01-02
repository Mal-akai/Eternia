package eternia.race;

import eternia.artisans.PlayerPoints;
import net.minecraft.server.level.ServerPlayer;

/** What a parent hands down beside their race: a dragon's element, or what kind of demon they are. Used by {@code eternia.family}. */
public final class Blood {
    private Blood() {}
    public static String of(ServerPlayer p) {
        String race = Physiology.race(p);
        if (race.equals("demon")) { var k = Demon.kind(p); return k == DemonKind.PLAIN ? "" : k.id(); }
        if (!race.equals("dragon")) return "";
        var a = DragonBlood.affinity(p); return (a == null ? eternia.dragonkind.TaoAffinity.FIRE : a).key();
    }
    /** Writes the blood into a soul that is about to be born with this race. */
    public static void give(ServerPlayer p, String race, String blood) {
        var j = PlayerPoints.journal(p);
        j.putInt(Birth.LEANING, race.equals(Birth.ELF) ? 95 : race.equals(Birth.HALFLING) ? 5 : 50);
        if (race.equals("demon")) j.putString(Demon.OFFER, blood.isEmpty() ? "plain" : blood);
        if (race.equals("dragon") && !blood.isEmpty()) j.putString(DragonBlood.LAST, blood);
    }
}
