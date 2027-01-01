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
 * Chip, a beaver with planning permission. What no other beast does: he builds. Every wall of logs that stands makes him
 * tougher, and he can fell it onto you. But his own logs break walls as well, and an empty building site breaks his heart.
 */
final class Chip extends Boss {
    private static final Move SWING = new Move("swing", 26), THROW = new Move("throw", 28), SLAP = new Move("slap", 30), BUILD = new Move("build", 32), TIMBER = new Move("timber", 32);
    private static final List<Move> MOVES = List.of(SWING, THROW, SLAP, BUILD, TIMBER);
    /** How many walls he wants, and what each of them stops of every blow. */
    static final int WALLS = 3; static final float EACH = .2f;
    private int since; private Prop falls; private Vec3 heading = Vec3.ZERO;

    Chip(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .18; }
    @Override protected double near() { return 3.2; }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++; int walls = props(w).size();
        if (walls == 0 && since % 2 == 1 || walls < WALLS && since % 4 == 0) return BUILD;
        if (walls > 0 && since % 5 == 2 && dist < 14) return TIMBER;
        if (dist < 4.6) return since % 3 == 0 ? SLAP : SWING;
        return dist < 20 ? THROW : null;
    }
    private void logs(ServerLevel w, Vec3 at, int n, double r) { w.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.SPRUCE_LOG.defaultBlockState()), at.x, at.y + .8, at.z, n, r, .6, r, .1); }

    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == SWING) {
            if (k < 9 && t != null) face(t.position(), 11); if (k == 3) playSound(SoundEvents.FOX_AGGRO, 1.5f, .6f);
            if (k == 13) { sweep(w, 4.6, 80, 1.6, 1); playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .6f); for (Prop p : props(w)) if (p.position().subtract(position()).length() < 4.2) broke(w, p); }
        } else if (m == THROW) {
            if (k < 12 && t != null) face(t.position(), 14);
            if (k == 13 && t != null) {
                playSound(SoundEvents.WITCH_THROW, 2, .5f); Vec3 at = new Vec3(t.getX(), floor(w, t.position()), t.getZ());
                lob(w, at, 2.4, 18, 1.15, new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.SPRUCE_LOG.defaultBlockState()), q -> { playSound(SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 1.4f, .6f); for (Prop p : props(w)) if (p.position().distanceTo(q) < 3) broke(w, p); });
            }
        } else if (m == SLAP) {
            if (k == 3) mark(w, position(), 4.4, 14); if (k == 17) { strike(w, position(), 4.4, 1.5, .9); ring(position(), .45, 10, .7, ParticleTypes.CLOUD); playSound(SoundEvents.MACE_SMASH_GROUND, 2, .6f); shake(w, 2, 0xffe0a0); }
        } else if (m == BUILD) {
            if (k % 8 == 4) { playSound(SoundEvents.WOOD_PLACE, 2, .7f); logs(w, ahead(2.5), 14, .7); }
            if (k == 26) {
                Vec3 at = null;
                for (int i = 0; i < 12 && at == null; i++) { double a = Math.toRadians(getYRot() + 90) + (random.nextDouble() - .5) * 3.4, r = 3.4 + random.nextDouble() * 3; Vec3 q = position().add(Math.cos(a) * r, 0, Math.sin(a) * r); q = new Vec3(q.x, floor(w, q), q.z); Vec3 s = q; if (Math.abs(q.y - getY()) < 3 && props(w).stream().noneMatch(p -> p.position().distanceTo(s) < 3) && w.noCollision(SeaBosses.LOGJAM.type().get().getSpawnAABB(q.x, q.y + .05, q.z))) at = q; }
                if (at != null && prop(w, SeaBosses.LOGJAM, at) != null) { logs(w, at, 50, 1.2); playSound(SoundEvents.ANVIL_USE, 1, .8f); }
            }
        } else if (m == TIMBER) {
            if (k == 1) { falls = t == null ? null : props(w).stream().min(java.util.Comparator.comparingDouble(p -> p.distanceToSqr(t))).orElse(null); playSound(SoundEvents.VILLAGER_YES, 2, .5f); }
            if (falls == null || falls.isRemoved()) return;
            if (k == 5) { heading = (t == null ? look() : t.position().subtract(falls.position())).multiply(1, 0, 1).normalize(); line(w, falls.position(), heading, 9, 20); gauge("TIMBER! Step aside", 1, BossEvent.BossBarColor.RED); }
            if (k > 5 && k < 24 && k % 4 == 0) { logs(w, falls.position(), 6, .8); w.playSound(null, falls.blockPosition(), SoundEvents.WOOD_BREAK, getSoundSource(), 1, .5f); }
            if (k == 25) {
                for (LivingEntity e : along(w, falls.position(), heading, 9, 1.5)) crush(w, e, 1.7, .4); for (int i = 1; i < 9; i++) logs(w, falls.position().add(heading.scale(i)), 16, .8);
                w.playSound(null, falls.blockPosition(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, getSoundSource(), 2, .5f); shake(w, 2, 0xffe0a0); falls.discard(); falls = null;
            }
        }
    }
    /** He broke one of his own walls. That hurts. */
    private void broke(ServerLevel w, Prop p) { logs(w, p.position(), 60, 1.1); w.playSound(null, p.blockPosition(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, getSoundSource(), 1.5f, .8f); p.discard(); later(1, () -> stun(70)); }
    @Override protected void smashed(ServerLevel w, Prop prop, LivingEntity by) { if (props(w).stream().noneMatch(p -> p != prop)) { playSound(SoundEvents.FOX_SCREECH, 2, .5f); later(1, () -> stun(80)); } }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { return stunned() ? amount : amount * (1 - EACH * Math.min(WALLS, props(w).size())); }
    @Override protected void always(ServerLevel w) { if (now() == TIMBER || tickCount % 5 != 0) return; int n = props(w).size(); gauge(n == 0 || stunned() ? null : "Walls standing: " + n + ". Each makes him 20% tougher", n / (double) WALLS, BossEvent.BossBarColor.YELLOW); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.FOX_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.FOX_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.FOX_DEATH; }
    @Override public float getVoicePitch() { return .5f; }
}
