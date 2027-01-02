package eternia.race;

import eternia.artisans.PlayerPoints;
import net.minecraft.server.level.ServerPlayer;

/** What a parent hands down beside their race: a dragon's element and birth ("fire" or "fire/drake"), or what kind of demon or Beastkind they are ("catfolk", or "catfolk/3" with the fourth coat). Used by {@code eternia.family}. */
public final class Blood {
    private Blood() {}
    public static String of(ServerPlayer p) {
        String race = Physiology.race(p);
        if (race.equals("demon")) { var k = Demon.kind(p); return k == DemonKind.PLAIN ? "" : k.id(); }
        if (BeastKind.of(p) != null) { int coat = Coat.coat(Coat.saved(p)); return BeastKind.of(p).id() + (coat == 0 ? "" : "/" + coat); }
        if (!race.equals("dragon")) return "";
        var a = DragonBlood.affinity(p); var k = DragonKind.of(p);
        return (a == null ? eternia.dragonkind.TaoAffinity.FIRE : a).key() + (k == DragonKind.PLAIN ? "" : "/" + k.id());
    }
    public static String element(String blood) { int at = blood.indexOf('/'); return at < 0 ? blood : blood.substring(0, at); }
    public static DragonKind kind(String blood) { int at = blood.indexOf('/'); return at < 0 ? DragonKind.PLAIN : DragonKind.of(blood.substring(at + 1)); }
    public static int coat(String blood) { int at = blood.indexOf('/'); return at < 0 || !blood.substring(at + 1).matches("\\d{1,2}") ? 0 : Math.min(15, Integer.parseInt(blood.substring(at + 1))); }
    /** Writes the blood into a soul that is about to be born with this race. */
    public static void give(ServerPlayer p, String race, String blood) {
        var j = PlayerPoints.journal(p);
        Birth.offer(p, Birth.humankind(race) ? race : "human");
        if (race.equals("demon")) j.putString(Demon.OFFER, blood.isEmpty() ? "plain" : blood);
        if (race.equals(BeastKind.RACE) && BeastKind.of(element(blood)) != null) {
            var k = BeastKind.of(element(blood)); BeastKind.offer(p, k);
            j.putInt("appearance", coat(blood) << Coat.COAT); j.putString("appearanceOf", k.shown());
        }
        if (race.equals("dragon")) {
            DragonKind.offer(p, kind(blood));
            if (!blood.isEmpty()) j.putString(DragonBlood.LAST, element(blood));
        }
    }
}
