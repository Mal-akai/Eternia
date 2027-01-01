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
 * Meltdown, a snowman who comes apart and is fine with it. What no other beast does: he is three balls of snow that go
 * their own ways. Nobody can hurt him then, but every ball that is smashed is a piece he won't get back.
 */
final class Meltdown extends Boss implements Minion.Chief {
    private static final Move SWAT = new Move("swat", 20), PELT = new Move("pelt", 32), SCATTER = new Move("scatter", 18), APART = new Move("apart", 190), STACK = new Move("stack", 24);
    private static final List<Move> MOVES = List.of(SWAT, PELT, SCATTER, APART, STACK);
    /** Blows a ball takes, what each smashed one costs him, and what each that comes home gives back. */
    static final int BLOWS = 3; static final float COSTS = .05f, GIVES = .04f;
    private int since, whole; private static final int ROLL = 1, TURN = 0;

    Meltdown(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .2; }
    @Override protected double near() { return 3; }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++; if (since % 6 == 4) return SCATTER;
        return dist < 4.2 && since % 3 != 0 ? SWAT : dist < 18 ? PELT : null;
    }
    private void snow(ServerLevel w, Vec3 at, int n, double r) { w.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.SNOW_BLOCK.defaultBlockState()), at.x, at.y + .7, at.z, n, r, r, r, .1); }

    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == SWAT) { if (k < 7 && t != null) face(t.position(), 13); if (k == 2) playSound(SoundEvents.SNOW_GOLEM_AMBIENT, 2, .5f); if (k == 10) { sweep(w, 4.3, 65, 1.5, .9); playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .8f); } }
        else if (m == PELT) {
            if (t != null) face(t.position(), 12);
            if (k >= 6 && k <= 24 && k % 6 == 0) for (LivingEntity e : foes(w, 22)) { Vec3 q = e.position().add(k == 6 ? Vec3.ZERO : scatter(2.2)); lob(w, new Vec3(q.x, floor(w, q), q.z), 1.7, 15, .8, ParticleTypes.ITEM_SNOWBALL, x -> w.playSound(null, BlockPos.containing(x), SoundEvents.SNOW_BREAK, getSoundSource(), 2, .7f)); }
            if (k % 6 == 0) playSound(SoundEvents.SNOW_GOLEM_SHOOT, 1.6f, .7f);
        } else if (m == SCATTER) { if (k == 3) playSound(SoundEvents.SNOW_GOLEM_DEATH, 2, .6f); if (k == 14) { snow(w, position().add(0, 1, 0), 120, 1); playSound(SoundEvents.SNOW_BREAK, 3, .5f); } }
        else if (m == APART) {
            if (k == 1) { whole = 3; for (int i = 0; i < 3; i++) { double a = i * Math.PI * 2 / 3 + random.nextDouble(); Minion b = Minion.put(w, SeaBosses.SNOWBALL.get(), this, position().add(Math.cos(a) * 1.8, .2, Math.sin(a) * 1.8), 400); if (b == null) continue; b.heading = new Vec3(Math.cos(a), 0, Math.sin(a)); b.job = ROLL; b.ticks = 16; b.blows = BLOWS; } }
            int left = Minion.of(w, this).size(); gauge("Smash the snowballs before he pulls himself together", 1 - k / (double) APART.ticks(), BossEvent.BossBarColor.BLUE);
            if (k > 5 && left == 0) { begin(STACK); return; }
            whole = left;
        } else if (m == STACK && k == 19) { strike(w, position(), 3.4, 1, .8); snow(w, position(), 90, 1.4); playSound(SoundEvents.MACE_SMASH_GROUND, 1.5f, .8f); shake(w, 1, 0xe4f8ff); }
    }
    @Override protected void ended(ServerLevel w, Move m) {
        if (m == SCATTER) begin(APART);
        else if (m == APART) { var left = Minion.of(w, this); whole = left.size(); if (!left.isEmpty()) { Vec3 at = left.stream().min(java.util.Comparator.comparingDouble(b -> b.distanceToSqr(this))).get().position(); teleportTo(at.x, at.y, at.z); } left.forEach(Minion::discard); begin(STACK); }
        else if (m == STACK) { if (whole == 0) stun(100); else if (getTarget() != null) heal(getMaxHealth() * GIVES * whole); whole = 0; }
    }
    @Override public void command(ServerLevel w, Minion b) {
        if (now() != APART) { b.discard(); return; }
        if (b.job == ROLL) {
            b.pose(1); b.run(.46); if (tickCount % 3 == 0) snow(w, b.position(), 3, .3);
            for (LivingEntity e : foes(w, 40)) if (b.getBoundingBox().inflate(.3, .2, .3).intersects(e.getBoundingBox()) && b.hit.add(e.getUUID())) hit(w, e, 1.2, .7);
            if (b.ticks <= 0 || b.horizontalCollision) { b.job = TURN; b.ticks = 14; }
        } else {
            b.pose(0); LivingEntity t = getTarget(); if (t == null) return; Vec3 to = t.position().subtract(b.position()).multiply(1, 0, 1); b.look(to);
            if (b.ticks == 10) { b.heading = to.lengthSqr() < .01 ? look() : to.normalize(); line(w, b.position(), b.heading, 12, 10); }
            if (b.ticks <= 0) { b.job = ROLL; b.ticks = 26; b.hit.clear(); w.playSound(null, b.blockPosition(), SoundEvents.SNOW_STEP, getSoundSource(), 2, .5f); }
        }
    }
    @Override public void struck(ServerLevel w, Minion b, LivingEntity by, float amount) {
        snow(w, b.position(), 20, .4); w.playSound(null, b.blockPosition(), SoundEvents.SNOW_BREAK, getSoundSource(), 1.6f, .9f); b.blows -= amount >= 12 ? 2 : 1;
        if (b.blows > 0) { b.heading = b.position().subtract(by.position()).multiply(1, 0, 1).normalize(); b.job = ROLL; b.ticks = 6; return; }
        snow(w, b.position(), 80, .7); w.playSound(null, b.blockPosition(), SoundEvents.SNOW_GOLEM_HURT, getSoundSource(), 1.6f, .6f); b.discard(); setHealth(Math.max(1, getHealth() - getMaxHealth() * COSTS));
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { return now() == APART ? 0 : source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) ? amount * 1.5f : amount; }
    @Override public boolean isPickable() { return now() != APART && super.isPickable(); }
    @Override protected void always(ServerLevel w) { if (now() != APART) gauge(null, 0, BossEvent.BossBarColor.BLUE); }
    @Override protected void restart(ServerLevel w) { Minion.of(w, this).forEach(Minion::discard); begin(NONE); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SNOW_GOLEM_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SNOW_GOLEM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SNOW_GOLEM_DEATH; }
    @Override public float getVoicePitch() { return .6f; }
}
