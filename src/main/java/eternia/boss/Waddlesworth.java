package eternia.boss;

import java.util.ArrayList;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Waddlesworth, an emperor penguin. What no other beast does: he lets others do the fighting. His guards slide at you on
 * their bellies, and whoever strikes one at the right moment sends it straight back, best of all into the emperor.
 */
final class Waddlesworth extends Boss implements Minion.Chief {
    private static final Move SLAM = new Move("slam", 26), DECREE = new Move("decree", 32), FLOP = new Move("flop", 18), SLIDE = new Move("slide", 30), RISE = new Move("rise", 16);
    private static final List<Move> MOVES = List.of(SLAM, DECREE, FLOP, SLIDE, RISE);
    /** How many guards he has at most, how many it takes to bowl him over, what one of them does to him, and what his down stops. */
    static final int GUARDS = 3, BOWL = 2; static final float BUMP = 14, DOWN = .6f;
    private static final int WAIT = 0, AIM = 1, GO = 2, BACK = 3;
    private int since; private Vec3 heading = Vec3.ZERO; private final Set<UUID> run = new HashSet<>();

    Waddlesworth(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .13; }
    @Override protected double near() { return 3.3; }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++;
        if (Minion.of(w, this).size() < GUARDS && since % 3 == 1) return DECREE;
        if (dist < 4.6) return since % 4 == 0 ? FLOP : SLAM;
        return dist < 20 ? FLOP : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m == SLAM) {
            halt(); if (k < 9 && t != null) face(t.position(), 10);
            if (k == 2) { mark(w, ahead(2.6), 2.8, 11); playSound(SoundEvents.PARROT_IMITATE_RAVAGER, 1.5f, .6f); }
            if (k == 13) { strike(w, ahead(2.6), 2.8, 1.35, .9); dust(w, ahead(2.6), 50, 1.3); playSound(SoundEvents.MACE_SMASH_GROUND, 1.6f, .8f); shake(w, 1, 0xfff0c0); }
        } else if (m == DECREE) {
            halt(); if (k == 6) playSound(SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(1).value(), 2, 1.5f);
            if (k == 16) for (int i = Minion.of(w, this).size(), n = 0; i < GUARDS && n < 2; i++, n++) {
                double a = random.nextDouble() * Math.PI * 2; Vec3 q = position().add(Math.cos(a) * 3.5, 0, Math.sin(a) * 3.5); q = new Vec3(q.x, floor(w, q), q.z);
                Minion g = Minion.put(w, SeaBosses.PENGUARD.get(), this, q, 1200); if (g != null) { g.ticks = 20 + n * 14; w.sendParticles(ParticleTypes.POOF, q.x, q.y + .5, q.z, 20, .4, .5, .4, .03); }
            }
        } else if (m == FLOP) {
            halt(); if (k < 12 && t != null) face(t.position(), 12);
            if (k == 8) { heading = look(); line(w, position(), heading, 18, 10); playSound(SoundEvents.PARROT_IMITATE_RAVAGER, 1.6f, .8f); }
            if (k == 14) { dust(w, position(), 50, 1.2); playSound(SoundEvents.SLIME_SQUISH, 2, .5f); }
        } else if (m == SLIDE) {
            if (cliff(w, ahead(2.4))) { halt(); begin(RISE); return; }
            rush(heading, .62); dust(w, position(), 8, .9); ram(w, run, 1.3, 1.3); if (k % 5 == 0) playSound(SoundEvents.SNOW_STEP, 2, .5f);
            if (horizontalCollision && k > 2) { playSound(SoundEvents.GOAT_RAM_IMPACT, 2, .6f); stun(60); }
        } else halt();
    }
    @Override protected void ended(ServerLevel w, Move m) { if (m == FLOP) { run.clear(); begin(SLIDE); } else if (m == SLIDE) begin(RISE); }

    @Override public void command(ServerLevel w, Minion g) {
        LivingEntity t = getTarget();
        if (g.job == WAIT) {
            g.pose(0); if (t == null || g.ticks > 0) { if (t != null) g.look(t.position().subtract(g.position())); return; }
            Vec3 to = t.position().subtract(g.position()).multiply(1, 0, 1); double d = to.length(); g.heading = d < .1 ? look() : to.normalize();
            if (d > 16) { g.pose(1); g.run(.3); return; }
            g.job = AIM; g.ticks = 16; g.look(g.heading); line(w, g.position(), g.heading, 14, 16); w.playSound(null, g.blockPosition(), SoundEvents.PARROT_AMBIENT, getSoundSource(), 1.2f, .7f);
        } else if (g.job == AIM) { g.pose(0); if (g.ticks <= 0) { g.job = GO; g.ticks = 22; g.hit.clear(); } }
        else if (g.job == GO) {
            g.pose(2); g.run(.7); dust(w, g.position(), 3, .3);
            for (LivingEntity e : foes(w, 40)) if (g.getBoundingBox().inflate(.3, .2, .3).intersects(e.getBoundingBox()) && g.hit.add(e.getUUID())) hit(w, e, .8, .5);
            if (g.ticks <= 0 || g.horizontalCollision) { g.job = WAIT; g.ticks = 34 + random.nextInt(30); }
        } else {
            g.pose(2); g.run(1); w.sendParticles(ParticleTypes.CRIT, g.getX(), g.getY() + .4, g.getZ(), 4, .2, .2, .2, .05);
            if (g.getBoundingBox().inflate(.5).intersects(getBoundingBox())) { bowled(w, g); return; }
            if (g.ticks <= 0 || g.horizontalCollision) { w.sendParticles(ParticleTypes.POOF, g.getX(), g.getY() + .5, g.getZ(), 16, .3, .4, .3, .03); g.discard(); }
        }
    }
    @Override public void struck(ServerLevel w, Minion g, LivingEntity by, float amount) {
        // Away from whoever struck it; a little help, if he was nearly in line.
        Vec3 look = by.getLookAngle().multiply(1, 0, 1), to = position().subtract(g.position()).multiply(1, 0, 1); look = look.lengthSqr() < .01 ? to.normalize() : look.normalize();
        if (to.length() < 20 && to.normalize().dot(look) > .8) look = to.normalize();
        g.heading = look; g.job = BACK; g.ticks = 26; w.playSound(null, g.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, getSoundSource(), 1.5f, 1.2f); w.playSound(null, g.blockPosition(), SoundEvents.PARROT_HURT, getSoundSource(), 1.2f, .7f);
    }
    private void bowled(ServerLevel w, Minion g) {
        g.discard(); playSound(SoundEvents.ANVIL_LAND, 1.2f, 1.5f); w.sendParticles(ParticleTypes.POOF, g.getX(), g.getY() + .5, g.getZ(), 24, .4, .4, .4, .08);
        damageCooldownTime = 0; LivingEntity t = getTarget(); bumped = true; try { hurtServer(w, t == null ? damageSources().magic() : damageSources().indirectMagic(t, t), BUMP); } finally { bumped = false; }
        state(state() + 1); if (state() >= BOWL && isAlive()) { state(0); stun(90); }
    }
    private boolean bumped;
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { return bumped || stunned() ? amount : amount * DOWN; }
    @Override protected void always(ServerLevel w) { gauge(stunned() ? null : "Strike his guards so they slide into him", 1 - (double) state() / BOWL, BossEvent.BossBarColor.YELLOW); }
    @Override protected void restart(ServerLevel w) { state(0); Minion.of(w, this).forEach(Minion::discard); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.PARROT_IMITATE_ILLUSIONER; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PARROT_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.PARROT_DEATH; }
    @Override public float getVoicePitch() { return .5f; }
}
