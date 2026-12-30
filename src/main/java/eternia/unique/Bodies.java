package eternia.unique;

import eternia.artisans.PlayerPoints;
import eternia.power.Vfx.Theme;
import eternia.progress.Abilities;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Group Project: one person in up to three bodies. Splitting divides health and strength, it never adds any. A body
 * that dies takes its share with it until the next night's sleep. Evolved into Me, Incorporated, it can split five ways
 * and buy out a beaten foe.
 */
final class Bodies {
    private Bodies() {}
    static final String ID = "power_group_project";
    private static final Identifier SHARE = Identifier.fromNamespaceAndPath("eternia", "split_body");
    /** Part of your health that dead bodies took, in the soul journal. */
    private static final String LOST = "bodiesLost";
    static final double LOST_MOST = 0.8;
    /** Me, Incorporated: this many bodies, and what an employee is paid. */
    static final int STAFF = 5, WAGE_TICKS = 100;

    /** The other bodies, the part of full health each body has, and until when the next blow is taken for you. */
    private static final class Split { final List<Mannequin> others = new ArrayList<>(); double share; long guard; final Map<UUID, Long> struck = new HashMap<>(); }
    private static final Map<UUID, Split> SPLIT = new HashMap<>();

    static void skills(Map<String, Uniques.Skill> out) {
        out.put(ID + "_1", new Uniques.Skill(Theme.PHYSICAL, (p, power) -> split(p, most(p))));
        out.put(ID + "_form1_1", new Uniques.Skill(Theme.PHYSICAL, (p, power) -> split(p, STAFF)));
        out.put(ID + "_form1_2", new Uniques.Skill(Theme.PHYSICAL, Bodies::takeover, p -> { var m = Workers.of(p, Workers.Kind.HIRED); if (m == null || !p.isShiftKeyDown()) return false; Workers.quit(m); Uniques.say(p, "You let " + m.getName().getString() + " go"); return true; }));
        out.put(ID + "_2", new Uniques.Skill(Theme.PHYSICAL, Bodies::swap));
        out.put(ID + "_3", new Uniques.Skill(Theme.PHYSICAL, Bodies::guard));
        out.put(ID + "_4", new Uniques.Skill(Theme.PHYSICAL, Bodies::pileOn));
        out.put(ID + "_5", new Uniques.Skill(Theme.PHYSICAL, (p, power) -> together(p)));
    }

