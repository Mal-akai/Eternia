package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/**
 * A cave bat with a headache. What no other beast does: it hangs itself up under the ceiling, out of reach, and has to be
 * knocked down with something thrown. Whoever brought nothing strikes one of its bottles, which flies the way they look.
 * PROVISIONAL BALANCE.
 */
public final class Hangover extends Boss {
    static final Move DIVE = new Move("dive", 36), SCREECH = new Move("screech", 40), BOTTLE = new Move("bottle", 26), SWAT = new Move("swat", 24), HANG = new Move("hang", 400);
    private static final List<Move> MOVES = List.of(DIVE, SCREECH, BOTTLE, SWAT, HANG);
    /** How high it hangs at most, and how much of its health it sleeps back in a second. */
    static final double HIGH = 7; static final float NAP = .008f;
    private int next; private double roof; private Vec3 heading = Vec3.ZERO; private final Set<UUID> hitBy = new HashSet<>();

    public Hangover(EntityType<? extends Boss> type, Level level) { super(type, level); soft = 1.6; }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .27; }
    @Override protected int rest() { return 14; }
    @Override protected void begun(ServerLevel w, LivingEntity by) { next = tickCount + 160; }
    @Override protected void restart(ServerLevel w) { down(); next = 0; }
    private void down() { setNoGravity(false); setDeltaMovement(Vec3.ZERO); }

    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (now() == HANG && source.getDirectEntity() != null && source.getDirectEntity() != source.getEntity()) { later(1, () -> knock(w)); return amount; }
        return amount;
    }
    /** Something hit it while it hung there. */
    void knock(ServerLevel w) {
        if (now() != HANG) return; down(); stun(110); next = tickCount + 320; playSound(SoundEvents.GLASS_BREAK, 2, .7f); playSound(SoundEvents.BAT_HURT, 3, .4f); w.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1.5, getZ(), 40, .8, .8, .8, .3);
        for (Prop p : props(w)) p.discard();
    }
    /** A bottle flies the way whoever struck it looks. */
    @Override protected void smashed(ServerLevel w, Prop prop, LivingEntity by) {
        Vec3 from = by.getEyePosition(), dir = by.getLookAngle(); var body = getBoundingBox().inflate(1.1); var at = body.clip(from, from.add(dir.scale(30))); boolean hits = now() == HANG && (body.contains(from) || at.isPresent()); double far = hits ? at.orElse(from).distanceTo(from) : 16;
        for (double d = 1; d < far; d += .7) { Vec3 q = from.add(dir.scale(d)); w.sendParticles(ParticleTypes.ITEM_SLIME, q.x, q.y, q.z, 1, .05, .05, .05, 0); }
        w.playSound(null, by.blockPosition(), SoundEvents.SPLASH_POTION_THROW, getSoundSource(), 2, .8f); if (hits) later(4, () -> knock(w)); else if (now() == HANG) later(50, () -> bottles(w, 1));
    }
    private void bottles(ServerLevel w, int n) {
        for (int i = 0; i < n; i++) for (int tries = 0; tries < 12; tries++) {
            double a = random.nextDouble() * Math.PI * 2, r = 2.5 + random.nextDouble() * 4; Vec3 q = new Vec3(getX() + Math.cos(a) * r, roof, getZ() + Math.sin(a) * r); q = new Vec3(q.x, floor(w, q), q.z);
            if (Math.abs(q.y - roof) > 3 || !w.noCollision(new AABB(q, q).inflate(.3, 0, .3).expandTowards(0, 1.2, 0).move(0, .1, 0))) continue;
            prop(w, DeepBosses.STALE_BOTTLE, q); w.playSound(null, net.minecraft.core.BlockPos.containing(q), SoundEvents.BOTTLE_EMPTY, getSoundSource(), 1.5f, .7f); break;
        }
    }
    @Override protected void always(ServerLevel w) {
        if (now() != HANG && isNoGravity()) down();
        gauge(getTarget() == null || stunned() || now() != HANG ? null : "It sleeps it off. Throw something at it, or hit a bottle at it!", 1 - ticksIn() / (double) HANG.ticks(), BossEvent.BossBarColor.GREEN);
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100);
        if (tickCount > next) return HANG;
        if (up > 3 || dist > 12) return dist < 20 ? BOTTLE : null;
        if (dist > 4.5) return roll < 50 ? DIVE : roll < 80 ? BOTTLE : SCREECH;
        return roll < 45 ? SWAT : roll < 70 ? SCREECH : DIVE;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != DIVE && m != HANG) halt();
        if (m == DIVE) {
            if (k == 1) hitBy.clear();
            if (k < 13 && t != null) face(t.position(), 14);
            if (k == 13) { heading = look(); line(w, position(), heading, 11, 5); playSound(SoundEvents.PHANTOM_SWOOP, 2, .6f); }
            if (k < 18 || k > 29 || cliff(w, position().add(heading.scale(2)))) halt(); else { rush(heading, 1.05); ram(w, hitBy, 1.4, .9); if (k % 2 == 0) dust(w, position(), 14, 1); }
        } else if (m == SCREECH) {
            if (k == 2) mark(w, position(), 6.5, 15);
            if (k >= 17 && k <= 31 && k % 7 == 3) { playSound(SoundEvents.BAT_DEATH, 3, .35f); SpellFx.spawn(w, position().add(0, 2.6, 0), SpellFx.RING, 0xffb0c8, 6.5f, 9, null, 0, Vfx.Theme.SOUND); for (LivingEntity e : foes(w, 7)) if (e.position().subtract(position()).horizontalDistance() < 6.5 && harm(w, e, .6, Element.SOUND)) { e.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 120, 0, false, false)); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1, false, false)); } }
        } else if (m == BOTTLE) {
            if (t != null && k < 13) face(t.position(), 14);
            if (k == 13 && t != null) { playSound(SoundEvents.SPLASH_POTION_THROW, 2, .6f); for (int i = 0; i < 4; i++) { Vec3 at = t.position().add(i == 0 ? Vec3.ZERO : t.getKnownMovement().multiply(12 * i, 0, 12 * i).add(scatter(2.5))); at = new Vec3(at.x, floor(w, at), at.z); lob(w, at, 1.9, 15 + i * 6, .9, ParticleTypes.ITEM_SLIME, q -> w.playSound(null, net.minecraft.core.BlockPos.containing(q), SoundEvents.GLASS_BREAK, getSoundSource(), 1.5f, .8f)); } }
        } else if (m == SWAT) {
            if (k < 8 && t != null) face(t.position(), 14);
            if (k == 2) mark(w, ahead(1.6), 3.4, 10);
            if (k == 12) { sweep(w, 4.8, 95, 1.2, 1); playSound(SoundEvents.PHANTOM_FLAP, 2, .5f); }
        } else {
            if (k == 1) { roof = getY(); setNoGravity(true); playSound(SoundEvents.BAT_TAKEOFF, 3, .4f); bottles(w, 3); }
            boolean above = w.noCollision(this, getBoundingBox().move(0, .3, 0)); setDeltaMovement(0, k > 1 && getY() < roof + HIGH && above ? .28 : 0, 0);
            if (k % 20 == 0) heal(getMaxHealth() * NAP);
            if (k % 30 == 10) w.sendParticles(ParticleTypes.NOTE, getX(), getY() + 1, getZ(), 2, .4, .2, .4, 1);
            if (k > 30 && k % 34 == 0 && t != null) { Vec3 at = new Vec3(t.getX(), floor(w, t.position()), t.getZ()); lob(w, at, 1.7, 22, 1.1, ParticleTypes.DRIPPING_DRIPSTONE_WATER, q -> w.playSound(null, net.minecraft.core.BlockPos.containing(q), SoundEvents.POINTED_DRIPSTONE_LAND, getSoundSource(), 2, .6f)); for (int i = 0; i < 2; i++) { Vec3 by = at.add(scatter(5)); lob(w, new Vec3(by.x, floor(w, by), by.z), 1.7, 26, 1.1, ParticleTypes.DRIPPING_DRIPSTONE_WATER, null); } }
        }
    }
    @Override protected void ended(ServerLevel w, Move m) { if (m == HANG) { down(); next = tickCount + 260; for (Prop p : props(w)) p.discard(); } }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.BAT_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.BAT_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.BAT_DEATH; }
    @Override public float getVoicePitch() { return .35f; }
}
