package eternia.progress;

import eternia.artisans.PlayerPoints;
import eternia.dev.Mock;
import eternia.dragonkind.AnatomyTest;
import java.util.*;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Launch test: an unsealed soul with no points at all can kill the dragons of its own rank, and rarity, points and shields count. */
public final class MightTest {
    private MightTest() {}
    private static final List<String> WRONG = new ArrayList<>();
    private static void check(boolean ok, String what) { if (!ok) WRONG.add(what); }
    private record Move(double damage, int cost, double rest) {}

    /** No points, no nodes, no circuits: only a soul of this much Tao, sealed or free, and an ability with every skill practised. */
    private static void become(ServerPlayer p, int tao, boolean sealed, String ability) {
        var d = PlayerPoints.journal(p);
        for (String k : List.of("body", "circuits", "allocation", "naturalPP", "taoBonus", "treeMana", "treeStamina")) d.remove(k);
        d.putInt("tao", tao); d.putBoolean("sealed", sealed);
        Packages.choose(p, Packages.byId(ability));
        d.putInt("packageMastery", AbilityLevel.casts(AbilityLevel.MAX));
        for (var s : Packages.byId(ability).skills()) MasteryRules.set(d, s.cast(), MasteryRules.MAX);
        PlayerPoints.body(p); PlayerPoints.fill(p); p.removeAllEffects(); p.setAbsorptionAmount(0); p.setHealth(p.getMaxHealth());
    }
    private static void rest(ServerPlayer p, LivingEntity t) {
        for (int i = 0; i < 12; i++) t.baseTick();
        t.removeAllEffects(); t.setHealth(t.getMaxHealth()); PlayerPoints.fill(p); Progress.recharged(p);
    }
    private static double cast(ServerPlayer p, LivingEntity t, String skill) {
        rest(p, t);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, t.getBoundingBox().getCenter());
        Progress.smokePress(p, skill);
        return t.getMaxHealth() - t.getHealth();
    }
    /** Seconds until these moves and one blow a second have dealt this much, paying their Mana or Stamina from the player's pool. */
    private static int seconds(ServerPlayer p, List<Move> moves, double health, double strike) {
        double pool = PlayerPoints.manaMax(p), max = pool; double[] ready = new double[moves.size()];
        for (int s = 0; s < 36_000; s++) {
            health -= strike;
            for (int i = 0; i < moves.size(); i++) {
                var m = moves.get(i);
                if (m.damage <= 0 || ready[i] > s || pool < m.cost) continue;
                health -= m.damage; pool -= m.cost; ready[i] = s + m.rest;
                break;   // one move a second
            }
            if (health <= 0) return s + 1;
            pool = Math.min(max, pool + Math.max(2, (int) max / 100));
        }
        return 36_000;
    }

    public static String test(ServerLevel l) {
        WRONG.clear();
        var log = new StringBuilder();
        var spawn = l.getLevelData().getRespawnData().pos();
        Vec3 at = new Vec3(spawn.getX() + .5, 230, spawn.getZ() + .5);
        ServerPlayer p = null, other = null; var made = new ArrayList<Entity>();
        try {
            p = Mock.join(l, "might", at.x, at.y, at.z); p.setNoGravity(true);
            p.getAttribute(eternia.power.Stats.CRIT_CHANCE).setBaseValue(-1000);   // a chance critical would upset the numbers
            String song = "path_resonate_transcendent", shatter = Packages.byId(song).skills().get(0).cast();
            for (int age = 0; age < 5; age++) {
                int tao = AnatomyTest.tao(age);
                var d = AnatomyTest.still(l, at.add(0, 0, 9), age); made.add(d);
                become(p, tao, false, song);
                var moves = new ArrayList<Move>();
                double blow = 0;
                for (var s : Packages.byId(song).skills()) {
                    var a = Abilities.ALL.get(s.cast());
                    double hit = cast(p, d, s.cast());
                    if (s.cast().equals(shatter)) blow = hit;
                    moves.add(new Move(hit, MasteryRules.cost(a.cost(), 100), MasteryRules.cooldown(a.cooldownTicks(), 100) / 20.0));
                }
                moves.sort(Comparator.comparingDouble((Move m) -> -m.damage));
                rest(p, d); d.hurtServer(l, p.damageSources().playerAttack(p), (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE) + 7);   // a netherite sword
                double sword = d.getMaxHealth() - d.getHealth();
                int skills = seconds(p, moves, d.getMaxHealth(), 0), time = seconds(p, moves, d.getMaxHealth(), sword);
                log.append(String.format(Locale.ROOT, " | %d Tao vs %.0f HP: shatter %.0f, skills alone kill in %d s, with a sword (%.0f a hit) in %d s, own health %.0f, dragon hits %.0f",
                    tao, d.getMaxHealth(), blow, skills, sword, time, p.getMaxHealth(), d.getAttributeValue(Attributes.ATTACK_DAMAGE)));
                check(blow > 0, "Shatterpoint missed the " + tao + " dragon");
                check(time >= 60 && time <= 1800, "the " + tao + " dragon takes " + time + " s");
                check(p.getMaxHealth() > d.getAttributeValue(Attributes.ATTACK_DAMAGE) * .5, "the " + tao + " dragon kills in one or two hits");
                d.discard();
            }
            // Everything below hits one very sturdy, unarmoured body.
            var husk = EntityTypes.HUSK.create(l, EntitySpawnReason.COMMAND); made.add(husk);
            husk.setNoAi(true); husk.setNoGravity(true); husk.snapTo(at.x, at.y, at.z + 5, 180, 0);
            husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); husk.getAttribute(Attributes.ARMOR).setBaseValue(0); l.addFreshEntity(husk);
            become(p, 200, true, song);
            // 14 written, practice, Transcendent, and what its build is strong against.
            double sealed = cast(p, husk, shatter);
            husk.getAttribute(Attributes.ARMOR).setBaseValue(30);
            double armoured = cast(p, husk, shatter);
            husk.getAttribute(Attributes.ARMOR).setBaseValue(0);
            check(Math.abs(sealed - 14 * 1.6 * 3 * 1.15) < 1.5, "a sealed Shatterpoint deals " + sealed + ", not 77");
            check(Math.abs(sealed - armoured) < .5, "armour still softens it: " + armoured);
            become(p, 750, false, song);
            double free = cast(p, husk, shatter);
            check(free > sealed * 1.95 && free < sealed * 2.3, "750 Tao should double it: " + free);
            // Points: ten ranks of strength for Stamina skills and strikes, and some health.
            become(p, 200, true, song);
            float health = p.getMaxHealth(); double strike = p.getAttributeValue(Attributes.ATTACK_DAMAGE);
            PlayerPoints.journal(p).putInt("body", 10 << 8); PlayerPoints.body(p);
            check(Math.abs(p.getAttributeValue(Attributes.ATTACK_DAMAGE) - strike - 10) < .01 && p.getMaxHealth() == health + 10, "ten ranks gave " + (p.getAttributeValue(Attributes.ATTACK_DAMAGE) - strike) + " damage and " + (p.getMaxHealth() - health) + " health");
            check(PlayerPoints.strengthRank(p) == 10, "strength rank " + PlayerPoints.strengthRank(p));
            // The soul gives it all back once the points are gone.
            become(p, 10_000, false, song);
            check(PlayerPoints.strengthRank(p) == 10 && p.getMaxHealth() > 5000 && PlayerPoints.manaMax(p) > 2000 && PlayerPoints.staminaMax(p) > 2000,
                "a full soul: strength " + PlayerPoints.strengthRank(p) + ", health " + p.getMaxHealth() + ", Mana " + PlayerPoints.manaMax(p) + ", Stamina " + PlayerPoints.staminaMax(p));
            // Shields must really be there.
            become(p, 200, true, song);
            eternia.word.SpecPowers.testShield(p, 14);
            check(p.getAbsorptionAmount() == 14, "a shield of 14 is " + p.getAbsorptionAmount());
            // Against a player a lucky roll counts for a quarter more, not three times.
            husk.snapTo(at.x, at.y + 40, at.z, 0, 0);
            other = Mock.join(l, "might_foe", at.x, at.y, at.z + 5); other.setNoGravity(true);
            eternia.artisans.PlayerWord.become(other, "BURN");   // a random Word could double or halve sound
            other.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            double duel = cast(p, other, shatter);
            log.append(String.format(Locale.ROOT, " | sealed %.0f, 750 Tao %.0f, a player takes %.0f", sealed, free, duel));
            check(duel > 14 && duel < 14 * 1.6 * 1.25 * 1.15 + 1.5, "a player takes " + duel);
        } catch (Throwable t) { WRONG.add("stopped: " + t + " at " + Arrays.stream(t.getStackTrace()).limit(5).toList()); }
        finally { made.forEach(Entity::discard); if (p != null) Mock.leave(p); if (other != null) Mock.leave(other); }
        return "dragon slaying " + (WRONG.isEmpty() ? "OK" : "FAILED " + WRONG) + log;
    }
}
