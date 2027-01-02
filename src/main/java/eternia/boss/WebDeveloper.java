package eternia.boss;

import eternia.vfx.SpellFx;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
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
import eternia.power.Vfx;

/**
 * A spider so old that her eyes have closed for good. What no other beast does: she only knows where you are by your steps.
 * Sneak, and she strikes where she felt you last. Three blows out of nowhere bring her down. PROVISIONAL BALANCE.
 */
public final class WebDeveloper extends Boss {
    static final Move STAB = new Move("stab", 24), SPIT = new Move("spit", 30), LEAP = new Move("leap", 36), THREADS = new Move("threads", 40), LISTEN = new Move("listen", 64);
    private static final List<Move> MOVES = List.of(STAB, SPIT, LEAP, THREADS, LISTEN);
    /** Ticks without a step until she has lost everybody, how much more a blow out of nowhere does, how many of them stun her, and how much of any other blow gets through. */
    static final int LOST = 24, SURPRISES = 3; static final double SURPRISE = 2.2, SHELL = .65;
    private int quiet, hits; private Vec3 last, heading = Vec3.ZERO;

    public WebDeveloper(EntityType<? extends Boss> type, Level level) { super(type, level); soft = 1.7; }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return lost() ? .06 : .27; }
    @Override protected int rest() { return 13; }
    @Override protected void restart(ServerLevel w) { quiet = hits = 0; last = null; }
    boolean lost() { return quiet > LOST; }
    Vec3 last() { return last == null ? position() : last; }
    private static boolean silent(LivingEntity e) { return e.isCrouching(); }

    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        LivingEntity by = source.getEntity() instanceof LivingEntity e ? e : null; if (stunned() || by == null) return amount;
        if (!lost()) return (float) (amount * SHELL);
        quiet = 0; last = by.position(); hits++; playSound(SoundEvents.SPIDER_HURT, 3, .4f); w.sendParticles(ParticleTypes.CRIT, getX(), getY() + 2, getZ(), 40, 1, .6, 1, .4);
        later(1, () -> { if (hits >= SURPRISES) { hits = 0; stun(120); } else begin(STAB); }); return (float) (amount * SURPRISE);
    }
    @Override protected void always(ServerLevel w) {
        if (getTarget() == null) return; LivingEntity loud = null;
        for (LivingEntity e : foes(w, 30)) if (!silent(e) && (loud == null || e.distanceToSqr(this) < loud.distanceToSqr(this))) loud = e;
        if (loud == null) quiet++; else { quiet = 0; last = loud.position(); if (tickCount % 8 == 0) w.sendParticles(ParticleTypes.WAX_OFF, last.x, last.y + .1, last.z, 5, .3, .02, .3, 0); }
        gauge(stunned() ? null : lost() ? "She has lost you! Sneak up and hit her (" + hits + " of " + SURPRISES + ")" : quiet > 0 ? "Keep sneaking..." : "She feels your steps. Sneak!", lost() ? 1 : quiet / (double) LOST, lost() ? BossEvent.BossBarColor.GREEN : BossEvent.BossBarColor.PINK);
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); double far = last().distanceTo(position());
        if (lost()) return roll < 40 ? LISTEN : roll < 62 ? STAB : roll < 82 ? SPIT : THREADS;
        if (far > 14) return far < 24 ? LEAP : null;
        if (far > 5.5) return roll < 45 ? LEAP : roll < 75 ? SPIT : THREADS;
        return roll < 55 ? STAB : roll < 80 ? THREADS : SPIT;
    }
    private Vec3 floored(ServerLevel w, Vec3 q) { return new Vec3(q.x, floor(w, q), q.z); }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != LEAP) halt();
        if (m == STAB) {
            if (k == 2) { heading = floored(w, last()); mark(w, heading, 2.3, 10); } if (k < 9) face(heading, 18);
            if (k == 13) { strike(w, heading, 2.3, 1.5, .5); dust(w, heading, 60, 1); w.sendParticles(ParticleTypes.CRIT, heading.x, heading.y + .5, heading.z, 24, .6, .4, .6, .3); playSound(SoundEvents.TRIDENT_HIT, 3, .6f); }
        } else if (m == SPIT) {
            if (k < 12) face(last(), 14);
            if (k == 13) { playSound(SoundEvents.SPIDER_AMBIENT, 2, .5f); for (int i = 0; i < 5; i++) { Vec3 at = floored(w, last().add(i == 0 ? Vec3.ZERO : scatter(4))); lob(w, at, 2, 14 + i * 4, .9, ParticleTypes.ITEM_SNOWBALL, q -> { for (LivingEntity e : foes(w, 30)) if (e.distanceToSqr(q) < 5) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2, false, false)); w.sendParticles(ParticleTypes.ITEM_COBWEB, q.x, q.y + .3, q.z, 30, .8, .2, .8, .05); }); } }
        } else if (m == LEAP) {
            if (k < 12) { halt(); face(last(), 16); }
            if (k == 8) { heading = floored(w, last()); mark(w, heading, 3.6, 18); }
            if (k >= 12 && k < 26) { Vec3 d = heading.subtract(position()).multiply(1, 0, 1); setDeltaMovement(d.length() > .6 && !cliff(w, position().add(d.normalize().scale(1.5))) ? d.scale(1. / Math.max(2, 27 - k)).add(0, k < 14 ? .5 : getDeltaMovement().y, 0) : new Vec3(0, getDeltaMovement().y, 0)); }
            if (k == 26) { halt(); strike(w, position(), 3.6, 1.6, .9); ring(position(), .42, 9, .8, ParticleTypes.CLOUD); dust(w, position(), 120, 2); playSound(SoundEvents.GENERIC_EXPLODE.value(), 1, .8f); shake(w, 2, 0xe8d0f0); }
        } else if (m == THREADS) {                                    // eight threads, pulled tight: stand between them
            if (k == 4) { heading = Vec3.directionFromRotation(0, random.nextInt(45)); for (int i = 0; i < 8; i++) line(w, position(), heading.yRot((float) (i * Math.PI / 4)), 14, 17); playSound(SoundEvents.COBWEB_PLACE, 3, .6f); }
            if (k == 21) { playSound(SoundEvents.CROSSBOW_SHOOT, 3, .5f); for (int i = 0; i < 8; i++) { Vec3 d = heading.yRot((float) (i * Math.PI / 4)); for (double r = 1.5; r < 14; r += .5) { Vec3 q = position().add(d.scale(r)); w.sendParticles(ParticleTypes.ITEM_COBWEB, q.x, q.y + .5, q.z, 1, .03, .2, .03, 0); } for (LivingEntity e : along(w, position(), d, 14, .5)) if (e.damageCooldownTime <= 10 && hit(w, e, 1.2, .2)) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 2, false, false)); } }
        } else if (m == LISTEN) {                                     // whoever makes a step now is found
            if (k % 16 == 4) SpellFx.spawn(w, position().add(0, .2, 0), SpellFx.RING, 0xff90c0, 16, 16, null, 0, Vfx.Theme.PHYSICAL);
            if (k % 8 == 0) playSound(SoundEvents.NOTE_BLOCK_HAT.value(), 2, .6f);
            if (k > 10 && quiet == 0) begin(random.nextBoolean() ? LEAP : STAB);
        }
    }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SPIDER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SPIDER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
    @Override public float getVoicePitch() { return .45f; }
}
