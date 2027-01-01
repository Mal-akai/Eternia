package eternia.boss;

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

/**
 * Two heads on one body, and they agree about nothing. What no other beast does: it has to be hurt evenly. Strike one side
 * too often and that head puts a bucket on and hardly feels a thing; bring the other side level and the heads knock
 * together. A head under a bucket does not use its arm either. PROVISIONAL BALANCE.
 */
public final class SecondOpinion extends Boss {
    static final Move CLUB = new Move("club", 34), LAMP = new Move("lamp", 32), SWEEP = new Move("sweep", 26), STOMP = new Move("stomp", 28), ARGUE = new Move("argue", 72);
    private static final List<Move> MOVES = List.of(CLUB, LAMP, SWEEP, STOMP, ARGUE);
    /** How far one side may get ahead before that head has heard enough, and how much of a blow gets through a bucket. */
    static final double ENOUGH = 40, BUCKET = .25;
    /** Above 0 when the red side, its left, has been hurt more. State: 0 both listen, 1 the red head wears the bucket, 2 the blue one. */
    private double lead; private Vec3 spot = Vec3.ZERO; private int talked;

    public SecondOpinion(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override public void animateHead(eternia.model.Animator.Layer head, float ticks) { head.play("deaf_" + Math.min(2, state()), ticks); }
    @Override protected double pace() { return .22; }
    @Override protected float turn() { return 6; }

    /** Which half a blow meets: 1 for the red one on its left, -1 for the blue one. Where you aim decides, or where the shot is. */
    int side(DamageSource source) {
        Vec3 look = look(), left = new Vec3(look.z, 0, -look.x), at = source.getSourcePosition(); var from = source.getDirectEntity();
        if (from instanceof LivingEntity e) { Vec3 eye = e.getEyePosition(); at = getBoundingBox().inflate(.3).clip(eye, eye.add(e.getLookAngle().scale(8))).orElse(eye); } else if (from != null) at = from.position();
        return at == null ? state() == 1 ? -1 : 1 : at.subtract(position()).dot(left) >= 0 ? 1 : -1;
    }
    double lead() { return lead; }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (stunned()) return amount;
        int side = side(source), deaf = state() == 1 ? 1 : state() == 2 ? -1 : 0; if (side == deaf) { amount *= (float) BUCKET; playSound(SoundEvents.ANVIL_LAND, .7f, 1.7f); }
        if (damageCooldownTime > 10) return amount;
        lead += side * amount; double most = ENOUGH * crowd();
        if (deaf == 0 && Math.abs(lead) >= most) { lead = side * most; state(side > 0 ? 1 : 2); playSound(SoundEvents.ANVIL_PLACE, 2, .8f); playSound(SoundEvents.PIGLIN_BRUTE_ANGRY, 2, side > 0 ? .6f : .9f); }
        else if (deaf != 0) { lead = deaf * Math.min(most, lead * deaf); if (lead * deaf <= 0) { lead = 0; state(0); later(1, () -> { stun(76); playSound(SoundEvents.ANVIL_LAND, 3, .6f); }); } }
        return amount;
    }
    @Override protected void always(ServerLevel w) {
        boolean on = getTarget() != null && !stunned(); double most = ENOUGH * crowd(); int s = state();
        gauge(!on ? null : s == 1 ? "The red head hears nothing. Hit the BLUE side!" : s == 2 ? "The blue head hears nothing. Hit the RED side!" : "Hit both sides evenly", s == 0 ? .5 + lead / most / 2 : Math.abs(lead) / most, s == 1 ? BossEvent.BossBarColor.BLUE : s == 2 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW);
    }
    @Override protected void restart(ServerLevel w) { lead = 0; state(0); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); boolean red = state() != 1, blue = state() != 2;
        if (red && blue && tickCount - talked > 400 && dist < 12) { talked = tickCount; return ARGUE; }
        if (up > 3 || dist > 8) return blue && dist < 20 ? LAMP : null;
        if (dist > 4.6) return blue && roll < 55 ? LAMP : roll < 80 ? STOMP : null;
        return red && roll < 42 ? CLUB : roll < 68 ? SWEEP : roll < 84 ? STOMP : blue ? LAMP : SWEEP;
    }
    @Override protected void begun(ServerLevel w, LivingEntity by) { talked = tickCount; }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == CLUB) {
            if (k < 8 && t != null) face(t.position(), 12);
            if (k == 8) { spot = ahead(3.6); spot = new Vec3(spot.x, floor(w, spot), spot.z); mark(w, spot, 2.5, 12); playSound(SoundEvents.PIGLIN_BRUTE_ANGRY, 2, .6f); }
            if (k == 20) { for (LivingEntity e : foes(w, 8)) if (e.getBoundingBox().distanceToSqr(spot) < 2.5 * 2.5) crush(w, e, 1.7, .7); dust(w, spot, 110, 1.4); playSound(SoundEvents.GENERIC_EXPLODE.value(), 1, .8f); shake(w, 2, 0xffc080); }
        } else if (m == LAMP) {
            if (t != null && k < 18) face(t.position(), 12);
            if (k == 6) playSound(SoundEvents.CHAIN_PLACE, 3, .7f);
            if (k == 19) { playSound(SoundEvents.BLAZE_SHOOT, 2, .7f); if (t != null) for (int i = 0; i < 5; i++) { Vec3 at = t.position().add(i == 0 ? Vec3.ZERO : scatter(4.5)); at = new Vec3(at.x, floor(w, at), at.z); lob(w, at, 1.8, 14 + i * 4, .9, ParticleTypes.FLAME, q -> w.sendParticles(ParticleTypes.LAVA, q.x, q.y + .2, q.z, 8, .6, .1, .6, 0)); } }
        } else if (m == SWEEP) {
            if (k < 7 && t != null) face(t.position(), 12);
            if (k == 1) mark(w, ahead(1.6), 3.8, 14);
            if (k == 14) { sweep(w, 5, 85, 1.2, 1.1); playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .5f); }
        } else if (m == STOMP) {
            if (k == 1) mark(w, position(), 3, 15);
            if (k == 16) { strike(w, position(), 3, 1, .8); ring(position(), .45, 12, .8, ParticleTypes.FLAME); dust(w, position(), 90, 1.8); playSound(SoundEvents.GENERIC_EXPLODE.value(), 1, .7f); shake(w, 2, 0xffc080); }
        } else if (m == ARGUE) {
            if (k % 12 == 1) { boolean red = k / 12 % 2 == 0; playSound(red ? SoundEvents.PIGLIN_BRUTE_ANGRY : SoundEvents.PIGLIN_ANGRY, 2, red ? .6f : .5f); Vec3 look = look(), at = position().add(new Vec3(look.z, 0, -look.x).scale(red ? .7 : -.7)); w.sendParticles(ParticleTypes.ANGRY_VILLAGER, at.x, at.y + getBbHeight() + .2, at.z, 2, .2, .1, .2, 0); }
        }
    }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() { return random.nextBoolean() ? SoundEvents.PIGLIN_BRUTE_AMBIENT : SoundEvents.PIGLIN_AMBIENT; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PIGLIN_BRUTE_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.PIGLIN_BRUTE_DEATH; }
    @Override public float getVoicePitch() { return .55f; }
}
