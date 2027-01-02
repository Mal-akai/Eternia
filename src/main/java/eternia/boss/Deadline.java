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
 * An executioner who keeps to the minute. What no other beast does: you set the pace. Sand runs in his chest, every blow costs
 * you a second of it, and when it is out he strikes everything around him down. Be gone by then, and his blade is stuck.
 * PROVISIONAL BALANCE.
 */
public final class Deadline extends Boss {
    static final Move REAP = new Move("reap", 30), HOOK = new Move("hook", 32), CHIME = new Move("chime", 52), PAPERS = new Move("papers", 34), STRIKES = new Move("deadline", 64);
    private static final List<Move> MOVES = List.of(REAP, HOOK, CHIME, PAPERS, STRIKES);
    /** Ticks in a full glass, what a blow costs, how far the last stroke reaches, and the tick it falls on. */
    static final int TIME = 700, COSTS = 22, FALLS = 50; static final double REACH = 9.5;
    private int left = TIME; private Vec3 heading = Vec3.ZERO; private double hand;

    public Deadline(EntityType<? extends Boss> type, Level level) { super(type, level); soft = 1.8; }
    @Override protected List<Move> moves() { return MOVES; }
    @Override public void animateHead(eternia.model.Animator.Layer head, float ticks) { head.play("sand_" + Math.min(5, state()), ticks); }
    @Override protected double pace() { return .22; }
    @Override protected int rest() { return share() < .5 ? 10 : 16; }
    @Override protected void restart(ServerLevel w) { left = TIME; state(5); }
    @Override protected void begun(ServerLevel w, LivingEntity by) { left = TIME; }
    int left() { return left; }

    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { if (!stunned() && now() != STRIKES && source.getEntity() != null && damageCooldownTime <= 10) { left = Math.max(0, left - COSTS); playSound(SoundEvents.SAND_FALL, 2, 1.4f); } return amount; }
    @Override protected void always(ServerLevel w) {
        if (getTarget() != null && !stunned() && now() != STRIKES && left > 0) { left--; if (left % 20 == 0 && left <= 200) playSound(SoundEvents.NOTE_BLOCK_HAT.value(), 3, left <= 100 ? 1.6f : 1); }
        state((int) Math.ceil(left * 5. / TIME));
        gauge(getTarget() == null || stunned() ? null : now() == STRIKES ? "TIME IS UP! Get 10 blocks away!" : left <= 120 ? "Almost out of time! Get ready to run" : "Your time: every hit costs a second", left / (double) TIME, now() == STRIKES || left <= 120 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW);
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100);
        if (left <= 0) return STRIKES;
        if (up > 3 || dist > 10) return dist < 20 ? PAPERS : null;
        if (dist > 5.5) return roll < 45 ? HOOK : roll < 80 ? PAPERS : CHIME;
        return roll < 45 ? REAP : roll < 65 ? HOOK : roll < 85 ? CHIME : PAPERS;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == REAP) {
            if (k < 9 && t != null) face(t.position(), 14);
            if (k == 4) mark(w, ahead(1.5), 5, 13);
            if (k == 17) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .4f); sweep(w, 6.4, 100, 1.5, .8); for (int i = -7; i <= 7; i++) { Vec3 q = position().add(look().yRot(i * .24f).scale(5.4)); w.sendParticles(ParticleTypes.SWEEP_ATTACK, q.x, q.y + 1.1, q.z, 1, 0, 0, 0, 0); } }
        } else if (m == HOOK) {
            if (k < 10 && t != null) face(t.position(), 14);
            if (k == 10) { heading = look(); line(w, position(), heading, 10, 8); }
            if (k == 18) { playSound(SoundEvents.CHAIN_PLACE, 3, .5f); dust(w, position().add(heading.scale(8)), 40, 1); for (LivingEntity e : along(w, position(), heading, 10, 1)) if (hit(w, e, 1.2, 0)) { Vec3 pull = position().subtract(e.position()).multiply(1, 0, 1); shove(e, pull.normalize().scale(Math.min(1.7, pull.length() * .21)).add(0, .3, 0)); } }
        } else if (m == CHIME) {                                      // the two hands of his clock go round on the floor: jump them
            if (k == 1) { hand = Math.toRadians(getYRot()) + (random.nextBoolean() ? 1.3 : -1.3) + Math.PI; playSound(SoundEvents.BELL_BLOCK, 3, .5f); }
            double[] hands = {hand + Math.max(0, k - 14) * .055, hand + Math.PI - Math.max(0, k - 14) * .1};
            for (int h = 0; h < 2; h++) {
                Vec3 d = new Vec3(Math.cos(hands[h]), 0, Math.sin(hands[h])); double length = h == 0 ? 8 : 12;
                if (k < 46) for (double r = 1.4; r < length; r += .6) { Vec3 q = position().add(d.scale(r)); w.sendParticles(k < 14 ? ParticleTypes.WAX_ON : ParticleTypes.FLAME, q.x, q.y + .2, q.z, 1, .03, .02, .03, 0); }
                if (k >= 14 && k < 46) for (LivingEntity e : along(w, position(), d, length, .25)) if (e.getY() - getY() < .55 && e.damageCooldownTime <= 10) hit(w, e, .9, .4);
            }
            if (k > 14 && k % 8 == 0) playSound(SoundEvents.NOTE_BLOCK_HAT.value(), 3, .7f);
        } else if (m == PAPERS) {
            if (t != null && k < 15) face(t.position(), 14);
            if (k == 15 && t != null) { playSound(SoundEvents.BOOK_PAGE_TURN, 3, .6f); for (int i = 0; i < 6; i++) { Vec3 at = t.position().add(i == 0 ? Vec3.ZERO : scatter(4.5)); lob(w, new Vec3(at.x, floor(w, at), at.z), 1.8, 14 + i * 4, .85, ParticleTypes.SOUL_FIRE_FLAME, q -> { for (LivingEntity e : foes(w, 24)) if (e.distanceToSqr(q) < 4) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1, false, false)); }); } }
        } else if (m == STRIKES) {
            if (k == 1) { mark(w, position(), REACH, FALLS - 1); playSound(SoundEvents.BELL_BLOCK, 4, .4f); playSound(SoundEvents.WITHER_SPAWN, 1, 1.4f); }
            if (k < FALLS && k % 10 == 0) playSound(SoundEvents.BELL_BLOCK, 4, .4f + k * .01f);
            if (k < FALLS && k % 2 == 0) for (int i = 0; i < 12; i++) { double a = random.nextDouble() * Math.PI * 2, r = REACH * (1 - k / 90.); w.sendParticles(ParticleTypes.SOUL, getX() + Math.cos(a) * r, getY() + .3, getZ() + Math.sin(a) * r, 1, 0, .2, 0, .01); }
            if (k == FALLS) {
                int n = 0; for (LivingEntity e : foes(w, REACH + 1)) if (e.position().subtract(position()).horizontalDistance() < REACH && Math.abs(e.getY() - getY()) < 6 && crush(w, e, 3.4, 1.4)) n++;
                SpellFx.spawn(w, position(), SpellFx.RING, 0xffd060, (float) REACH, 16, null, 0, Vfx.Theme.EARTH); SpellFx.spawn(w, position(), SpellFx.PILLAR, 0xffd060, 2, 18, null, 10, Vfx.Theme.EARTH); dust(w, position(), 200, 4); w.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1, getZ(), 3, 2, .3, 2, 0); playSound(SoundEvents.GENERIC_EXPLODE.value(), 4, .5f); shake(w, 3, 0xffe0a0);
                left = share() < .5 ? TIME * 3 / 4 : TIME; if (n == 0) later(1, () -> stun(100)); else heal(getMaxHealth() * .04f);
            }
        }
    }
    @Override protected boolean buoyant() { return false; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.WITHER_SKELETON_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.WITHER_SKELETON_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.WITHER_SKELETON_DEATH; }
    @Override public float getVoicePitch() { return .5f; }
}
