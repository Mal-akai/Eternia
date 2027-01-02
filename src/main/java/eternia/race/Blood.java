package eternia.race;

import eternia.artisans.PlayerPoints;
import net.minecraft.server.level.ServerPlayer;

/** What a parent hands down beside their race: a dragon's element and birth ("fire" or "fire/drake"), or what kind of demon or Beastkind they are. Used by {@code eternia.family}. */
public final class Blood {
    private Blood() {}
    public static String of(ServerPlayer p) {
        String race = Physiology.race(p);
        if (race.equals("demon")) { var k = Demon.kind(p); return k == DemonKind.PLAIN ? "" : k.id(); }
        if (BeastKind.of(p) != null) return BeastKind.of(p).id();
        if (!race.equals("dragon")) return "";
        var a = DragonBlood.affinity(p); var k = DragonKind.of(p);
        return (a == null ? eternia.dragonkind.TaoAffinity.FIRE : a).key() + (k == DragonKind.PLAIN ? "" : "/" + k.id());
    }
    public static String element(String blood) { int at = blood.indexOf('/'); return at < 0 ? blood : blood.substring(0, at); }
    public static DragonKind kind(String blood) { int at = blood.indexOf('/'); return at < 0 ? DragonKind.PLAIN : DragonKind.of(blood.substring(at + 1)); }
    /** Writes the blood into a soul that is about to be born with this race. */
    public static void give(ServerPlayer p, String race, String blood) {
        var j = PlayerPoints.journal(p);
        j.putInt(Birth.LEANING, race.equals(Birth.ELF) ? 95 : race.equals(Birth.HALFLING) ? 5 : 50);
        if (race.equals("demon")) j.putString(Demon.OFFER, blood.isEmpty() ? "plain" : blood);
        if (race.equals(BeastKind.RACE) && BeastKind.of(blood) != null) BeastKind.offer(p, BeastKind.of(blood));
        if (race.equals("dragon")) {
            DragonKind.offer(p, kind(blood));
            if (!blood.isEmpty()) j.putString(DragonBlood.LAST, element(blood));
        }
    }
}
