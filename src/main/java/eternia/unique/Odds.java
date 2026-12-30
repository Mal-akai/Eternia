package eternia.unique;

import eternia.power.Vfx.Theme;
import eternia.progress.Abilities;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * What Are the Odds: luck is passed around, never added. Whatever goes right for one person goes wrong for someone
 * else, and good luck you take is followed by just as much bad.
 */
final class Odds {
    private Odds() {}
    static final String ID = "power_what_are_the_odds";
    /** From 0 to 1; the launch test loads the dice. */
    static final DoubleSupplier FAIR = () -> ThreadLocalRandom.current().nextDouble();
    static DoubleSupplier chance = FAIR;

    /** The next few blows of someone: they strike true, or they miss. */
    private static final class Blows { int left; final long until; Blows(int left, long until) { this.left = left; this.until = until; } }
    private static final Map<UUID, Blows> TRUE = new HashMap<>(), MISS = new HashMap<>();
    /** When luck is due to run out, and how long the bad spell after it lasts. */
    private record Spell(long from, long until) {}
    private static final Map<UUID, Spell> UNLUCKY = new HashMap<>();
    private record Jinx(LivingEntity who, ServerPlayer by, long until) {}
    private static final Map<UUID, Jinx> JINXED = new HashMap<>();
    /** Whose finds are better, and whose are worse. */
    private static final Map<UUID, Long> FINDER = new HashMap<>(), LOSER = new HashMap<>();
    private record Table(ServerPlayer by, ServerLevel level, Vec3 at, long until) {}
    private static final List<Table> TABLES = new ArrayList<>();
    static final double RADIUS = 12;

