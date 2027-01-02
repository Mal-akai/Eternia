package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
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
 * The Unsinkable III, a shipwreck that walks on its oars. What no other beast does: she gives you the weapon. Her
 * cannonballs lie there with a burning fuse; whoever strikes one sends it back, and three holes sink her. PROVISIONAL BALANCE.
 */
final class Unsinkable extends Elder implements Minion.Chief {
    private static final Move BITE = new Move("bite", 26), BROADSIDE = new Move("broadside", 40), OARS = new Move("oars", 30), ANCHOR = new Move("anchor", 38), RAMMING = new Move("ramming", 46);
    private static final List<Move> MOVES = List.of(BITE, BROADSIDE, OARS, ANCHOR, RAMMING);
    /** So many holes sink her; so long a fuse burns. What a cannonball is doing: it lies there, or flies back. */
    static final int HOLES = 3, FUSE = 64, LIES = 0, FLIES = 1;
    private int since, holes; private Vec3 heading = Vec3.ZERO; private final Set<UUID> run = new HashSet<>();

    Unsinkable(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .19; }
    @Override protected double near() { return 4.6; }
    @Override protected String fury() { return "All guns! Short fuses!"; }
    int holes() { return holes; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++; if (since % 3 == 1) return BROADSIDE; if (dist < 6) return since % 2 == 0 ? OARS : BITE; return dist < 24 ? since % 2 == 0 ? RAMMING : ANCHOR : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != RAMMING) halt();
        if (m == BITE) { if (k < 9 && t != null) face(t.position(), 10); if (k == 12) { sweep(w, 6, 44, 1.4, .8); playSound(SoundEvents.EVOKER_FANGS_ATTACK, 2, .4f); playSound(SoundEvents.WOOD_BREAK, 2, .5f); } }
        else if (m == BROADSIDE) {
            if (k == 2) playSound(SoundEvents.TNT_PRIMED, 2, .6f); int salvos = furious() ? 2 : 1;
            for (int j = 0; j < salvos; j++) if (k == 16 + j * 6) { playSound(SoundEvents.GENERIC_EXPLODE.value(), 2, .7f); shake(w, 2, 0x98ffd0); for (LivingEntity e : foes(w, 28)) for (int i = 0; i < 2; i++) { Vec3 q = e.position().add(scatter(5)); if (i == 0) { Vec3 off = position().subtract(e.position()).multiply(1, 0, 1).normalize(); q = e.position().add(off.scale(1.8 + random.nextDouble())); } q = new Vec3(q.x, floor(w, q), q.z); lob(w, q, 1.6, 20 + i * 4, .8, ParticleTypes.LARGE_SMOKE, at -> shell(w, at)); } }
        } else if (m == OARS) { if (k == 2) mark(w, position(), 6.2, 13); if (k == 15 || k == 21) { for (LivingEntity e : foes(w, 8)) if (e.distanceTo(this) < 6.4) hit(w, e, k == 15 ? 1.2 : .7, 1.4); playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .4f); dust(w, position(), 80, 3.4); } }
        else if (m == ANCHOR) {
            if (k < 6 && t != null) face(t.position(), 24); if (k == 6) { line(w, position(), look(), 17, 11); playSound(SoundEvents.CHAIN_PLACE, 3, .5f); }
            if (k == 17) { Vec3 d = look(); playSound(SoundEvents.ANVIL_LAND, 2, .5f); for (double u = 2; u < 17; u += .5) w.sendParticles(SeaGear.bits(net.minecraft.world.level.block.Blocks.IRON_BLOCK), getX() + d.x * u, getY() + 1, getZ() + d.z * u, 3, .15, .15, .15, 0); for (LivingEntity e : along(w, position(), d, 17, 1)) if (hit(w, e, 1, 0)) { Vec3 to = position().subtract(e.position()).multiply(1, 0, 1); Boss.shove(e, to.normalize().scale(Math.min(2.2, to.length() * .2)).add(0, .25, 0)); } }
        } else if (m == RAMMING) {
            if (k < 15) { halt(); if (t != null) face(t.position(), 12); return; } if (k == 15) { halt(); run.clear(); heading = look(); line(w, position(), heading, 20, 6); playSound(SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(2).value(), 3, .5f); }
            if (k >= 21 && k < 42) { if (cliff(w, position().add(heading.scale(3.6)))) { halt(); return; } rush(heading, .85); ram(w, run, 1.7, 1.5); dust(w, position(), 16, 1.8); if (k % 5 == 0) playSound(SoundEvents.WOOD_STEP, 2, .5f); } else halt();
        }
    }
    /** One cannonball that did not go off, yet. */
    Minion shell(ServerLevel w, Vec3 at) { Minion m = Minion.put(w, SeaBosses.BOMBSHELL.get(), this, at.add(0, .1, 0), 400); if (m == null) return null; m.job = LIES; m.ticks = furious() ? FUSE * 3 / 4 : FUSE; return m; }
    private void blast(ServerLevel w, Minion m) { w.sendParticles(ParticleTypes.EXPLOSION, m.getX(), m.getY() + .5, m.getZ(), 4, .7, .4, .7, 0); w.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, m.getX(), m.getY() + .5, m.getZ(), 40, .3, .3, .3, .14); m.playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.6f, 1.1f); }
    @Override public void command(ServerLevel w, Minion m) {
        if (m.job == LIES) {
            m.setDeltaMovement(0, m.getDeltaMovement().y, 0); if (m.tickCount % 3 == 0) w.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, m.getX(), m.getY() + 1.2, m.getZ(), 1, .05, .05, .05, .01); if (m.tickCount % (m.ticks < 20 ? 4 : 10) == 0) m.playSound(SoundEvents.NOTE_BLOCK_HAT.value(), 1, m.ticks < 20 ? 2 : 1.4f);
            if (m.ticks == 20) mark(w, m.position(), 3.2, 20); if (m.ticks <= 0) { blast(w, m); Vec3 at = m.position(); m.discard(); strike(w, at, 3.2, 1.1, .8); } return;
        }
        m.run(1.1); if (m.tickCount % 2 == 0) w.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, m.getX(), m.getY() + .5, m.getZ(), 3, .1, .1, .1, .02);
        if (getBoundingBox().inflate(.5).intersects(m.getBoundingBox())) { blast(w, m); m.discard(); hole(w); } else if (m.ticks <= 0 || m.horizontalCollision) { blast(w, m); m.discard(); }
    }
    /** Struck, it flies the way its striker looks, and the last bit to her by itself. */
    @Override public void struck(ServerLevel w, Minion m, LivingEntity by, float amount) {
        if (m.job == FLIES) return; Vec3 d = by.getLookAngle().multiply(1, 0, 1), to = position().subtract(m.position()).multiply(1, 0, 1).normalize(); d = d.lengthSqr() < 1e-4 ? to : d.normalize();
        m.heading = d.dot(to) > .8 ? to : d; m.job = FLIES; m.ticks = 32; m.pose(1); m.playSound(SoundEvents.ANVIL_LAND, 1, 1.7f); m.hit.clear();
    }
    private void hole(ServerLevel w) {
        if (stunned() || isDeadOrDying()) return; holes++; playSound(SoundEvents.WOOD_BREAK, 3, .5f); w.sendParticles(SeaGear.bits(net.minecraft.world.level.block.Blocks.DARK_OAK_PLANKS), getX(), getY() + 1.4, getZ(), 90, 1.4, .8, 1.4, .2); shake(w, 2, 0x40e8a8);
        if (holes < HOLES) return; holes = 0; for (Minion m : Minion.of(w, this)) m.discard(); later(1, () -> { stun(furious() ? 130 : 160); playSound(SoundEvents.GENERIC_SPLASH, 3, .5f); });
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { return stunned() ? amount : amount * .4f; }
    @Override protected void always(ServerLevel w) { super.always(w); gauge(stunned() || getTarget() == null ? null : "Holes in her hull: " + holes + " of " + HOLES, holes / (double) HOLES, BossEvent.BossBarColor.GREEN); }
    @Override protected void restart(ServerLevel w) { super.restart(w); holes = 0; for (Minion m : Minion.of(w, this)) m.discard(); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.WOODEN_DOOR_OPEN; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.WOOD_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ELDER_GUARDIAN_DEATH; }
    @Override public float getVoicePitch() { return .4f; }
}