    static List<Mannequin> others(ServerPlayer p) { var s = SPLIT.get(p.getUUID()); return s == null ? List.of() : s.others; }
    static double recharge(ServerPlayer p) { return 1 + (Uniques.has(p, eternia.progress.Passive.DELEGATION) ? 0.25 : 0.5) * others(p).size(); }
    static double lost(ServerPlayer p) { return PlayerPoints.journal(p).getDoubleOr(LOST, 0); }
    private static void lost(ServerPlayer p, double share) {
        PlayerPoints.journal(p).putDouble(LOST, Math.max(0, Math.min(LOST_MOST, share)));
        PlayerPoints.save(p); weigh(p);
    }
    /** Your own health and strength: what is left after the dead bodies' share and the living ones' share. */
    private static void weigh(ServerPlayer p) {
        var s = SPLIT.get(p.getUUID());
        double away = s == null ? 0 : s.share * s.others.size(), gone = lost(p) + away;
        set(p, Attributes.MAX_HEALTH, -gone);
        set(p, Attributes.ATTACK_DAMAGE, s == null ? 0 : -(double) s.others.size() / (s.others.size() + 1));
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }
    private static void set(ServerPlayer p, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> what, double by) {
        var a = p.getAttribute(what);
        if (a == null) return;
        if (Math.abs(by) < 1e-6) { a.removeModifier(SHARE); return; }
        var has = a.getModifier(SHARE);
        if (has == null || Math.abs(has.amount() - by) > 1e-6) a.addOrUpdateTransientModifier(new AttributeModifier(SHARE, by, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** Two bodies, three once the ability has reached level 50. */
    static int most(ServerPlayer p) { return eternia.progress.Packages.level(p) >= 50 ? 3 : 2; }

    private static boolean split(ServerPlayer p, int n) {
        if (!others(p).isEmpty()) return Uniques.refuse(p, "You are already split");
        if (p.getMaxHealth() < 2 * n || p.getHealth() < 2 * n) return Uniques.refuse(p, "There isn't enough of you left to split");
        double max = p.getMaxHealth(), health = p.getHealth();
        var s = new Split();
        s.share = (1 - lost(p)) / n;
        SPLIT.put(p.getUUID(), s);
        for (int i = 1; i < n; i++) {
            var side = Vec3.directionFromRotation(0, p.getYRot() + (i % 2 == 1 ? 90 : -90)).scale(1.5 * ((i + 1) / 2));
            var at = p.level().noCollision(p, p.getBoundingBox().move(side)) ? p.position().add(side) : p.position();
            var made = new Mannequin[1];
            made[0] = Doubles.make(p, at, max / n, health / n, () -> fell(p, made[0]));
            s.others.add(made[0]);
        }
        weigh(p);
        p.setHealth((float) (health / n));
        // Whoever was after you now has to choose.
        int i = 0;
        for (var m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(20), m -> m.getTarget() == p)) if (i++ % n != 0) Uniques.hunt(m, s.others.get(i % s.others.size()));
        return true;
    }
    private static void fell(ServerPlayer p, Mannequin body) {
        var s = SPLIT.get(p.getUUID());
        if (s == null || !s.others.remove(body)) return;
        double share = s.share;
        if (s.others.isEmpty()) SPLIT.remove(p.getUUID());
        lost(p, lost(p) + share);
        Uniques.say(p, "One of your bodies died. Its share of your health is gone until you sleep");
    }

    private static Mannequin nearest(ServerPlayer p) {
        return others(p).stream().min(java.util.Comparator.comparingDouble(b -> b.distanceToSqr(p))).orElse(null);
    }
    private static boolean swap(ServerPlayer p, double power) {
        var b = Abilities.aimed(p, 32) instanceof Mannequin m && others(p).contains(m) ? m
            : others(p).stream().max(java.util.Comparator.comparingDouble(x -> x.distanceToSqr(p))).orElse(null);
        if (b == null) return Uniques.refuse(p, "You are all in one place. Split up first");
        Vec3 here = p.position(); float yaw = p.getYRot(), mine = p.getHealth();
        become(p, b);
        b.snapTo(here.x, here.y, here.z, yaw, 0);
        b.setHealth(mine);
        for (var m : p.level().getEntitiesOfClass(Mob.class, b.getBoundingBox().inflate(16), m -> m.getTarget() == p)) Uniques.hunt(m, b);
        return true;
    }
    /** You are now where that body is, as hurt as it is. */
    private static void become(ServerPlayer p, Mannequin b) {
        p.level().sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1, p.getZ(), 10, 0.3, 0.5, 0.3, 0.02);
        p.teleportTo(p.level(), b.getX(), b.getY(), b.getZ(), java.util.Set.of(), b.getYRot(), p.getXRot(), false);
        p.resetFallDistance();
        p.setHealth(Math.min(p.getMaxHealth(), b.getHealth()));
    }

    private static boolean guard(ServerPlayer p, double power) {
        var s = SPLIT.get(p.getUUID());
        if (s == null) return Uniques.refuse(p, "You need another body to step in");
        s.guard = Uniques.now(p.level()) + 160;
        Uniques.say(p, "The next blow in eight seconds lands on another body");
        return true;
    }

    /** Every body strikes from its own side. Together they hit as hard as one whole you. */
    private static boolean pileOn(ServerPlayer p, double power) {
        if (others(p).isEmpty()) return Uniques.refuse(p, "You need another body for that");
        var t = Abilities.target(p, 16);
        if (t == null) return false;
        if (Doubles.owner(t) == p) return Uniques.refuse(p, "That is you");
        int n = others(p).size() + 1;
        float each = (float) (eternia.progress.Might.blade(p) + 6.0 / n);   // your strength is already divided
        for (int i = 0; i < n; i++) {
            var at = t.position().add(Vec3.directionFromRotation(0, p.getYRot() + 180 + i * 360f / n).scale(1.4 + t.getBbWidth() / 2));
            var who = i == 0 ? p : others(p).get(i - 1);
            if (who instanceof Mannequin b && p.level().noCollision(b, b.getBoundingBox().move(at.subtract(b.position())))) { b.snapTo(at.x, at.y, at.z, 0, 0); face(b, t); }
            who.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
            t.damageCooldownTime = 0;
            t.hurtServer(p.level(), p.damageSources().playerAttack(p), each);
        }
        return true;
    }

    private static boolean together(ServerPlayer p) {
        if (others(p).isEmpty()) return Uniques.refuse(p, "You are already in one piece");
        for (var b : others(p)) for (var e : p.level().getEntitiesOfClass(LivingEntity.class, b.getBoundingBox().inflate(16), e -> e instanceof Enemy && e.isAlive())) Uniques.effect(e, MobEffects.GLOWING, 200, 0);
        merge(p);
        return true;
    }
    /** One body again, with the health that is left in all of them and no more. */
    static void merge(ServerPlayer p) {
        var s = SPLIT.remove(p.getUUID());
        if (s == null) return;
        float health = p.getHealth();
        for (var b : s.others) { health += b.getHealth(); Doubles.remove(b); }
        weigh(p);
        if (p.isAlive()) p.setHealth(Math.min(health, p.getMaxHealth()));
    }

    static void tick(ServerPlayer p) {
        if (p.tickCount % WAGE_TICKS == 0) payday(p);
        if (p.tickCount % 20 != 0) return;
        if (p.isSleepingLongEnough() && lost(p) > 0) { lost(p, 0); Uniques.say(p, "You wake up whole"); }
        weigh(p);
    }
    static void tick() {
        for (var s : List.copyOf(SPLIT.values())) for (var b : List.copyOf(s.others)) {
            var p = Doubles.owner(b);
            if (p == null) continue;
            if (!p.isAlive() || p.isSpectator() || p.isSleeping() || b.isRemoved() || b.level() != p.level()) { if (b.isRemoved()) Doubles.remove(b); merge(p); break; }
            step(p, s, b);
        }
    }
    /** A foe that has almost lost works for you instead. It wants its wages. */
    private static boolean takeover(ServerPlayer p, double power) {
        var t = Abilities.target(p, 16);
        if (t == null) return false;
        String name = t.getName().getString();
        if (!(t instanceof Mob m && t instanceof Enemy) || Uniques.boss(t) || !Workers.fights(t) || Workers.is(t)) return Uniques.refuse(p, name + " is not for sale");
        if (t.getHealth() > t.getMaxHealth() / 3) return Uniques.refuse(p, name + " is doing too well to sell. Beat it below a third of its health");
        Workers.take(p, m, Workers.Kind.HIRED, Uniques.ticks(40, power));
        Uniques.say(p, name + " works for you now, for half a heart every " + WAGE_TICKS / 20 + " seconds");
        return true;
    }
    static void payday(ServerPlayer p) {
        var m = Workers.of(p, Workers.Kind.HIRED);
        if (m == null) return;
        if (p.getHealth() <= 2) { Workers.quit(m); Uniques.say(p, "You can't pay " + m.getName().getString() + " any more, so it quits"); }
        else if (!p.isCreative()) p.setHealth(p.getHealth() - 1);
    }

    private static LivingEntity foe(ServerPlayer p, Mannequin b) {
        if (b.getLastHurtByMob() != null && b.getLastHurtByMob().isAlive() && b.getLastHurtByMob() != p && b.tickCount - b.getLastHurtByMobTimestamp() < 100) return b.getLastHurtByMob();
        var at = p.getLastHurtByMob();
        if (at != null && at.isAlive() && !Doubles.is(at) && p.tickCount - p.getLastHurtByMobTimestamp() < 100 && at.distanceToSqr(b) < 256) return at;
        if (p.getLastHurtMob() != null && p.getLastHurtMob().isAlive() && !(Doubles.is(p.getLastHurtMob())) && p.tickCount - p.getLastHurtMobTimestamp() < 100 && p.getLastHurtMob().distanceToSqr(b) < 256) return p.getLastHurtMob();
        return null;
    }
    /** The other bodies think for themselves a little: they fight what you fight and what attacks you, and otherwise stay with you. */
    private static void step(ServerPlayer p, Split s, Mannequin b) {
        var foe = foe(p, b);
        LivingEntity to = foe != null ? foe : p;
        double near = foe != null ? 1.6 + foe.getBbWidth() / 2 : 3.5, far = b.distanceTo(to);
        if (b.distanceToSqr(p) > 24 * 24) { b.snapTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0); return; }
        if (b.tickCount % 20 == 0) Doubles.dress(b, p);
        face(b, to);
        b.setSpeed((float) (p.getAttributeValue(Attributes.MOVEMENT_SPEED) * (far > 6 ? 1.3 : 1)));
        b.zza = far > near ? 1 : 0;
        b.setJumping(far > near && b.horizontalCollision || b.isInWater());
        long now = Uniques.now(b.level());
        if (foe != null && far <= near + 1 && now - s.struck.getOrDefault(b.getUUID(), 0L) >= 20) {
            s.struck.put(b.getUUID(), now);
            b.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
            foe.hurtServer(p.level(), p.damageSources().playerAttack(p), (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE));
        }
    }
    private static void face(Mannequin b, LivingEntity to) {
        var d = to.position().subtract(b.position());
        if (d.horizontalDistanceSqr() < 1e-4) return;
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        b.setYRot(yaw); b.setYHeadRot(yaw); b.setYBodyRot(yaw);
    }