    static void skills(Map<String, Uniques.Skill> out) {
        out.put(ID + "_1", new Uniques.Skill(Theme.PSYCHIC, Odds::luckyMe));
        out.put(ID + "_2", new Uniques.Skill(Theme.PSYCHIC, Odds::jinx));
        out.put(ID + "_3", new Uniques.Skill(Theme.PSYCHIC, Odds::beginner));
        out.put(ID + "_4", new Uniques.Skill(Theme.PSYCHIC, Odds::doubleOrNothing));
        out.put(ID + "_5", new Uniques.Skill(Theme.PSYCHIC, (p, power) -> whatAreTheOdds(p)));
        out.put(ID + "_form1_1", new Uniques.Skill(Theme.PSYCHIC, (p,power) -> badBeat(p)));
        out.put(ID + "_form1_2", new Uniques.Skill(Theme.PSYCHIC, (p,power) -> houseWins(p)));
    }
    private static boolean badBeat(ServerPlayer p) {
        if (UNLUCKY.containsKey(p.getUUID())) return Uniques.refuse(p,"You have no luck left to trade");
        var t=Abilities.target(p,20);
        if(t==null || t==p) return Uniques.refuse(p,"Look at a creature to share a bad beat");
        if(eternia.death.Zones.at(p.level(),p.position())==eternia.death.Zones.Zone.SAFE || eternia.death.Zones.at(p.level(),t.position())==eternia.death.Zones.Zone.SAFE) return Uniques.refuse(p,"Not in a safe zone");
        int duration=200;
        MISS.put(p.getUUID(),new Blows(2,now(p)+duration));
        MISS.put(t.getUUID(),new Blows(2,now(t)+duration));
        owe(p,duration);
        Uniques.say(p,"You both miss the next two blows.");
        return true;
    }
    private static boolean houseWins(ServerPlayer p) {
        if (UNLUCKY.containsKey(p.getUUID())) return Uniques.refuse(p,"You have no luck left to trade");
        if(eternia.death.Zones.at(p.level(),p.position())==eternia.death.Zones.Zone.SAFE) return Uniques.refuse(p,"Not in a safe zone");
        int duration=240;
        for(var e:p.level().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(RADIUS),e->e.isAlive()&&!e.isSpectator()&&!Doubles.is(e))) {
            if(e.distanceToSqr(p)>RADIUS*RADIUS || eternia.death.Zones.at(p.level(),e.position())==eternia.death.Zones.Zone.SAFE) continue;
            MISS.put(e.getUUID(),new Blows(1,now(e)+duration)); TRUE.put(e.getUUID(),new Blows(1,now(e)+duration));
            if(e instanceof ServerPlayer o) Uniques.say(o,"One miss, then one true blow. The house always wins.");
        }
        owe(p,duration);
        return true;
    }
    private static long now(LivingEntity e) { return Uniques.now(e.level()); }
    static boolean unlucky(LivingEntity e) { var s = UNLUCKY.get(e.getUUID()); return s != null && now(e) >= s.from && now(e) < s.until; }
    /** Bad luck starts when the good ends, and lasts as long. */
    private static void owe(ServerPlayer p, int ticks) { UNLUCKY.put(p.getUUID(), new Spell(now(p) + ticks, now(p) + 2L * ticks)); }

    private static boolean luckyMe(ServerPlayer p, double power) {
        if (UNLUCKY.containsKey(p.getUUID())) return Uniques.refuse(p, unlucky(p) ? "Your luck has run out for now" : "You are pushing your luck already");
        var t = Abilities.target(p, 24);
        if (t == null) return Uniques.refuse(p, "Look at the one whose luck you want");
        int ticks = Uniques.ticks(12, power);
        TRUE.put(p.getUUID(), new Blows(3, now(p) + ticks)); MISS.put(t.getUUID(), new Blows(3, now(p) + ticks));
        owe(p, ticks);
        Uniques.say(p, "Your next three blows strike true, and " + t.getName().getString() + "'s next three miss");
        return true;
    }
    private static boolean jinx(ServerPlayer p, double power) {
        var t = Abilities.target(p, 24);
        if (t == null) return false;
        if (UNLUCKY.containsKey(p.getUUID())) return Uniques.refuse(p, "You have no luck to trade right now");
        int ticks = Uniques.ticks(12, power);
        JINXED.put(t.getUUID(), new Jinx(t, p, now(p) + ticks));
        Uniques.effect(p, MobEffects.LUCK, ticks, 1);   // what they lose, you have, for as long
        owe(p, ticks);
        if (t instanceof ServerPlayer o) Uniques.say(o, "Nothing is going your way");
        return true;
    }
    private static boolean beginner(ServerPlayer p, double power) {
        if (!(Abilities.aimed(p, 16) instanceof ServerPlayer ally) || ally.isSpectator()) return Uniques.refuse(p, "Look at the player who gets your luck");
        int ticks = Uniques.ticks(180, power);
        Uniques.effect(ally, MobEffects.LUCK, ticks, 2); Uniques.effect(p, MobEffects.UNLUCK, ticks, 2);
        FINDER.put(ally.getUUID(), now(p) + ticks); LOSER.put(p.getUUID(), now(p) + ticks);
        Uniques.say(ally, p.getScoreboardName() + " gives you their luck. Go find something good");
        return true;
    }
    private static boolean doubleOrNothing(ServerPlayer p, double power) {
        TABLES.removeIf(t -> t.by == p);
        TABLES.add(new Table(p, p.level(), p.position(), now(p) + Uniques.ticks(10, power)));
        for (var o : p.level().players()) if (o.distanceToSqr(p) <= RADIUS * RADIUS) Uniques.say(o, "Double or nothing! Every blow here is a coin toss");
        return true;
    }
    /** Everyone rolls a d20. The better half is blessed and the worse half suffers; with an odd number, the middle is left alone. */
    private static boolean whatAreTheOdds(ServerPlayer p) {
        record Roll(LivingEntity who, int d20) {}
        var rolls = new ArrayList<Roll>();
        for (var e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(RADIUS), e -> e.isAlive() && !e.isSpectator() && !Doubles.is(e) && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand)))
            if (e.distanceToSqr(p) <= RADIUS * RADIUS) rolls.add(new Roll(e, 1 + (int) Math.min(19, chance.getAsDouble() * 20)));
        if (rolls.size() < 2) return Uniques.refuse(p, "Nobody else here to roll against");
        java.util.Collections.shuffle(rolls);   // ties are luck too
        rolls.sort(java.util.Comparator.comparingInt(r -> -r.d20));
        int half = rolls.size() / 2;
        for (int i = 0; i < rolls.size(); i++) {
            var r = rolls.get(i); var e = r.who;
            boolean good = i < half, bad = i >= rolls.size() - half;
            p.level().sendParticles(good ? ParticleTypes.HAPPY_VILLAGER : bad ? ParticleTypes.ANGRY_VILLAGER : ParticleTypes.CRIT, e.getX(), e.getY() + e.getBbHeight() + 0.4, e.getZ(), 8, 0.3, 0.2, 0.3, 0);
            if (e instanceof ServerPlayer o) Uniques.say(o, "You rolled " + r.d20 + ". " + (good ? "Lucky you" : bad ? "Unlucky you" : "Nothing happens"));
            if (good) { Uniques.effect(e, MobEffects.STRENGTH, 200, 1); Uniques.effect(e, MobEffects.REGENERATION, 200, 1); }
            if (bad) {
                Uniques.effect(e, MobEffects.WEAKNESS, 200, 1); Uniques.effect(e, MobEffects.SLOWNESS, 200, 1);
                e.damageCooldownTime = 0; e.hurtServer(p.level(), e == p ? p.damageSources().magic() : p.damageSources().indirectMagic(p, p), 8);
            }
        }
        return true;
    }

    static void tick() {
        for (var j : List.copyOf(JINXED.values())) {
            if (!j.who.isAlive() || j.who.isRemoved() || now(j.who) >= j.until) { JINXED.remove(j.who.getUUID()); continue; }
            if (j.who.tickCount % 20 == 0) mishap(j.who);
        }
        for (var t : List.copyOf(TABLES)) {
            if (Uniques.now(t.level) >= t.until) { TABLES.remove(t); continue; }
            if (t.level.getGameTime() % 10 == 0) for (int i = 0; i < 16; i++) t.level.sendParticles(ParticleTypes.ENCHANT, t.at.x + Math.cos(i * Math.PI / 8) * RADIUS, t.at.y + 0.5, t.at.z + Math.sin(i * Math.PI / 8) * RADIUS, 2, 0, 0.3, 0, 0);
        }
    }
    static void tick(ServerPlayer p) {
        if (p.tickCount % 20 != 0) return;
        var s = UNLUCKY.get(p.getUUID());
        if (s != null && now(p) >= s.until) { UNLUCKY.remove(p.getUUID()); Uniques.say(p, "Your luck is even again"); }
    }
    /** Feet slip, and hands find the wrong thing. Nothing is ever lost for good. */
    static void mishap(LivingEntity e) {
        double r = chance.getAsDouble();
        if (r < 0.3) { Uniques.effect(e, MobEffects.SLOWNESS, 20, 5); e.setDeltaMovement(e.getDeltaMovement().multiply(-0.5, 1, -0.5)); Weight.moved(e); }
        else if (r < 0.5) {
            Uniques.effect(e, MobEffects.WEAKNESS, 40, 1);
            if (e instanceof ServerPlayer o) { int slot = ThreadLocalRandom.current().nextInt(9); o.getInventory().setSelectedSlot(slot); o.connection.send(new ClientboundSetHeldSlotPacket(slot)); }
        }
    }

    private static boolean spend(Map<UUID, Blows> from, LivingEntity e) {
        var b = from.get(e.getUUID());
        if (b == null) return false;
        if (b.until <= now(e) || b.left <= 0) { from.remove(e.getUUID()); return false; }
        if (--b.left <= 0) from.remove(e.getUUID());
        return true;
    }
    static void incoming(LivingIncomingDamageEvent e) {
        var victim = e.getEntity();
        if (e.getAmount() <= 0 || victim.damageCooldownTime > 10 || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (e.getSource().getEntity() instanceof LivingEntity by && by != victim) {
            if (spend(MISS, by) || unlucky(by) && chance.getAsDouble() < 0.3) { missed(e, by, victim); return; }
            if (spend(TRUE, by)) e.setAmount(e.getAmount() * 1.5f);
            if (victim instanceof ServerPlayer p && Uniques.holds(p, ID) && !unlucky(p) && chance.getAsDouble() < 0.1) { missed(e, by, victim); return; }
        }
        for (var t : TABLES) if (t.level == victim.level() && victim.position().distanceToSqr(t.at) <= RADIUS * RADIUS) {
            if (chance.getAsDouble() < 0.5) missed(e, null, victim); else e.setAmount(e.getAmount() * 2);
            return;
        }
    }
    private static void missed(LivingIncomingDamageEvent e, LivingEntity by, LivingEntity victim) {
        e.setCanceled(true);
        ((ServerLevel) victim.level()).sendParticles(ParticleTypes.POOF, victim.getX(), victim.getY() + 1, victim.getZ(), 6, 0.3, 0.4, 0.3, 0.02);
        if (by instanceof ServerPlayer p) Uniques.say(p, "Somehow, you miss");
    }
    static void joins(EntityJoinLevelEvent e) {
        if (e.loadedFromDisk() || !(e.getEntity() instanceof Projectile shot) || !(shot.getOwner() instanceof LivingEntity by) || !JINXED.containsKey(by.getUUID())) return;
        float turn = (float) Math.toRadians(chance.getAsDouble() < 0.5 ? 20 : -20);
        shot.setDeltaMovement(shot.getDeltaMovement().yRot(turn));
    }
    /** One find in three doubles for the lucky one, and vanishes for the one who gave the luck away. Only things that stack. */
    static void drops(LivingDropsEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || e.getDrops().isEmpty()) return;
        boolean good = FINDER.getOrDefault(p.getUUID(), 0L) > now(p), bad = LOSER.getOrDefault(p.getUUID(), 0L) > now(p);
        if (good == bad || chance.getAsDouble() >= 0.35) return;
        var all = e.getDrops().stream().filter(d -> d.getItem().isStackable()).toList();
        if (all.isEmpty()) return;
        var one = all.get(ThreadLocalRandom.current().nextInt(all.size()));
        if (bad) e.getDrops().remove(one);
        else e.getDrops().add(new ItemEntity(p.level(), one.getX(), one.getY(), one.getZ(), one.getItem().copyWithCount(1)));
    }

    static void leave(ServerPlayer p) {
        TABLES.removeIf(t -> t.by == p); JINXED.values().removeIf(j -> j.by == p || j.who == p);
        TRUE.remove(p.getUUID());   // the bad luck stays
    }
    /** Launch test only. */
    static void forgetAll() { TRUE.clear(); MISS.clear(); UNLUCKY.clear(); JINXED.clear(); FINDER.clear(); LOSER.clear(); TABLES.clear(); }
}
