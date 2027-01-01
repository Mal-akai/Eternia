package eternia.boss;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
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

/**
 * Atoll, a turtle old enough to have a beach. What no other beast does: you climb on her. Her shell turns blows away from
 * everybody on the ground, but not from whoever stands under her palm tree. She knows that, and shakes.
 */
final class Atoll extends Boss {
    private static final Move SNAP = new Move("snap", 27), SLAM = new Move("slam", 32), SHAKE = new Move("shake", 46), NUTS = new Move("nuts", 36), SPIN = new Move("spin", 44);
    private static final List<Move> MOVES = List.of(SNAP, SLAM, SHAKE, NUTS, SPIN);
    /** What gets through from the ground, and what a blow from her back does. */
    static final float BELOW = .25f, ABOVE = 1.3f;
    private int since, held; private Vec3 heading = Vec3.ZERO; private final Set<UUID> run = new HashSet<>();

    Atoll(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return level() instanceof ServerLevel w && foes(w, 3).stream().anyMatch(this::aboard) ? 0 : .13; }
    @Override protected double near() { return 3.8; }
    /** Whether somebody stands on her back. */
    boolean aboard(Entity e) { var b = getBoundingBox(); return e != null && e != this && e.getY() > b.maxY - .4 && e.getY() < b.maxY + 2.6 && e.getX() > b.minX - .5 && e.getX() < b.maxX + .5 && e.getZ() > b.minZ - .5 && e.getZ() < b.maxZ + .5; }
    @Override public boolean canBeCollidedWith(Entity other) { return isAlive() && !(other instanceof Boss) && !(other instanceof Prop); }
    @Override protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || aboard(p) || !isAlive() || now() == SPIN || distanceTo(p) > 5.5) return InteractionResult.PASS;
        if (p instanceof ServerPlayer s) { s.teleportTo(getX(), getBoundingBox().maxY + .05, getZ()); s.setDeltaMovement(Vec3.ZERO); s.resetFallDistance(); provoke(s); playSound(SoundEvents.SAND_STEP, 1.5f, .8f); SeaGear.say(s, "You are **on her back**. **Sneak** to hold on when she shakes."); }
        return InteractionResult.SUCCESS;
    }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++; boolean on = foes(w, 3).stream().anyMatch(this::aboard);
        if (on) return since % 3 == 0 ? NUTS : SHAKE;
        if (dist < 5) return since % 3 == 0 ? SLAM : SNAP;
        return dist < 18 ? since % 2 == 0 ? NUTS : SPIN : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != SPIN) halt();
        if (m == SNAP) { if (k < 9 && t != null) face(t.position(), 9); if (k == 3) playSound(SoundEvents.TURTLE_AMBIENT_LAND, 2, .5f); if (k == 12) { sweep(w, 5, 50, 1.1, .6); playSound(SoundEvents.EVOKER_FANGS_ATTACK, 2, .5f); } }
        else if (m == SLAM) { if (k == 3) { mark(w, position(), 5.4, 15); playSound(SoundEvents.TURTLE_AMBIENT_LAND, 2, .4f); } if (k == 18) { for (LivingEntity e : foes(w, 7)) if (!aboard(e) && e.distanceTo(this) < 5.8) hit(w, e, 1.15, 1); ring(position(), .5, 11, .7, ParticleTypes.CLOUD); dust(w, position(), 90, 2.4); playSound(SoundEvents.MACE_SMASH_GROUND, 2, .5f); shake(w, 2, 0xffe8b0); } }
        else if (m == SHAKE) {
            if (k == 2) { playSound(SoundEvents.TURTLE_HURT, 2, .4f); gauge("She shakes! Sneak to hold on", 1, BossEvent.BossBarColor.RED); }
            if (k % 4 == 0) dust(w, position(), 10, 1.8);
            if (k == 24 || k == 34) for (LivingEntity e : foes(w, 3)) if (aboard(e)) {
                if (e.isShiftKeyDown()) { held++; w.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY() + .3, e.getZ(), 8, .3, .1, .3, .1); continue; }
                hit(w, e, 1.3, 0); Vec3 off = e.position().subtract(position()).multiply(1, 0, 1); off = off.lengthSqr() < .05 ? look().scale(-1) : off.normalize(); shove(e, off.scale(1.1).add(0, .5, 0));
            }
        } else if (m == NUTS) {
            if (k < 12 && t != null && !aboard(t)) face(t.position(), 8);
            if (k == 13) { playSound(SoundEvents.BAMBOO_WOOD_BREAK, 2, .6f); for (LivingEntity e : foes(w, 22)) {
                boolean up = aboard(e); Vec3 at = up ? new Vec3(e.getX(), getBoundingBox().maxY, e.getZ()) : new Vec3(e.getX(), floor(w, e.position()), e.getZ());
                lob(w, at, up ? 1.3 : 2.2, 20, 1.3, new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.COCOA.defaultBlockState()), q -> { playSound(SoundEvents.WOOD_BREAK, 1.6f, .6f); if (up && !stunned()) bonk(w); });
            } }
        } else if (m == SPIN) {
            if (k < 12) { halt(); if (t != null) face(t.position(), 14); if (k == 5) { heading = look(); line(w, position(), heading, 16, 8); run.clear(); playSound(SoundEvents.SHIELD_BLOCK.value(), 1.5f, .5f); } return; }
            if (cliff(w, position().add(heading.scale(2.8)))) { halt(); begin(NONE); return; }
            rush(heading, .6); dust(w, position(), 8, 1.4); ram(w, run, 1.4, 1.2); if (k % 5 == 0) playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6f, .6f);
            if (horizontalCollision && k > 15) { playSound(SoundEvents.SHIELD_BLOCK.value(), 2, .5f); heading = heading.scale(-1); shake(w, 1, 0xffe8b0); }
        }
    }
    /** Her own coconut, on her own head. */
    private void bonk(ServerLevel w) { playSound(SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 3, .5f); w.sendParticles(ParticleTypes.CRIT, getX(), getBoundingBox().maxY + .3, getZ(), 30, .6, .3, .6, .3); later(1, () -> stun(70)); }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (stunned()) return amount; if (aboard(source.getEntity())) return amount * ABOVE;
        if (damageCooldownTime <= 10) { playSound(SoundEvents.SHIELD_BLOCK.value(), 1, .6f); if (source.getEntity() instanceof ServerPlayer p) SeaGear.say(p, "Her **shell** turns it away. **Right-click** her to **climb on**."); } return amount * BELOW;
    }
    @Override protected void always(ServerLevel w) { if (now() == SHAKE) return; boolean on = getTarget() != null && foes(w, 3).stream().anyMatch(this::aboard); gauge(stunned() ? null : on ? "On her back: strike!" : "Climb on her back (right click)", 1, on ? BossEvent.BossBarColor.GREEN : BossEvent.BossBarColor.YELLOW); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.TURTLE_AMBIENT_LAND; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.TURTLE_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.TURTLE_DEATH; }
    @Override public float getVoicePitch() { return .5f; }
}
