package eternia.boss;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Finn, a shark that took a wrong turn a long time ago. What no other beast does: it swims through solid ground. Only the
 * fin shows, and the fin is ice. When it leaps and misses, it lies there like any other fish.
 */
final class Finn extends Boss {
    private static final Move BITE = new Move("bite", 20), DIVE = new Move("dive", 16), DEEP = new Move("deep", 46), BREACH = new Move("breach", 28), LUNGE = new Move("lunge", 30);
    private static final List<Move> MOVES = List.of(BITE, DIVE, DEEP, BREACH, LUNGE);
    /** Ticks between the circle standing still and the jaws, how wide it is, and what gets through to it while only its fin shows. */
    static final int WARNING = 17; static final double JAWS = 2.5; static final float FIN = .35f;
    private Vec3 spot, heading = Vec3.ZERO; private int landed, since; private final Set<UUID> run = new HashSet<>();

    Finn(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .27; }
    @Override protected double stroll() { return .13; }
    @Override protected double range() { return 14; }
    @Override protected double near() { return 3.4; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++;
        if (dist < 4.2 && Math.abs(up) < 3 && since % 2 == 1) return BITE;
        if (dist > 4 && dist < 15 && Math.abs(up) < 2 && random.nextInt(100) < 45) return LUNGE;
        return dist < 26 ? DIVE : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m == BITE) {
            halt(); if (k < 6 && t != null) face(t.position(), 11);
            if (k == 2) playSound(SoundEvents.DOLPHIN_ATTACK, 2, .5f);
            if (k == 9) { sweep(w, 4, 40, 1, .5); playSound(SoundEvents.EVOKER_FANGS_ATTACK, 1.6f, .7f); dust(w, ahead(2), 30, 1); }
        } else if (m == DIVE) { halt(); if (k == 6) { dust(w, position(), 60, 1.4); playSound(SoundEvents.POWDER_SNOW_BREAK, 2.5f, .5f); } }
        else if (m == DEEP) deep(w, k, t);
        else if (m == BREACH) {
            halt(); if (k == 1) { dust(w, position(), 120, 1.8); w.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + .5, getZ(), 60, 1.4, .6, 1.4, .2); playSound(SoundEvents.GENERIC_EXPLODE.value(), 1, 1.3f); playSound(SoundEvents.GLASS_BREAK, 2, .5f); shake(w, 2, 0xe4f8ff); }
            if (k == 3) for (LivingEntity e : foes(w, 5)) if (e.getBoundingBox().distanceToSqr(position()) < JAWS * JAWS && crush(w, e, 1.6, .2)) { landed++; shove(e, new Vec3(0, .65, 0)); }
            if (k == 24) { dust(w, position(), 60, 2); playSound(SoundEvents.SALMON_FLOP, 3, .4f); }
        } else if (m == LUNGE) {
            if (k == 1) playSound(SoundEvents.TRIDENT_RIPTIDE_1.value(), 2, .6f);
            if (k < 11) { halt(); if (t != null) face(t.position(), 14); if (k == 10) { heading = look(); line(w, position(), heading, 15, 8); } return; }
            if (k < 16) { halt(); return; }
            rush(heading, .85); trail(w); ram(w, run, 1.1, .9); if (horizontalCollision) begin(NONE);
        }
    }
    private void deep(ServerLevel w, int k, LivingEntity t) {
        halt(); int lock = DEEP.ticks() - WARNING;
        if (k == 1 || spot == null) spot = position();
        if (k < lock && t != null) { Vec3 q = t.position(); q = new Vec3(q.x, floor(w, q.add(0, .2, 0)), q.z); spot = spot.add(q.subtract(spot).scale(.35)); if (k > 8 && k % 2 == 0) { dust(w, spot, 6, .8); w.sendParticles(ParticleTypes.SNOWFLAKE, spot.x, spot.y + .2, spot.z, 4, .8, .05, .8, .02); } if (k % 9 == 0) w.playSound(null, BlockPos.containing(spot), SoundEvents.POWDER_SNOW_STEP, getSoundSource(), 2, .5f); }
        if (k == lock) { spot = new Vec3(spot.x, floor(w, spot), spot.z); mark(w, spot, JAWS, WARNING); w.playSound(null, BlockPos.containing(spot), SoundEvents.WARDEN_NEARBY_CLOSER, getSoundSource(), 2, 1.4f); }
        if (k > 2 && k % 4 == 0 && w.noCollision(this, getBoundingBox().move(spot.subtract(position())).deflate(.3, 0, .3).move(0, .1, 0))) teleportTo(spot.x, spot.y, spot.z);
    }
    @Override protected void ended(ServerLevel w, Move m) {
        if (m == DIVE) begin(DEEP);
        else if (m == DEEP) { landed = 0; if (spot != null) teleportTo(spot.x, spot.y, spot.z); begin(BREACH); }
        else if (m == BREACH && landed == 0) stun(76);
    }
    @Override public void begin(Move m, int ticks) { if (m == LUNGE) run.clear(); super.begin(m, ticks); }
    private void trail(ServerLevel w) { dust(w, position(), 10, .7); w.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + .3, getZ(), 6, .6, .1, .6, .05); }
    @Override protected void always(ServerLevel w) { if (now() == NONE && getDeltaMovement().horizontalDistance() > .03) trail(w); }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (now() == DEEP) return 0;
        if (now() != NONE && now() != DIVE) return amount;
        w.playSound(null, blockPosition(), SoundEvents.GLASS_HIT, getSoundSource(), 1.2f, .8f); return amount * FIN;
    }
    /** It never walks, so it just comes up somewhere else. */
    @Override protected boolean catchUp(ServerLevel w, LivingEntity t) { begin(DIVE); return true; }
    @Override public boolean isPickable() { return now() != DEEP && super.isPickable(); }
    @Override protected SoundEvent getAmbientSound() { return null; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.DOLPHIN_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.DOLPHIN_DEATH; }
    @Override public float getVoicePitch() { return .5f; }
}
