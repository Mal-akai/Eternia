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
 * Southpaw, a mantis shrimp who boxes. What no other beast does: it fights by the rules of a boxing match. Every punch is
 * announced by the glove that swells. Guards, parries and dodges wear its balance down until it sees stars.
 */
final class Southpaw extends Boss {
    private static final Move JAB = new Move("jab", 18), ONETWO = new Move("onetwo", 30), COMBO = new Move("combo", 50), HAYMAKER = new Move("haymaker", 40), TAUNT = new Move("taunt", 32);
    private static final List<Move> MOVES = List.of(JAB, ONETWO, COMBO, HAYMAKER, TAUNT);
    /** What it takes to knock it off balance: a parry counts 2, a guard or a dodge 1. */
    static final int BALANCE = 6;
    private int since, answered;

    Southpaw(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .23; }
    @Override protected double near() { return 3.2; }
    @Override protected int rest() { return share() < .4f ? 9 : 15; }
    @Override protected float turn() { return 13; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (dist > 4.2 || Math.abs(up) > 3) return null;
        if (++since % 5 == 0) return TAUNT;
        int roll = random.nextInt(100); boolean late = share() < .5f;
        return roll < (late ? 10 : 30) ? JAB : roll < (late ? 35 : 65) ? ONETWO : roll < 82 ? COMBO : HAYMAKER;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m == JAB) punch(w, t, k, 11, .9, false);
        else if (m == ONETWO) { punch(w, t, k, 11, .8, false); punch(w, t, k, 20, 1, false); }
        else if (m == COMBO) { punch(w, t, k, 11, .7, false); punch(w, t, k, 19, .7, false); punch(w, t, k, 27, .7, false); punch(w, t, k, 41, 1.3, false); }
        else if (m == HAYMAKER) {
            if (k == 2) { playSound(SoundEvents.RAVAGER_ROAR, 1.2f, 1.5f); line(w, position(), t == null ? look() : t.position().subtract(position()), 5, 26); }
            punch(w, t, k, 29, 1.8, true);
        } else { halt(); if (k == 6) playSound(SoundEvents.VILLAGER_YES, 1.4f, .5f); }
    }
    /** One punch that lands on tick {@code at}; it steps in with it. */
    private void punch(ServerLevel w, LivingEntity t, int k, int at, double times, boolean heavy) {
        int left = at - k; if (left > 12 && !heavy || left < -4) return;
        if (left > 2 && t != null) face(t.position(), heavy && left < 7 ? 2 : 14);
        if (left == 7) playSound(SoundEvents.ARMOR_EQUIP_TURTLE.value(), 1.2f, heavy ? .6f : 1.4f);
        if (left >= 0 && left < 3 && (t == null || t.position().subtract(position()).horizontalDistance() > 2.8)) rush(look(), heavy ? .65 : .4); else halt();
        if (left != 0) return;
        Vec3 glove = ahead(2.6).add(0, 1.6, 0);
        if (heavy) { for (LivingEntity e : along(w, position(), look(), 4.6, .9)) crush(w, e, times, 1.6); } else sweep(w, 3.9, 38, times, .45);
        // A mantis shrimp strikes so fast that the air behind the glove bangs as well.
        w.sendParticles(ParticleTypes.EXPLOSION, glove.x, glove.y, glove.z, 1, 0, 0, 0, 0); playSound(SoundEvents.GOAT_RAM_IMPACT, 1.6f, heavy ? .6f : 1.3f);
        if (heavy) { shake(w, 2, 0xffc0b8); ring(ahead(2.6), .5, 8, .6, ParticleTypes.BUBBLE_POP); }
    }
    /** Its gloves are up whenever it is not busy punching: half of a blow from the front stays in them. */
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (now() != NONE || source.getSourcePosition() == null) return amount;
        Vec3 to = source.getSourcePosition().subtract(position()).multiply(1, 0, 1);
        if (to.lengthSqr() < .01 || to.normalize().dot(look()) < .3 || eternia.combat.Guard.kind(source).equals("heavy")) return amount;
        w.playSound(null, blockPosition(), SoundEvents.SHIELD_BLOCK.value(), getSoundSource(), .8f, 1.3f); return amount * .5f;
    }
    @Override protected void answered(ServerPlayer p, String how) {
        int n = how.equals("parry") ? 2 : how.equals("guard") || how.equals("dodge") ? 1 : 0; if (n == 0 || stunned()) return;
        boolean big = now() == HAYMAKER; answered = tickCount; state(state() + n);
        if (big || state() >= BALANCE) later(1, () -> { state(0); playSound(SoundEvents.BELL_BLOCK, 3, 1.2f); stun(70); });
    }
    @Override protected void always(ServerLevel w) {
        if (state() > 0 && tickCount - answered > 160) { state(state() - 1); answered = tickCount - 100; }
        gauge(stunned() ? null : "Balance: parry, guard and dodge its punches", 1 - (double) state() / BALANCE, BossEvent.BossBarColor.YELLOW);
    }
    @Override protected void restart(ServerLevel w) { state(0); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.TURTLE_AMBIENT_LAND; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SPIDER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
    @Override public float getVoicePitch() { return .6f; }
}
