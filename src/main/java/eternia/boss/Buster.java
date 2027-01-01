package eternia.boss;

import eternia.model.Pose;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Buster, a pufferfish full of himself. What no other beast does: every blow makes him bigger, until he bursts. That is the
 * worst thing he can do to you, and the worst thing that can happen to him. Fill him up, then be somewhere else.
 */
final class Buster extends Boss {
    private static final Move BITE = new Move("bite", 20), QUILLS = new Move("quills", 30), ROLL = new Move("roll", 34), BURST = new Move("burst", 48);
    private static final List<Move> MOVES = List.of(BITE, QUILLS, ROLL, BURST);
    /** How far the bang reaches, and how long he lies there afterwards. */
    static final double BANG = 7; static final int EMPTY = 110;
    private int since, calmFor; private double full; private Vec3 heading = Vec3.ZERO; private final Set<UUID> run = new HashSet<>();

    Buster(EntityType<? extends Boss> type, Level level) { super(type, level); setNoGravity(true); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .2; }
    @Override protected double near() { return 3.3; }
    @Override protected boolean buoyant() { return false; }
    @Override protected boolean safe(ServerLevel w) { return !w.getFluidState(BlockPos.containing(ahead(3).add(0, .5, 0))).isEmpty(); }
    double full() { return full; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++; if (dist < 5 && since % 3 == 0) return QUILLS;
        if (dist < 4.4) return BITE;
        return dist < 15 ? ROLL : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != ROLL) halt();
        if (m == BITE) {
            if (k < 7 && t != null) face(t.position(), 13); if (k == 2) playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 1.5f, .6f);
            if (k == 9) rush(look(), .5); if (k == 11) { sweep(w, 4.4, 55, .95, .5); playSound(SoundEvents.EVOKER_FANGS_ATTACK, 1.6f, .9f); }
        } else if (m == QUILLS) {
            if (k == 2) { mark(w, position(), 5, 11); playSound(SoundEvents.PUFFER_FISH_BLOW_OUT, 2, .5f); }
            if (k == 13) {
                strike(w, position().add(0, 1, 0), 5, 1.15, .8); playSound(SoundEvents.PUFFER_FISH_STING, 2, .6f); playSound(SoundEvents.TRIDENT_THROW.value(), 1.5f, 1.4f);
                for (int i = 0; i < 24; i++) { double a = i * Math.PI / 12; for (int d = 2; d < 6; d++) w.sendParticles(ParticleTypes.CRIT, getX() + Math.cos(a) * d, getY() + 1.3, getZ() + Math.sin(a) * d, 1, 0, .1, 0, 0); }
            }
        } else if (m == ROLL) {
            if (k < 10) { halt(); if (t != null) face(t.position(), 20); if (k == 4) { heading = look(); line(w, position(), heading, 14, 8); run.clear(); } return; }
            if (k == 10) playSound(SoundEvents.TRIDENT_RIPTIDE_1.value(), 1.5f, .7f);
            rush(heading, .62); ram(w, run, 1.35, 1); w.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + 1.2, getZ(), 8, 1, 1, 1, .1);
            if (horizontalCollision && k > 12) { playSound(SoundEvents.SLIME_BLOCK_FALL, 2, .6f); begin(NONE); }
        } else if (m == BURST) {
            if (k == 1) { playSound(SoundEvents.CREEPER_PRIMED, 2, .6f); mark(w, position(), BANG, 30); }
            if (k % 5 == 0 && k < 30) { playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 1.5f, .5f + k * .03f); gauge("He is going to BURST! Get away", 1, BossEvent.BossBarColor.RED); }
            if (k == 31) {
                for (LivingEntity e : foes(w, BANG + 2)) if (e.getBoundingBox().distanceToSqr(position().add(0, 1, 0)) < BANG * BANG) crush(w, e, 2.3, 1.4);
                w.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1.4, getZ(), 2, .5, .5, .5, 0); w.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1.4, getZ(), 160, 1, 1, 1, 1.4);
                playSound(SoundEvents.GENERIC_EXPLODE.value(), 2.5f, .8f); playSound(SoundEvents.PUFFER_FISH_BLOW_OUT, 3, 1.4f); shake(w, 3, 0xffe0a0); full = 0; state(0);
            }
        }
    }
    @Override protected void ended(ServerLevel w, Move m) { if (m == BURST) stun(EMPTY); }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (stunned() || now() == BURST || damageCooldownTime > 10) return amount;
        full += Mth.clamp(4 + amount * .6, 5, 18); calmFor = 0; playSound(SoundEvents.SLIME_ATTACK, 1, 1.6f - (float) full * .01f);
        // The bigger he is, the further his spines stand out: whoever strikes by hand feels it.
        if (full > 50 && source.getDirectEntity() instanceof LivingEntity by && by == source.getEntity() && !(by instanceof Boss)) later(1, () -> hit(w, by, .25, .3));
        if (full >= 100) later(1, () -> { if (!stunned() && now() != BURST) { full = 100; begin(BURST); } });
        return amount;
    }
    @Override protected void always(ServerLevel w) {
        if (now() == BURST) return; if (++calmFor > 80 && full > 0) full = Math.max(0, full - .4); int s = (int) (full / 10); if (s != state()) state(s);
        gauge(stunned() ? null : full > 50 ? "Spiky! Nearly full of himself" : "Every blow pumps him up", full / 100, full > 70 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW);
        Nightcap.level(w, this, getTarget(), den);
    }
    @Override protected double floor(ServerLevel w, Vec3 at) { return w.getFluidState(BlockPos.containing(at)).isEmpty() ? super.floor(w, at) : at.y; }
    @Override protected void restart(ServerLevel w) { full = 0; state(0); }
    @Override public void bend(Pose pose, float partial) { if (state() <= 0 || deathTime > 0 || stunned() || now() == BURST) return; float s = 1 + state() * .035f; for (String n : new String[]{"ball", "spikes"}) { int b = pose.bone(n); if (b >= 0) pose.setScale(b, s, s, s); } }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.PUFFER_FISH_BLOW_UP; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PUFFER_FISH_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.PUFFER_FISH_DEATH; }
    @Override public float getVoicePitch() { return .6f; }
}
