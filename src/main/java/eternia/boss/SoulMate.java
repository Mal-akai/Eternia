package eternia.boss;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A bride of soul sand who has picked you. What no other beast does: her chain binds you to her, and then a part of every
 * blow you land on her is yours too. Run until the chain snaps, and it is her heart that breaks. PROVISIONAL BALANCE.
 */
public final class SoulMate extends Boss {
    static final Move CHAIN = new Move("chain", 28), REEL = new Move("reel", 24), KISS = new Move("kiss", 34), WAIL = new Move("wail", 36), BOUQUET = new Move("bouquet", 30);
    private static final List<Move> MOVES = List.of(CHAIN, REEL, KISS, WAIL, BOUQUET);
    /** Ticks a chain holds, how long it is in blocks, and how much of a blow comes back along it. */
    static final int VOWS = 260; static final double SNAP = 11, SHARED = .3, MOST = .08;
    private final Map<UUID, Integer> bound = new HashMap<>(); private Vec3 heading = Vec3.ZERO;

    public SoulMate(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    boolean bound(LivingEntity e) { return e != null && bound.containsKey(e.getUUID()); }
    @Override protected double pace() { return bound.isEmpty() ? .25 : .15; }
    @Override protected double near() { return 2.6; }
    @Override protected int rest() { return bound.isEmpty() ? 18 : 30; }

    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (!stunned() && damageCooldownTime <= 10 && source.getEntity() instanceof ServerPlayer p && bound(p)) {
            p.setHealth(Math.max(1, p.getHealth() - (float) Math.min(amount * SHARED, p.getMaxHealth() * MOST))); p.hurtTime = p.hurtDuration = 8;      // it aches, but it never kills
            w.sendParticles(ParticleTypes.DAMAGE_INDICATOR, p.getX(), p.getY() + 1.2, p.getZ(), 3, .2, .2, .2, .1); w.playSound(null, p.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), getSoundSource(), 1.5f, 1.2f);
        }
        return amount;
    }
    void bind(ServerLevel w, LivingEntity e) { if (e instanceof ServerPlayer p) { bound.put(e.getUUID(), tickCount + VOWS); DeepGear.tell(p, "You are chained to her! Your hits hurt you too. Run until it snaps"); w.playSound(null, e.blockPosition(), SoundEvents.CHAIN_PLACE, getSoundSource(), 2, .6f); w.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, e.getX(), e.getY() + 1, e.getZ(), 30, .4, .6, .4, .03); } }
    @Override protected void always(ServerLevel w) {
        double far = 0;
        for (var it = bound.entrySet().iterator(); it.hasNext(); ) {
            var b = it.next(); var p = w.getPlayerByUUID(b.getKey());
            if (p == null || !p.isAlive() || b.getValue() <= tickCount) { it.remove(); continue; }
            Vec3 from = position().add(0, 1.6, 0), d = p.position().add(0, 1, 0).subtract(from);
            if (d.horizontalDistance() > SNAP) {
                it.remove(); w.playSound(null, p.blockPosition(), SoundEvents.CHAIN_BREAK, getSoundSource(), 3, .7f); w.sendParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 1, p.getZ(), 30, .3, .4, .3, .3);
                if (!stunned()) { bound.clear(); stun(84); playSound(SoundEvents.GHAST_HURT, 2, .6f); return; }
                continue;
            }
            far = Math.max(far, d.horizontalDistance()); if (tickCount % 2 == 0) for (double k = .6; k < d.length(); k += .7) { Vec3 q = from.add(d.normalize().scale(k)); w.sendParticles(k % 1.4 < .7 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.WAX_OFF, q.x, q.y - Math.sin(Math.PI * k / d.length()) * .6, q.z, 1, 0, 0, 0, 0); }
        }
        gauge(getTarget() == null || stunned() ? null : bound.isEmpty() ? "Don't let the chain catch you" : !duel() ? "Chained: " + names(w, bound.keySet()) + ". RUN until it snaps" : "Chained! Your hits hurt you too. RUN until it snaps", bound.isEmpty() ? 1 : far / SNAP, BossEvent.BossBarColor.BLUE);
    }
    @Override protected void restart(ServerLevel w) { bound.clear(); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100);
        if (bound(t)) return dist > 4 ? roll < 55 ? REEL : roll < 80 ? WAIL : BOUQUET : roll < 60 ? KISS : WAIL;
        if (up > 3) return BOUQUET;
        if (dist > 14) return null;
        if (dist > 4) return roll < 55 ? CHAIN : roll < 80 ? BOUQUET : null;
        return roll < 45 ? KISS : roll < 75 ? CHAIN : WAIL;
    }
    @Override protected void ended(ServerLevel w, Move m) { if (m == REEL && getTarget() != null && getTarget().distanceTo(this) < 5) begin(KISS); }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == CHAIN) {
            if (k < 7 && t != null) face(t.position(), 20);
            if (k == 7) { heading = look(); line(w, position(), heading, 14, 8); playSound(SoundEvents.CHAIN_STEP, 3, .6f); }
            if (k == 14) { playSound(SoundEvents.CHAIN_PLACE, 3, .8f); for (double d = 1; d < 14; d += .5) { Vec3 q = position().add(heading.scale(d)); w.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, q.x, q.y + 1.2, q.z, 1, .05, .05, .05, 0); } for (LivingEntity e : along(w, position(), heading, 14, .8)) if (hit(w, e, .7, 0)) bind(w, e); }
        } else if (m == REEL) {
            if (t != null) face(t.position(), 12);
            if (k % 5 == 0) playSound(SoundEvents.CHAIN_STEP, 2, .8f);
            if (k >= 7 && k <= 17) for (ServerPlayer p : fighters(w)) if (bound(p) && p.distanceTo(this) > 2.6) { Vec3 d = position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.16); shove(p, d.add(0, p.onGround() ? .06 : 0, 0)); }
        } else if (m == KISS) {
            if (k < 12 && t != null) face(t.position(), 14);
            if (k == 3) { mark(w, ahead(1.9), 2.6, 17); playSound(SoundEvents.SOUL_ESCAPE.value(), 4, .5f); }
            if (k == 20) { Vec3 at = ahead(1.9); for (LivingEntity e : foes(w, 6)) if (e.getBoundingBox().distanceToSqr(at) < 2.6 * 2.6) crush(w, e, 1.8, .4); playSound(SoundEvents.PLAYER_ATTACK_CRIT, 2, .5f); w.sendParticles(ParticleTypes.HEART, at.x, at.y + 2, at.z, 8, .7, .4, .7, 0); }
        } else if (m == WAIL) {
            if (k == 12) playSound(SoundEvents.GHAST_SCREAM, 2, .6f);
            if (k == 14 || k == 22) ring(position(), .42, 13, .9, ParticleTypes.SOUL_FIRE_FLAME);
        } else if (m == BOUQUET) {
            if (t != null && k < 15) face(t.position(), 12);
            if (k == 16) { playSound(SoundEvents.WITHER_SHOOT, 1, 1.4f); if (t != null) for (int i = 0; i < 5; i++) { Vec3 at = t.position().add(i == 0 ? Vec3.ZERO : scatter(4.5)); at = new Vec3(at.x, floor(w, at), at.z); lob(w, at, 1.8, 14 + i * 4, .9, ParticleTypes.SOUL_FIRE_FLAME, null); } }
        }
    }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() { return SoundEvents.GHAST_AMBIENT; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SOUL_SAND_BREAK; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.GHAST_DEATH; }
    @Override public float getVoicePitch() { return .7f; }
}
