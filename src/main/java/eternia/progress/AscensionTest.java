package eternia.progress;

import com.eternia.dungeons.DungeonRarity;
import eternia.artisans.PlayerPoints;
import eternia.dev.Mock;
import eternia.power.Scaling;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;

/** Launch test: what it takes to leave Systemus, what is lost and kept, and that nobody can do it early, twice, or by accident. CI requires "ascension OK". */
public final class AscensionTest {
    private AscensionTest() {}
    private static final List<String> WRONG = new ArrayList<>();
    private static void check(boolean ok, String what) { if (!ok) WRONG.add(what); }

    public static String test(ServerLevel l) {
        WRONG.clear();
        var spawn = l.getLevelData().getRespawnData().pos();
        double x = spawn.getX() + .5, y = 232, z = spawn.getZ() + .5;
        ServerPlayer p = null, friend = null, builder = null; var made = new ArrayList<Entity>(); String log = "";
        try {
            p = Mock.join(l, "ascend", x, y, z); friend = Mock.join(l, "ascend_friend", x + 6, y, z); builder = Mock.join(l, "ascend_builder", x - 6, y, z);
            for (var q : List.of(p, friend, builder)) q.setNoGravity(true);
            builder.setGameMode(GameType.CREATIVE);
            var d = PlayerPoints.journal(p);
            Packages.choose(p, Packages.byId("path_resonate_transcendent"));
            PlayerPoints.learn(p, "dash");
            Ascension.look(p); Ascension.look(friend);
            check(Ascension.state(p).count() == 0 && !Ascension.state(p).ready() && PlayerPoints.sealed(p), "a new player starts with " + Ascension.state(p));
            check(!Ascension.ascend(p) && PlayerPoints.sealed(p), "a new player ascended");

            // Ranks alone are not enough. All 80 body ranks and 40 circuit ranks.
            d.putBoolean("monarch", true); d.putInt("naturalPP", 80 * 50); d.putInt("naturalBody", 0xaaaaaaaa); d.putInt("body", 0xaaaaaaaa); d.putInt("circuits", 0x66666a);
            PlayerPoints.body(p); PlayerPoints.fill(p);
            check(PlayerPoints.trained(p) == Scaling.MOST_RANKS, "every rank counts as " + PlayerPoints.trained(p));
            check(!Ascension.ascend(p), "ranks alone were enough");

            // Deeds: shared with whoever is near, never for a builder, and an ordinary monster is none.
            var husk = EntityTypes.HUSK.create(l, EntitySpawnReason.COMMAND); made.add(husk); husk.snapTo(x, y, z + 4, 0, 0);
            Awakened.awaken(husk, 1, "FIRE");
            Ascension.slain(husk, p);
            check(Ascension.deeds(p).isEmpty(), "an Ascendant monster is a great deed");
            Awakened.awaken(husk, 2, "FIRE");
            Ascension.slain(husk, null);
            check(Ascension.deeds(p).isEmpty(), "a monster nobody fought is a great deed");
            Ascension.slain(husk, p); Ascension.slain(husk, p);
            check(Ascension.deeds(p).size() == 1 && Ascension.deeds(friend).size() == 1 && Ascension.deeds(builder).isEmpty(), "a Sovereign: " + Ascension.deeds(p) + Ascension.deeds(friend) + Ascension.deeds(builder));
            // A real kill, through the game's own death event.
            var wither = EntityTypes.WITHER.create(l, EntitySpawnReason.COMMAND); made.add(wither); wither.setNoAi(true); wither.snapTo(x, y, z + 6, 0, 0); l.addFreshEntity(wither);
            wither.setHealth(1); wither.hurtServer(l, l.damageSources().playerAttack(p), 500);
            check(Ascension.deeds(p).contains(Ascension.Deed.WITHER), "the Wither fell for nothing");
            check(!Ascension.ascend(p), "two deeds were enough");
            Ascension.dungeon(p, DungeonRarity.UNCOMMON);
            check(Ascension.deeds(p).size() == 2, "an Uncommon dungeon is a great deed");
            Ascension.dungeon(p, DungeonRarity.RARE);
            check(Ascension.state(p).count() == 3 && Ascension.state(p).ready(), "ready with " + Ascension.state(p));
            for (var deed : Ascension.Deed.values()) Ascension.deed(friend, deed);
            check(!Ascension.state(friend).ready() && !Ascension.ascend(friend), "deeds alone were enough");

            // Ascending, the way the button asks for it.
            float health = p.getMaxHealth(); int stamina = PlayerPoints.staminaMax(p);
            check(Ascension.ascend(p), "a ready player was refused");
            d = PlayerPoints.journal(p);
            int tao = PlayerPoints.taoBase(p);
            log = " (every rank: health " + (int) health + " to " + (int) p.getMaxHealth() + ", Stamina " + stamina + " to " + PlayerPoints.staminaMax(p) + ")";
            check(!PlayerPoints.sealed(p) && PlayerPoints.ascended(p) && tao == 2500, "the soul holds " + tao);
            check(PlayerPoints.free(p) == 0 && PlayerPoints.freeRanks(p) == 0 && d.getIntOr("body", 0) == 0 && d.getIntOr("circuits", 0) == 0, "points stayed");
            check(p.getMaxHealth() >= health * .8 && PlayerPoints.strengthRank(p) == 2.5, "health " + health + " to " + p.getMaxHealth() + ", strength " + PlayerPoints.strengthRank(p));
            check(PlayerPoints.skills(p).contains("dash") && Packages.owned(p).id().equals("path_resonate_transcendent"), "skills or ability lost");
            Progress.apply(p); PlayerPoints.soulTick(p, 0, 0); eternia.word.Words.check(p);
            check(PlayerPoints.soulFree(p) == PlayerPoints.soulPointsFor(2500) && eternia.word.Words.known(p), "soul points " + PlayerPoints.soulFree(p) + ", Word known " + eternia.word.Words.known(p));
            check(!Ascension.ascend(p) && !Ascension.force(p) && PlayerPoints.taoBase(p) == 2500, "ascended twice");
            check(PlayerPoints.testInvest(p, 0).contains("rejected"), "a free soul bought a rank");
            // It stays that way: through the save, and Mana still pays for spells.
            p = Mock.again(p); p.setNoGravity(true);
            PlayerPoints.body(p); PlayerPoints.fill(p);
            check(PlayerPoints.ascended(p) && !PlayerPoints.sealed(p) && PlayerPoints.taoBase(p) == 2500 && p.getAttributeValue(Attributes.MAX_HEALTH) >= health * .8, "coming back undid it: " + PlayerPoints.taoBase(p));
            check(PlayerPoints.payMana(p, 5) && PlayerPoints.journal(p).getIntOr("workers", 0) == 0 && PlayerPoints.journal(p).getIntOr("assimilation", 0) > 0, "casting does not feed the soul");
            // An administrator's reset puts Systemus back, and old deeds are not remembered again.
            PlayerPoints.startOver(p, false); PlayerPoints.journal(p).putBoolean("created", true); Ascension.look(p);
            check(PlayerPoints.sealed(p) && !PlayerPoints.ascended(p) && Ascension.deeds(p).isEmpty(), "after a reset: " + Ascension.state(p));
            // The playtest shortcut: ready at once, with the fewest ranks.
            Ascension.prepare(p);
            check(Ascension.ascend(p) && PlayerPoints.taoBase(p) >= Scaling.ascended(Scaling.ASCEND_RANKS), "the playtest shortcut: " + Ascension.state(p) + " " + PlayerPoints.taoBase(p));
        } catch (Throwable t) { WRONG.add("stopped: " + t + " at " + Arrays.stream(t.getStackTrace()).limit(5).toList()); }
        finally { made.forEach(Entity::discard); for (var q : new ServerPlayer[]{p, friend, builder}) if (q != null) Mock.leave(q); }
        return "ascension " + (WRONG.isEmpty() ? "OK" : "FAILED " + WRONG) + log;
    }
}
