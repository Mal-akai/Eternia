package eternia.boss;

import eternia.power.Element;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The Grump of the Bog. What no other boss does: he has a mood, and it only gets worse. Tests the parry. */
public final class Kermudgeon extends Boss {
    private static final Move TONGUE = new Move("tongue", 34), CHOMP = new Move("chomp", 20), BELCH = new Move("belch", 38), HOP = new Move("hop", 30), CROAK = new Move("croak", 30);
    private static final List<Move> MOVES = List.of(TONGUE, CHOMP, BELCH, HOP, CROAK);
    /** Grumpiness, 0 to 100: for each share of his health lost, for each second. */
    static final double PER_HEALTH = 260, PER_SECOND = 1.2;
    private double mood; private int hops; private Vec3 from = Vec3.ZERO, land = Vec3.ZERO; private LivingEntity caught;

    public Kermudgeon(EntityType<? extends Kermudgeon> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .22; }
    @Override protected boolean safe(ServerLevel w) { return true; }

    @Override protected void always(ServerLevel w) {
        if (getTarget() != null && !stunned() && hops == 0) mood = Math.min(100, mood + PER_SECOND / 20);
        gauge(getTarget() == null ? null : hops > 0 ? "TANTRUM!" : "Grumpiness", mood / 100, mood > 75 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW);
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (mood >= 100) { hops = 6; return CROAK; }
        if (up > 4) return dist < 12 ? TONGUE : HOP;
        if (dist > 11) return HOP;
        int roll = random.nextInt(100);
        if (dist < 4.2) return roll < 30 ? CHOMP : roll < 55 ? BELCH : roll < 80 ? TONGUE : HOP;
        return dist < 9 ? roll < 60 ? TONGUE : HOP : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != HOP) halt();
        if (m == TONGUE) {
            if (k < 10 && t != null) face(t.position(), 12);
            if (k == 2) { caught = null; playSound(SoundEvents.FROG_AMBIENT, 2, .4f); }
            if (k == 10) line(w, position(), look(), 10.5, 8);
            if (k == 16) {
                playSound(SoundEvents.FROG_TONGUE, 2.5f, .5f); LivingEntity best = null;
                for (LivingEntity e : along(w, position(), look(), 10.5, 1)) if (best == null || e.distanceToSqr(this) < best.distanceToSqr(this)) best = e;
                if (best != null && hit(w, best, .6, 0)) { caught = best; LandBosses.yank(best, ahead(1.8)); }
            }
        }
        else if (m == CHOMP) { if (k < 6 && t != null) face(t.position(), 16); if (k == 10) { playSound(SoundEvents.EVOKER_FANGS_ATTACK, 1.6f, .5f); sweep(w, 3.6, 55, 1.2, .5); } }
        else if (m == BELCH) {
            if (k < 14 && t != null) face(t.position(), 8);
            if (k == 14) for (int i = 0; i < 3; i++) mark(w, ahead(2.6 + i * 2.2), 1.2 + i * .5, 8);
            if (k == 20) playSound(SoundEvents.PLAYER_BURP, 3, .3f);
            if (k >= 20 && k < 32) {
                Vec3 o = position().add(0, 1, 0), d = look(); for (int i = 0; i < 10; i++) { Vec3 v = d.add(scatter(.4)).scale(.25 + random.nextDouble() * .3); w.sendParticles(ParticleTypes.ITEM_SLIME, o.x + d.x * 1.6, o.y, o.z + d.z * 1.6, 0, v.x, .05, v.z, 1); Vec3 q = ahead(1.5 + random.nextDouble() * 6).add(scatter(1.4)); w.sendParticles(ParticleTypes.SNEEZE, q.x, q.y + .6, q.z, 1, .3, .3, .3, .01); }
                if (k % 4 == 0) for (LivingEntity e : foes(w, 9)) { Vec3 to = e.position().subtract(position()); double l = to.horizontalDistance(); if (l < 8 && Math.abs(to.y) < 3 && (l < 1.6 || to.multiply(1, 0, 1).normalize().dot(d) > .8) && harm(w, e, .45, Element.NONE)) e.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.POISON, 50, 0), this); }
            }
        }
        else if (m == HOP) {
            if (k < 8 && t != null) face(t.position(), 20);
            if (k == 6) {
                from = position(); land = t == null ? from : t.position(); Vec3 d = land.subtract(from); if (d.horizontalDistance() > 13) land = from.add(d.normalize().scale(13));
                land = new Vec3(land.x, floor(w, land.add(0, 1, 0)), land.z); if (!w.noCollision(this, getBoundingBox().move(land.subtract(position())).deflate(.3, 0, .3).move(0, .7, 0))) land = from;
                mark(w, land, 3, 14);
            }
            if (k == 10) playSound(SoundEvents.FROG_LONG_JUMP, 2.5f, .5f);
            if (k > 10 && k <= 20) { double u = (k - 10) / 10.0; Vec3 q = from.lerp(land, u).add(0, Math.sin(u * Math.PI) * 4, 0); setDeltaMovement(Vec3.ZERO); setPos(q.x, q.y, q.z); resetFallDistance(); needsSync = true; }
            if (k == 20) { playSound(SoundEvents.MACE_SMASH_GROUND, 1.6f, .6f); dust(w, position(), 80, 1.8); shake(w, 1, 0xb3ff80); strike(w, position(), 3, 1.2, .8); ring(position(), .5, 9, .6, ParticleTypes.SPLASH); }
            if (k > 20) halt();
        }
        else if (m == CROAK) { if (k == 6 || k == 18) { playSound(SoundEvents.FROG_AMBIENT, 4, .3f); shake(w, 1, 0xff7ab0); w.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), getY() + 2.6, getZ(), 8, 1, .4, 1, 0); } }
    }
    @Override protected void ended(ServerLevel w, Move m) {
        if (m == TONGUE && caught != null && caught.isAlive() && distanceTo(caught) < 5) { begin(CHOMP); return; }
        if ((m == CROAK || m == HOP) && hops > 0) { if (--hops == 0) { mood = 0; wait = 50; } else begin(HOP, 26); }
    }
    /** A knot in the tongue: that shuts him up. */
    @Override protected void answered(ServerPlayer p, String how) { if (now() == TONGUE && how.equals("parry")) later(1, () -> { playSound(SoundEvents.FROG_HURT, 2.5f, .4f); mood = 0; hops = 0; stun(100); }); }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { if (!stunned() && hops == 0) mood = Math.min(100, mood + amount / getMaxHealth() * PER_HEALTH); return amount; }
    @Override protected void restart(ServerLevel w) { mood = 0; hops = 0; }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() { return SoundEvents.FROG_AMBIENT; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.FROG_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.FROG_DEATH; }
    @Override public float getVoicePitch() { return .4f; }
}
