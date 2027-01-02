package eternia.progress;

import eternia.artisans.PlayerPoints;
import eternia.dev.Mock;
import eternia.dragonkind.AnatomyTest;
import eternia.mythical.MythicalTest;
import java.util.*;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Launch test: equal players get a real fight at every stage of growth, and rarity, practice, points and the soul add up. */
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
        t.damageCooldownTime = 0;
        eternia.combat.Clash.fresh(p); if (t instanceof ServerPlayer o) eternia.combat.Clash.fresh(o);   // each blow is measured by itself, not as a burst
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

    /** One way to be: how much Tao, sealed or not, whether every rank is trained, whether every skill is practised. */
    private record Stage(String name, int tao, boolean sealed, boolean ranks, boolean practised) {}
    private static final List<Stage> STAGES = List.of(new Stage("new", 10, true, false, false), new Stage("all points", 10, true, true, true),
        new Stage("1,000 Tao", 1000, false, false, true), new Stage("5,000 Tao", 5000, false, false, true), new Stage("10,000 Tao", 10_000, false, false, true));
    /** For each age of dragon, the stage of growth it is meant for, and how many such players. */
    private static final int[] FIT = {1, 2, 3, 4, 4}, PARTY = {1, 1, 1, 1, 4};
    private static final int RANKS = 0xaaaaaaaa, CIRCUITS = 0x66666a;

    private static void stage(ServerPlayer p, Stage s, String ability) {
        become(p, s.tao, s.sealed, ability);
        var d = PlayerPoints.journal(p);
        if (s.ranks) { d.putInt("body", RANKS); d.putInt("circuits", CIRCUITS); }
        if (!s.practised) for (var x : Packages.byId(ability).skills()) MasteryRules.set(d, x.cast(), 0);
        PlayerPoints.body(p); PlayerPoints.fill(p); p.setHealth(p.getMaxHealth());
        p.getAttribute(Attributes.ARMOR).setBaseValue(15);   // iron armour
    }
    private static List<Move> moves(ServerPlayer p, LivingEntity t, String ability, int level) {
        var moves = new ArrayList<Move>();
        for (var s : Packages.byId(ability).skills()) {
            var a = Abilities.ALL.get(s.cast());
            moves.add(new Move(cast(p, t, s.cast()), MasteryRules.cost(a.cost(), level), MasteryRules.cooldown(a.cooldownTicks(), level) / 20.0));
        }
        moves.sort(Comparator.comparingDouble((Move m) -> -m.damage));
        return moves;
    }
    /** A blow with a sword that adds this much, at full charge. */
    private static double strike(ServerPlayer p, LivingEntity t, double sword) {
        rest(p, t);
        double part = p.getAttributeValue(Attributes.ATTACK_DAMAGE) / p.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
        t.hurtServer(p.level(), p.damageSources().playerAttack(p), (float) ((p.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) + sword) * part));
        return t.getMaxHealth() - t.getHealth();
    }

    /** Two equals with every point: whichever always-on buffs one of them has, on attack or on defence, they may not decide the fight. */
    private static void fair(ServerPlayer p, ServerPlayer other, String song, StringBuilder log) {
        String foe = "path_echo_transcendent", mine = Packages.byId(song).word(), theirs = Packages.byId(foe).word();
        var was = java.util.Map.copyOf(Buffs.WORDS); boolean quiet = Buffs.quiet;
        var none = new Buffs.Set(Buffs.Kind.MINE, Buffs.Kind.BREATH, Passive.CLEAN, Crafts.Kind.INK);   // nothing for a fight
        try {
            Buffs.quiet = false;
            double even = 0, longest = 0, shortest = 9; Buffs.Set tough = none, strong = none;
            var sets = new ArrayList<Buffs.Set>(new java.util.LinkedHashSet<>(was.values())); sets.add(0, none);
            for (var set : sets) for (boolean attack : new boolean[]{true, false}) {
                Buffs.WORDS.put(mine, attack ? set : none); Buffs.WORDS.put(theirs, attack ? none : set);
                stage(p, STAGES.get(1), song); stage(other, STAGES.get(1), foe);
                p.getAttribute(eternia.power.Stats.CRIT_CHANCE).setBaseValue(-1000); other.getAttribute(eternia.power.Stats.DODGE).setBaseValue(-1000);
                java.util.function.ToDoubleFunction<Buffs.Kind> has = k -> Buffs.part(p, k);
                double each = 1 + .5 * has.applyAsDouble(Buffs.Kind.CRIT);   // chances count as what they come to on average
                each *= 1 - Buffs.part(other, Buffs.Kind.DODGE);
                if (Buffs.passive(Packages.owned(other), 100) == Passive.ROOTED && !other.onGround()) each *= .95;   // this test hangs in the air
                double hit = each;
                var moves = moves(p, other, song, 100).stream().map(m -> new Move(m.damage * hit, (int) Math.round(m.cost * (1 - has.applyAsDouble(Buffs.Kind.THRIFT))), m.rest * (1 - has.applyAsDouble(Buffs.Kind.READY)))).toList();
                double blow = strike(p, other, 5) * hit * (1 + has.applyAsDouble(Buffs.Kind.SWING));
                // Ten times the health: a duel is counted in whole seconds, and this shows small differences.
                double lasts = seconds(p, moves, other.getMaxHealth() * 10.0, blow);
                if (even == 0) even = lasts;
                double part = lasts / even;
                if (part > longest) { longest = part; tough = set; }
                if (part < shortest) { shortest = part; strong = set; }
                if (part > 1.3 || part < .8) log.append(String.format(Locale.ROOT, " | %s %s %.2f", set, attack ? "attacks" : "defends", part));
            }
            log.append(String.format(Locale.ROOT, " | buffs in a duel: at most %.2f times as long (%s), at least %.2f (%s)", longest, tough, shortest, strong));
            check(longest <= 1.4 && shortest >= .7, "a buff decides duels: " + longest + " " + tough + ", " + shortest + " " + strong);
        } finally { Buffs.WORDS.clear(); Buffs.WORDS.putAll(was); Buffs.quiet = quiet; stage(p, STAGES.get(1), song); stage(other, STAGES.get(1), song); }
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
            p.getAttribute(eternia.power.Stats.DODGE).setBaseValue(-1000);
            other = Mock.join(l, "might_foe", at.x, at.y, at.z + 5); other.setNoGravity(true);
            eternia.artisans.PlayerWord.become(p, "BURN"); eternia.artisans.PlayerWord.become(other, "BURN");   // a random Word could double or halve sound
            String song = "path_resonate_transcendent";
            // Worldsong now starts with a restorative chord. Test the original Shatterpoint on a path that still owns it.
            String harmonic = "path_resonate_legendary", shatter = Packages.byId(harmonic).skills().stream().filter(x -> x.name().equals("Shatterpoint")).findFirst().orElseThrow().cast();
            // Two equal players in iron armour, with iron swords.
            for (var s : STAGES) {
                stage(p, s, song); stage(other, s, song);
                other.getAttribute(eternia.power.Stats.DODGE).setBaseValue(-1000);
                var moves = moves(p, other, song, s.practised ? 100 : 0);
                double best = moves.get(0).damage, sword = strike(p, other, 5), health = other.getMaxHealth();
                int time = seconds(p, moves, health, sword);
                log.append(String.format(Locale.ROOT, " | duel %s: health %.0f, best skill %.1f, sword %.1f, over in %d s", s.name, health, best, sword, time));
                check(best <= health * .45, s.name + ": one skill takes " + best + " of " + health);
                check(time >= 4 && time <= 60, s.name + ": a duel lasts " + time + " s");
            }
            // The strongest against somebody new: hard, but not one blow.
            stage(p, STAGES.get(1), song); stage(other, STAGES.get(0), song);
            double bully = moves(p, other, song, 100).get(0).damage;
            log.append(String.format(Locale.ROOT, " | all points against new: %.1f of 20", bully));
            check(bully < 20, "a new player dies to one skill: " + bully);
            fair(p, other, song, log);
            other.snapTo(at.x, at.y + 40, at.z, 0, 0);

            // Dragons: one more age comes within reach at each stage of growth. Torso hits only, the toughest place that counts.
            for (int age = 0; age < 5; age++) {
                var d = AnatomyTest.still(l, at.add(0, 0, 9), age); made.add(d);
                log.append(String.format(Locale.ROOT, " | dragon %d with %.0f health, minutes alone, bite, breath:", age, d.getMaxHealth()));
                int[] time = new int[STAGES.size()];
                for (int i = 0; i < time.length; i++) {
                    var s = STAGES.get(i);
                    stage(p, s, song);
                    time[i] = seconds(p, moves(p, d, song, s.practised ? 100 : 0), d.getMaxHealth(), strike(p, d, 7));
                    double[] harm = AnatomyTest.harm(l, at.add(0, 40, 9), age, p);
                    log.append(String.format(Locale.ROOT, " [%s %.1f, %.0f + %.0f of %.0f]", s.name, time[i] / 60.0, harm[0], harm[1], p.getMaxHealth()));
                    if (i == FIT[age]) {
                        check(harm[0] > 0 && harm[0] <= p.getMaxHealth() * .35, "a bite at age " + age + " takes " + harm[0] + " from " + s.name);
                        check(harm[1] > harm[0] && harm[1] <= p.getMaxHealth() * .9, "a breath at age " + age + " takes " + harm[1] + " from " + s.name);
                    }
                }
                double fight = time[FIT[age]] / 60.0 / PARTY[age];
                check(fight >= 1.5 && fight <= 15, "age " + age + " takes " + PARTY[age] + " player(s) at " + STAGES.get(FIT[age]).name + " " + fight + " min");
                d.discard();
            }
            WRONG.addAll(AnatomyTest.balance());
            // The two mythical beasts: equals, for a group of six full souls, and never a blow without warning that takes half their health.
            double[] alone = new double[2];
            for (int n = 0; n < 2; n++) {
                var b = MythicalTest.still(l, at.add(0, 0, 14), n == 0 ? "aurelith" : "ohmen"); made.add(b);
                log.append(" | ").append(b.beast()).append(" with ").append((int) b.trueHealth()).append(" health, minutes alone, blow, energy, warned:");
                for (int i = 1; i < STAGES.size(); i++) {
                    var s = STAGES.get(i);
                    MythicalTest.calm(b); stage(p, s, song);
                    alone[n] = seconds(p, moves(p, b, song, 100), b.getMaxHealth(), strike(p, b, 7)) / 60.0;
                    double[] harm = MythicalTest.harm(b, p);
                    log.append(String.format(Locale.ROOT, " [%s %.1f, %.0f + %.0f + %.0f of %.0f]", s.name, alone[n], harm[0], harm[1], harm[2], p.getMaxHealth()));
                    if (i == STAGES.size() - 1) check(harm[0] > 5 && harm[1] < p.getMaxHealth() * .5 && harm[2] > p.getMaxHealth() * .5, b.beast() + " hits a full soul for " + Arrays.toString(harm));
                }
                check(alone[n] / 6 >= 5 && alone[n] / 6 <= 15, b.beast() + " takes six full souls " + alone[n] / 6 + " min");
                b.discard();
            }
            check(Math.abs(alone[0] / alone[1] - 1) < .25, "the beasts are not even: " + Arrays.toString(alone));
            // Everything below hits one very sturdy, unarmoured body.
            var husk = EntityTypes.HUSK.create(l, EntitySpawnReason.COMMAND); made.add(husk);
            husk.setNoAi(true); husk.setNoGravity(true); husk.snapTo(at.x, at.y, at.z + 5, 180, 0);
            husk.getPersistentData().putInt(Awakened.TAG, -1);
            husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); husk.getAttribute(Attributes.ARMOR).setBaseValue(0); l.addFreshEntity(husk);
            become(p, 200, true, harmonic);
            double sealed = cast(p, husk, shatter);
            husk.getAttribute(Attributes.ARMOR).setBaseValue(30);
            double armoured = cast(p, husk, shatter);
            husk.getAttribute(Attributes.ARMOR).setBaseValue(0);
            // 14 written, +60% practice and +15% Legendary added up, and 15% for what its build is strong against.
            check(Math.abs(sealed - 14 * 1.75 * 1.15) < .5, "a sealed Shatterpoint deals " + sealed + ", not 28.2");
            check(Math.abs(sealed - armoured) < .2, "armour still softens it: " + armoured);
            become(p, 5000, false, harmonic);
            double free = cast(p, husk, shatter);
            // +100% from the soul, and half of the Power circuit's 48%.
            check(Math.abs(free - 14 * 2.99 * 1.15) < .5, "5,000 Tao: " + free + ", not 48.1");
            // Exercise the new native damaging chord, rather than confusing its first healing move with Shatterpoint.
            String chord = "path_resonate_transcendent_2";
            become(p, 200, true, song);
            double chordSealed = cast(p, husk, chord);
            become(p, 5000, false, song);
            double chordFree = cast(p, husk, chord);
            check(chordSealed > 10 && chordFree > chordSealed, "native Dissonant Circle scales: " + chordSealed + " to " + chordFree);
            // Points: ten ranks of strength for Stamina skills and strikes, and some health.
            become(p, 200, true, song);
            float health = p.getMaxHealth(); double strike = p.getAttributeValue(Attributes.ATTACK_DAMAGE), blade = Might.blade(p);
            PlayerPoints.journal(p).putInt("body", 10 << 8); PlayerPoints.body(p);
            check(Math.abs(p.getAttributeValue(Attributes.ATTACK_DAMAGE) - strike * 1.5) < .01 && Math.abs(p.getMaxHealth() - health * 1.25) < .01,
                "ten ranks: strikes " + strike + " to " + p.getAttributeValue(Attributes.ATTACK_DAMAGE) + ", health " + health + " to " + p.getMaxHealth());
            check(Math.abs(Might.blade(p) - blade) < .01, "strength counts twice in weapon skills: " + blade + " to " + Might.blade(p));
            // The soul gives it all back once the points are gone.
            become(p, 10_000, false, song);
            check(PlayerPoints.strengthRank(p) == 10 && Math.abs(p.getMaxHealth() - 5 * health) < .1 && PlayerPoints.manaMax(p) >= 1000 && Math.abs(Might.blade(p) - blade) < .01,
                "a full soul: strength " + PlayerPoints.strengthRank(p) + ", health " + p.getMaxHealth() + ", Mana " + PlayerPoints.manaMax(p) + ", blade " + Might.blade(p));
            // Shields must really be there.
            become(p, 200, true, song);
            eternia.word.SpecPowers.testShield(p, 14);
            check(p.getAbsorptionAmount() == 14, "a shield of 14 is " + p.getAbsorptionAmount());
        } catch (Throwable t) { WRONG.add("stopped: " + t + " at " + Arrays.stream(t.getStackTrace()).limit(5).toList()); }
        finally { made.forEach(Entity::discard); if (p != null) Mock.leave(p); if (other != null) Mock.leave(other); }
        return "damage and duels " + (WRONG.isEmpty() ? "OK" : "FAILED " + WRONG) + log;
    }
}
