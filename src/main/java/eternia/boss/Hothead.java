package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/**
 * A toad with a volcano on its back. What no other beast does: hitting it makes it angrier, and its anger is what makes it
 * soft. Every blow heats it up. Cold, it shrugs off almost half; nearly boiling, it takes almost twice as much. At the
 * boil it blows up. So hit, count, and stop in time: hammering the button is how you lose. PROVISIONAL BALANCE.
 */
public final class Hothead extends Boss {
    static final Move TONGUE = new Move("tongue", 32), HOP = new Move("hop", 34), SPIT = new Move("spit", 32), BLOW = new Move("blow", 60);
    private static final List<Move> MOVES = List.of(TONGUE, HOP, SPIT, BLOW);
    /** Heat a blow adds, ticks without one before it cools, heat it loses a tick then; what a blow does when it is cold and when it boils. */
    static final double PER_BLOW = 11, COOLS = 1.1, COLD = .6, HOT = 1.9; static final int STILL = 24, REACH = 8;
    private double heat; private int hitAt = -100, landed; private Vec3 to = Vec3.ZERO;

    public Hothead(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    double heat() { return heat; }
    @Override public void animateHead(eternia.model.Animator.Layer head, float ticks) { head.play("heat_" + Math.min(5, state()), ticks); }
    @Override protected double pace() { return .2; }
    @Override protected double near() { return 3.4; }
    @Override protected int rest() { return heat > 60 ? 12 : 22; }

    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        double times = COLD + (HOT - COLD) * heat / 100;
        if (source.getEntity() instanceof LivingEntity && tickCount - hitAt >= 8 && now() != BLOW && !stunned()) {
            hitAt = tickCount; heat = Math.min(100, heat + PER_BLOW); w.sendParticles(ParticleTypes.LAVA, getX(), getY() + 2.6, getZ(), (int) (heat / 12), .4, .1, .4, 0);
            if (heat >= 100) { calm(); begin(BLOW); }
        }
        return (float) (amount * times);
    }
    @Override protected void always(ServerLevel w) {
        if (now() != BLOW && tickCount - hitAt > STILL) heat = Math.max(0, heat - (isInWaterOrRain() ? 2 * COOLS : COOLS));
        state((int) Math.ceil(heat / 20));
        if (heat > 40 && tickCount % 4 == 0) w.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 2.7, getZ(), 0, 0, .1, 0, 1);
        boolean high = heat >= 78; if (high && now() != BLOW && tickCount % 8 == 0) playSound(SoundEvents.LAVA_EXTINGUISH, .8f, .6f + (float) heat / 100);
        gauge(getTarget() == null || stunned() ? null : now() == BLOW ? "It blows! Get away!" : high ? "About to boil! Stop hitting!" : heat > 40 ? "Hot: it takes more damage" : "Its temper: every hit heats it up", heat / 100, high ? BossEvent.BossBarColor.RED : heat > 40 ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.BLUE);
    }
    /** Whoever slips through the blast finds it empty. */
    @Override protected void answered(net.minecraft.server.level.ServerPlayer p, String how) { if (now() == BLOW && (how.equals("dodge") || how.equals("parry"))) later(1, () -> stun(60)); }
    @Override protected void restart(ServerLevel w) { heat = 0; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100);
        if (up > 3 || dist > 12) return roll < 50 && dist < 14 && up < 4 ? HOP : SPIT;
        if (dist > 5) return roll < 45 ? TONGUE : roll < 75 ? HOP : SPIT;
        return roll < 60 ? HOP : roll < 80 ? TONGUE : SPIT;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != HOP) halt();
        if (m == TONGUE) {
            if (k < 7 && t != null) face(t.position(), 14);
            if (k == 7) { line(w, position().add(0, .6, 0), look(), 11, 9); playSound(SoundEvents.FROG_AMBIENT, 2, .5f); }
            if (k == 16) { playSound(SoundEvents.FROG_TONGUE, 3, .5f); for (LivingEntity e : along(w, position(), look(), 11, .9)) if (hit(w, e, .9, 0)) { Vec3 pull = position().subtract(e.position()).multiply(1, 0, 1); shove(e, pull.normalize().scale(Math.min(1.5, pull.length() * .2)).add(0, .3, 0)); } }
        } else if (m == HOP) {
            if (k < 9) { halt(); if (t != null) { face(t.position(), 16); } }
            if (k == 9) { to = t == null ? position() : t.position(); Vec3 d = to.subtract(position()).multiply(1, 0, 1); if (d.length() > 11) to = position().add(d.normalize().scale(11)); to = new Vec3(to.x, floor(w, to), to.z); landed = 0; mark(w, to, 3.4, 15); playSound(SoundEvents.FROG_LONG_JUMP, 3, .5f); setDeltaMovement(0, .62, 0); }
            if (k > 9 && landed == 0) {
                Vec3 d = to.subtract(position()).multiply(1, 0, 1); int left = Math.max(1, 24 - k); setDeltaMovement(d.x / left, getDeltaMovement().y, d.z / left);
                if (k > 14 && onGround() || k >= 26) { landed = k; halt(); strike(w, position(), 3.6, 1.2, .8); ring(position(), .42, 9, .7, ParticleTypes.FLAME); dust(w, position(), 110, 2); playSound(SoundEvents.GENERIC_EXPLODE.value(), .9f, .9f); shake(w, 2, 0xffc890); }
            }
            if (landed > 0) halt();
        } else if (m == SPIT) {
            if (t != null) face(t.position(), 9);
            if (k == 12) { playSound(SoundEvents.FIRECHARGE_USE, 2, .5f); w.sendParticles(ParticleTypes.LAVA, getX(), getY() + 2.8, getZ(), 24, .3, .1, .3, 0); if (t != null) for (int i = 0; i < 5; i++) { Vec3 at = t.position().add(i == 0 ? Vec3.ZERO : scatter(4.5)); at = new Vec3(at.x, floor(w, at), at.z); lob(w, at, 1.7, 20 + i * 4, .8, ParticleTypes.FLAME, q -> { SpellFx.spawn(w, q.add(0, .1, 0), SpellFx.MOLTEN, 0xff8a1c, 1.7f, 50, null, 0, Vfx.Theme.FIRE); for (int n = 10; n <= 40; n += 10) later(n, () -> { for (LivingEntity e : foes(w, 30)) if (e.onGround() && e.position().distanceToSqr(q) < 1.8 * 1.8 && harm(w, e, .3, Element.FIRE)) e.igniteForSeconds(1); }); }); } }
        } else if (m == BLOW) {
            if (k == 1) { mark(w, position(), REACH, 30); playSound(SoundEvents.WARDEN_SONIC_CHARGE, 2, .7f); }
            if (k < 30 && k % 3 == 0) w.sendParticles(ParticleTypes.LAVA, getX(), getY() + 2.7, getZ(), k / 2, .4, .1, .4, 0);
            if (k == 31) {
                for (LivingEntity e : foes(w, REACH)) if (e.position().subtract(position()).horizontalDistance() < REACH && crush(w, e, 2.4, 1.6)) e.igniteForSeconds(3);
                SpellFx.spawn(w, position(), SpellFx.PILLAR, 0xff8a1c, 2.4f, 16, null, 9, Vfx.Theme.FIRE); SpellFx.spawn(w, position().add(0, .2, 0), SpellFx.RING, 0xffb040, REACH, 14, null, 0, Vfx.Theme.FIRE); w.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 2, getZ(), 2, 1, .5, 1, 0); w.sendParticles(ParticleTypes.LAVA, getX(), getY() + 3, getZ(), 80, 3, 1, 3, 0);
                playSound(SoundEvents.GENERIC_EXPLODE.value(), 3, .6f); shake(w, 3, 0xffb060); heat = 0; heal(getMaxHealth() * .05f);
            }
        }
    }
    @Override public boolean isOnFire() { return false; }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() { return SoundEvents.FROG_AMBIENT; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.FROG_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.FROG_DEATH; }
    @Override public float getVoicePitch() { return .45f; }
}
