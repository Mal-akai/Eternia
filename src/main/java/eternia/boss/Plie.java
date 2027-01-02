package eternia.boss;

import eternia.vfx.SpellFx;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/**
 * Plie, a swan who was told she would never dance. What no other beast does: she has a stage light. It wanders, and only who
 * stands in it is part of the show. Blows from the dark hardly touch her.
 */
final class Plie extends Boss {
    private static final Move PECK = new Move("peck", 22), PIROUETTE = new Move("pirouette", 46), LEAP = new Move("leap", 40), FEATHERS = new Move("feathers", 30), BOW = new Move("bow", 40);
    private static final List<Move> MOVES = List.of(PECK, PIROUETTE, LEAP, FEATHERS, BOW);
    /** The light: how wide, how long it stays, what gets through from the dark, and how many blows in it bring the curtain down. */
    static final double WIDE = 4.2; static final int STAYS = 170, CURTAIN = 7; static final float DARK = .25f, LIT = 1.2f;
    private int since, until, applause; private boolean quiet; private Vec3 light, to; private final Set<UUID> spun = new HashSet<>();

    Plie(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .24; }
    @Override protected double near() { return 3.2; }
    Vec3 light() { return light; }
    boolean lit(Entity e) { return light != null && e != null && e.position().subtract(light).horizontalDistance() < WIDE + .3 && Math.abs(e.getY() - light.y) < 6; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++; if (quiet) { quiet = false; return BOW; }
        if (dist < 4.6) return since % 3 == 0 ? PIROUETTE : PECK;
        return dist < 18 ? since % 2 == 0 ? LEAP : FEATHERS : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != LEAP && m != PIROUETTE) halt();
        if (m == PECK) { if (k < 8 && t != null) face(t.position(), 14); if (k == 11) { sweep(w, 4.4, 50, 1.1, .3); playSound(SoundEvents.PARROT_EAT, 2, .6f); } }
        else if (m == PIROUETTE) {
            if (k == 1) { spun.clear(); mark(w, position(), 4.4, 14); playSound(SoundEvents.NOTE_BLOCK_HARP.value(), 2, 1.2f); }
            if (k < 15) { halt(); return; } if (k == 28) spun.clear();
            if (t != null && !cliff(w, position().add(t.position().subtract(position()).multiply(1, 0, 1).normalize().scale(2)))) rush(t.position().subtract(position()).multiply(1, 0, 1).normalize(), .2); else halt();
            for (LivingEntity e : foes(w, 5)) if (e.distanceTo(this) < 4.2 && spun.add(e.getUUID())) hit(w, e, 1, 1.1); if (k % 5 == 0) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6f, 1.2f); w.sendParticles(ParticleTypes.CHERRY_LEAVES, getX(), getY() + 1.8, getZ(), 24, 2, .3, 2, .1); }
        } else if (m == LEAP) {
            if (k == 5 && t != null) { to = new Vec3(t.getX(), floor(w, t.position()), t.getZ()); face(to, 360); mark(w, to, 3.2, 22); playSound(SoundEvents.NOTE_BLOCK_FLUTE.value(), 2, 1); }
            if (to == null || k < 9) { halt(); return; }
            if (k < 26) { Vec3 off = to.subtract(position()); double left = 27 - k, high = k < 17 ? .55 : 0; setDeltaMovement(off.x / left, k < 17 ? high : Math.max(-1.4, off.y / left), off.z / left); resetFallDistance(); return; }
            halt(); if (k == 27) { for (LivingEntity e : foes(w, 5)) if (e.getBoundingBox().distanceToSqr(position()) < 3.2 * 3.2) crush(w, e, 1.7, .5); dust(w, position(), 50, 1.5); w.sendParticles(ParticleTypes.CHERRY_LEAVES, getX(), getY() + .6, getZ(), 50, 1.6, .4, 1.6, .2); playSound(SoundEvents.MACE_SMASH_GROUND, 1.6f, 1.1f); shake(w, 1, 0xffe0f0); to = null; }
        } else if (m == FEATHERS) {
            if (k < 10 && t != null) face(t.position(), 14);
            if (k == 10) for (int i = -2; i <= 2; i++) line(w, position(), Vec3.directionFromRotation(0, getYRot() + i * 15), 13, 6);
            if (k == 16) { playSound(SoundEvents.TRIDENT_THROW.value(), 2, 1.3f); Set<UUID> got = new HashSet<>(); for (int i = -2; i <= 2; i++) { Vec3 d = Vec3.directionFromRotation(0, getYRot() + i * 15); for (int j = 2; j < 13; j++) { Vec3 q = position().add(d.scale(j)); w.sendParticles(ParticleTypes.CHERRY_LEAVES, q.x, q.y + 1.3, q.z, 3, .1, .1, .1, 0); } for (LivingEntity e : along(w, position(), d, 13, .7)) if (got.add(e.getUUID())) hit(w, e, 1.15, .4); } }
        } else if (m == BOW) {
            if (k == 4) { playSound(SoundEvents.NOTE_BLOCK_CHIME.value(), 2, .8f); gauge("Nobody in the light? She takes a bow", 1, BossEvent.BossBarColor.PINK); } if (k > 12 && k % 6 == 0) { heal(getMaxHealth() * .01f); w.sendParticles(ParticleTypes.HEART, getX(), getY() + 3, getZ(), 2, .6, .3, .6, 0); }
        }
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (stunned()) return amount; boolean in = lit(source.getEntity()); if (damageCooldownTime > 10) return amount * (in ? LIT : DARK);
        if (!in) { playSound(SoundEvents.WOOL_HIT, 1.4f, 1.4f); if (source.getEntity() instanceof ServerPlayer p) SeaGear.say(p, "Strike her while **you stand in the light**."); return amount * DARK; }
        quiet = false; if (++applause >= CURTAIN) { applause = 0; until = 0; playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 3, .6f); later(1, () -> stun(100)); } return amount * LIT;
    }
    @Override protected void always(ServerLevel w) {
        LivingEntity t = getTarget(); if (t == null) { light = null; gauge(null, 0, BossEvent.BossBarColor.PINK); return; }
        if (light == null || tickCount > until) {
            if (light != null && applause == 0) quiet = true;
            Vec3 best = null; for (int i = 0; i < 10 && best == null; i++) { double a = random.nextDouble() * Math.PI * 2, r = light == null ? 0 : 5 + random.nextDouble() * 3; Vec3 q = t.position().lerp(position(), .5).add(Math.cos(a) * r, 0, Math.sin(a) * r); if (!cliff(w, q)) best = new Vec3(q.x, floor(w, q), q.z); }
            light = best == null ? position() : best; until = tickCount + STAYS; applause = Math.max(0, applause - 2);
            SpellFx.spawn(w, light.add(0, .12, 0), SpellFx.ZONE, 0xffe9a0, (float) WIDE, STAYS, null, 0, Vfx.Theme.LIGHT); playSound(SoundEvents.BEACON_ACTIVATE, 1, 1.8f);
        }
        if (tickCount % 3 == 0) for (int i = 0; i < 10; i++) { double a = (i + tickCount * .02) * Math.PI / 5; w.sendParticles(ParticleTypes.END_ROD, light.x + Math.cos(a) * WIDE, light.y + .2 + random.nextDouble() * 3, light.z + Math.sin(a) * WIDE, 1, 0, 0, 0, 0); }
        if (now() != BOW) gauge(stunned() ? null : "Strike from the light: " + applause + " of " + CURTAIN, applause / (double) CURTAIN, BossEvent.BossBarColor.PINK);
    }
    @Override protected void restart(ServerLevel w) { light = null; applause = 0; quiet = false; }
    @Override public boolean causeFallDamage(double d, float f, DamageSource s) { return false; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.PARROT_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PARROT_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.PARROT_DEATH; }
    @Override public float getVoicePitch() { return .6f; }
}