    static void incoming(LivingIncomingDamageEvent e) {
        var victim = e.getEntity();
        var owner = Doubles.owner(victim);
        if (owner != null) {
            if (e.getSource().getEntity() == owner) e.setCanceled(true);   // you can't hurt yourself by mistake
            else if (others(owner).contains(victim) && victim.damageCooldownTime <= 10) {
                var from = e.getSource().getEntity();
                Uniques.say(owner, "Another you is being hurt" + (from == null ? "" : " by " + from.getName().getString()));
            }
            return;
        }
        if (!(victim instanceof ServerPlayer p) || p.damageCooldownTime > 10 || e.getAmount() <= 0 || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        var s = SPLIT.get(p.getUUID());
        if (s == null || s.guard <= Uniques.now(p.level())) return;
        var b = nearest(p);
        if (b == null || b.distanceToSqr(p) > 256) return;
        s.guard = 0;
        e.setCanceled(true);
        Vec3 at = p.position().add(e.getSource().getEntity() == null ? Vec3.ZERO : e.getSource().getEntity().position().subtract(p.position()).normalize());
        if (p.level().noCollision(b, b.getBoundingBox().move(at.subtract(b.position())))) b.snapTo(at.x, at.y, at.z, b.getYRot(), 0);
        b.damageCooldownTime = 0;
        eternia.progress.Might.exact(() -> b.hurtServer(p.level(), e.getSource(), e.getAmount()));
    }

    /** The body you are in dies, but you still have another one. */
    static void dies(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        var b = nearest(p);
        if (b == null) { return; }
        var s = SPLIT.get(p.getUUID());
        e.setCanceled(true);
        s.others.remove(b);
        double share = s.share;
        if (s.others.isEmpty()) SPLIT.remove(p.getUUID());
        lost(p, lost(p) + share);
        become(p, b);
        Doubles.remove(b);
        p.clearFire();
        Uniques.say(p, "That body died. You are still here, with less of you");
    }
    /** A new life starts whole. */
    static void forgetLost(ServerPlayer p) { lost(p, 0); }
}
