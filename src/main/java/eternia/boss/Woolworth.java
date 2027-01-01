package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Woolworth, a mammoth who kept the last ice age for himself. What no other beast does: he brings weather. Nothing stops
 * his blizzard but a pillar of his own ice between him and you; and the same pillar stops him when he charges.
 */
final class Woolworth extends Elder {
    private static final Move GORE = new Move("gore", 28), STOMP = new Move("stomp", 34), BLIZZARD = new Move("blizzard", 124), PAW = new Move("paw", 30), CHARGE = new Move("charge", 46), TOSS = new Move("toss", 30);
    private static final List<Move> MOVES = List.of(GORE, STOMP, BLIZZARD, PAW, CHARGE, TOSS);
    static final int PILLARS = 5, FROM = 26, UNTIL = 112; private int since, again; private Vec3 heading = Vec3.ZERO; private final Set<UUID> run = new HashSet<>();

    Woolworth(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .17; }
    @Override protected double near() { return 4.4; }
    @Override protected String fury() { return "It is getting colder"; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++; if (since % 6 == 5) return BLIZZARD; if (dist < 5.4) return since % 3 == 0 ? STOMP : GORE;
        return dist > 7 && dist < 22 && since % 2 == 0 ? PAW : dist < 24 ? since % 3 == 0 ? STOMP : TOSS : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != CHARGE) halt();
        if (m == GORE) { if (k < 10 && t != null) face(t.position(), 9); if (k == 14) { sweep(w, 6.2, 48, 1.5, 1.2); playSound(SoundEvents.RAVAGER_ATTACK, 2, .6f); } }
        else if (m == STOMP) {
            if (k == 2) { mark(w, position(), 5, 17); playSound(SoundEvents.RAVAGER_AMBIENT, 2, .5f); raise(w, furious() ? 3 : 2, 17); }
            if (k == 19) { for (LivingEntity e : foes(w, 6)) if (e.distanceTo(this) < 5.4) crush(w, e, 1.7, .9); ring(position(), .55, 13, .8, ParticleTypes.SNOWFLAKE); dust(w, position(), 110, 2.6); playSound(SoundEvents.MACE_SMASH_GROUND, 3, .5f); shake(w, 3, 0xbce6f8); }
        } else if (m == BLIZZARD) blizzard(w, k, t);
        else if (m == PAW) { if (t != null && k < 20) face(t.position(), 12); if (k % 7 == 0) { dust(w, ahead(2), 20, .6); playSound(SoundEvents.RAVAGER_STEP, 2, .5f); } if (k == 20) { heading = look(); line(w, position(), heading, 26, 10); playSound(SoundEvents.RAVAGER_ROAR, 2, .7f); } }
        else if (m == CHARGE) {
            if (k == 1) { run.clear(); face(position().add(heading), 360); } if (cliff(w, position().add(heading.scale(3.4)))) { halt(); begin(NONE); return; }
            rush(heading, .8); ram(w, run, 2, 1.6); dust(w, position(), 12, 1.6); if (k % 4 == 0) playSound(SoundEvents.RAVAGER_STEP, 2, .6f);
            Vec3 nose = ahead(2.4); for (Prop p : props(w)) if (p.position().subtract(nose).horizontalDistance() < 2.3) { shatter(w, p); again = 0; playSound(SoundEvents.RAVAGER_STUNNED, 3, .6f); later(1, () -> stun(furious() ? 100 : 130)); return; }
            if (horizontalCollision && k > 4) { shake(w, 2, 0xbce6f8); begin(NONE); }
        } else if (m == TOSS) {
            if (k < 10 && t != null) face(t.position(), 10);
            if (k == 14) { playSound(SoundEvents.SNOW_GOLEM_SHOOT, 2, .4f); var snow = new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.SNOW_BLOCK.defaultBlockState()); for (LivingEntity e : foes(w, 26)) for (int i = 0; i < (furious() ? 5 : 3); i++) { Vec3 q = e.position().add(i == 0 ? Vec3.ZERO : scatter(4.5)); lob(w, new Vec3(q.x, floor(w, q), q.z), 2.4, 17 + i * 5, 1.2, snow, at -> playSound(SoundEvents.SNOW_BREAK, 2, .5f)); } }
        }
    }
    /** Pillars come up round whoever he hunts, after a warning. */
    private void raise(ServerLevel w, int n, int lead) {
        LivingEntity t = getTarget(); Vec3 c = t == null ? position() : t.position(); double turn = random.nextDouble() * 6.28; int room = PILLARS - props(w).size();
        for (int i = 0; i < Math.min(n, room); i++) {
            double a = turn + i * 6.28 / n, r = 3.5 + random.nextDouble() * 3; Vec3 q = c.add(Math.cos(a) * r, 0, Math.sin(a) * r); if (cliff(w, q) || q.distanceTo(position()) < 4.5) continue; Vec3 at = new Vec3(q.x, floor(w, q), q.z); mark(w, at, 1.4, lead);
            later(lead, () -> { prop(w, SeaBosses.ICE_PILLAR, at); strike(w, at, 1.4, 1, .9); w.playSound(null, BlockPos.containing(at), SoundEvents.GLASS_BREAK, getSoundSource(), 1.6f, .5f); });
        }
    }
    private void shatter(ServerLevel w, Prop p) { w.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.PACKED_ICE.defaultBlockState()), p.getX(), p.getY() + 2, p.getZ(), 90, .6, 1.4, .6, .2); w.playSound(null, p.blockPosition(), SoundEvents.GLASS_BREAK, getSoundSource(), 2, .6f); p.discard(); }
    /** Whether a pillar stands between him and somebody. */
    boolean sheltered(ServerLevel w, LivingEntity e) {
        Vec3 d = e.position().subtract(position()).multiply(1, 0, 1); double far = d.length(); d = d.normalize();
        for (Prop p : props(w)) { Vec3 q = p.position().subtract(position()).multiply(1, 0, 1); double a = q.dot(d); if (a > .5 && a < far + .2 && q.subtract(d.scale(a)).length() < 1.5) return true; } return false;
    }
    private void blizzard(ServerLevel w, int k, LivingEntity t) {
        if (k == 1) { playSound(SoundEvents.RAVAGER_ROAR, 3, .4f); raise(w, 3, 14); } if (t != null && k < 24) face(t.position(), 6);
        gauge("Get behind a pillar", 1 - k / (double) BLIZZARD.ticks(), BossEvent.BossBarColor.WHITE); if (k < FROM || k > UNTIL) return;
        if (k % 8 == 0) playSound(SoundEvents.ELYTRA_FLYING, .7f, .7f); if (k % 2 == 0) for (int i = 0; i < 64; i++) { double a = random.nextDouble() * 6.28, r = 2 + random.nextDouble() * 18; w.sendParticles(i % 5 == 0 ? ParticleTypes.CLOUD : ParticleTypes.SNOWFLAKE, getX() + Math.cos(a) * r, getY() + .4 + random.nextDouble() * 3.4, getZ() + Math.sin(a) * r, 0, Math.cos(a), .02, Math.sin(a), .7); }
        if (k % 10 == 0) for (LivingEntity e : foes(w, 26)) if (!sheltered(w, e)) { if (harm(w, e, .55, Element.ICE)) { e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 0)); Boss.shove(e, e.position().subtract(position()).multiply(1, 0, 1).normalize().scale(.25)); } e.setTicksFrozen(Math.min(200, e.getTicksFrozen() + 30)); }
        // Later the pillar you hide behind does not last.
        if (furious() && (k == 50 || k == 80)) { Prop near = null; for (Prop p : props(w)) if (t != null && (near == null || p.distanceToSqr(t) < near.distanceToSqr(t))) near = p; if (near == null) return; Prop p = near; mark(w, p.position(), 2.6, 18); later(18, () -> { if (p.isRemoved()) return; shatter(w, p); strike(w, p.position(), 2.6, 1.1, .6); }); raise(w, 1, 16); }
    }
    @Override protected void ended(ServerLevel w, Move m) {
        if (m == PAW) begin(CHARGE); else if (m == CHARGE) { LivingEntity t = getTarget(); if (furious() && again < 2 && t != null) { again++; begin(PAW, 26); } else again = 0; }
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { return stunned() ? amount : amount * .6f; }
    @Override protected void always(ServerLevel w) { super.always(w); if (now() != BLIZZARD) gauge(null, 0, BossEvent.BossBarColor.WHITE); }
    @Override protected void restart(ServerLevel w) { super.restart(w); again = 0; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.RAVAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }
    @Override public float getVoicePitch() { return .5f; }
}
