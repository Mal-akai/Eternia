package eternia.race;

import eternia.artisans.PlayerPoints;
import eternia.progress.Progress;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;

/** Temporary, for the playtest menu ({@link eternia.playtest.Playtest}): changes anyone into any race, whatever they were. */
public final class PlaytestRace {
    private PlaytestRace() {}
    public static final List<String> ALL = List.of(Undeath.HUMAN, Birth.ELF, Birth.HALFLING, "dhampir", "seer", "aasimar", "berserker", "polymorph", "nullborn", Lycan.LYCAN, DragonBlood.LIZARDFOLK, "dragon", Vampire.VAMPIRE, Undeath.GHOUL, Undeath.SKELETON, "drake", "wyvern", "serpent", "kobold", "faerie", "hydra", "lung", "basilisk",
        "werewolf", "merfolk", "catfolk", "bearfolk", "hawkfolk", "foxfolk", "rabbitfolk", "minotaur", "demon");
    /** What the journal keeps about somebody's race, so a reset can put it back. */
    public static final List<String> KEPT = java.util.stream.Stream.concat(Rise.keys().stream(), java.util.stream.Stream.of("race", Birth.AS, Birth.LEANING, Birth.OFFER, Demon.KIND, "dragonHearts", "dragonTurned", "dragonKinds", "dragonLast", DragonKind.KIND, BeastKind.KIND)).toList();

    public static String tier(int n) { return Demon.NAMES[n]; }

    /** A plain living human with no trace of the race they were: no wings, ghost form, dragon blood or racial skills. */
    public static void strip(ServerPlayer p) {
        DragonForm.end(p);
        if (Physiology.ghost(p)) Physiology.setGhost(p, false);
        if (Physiology.wings(p)) Physiology.setWings(p, false);
        if (Undeath.undead(Physiology.race(p))) Undeath.become(p, Undeath.HUMAN);
        var j = PlayerPoints.journal(p);
        for (String k : List.of(Demon.TIER, Demon.ESSENCE, Demon.KIND, Demon.OFFER, DragonKind.KIND, DragonKind.OFFER, BeastKind.KIND, BeastKind.OFFER)) j.remove(k);
        BeastKind.end(p);
        HumanKind.unmask(p);
        Rise.forget(p);
        Birth.set(p, Undeath.HUMAN);
        j.putString("skills", String.join(",", PlayerPoints.skills(p).stream().filter(s -> !Physiology.intrinsic(s) || s.startsWith("wish_")).toList()));
        look(p);
    }

    /** Changes the race and hands over its racial skills. Demons start at tier 1; {@code /demonkind} raises them. */
    public static boolean become(ServerPlayer p, String race) {
        if (!ALL.contains(race)) return false;
        strip(p);
        var kind = DragonKind.of(race);
        var beast = BeastKind.of(race);
        if (beast != null) {
            BeastKind.give(p, beast);
            for (String s : beast.skills) PlayerPoints.learn(p, s);
        }
        else if (kind != DragonKind.PLAIN) {
            Demon.set(p, 1, DemonKind.PLAIN);   // born, not turned: no trace of humankind
            for (String k : List.of(Demon.TIER, Demon.ESSENCE, Demon.KIND)) PlayerPoints.journal(p).remove(k);
            DragonKind.give(p, kind);
            for (String s : kind.skills) PlayerPoints.learn(p, s);
        }
        else if (Birth.humankind(race)) { Birth.set(p, race); Physiology.grant(p); }
        else if (race.equals(Vampire.VAMPIRE)) Vampire.force(p);
        else if (race.equals(Lycan.LYCAN)) Lycan.force(p);
        else if (race.equals("demon")) Demon.set(p, 1, DemonKind.PLAIN);
        else if (Undeath.undead(race)) Undeath.become(p, race);
        else DragonBlood.force(p, race);
        if (race.equals("dragon")) for (String s : DragonKind.PLAIN.skills) PlayerPoints.learn(p, s);
        if (race.equals(DragonBlood.LIZARDFOLK)) for (String s : List.of("dragon_eye", "dragon_claw", "dragon_breath")) PlayerPoints.learn(p, s);
        if (race.equals("demon")) for (String s : Demon.skills(p)) if (Demon.needs(p, s) <= 1) PlayerPoints.learn(p, s);
        HumanKind.hand(p);
        look(p);
        PlayerPoints.fill(p);
        Progress.sync(p);
        return is(p, race);
    }
    /** Whether they are this entry of {@link #ALL} now. */
    public static boolean is(ServerPlayer p, String race) {
        if (BeastKind.of(race) != null) return BeastKind.of(p) == BeastKind.of(race);
        var kind = DragonKind.of(race);
        return kind != DragonKind.PLAIN ? DragonKind.of(p) == kind : Physiology.race(p).equals(race) && DragonKind.of(p) == DragonKind.PLAIN;
    }

    /** All of a half-dragon's flight training, done. */
    public static boolean trainFlight(ServerPlayer p) {
        if (!Physiology.race(p).equals("dragon")) return false;
        var j = PlayerPoints.journal(p);
        j.putInt(NaturalWings.AIR, NaturalWings.FLIGHT_AT);
        j.putInt(NaturalWings.FLAPS, NaturalWings.BOOSTS);
        for (String k : List.of(NaturalWings.POWER, NaturalWings.BLOCK, NaturalWings.FLIGHT)) j.putBoolean(k, true);
        PlayerPoints.save(p);
        return true;
    }

    /** Dragonification, whatever was trained. */
    public static boolean dragon(ServerPlayer p) { return DragonForm.in(p) || DragonForm.cast(p); }

    /** Puts body and looks in step with the journal, after it was changed or put back. */
    public static void look(ServerPlayer p) {
        String race = Physiology.race(p);
        PlayerPoints.body(p);
        RaceLook.update(p, race);
        DragonLook.update(p, race);
        RaceLook.appearance(p, race);
        DemonLook.update(p);
    }
}
