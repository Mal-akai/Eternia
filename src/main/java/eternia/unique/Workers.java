package eternia.unique;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Creatures that fight for a player for a while: one bought out by a company, or one that got up for five more minutes. */
final class Workers {
    private Workers() {}
    /** HIRED ones go free when their time is up. RISEN ones rest for good, and leave nothing behind. */
    enum Kind { HIRED, RISEN }
    private static final String TAG = "eternia_risen";
    private record Job(ServerPlayer boss, Mob who, Kind kind, long until) {}
    private static final Map<UUID, Job> JOBS = new HashMap<>();

    static Mob of(ServerPlayer p, Kind k) { for (var j : JOBS.values()) if (j.boss == p && j.kind == k) return j.who; return null; }
    static boolean is(LivingEntity e) { return JOBS.containsKey(e.getUUID()); }
    /** Only something that can hit is any use in a fight. */
    static boolean fights(LivingEntity e) { return e instanceof Mob && e.getAttribute(Attributes.ATTACK_DAMAGE) != null; }

    static void take(ServerPlayer p, Mob m, Kind kind, int ticks) {
        var had = of(p, kind);
        if (had != null) end(JOBS.get(had.getUUID()));
        if (kind == Kind.RISEN) m.addTag(TAG);
        JOBS.put(m.getUUID(), new Job(p, m, kind, Uniques.now(m.level()) + ticks));
        Uniques.forget(m);
    }
    static void quit(Mob m) { var j = JOBS.get(m.getUUID()); if (j != null) end(j); }
    private static void end(Job j) {
        JOBS.remove(j.who.getUUID());
        if (!j.who.isAlive()) return;
        Uniques.forget(j.who);
        if (j.kind != Kind.RISEN) return;
        if (j.who.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.SOUL, j.who.getX(), j.who.getY() + 1, j.who.getZ(), 15, 0.3, 0.5, 0.3, 0.03);
        j.who.discard();
    }

    static void tick() {
        for (var j : List.copyOf(JOBS.values())) {
            if (!j.who.isAlive() || j.who.isRemoved() || j.boss.isRemoved() || !j.boss.isAlive() || j.who.level() != j.boss.level() || Uniques.now(j.who.level()) >= j.until) { end(j); continue; }
            if (j.who.tickCount % 10 != 0) continue;
            var t = j.who.getTarget();
            if (t != null && t.isAlive()) continue;
            var foe = foe(j);
            if (foe != null) Uniques.hunt(j.who, foe);
            else if (j.who.distanceToSqr(j.boss) > 36) j.who.getNavigation().moveTo(j.boss, 1.1);
        }
    }
    private static LivingEntity foe(Job j) {
        for (var e : new LivingEntity[]{j.boss.getLastHurtMob(), j.boss.getLastHurtByMob()})
            if (e != null && e.isAlive() && e != j.boss && !sameSide(j.who, e) && e.distanceToSqr(j.who) < 400) return e;
        return j.who.level().getEntitiesOfClass(Mob.class, j.who.getBoundingBox().inflate(12), e -> e instanceof Enemy && e.isAlive() && !sameSide(j.who, e)).stream()
            .min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(j.who))).orElse(null);
    }
    /** A worker, its player, that player's other bodies and other workers. */
    static boolean sameSide(LivingEntity a, LivingEntity b) {
        var j = JOBS.get(a.getUUID());
        if (j == null) return false;
        var other = JOBS.get(b.getUUID());
        return j.boss == b || j.who == b || Doubles.owner(b) == j.boss || other != null && other.boss == j.boss;
    }
    static void incoming(LivingIncomingDamageEvent e) {
        if (e.getSource().getEntity() instanceof LivingEntity by && sameSide(by, e.getEntity())) e.setCanceled(true);
    }

    private static boolean risen(LivingEntity e) { return e.entityTags().contains(TAG); }
    static void drops(LivingDropsEvent e) { if (risen(e.getEntity())) e.setCanceled(true); }
    static void drops(LivingExperienceDropEvent e) { if (risen(e.getEntity())) e.setCanceled(true); }
    /** One left in a saved chunk by a crash has had its minutes. */
    static void joins(EntityJoinLevelEvent e) { if (e.loadedFromDisk() && e.getEntity() instanceof Mob m && risen(m) && !is(m)) e.setCanceled(true); }

    static void leave(ServerPlayer p) { for (var j : List.copyOf(JOBS.values())) if (j.boss == p) end(j); }
}
