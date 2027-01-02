package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
import eternia.power.Vfx;

/**
 * A dwarf king made of star: small, dense and very bright. What no other beast does: he turns gravity off. Everybody rises and
 * goes round him like a moon, and has until it comes back to break his hold on them. PROVISIONAL BALANCE.
 */
public final class WhiteDwarf extends Islander {
    static final Move HAMMER = new Move("hammer", 30), SWING = new Move("swing", 30), COMETS = new Move("comets", 44), PULL = new Move("pull", 48), WEIGHTLESS = new Move("weightless", 152);
    private static final List<Move> MOVES = List.of(HAMMER, SWING, COMETS, PULL, WEIGHTLESS);
    /** Ticks when they start to rise and when they fall, and the blows that break his hold (three more for each friend). */
    static final int RISE = 14, FALL = 138, HOLD = 6;
    private int next, blows; private double ground; private Vec3 heading = Vec3.ZERO; private final Map<UUID, Double> orbit = new HashMap<>();

    public WhiteDwarf(EntityType<? extends Boss> type, Level level) { super(type, level); soft = 1.8; }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .25; }
    @Override protected int rest() { return share() < .5 ? 8 : 13; }
    @Override protected void begun(ServerLevel w, LivingEntity by) { next = tickCount + 120; }
    @Override protected void restart(ServerLevel w) { orbit.clear(); setNoGravity(false); }
    private int needs(ServerLevel w) { return HOLD + 3 * Math.max(0, fighters(w).size() - 1); }

    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (now() != WEIGHTLESS || ticksIn() < RISE || ticksIn() >= FALL || source.getEntity() == null || damageCooldownTime > 10) return amount; blows++; w.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.4, getZ(), 12, .8, .8, .8, .15); playSound(SoundEvents.AMETHYST_BLOCK_HIT, 3, .5f + blows * .12f);
        if (blows == needs(w)) later(1, () -> { for (LivingEntity e : foes(w, 30)) if (orbit.containsKey(e.getUUID())) e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false)); orbit.clear(); setNoGravity(false); next = tickCount + 460; playSound(SoundEvents.TOTEM_USE, 2, .6f); stun(130); });
        return amount;
    }
    @Override protected void always(ServerLevel w) {
        comeBack(w); boolean up = now() == WEIGHTLESS; if (!up && isNoGravity()) { setNoGravity(false); orbit.clear(); } int n = needs(w);
        gauge(getTarget() == null || stunned() ? null : up && ticksIn() < FALL ? "No gravity! Hit him " + Math.max(0, n - blows) + " more times" : "He is small, and very heavy", up ? Math.max(0, 1 - ticksIn() / (double) FALL) : 1, up ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.WHITE);
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); if (tickCount > next && dist < 14) { next = tickCount + 152 + (share() < .5 ? 200 : 300); return WEIGHTLESS; }
        if (up > 4 || dist > 10) return dist < 24 ? roll < 60 ? COMETS : PULL : null;
        if (dist > 5) return roll < 40 ? COMETS : roll < 70 ? PULL : null;
        return roll < 42 ? HAMMER : roll < 74 ? SWING : roll < 88 ? PULL : COMETS;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != WEIGHTLESS) halt();
        if (m == HAMMER) {
            if (k < 9 && t != null) face(t.position(), 16); if (k == 3) { heading = position().add(look().scale(3.2)); } if (k == 9) { heading = position().add(look().scale(3.2)); mark(w, new Vec3(heading.x, floor(w, heading), heading.z), 2.8, 6); }
            if (k == 15) { strike(w, heading, 2.8, 1.8, .8); ring(heading, .44, 11, 1, ParticleTypes.END_ROD); dust(w, heading, 120, 1.6); playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 3, .6f); shake(w, 3, 0xe0f0ff); }
        } else if (m == SWING) {
            if (k == 2) mark(w, position(), 5.2, 12); if (k == 14) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .4f); for (LivingEntity e : foes(w, 7)) if (e.position().subtract(position()).horizontalDistance() < 5.2 && Math.abs(e.getY() - getY()) < 3.5) hit(w, e, 1.5, 1.5); w.sendParticles(ParticleTypes.SWEEP_ATTACK, getX(), getY() + 1.6, getZ(), 12, 2.4, .2, 2.4, 0); }
        } else if (m == COMETS) {
            if (t != null) face(t.position(), 8);
            if (k >= 8 && k <= 32 && k % 3 == 2 && t != null) { Vec3 at = k % 2 == 0 ? t.position().add(t.getDeltaMovement().multiply(8, 0, 8)) : position().add(scatter(10)); double y = Place.search(w, at, 4, 8); if (!Double.isNaN(y)) { Vec3 q = new Vec3(at.x, y, at.z); lob(w, q, 2, 17, 1.05, ParticleTypes.END_ROD, null); } if (k % 2 == 0) playSound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 2, .6f); }
        } else if (m == PULL) {                                       // everything falls toward him, and then the hammer does too
            if (k == 2) { mark(w, position(), 4.6, 31); playSound(SoundEvents.PORTAL_TRIGGER, 1, 1.4f); }
            if (k >= 6 && k <= 30) for (LivingEntity e : foes(w, 18)) { Vec3 d = position().subtract(e.position()).multiply(1, 0, 1); double far = d.length(); if (far < 16 && far > 1.8 && solid(w, e.position())) shove(e, d.normalize().scale(e.onGround() ? .115 : .05)); if (k % 3 == 0) { Vec3 q = e.position(); w.sendParticles(ParticleTypes.REVERSE_PORTAL, q.x, q.y + .4, q.z, 4, .3, .3, .3, .02); } }
            if (k == 33) { for (LivingEntity e : foes(w, 8)) if (e.position().subtract(position()).horizontalDistance() < 4.6 && Math.abs(e.getY() - getY()) < 3) crush(w, e, 1.7, 1.4); dust(w, position(), 200, 2.6); playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 3, .4f); shake(w, 3, 0xc090ff); }
        } else if (m == WEIGHTLESS) weightless(w, k);
    }
    private void weightless(ServerLevel w, int k) {
        if (k == 1) { blows = 0; orbit.clear(); ground = getY(); setNoGravity(true); playSound(SoundEvents.BEACON_DEACTIVATE, 3, .5f); mark(w, position(), 14, RISE); for (LivingEntity e : foes(w, 30)) if (e instanceof ServerPlayer p) DeepGear.tell(p, "**Gravity is off.** Hit him until he lets go!"); }
        double high = ground + 4.5 * Math.min(1, k / 34.); setDeltaMovement(0, k < FALL ? (high - getY()) * .3 : -1.1, 0);
        if (k == RISE) for (LivingEntity e : foes(w, 20)) if (e.distanceTo(this) < 15) { Vec3 d = e.position().subtract(position()); orbit.put(e.getUUID(), Math.atan2(d.z, d.x)); e.stopRiding(); }
        if (k > RISE && k < FALL) for (LivingEntity e : foes(w, 30)) {
            Double from = orbit.get(e.getUUID()); if (from == null) continue; double g = from + (k - RISE) * .045; Vec3 to = position().add(Math.cos(g) * 3.3, 1.1 + .4 * Math.sin(k * .1), Math.sin(g) * 3.3), d = to.subtract(e.position()).scale(.22); double fast = d.length();
            e.setDeltaMovement(fast > .8 ? d.scale(.8 / fast) : d); shove(e, Vec3.ZERO); e.resetFallDistance(); if (k % 3 == 0) w.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY() - .1, e.getZ(), 1, .1, 0, .1, 0);
        }
        // His flares come every now and then, with a bell before them: that is what a guard is for.
        int every = share() < .5 ? 26 : 34, in = (k - 44) % every; if (k >= 44 && k < FALL - 6) { if (in == 0) { playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 3, 1.6f); SpellFx.spawn(w, position().add(0, 2.4, 0), SpellFx.FLASH, 0xe0f0ff, 2, 12, null, 0, Vfx.Theme.LIGHT); } if (in == 13) { playSound(SoundEvents.BLAZE_SHOOT, 2, 1.4f); w.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2, getZ(), 50, .6, .8, .6, .3); for (LivingEntity e : foes(w, 8)) if (orbit.containsKey(e.getUUID())) hit(w, e, .8, 0); } }
        if (k == FALL) { playSound(SoundEvents.BEACON_ACTIVATE, 3, .6f); for (LivingEntity e : foes(w, 30)) if (orbit.containsKey(e.getUUID())) { e.setDeltaMovement(0, -1.6, 0); shove(e, Vec3.ZERO); } }
        if (k == FALL + 5) { setNoGravity(false); for (LivingEntity e : foes(w, 30)) if (orbit.remove(e.getUUID()) != null) { e.damageCooldownTime = 0; harm(w, e, 2.1, Element.SPACE); e.resetFallDistance(); } ring(position(), .44, 12, .9, ParticleTypes.END_ROD); dust(w, position(), 200, 3); playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 3, .4f); shake(w, 3, 0xe0f0ff); }
    }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.VINDICATOR_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.AMETHYST_BLOCK_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.BEACON_DEACTIVATE; }
    @Override public float getVoicePitch() { return .5f; }
}
