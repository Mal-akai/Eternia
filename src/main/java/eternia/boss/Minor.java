package eternia.boss;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A kobold in a helmet that is two sizes too big, who can't stand light. What no other beast does: it fights the torches as well. Put
 * one down and it is dazzled; then it blows the light out. It carries torches, and blows knock them out of its bag. PROVISIONAL BALANCE.
 */
public final class Minor extends Boss {
    static final Move DIG = new Move("dig", 24), SNUFF = new Move("snuff", 32), TOSS = new Move("toss", 28), SNEAKOFF = new Move("sneakoff", 44);
    private static final List<Move> MOVES = List.of(DIG, SNUFF, TOSS, SNEAKOFF);
    /** How near a light has to be, how long it squints after one, what gets through in the dark, and blows until a torch falls out. */
    static final double NEAR = 9, DARK = .7; static final int SQUINT = 200, BLOWS = 4;
    private final List<BlockPos> lights = new ArrayList<>(); private int squints, blows; private Vec3 to = Vec3.ZERO;

    public Minor(EntityType<? extends Boss> type, Level level) { super(type, level); soft = 1.7; }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .24; }
    @Override protected int rest() { return share() < .5 ? 12 : 18; }
    @Override protected void restart(ServerLevel w) { lights.clear(); squints = blows = 0; }
    int lights() { return lights.size(); }

    /** Somebody put a light down near a fight with it. */
    void lit(ServerLevel w, BlockPos at, LivingEntity by) {
        if (getTarget() == null || at.distToCenterSqr(position()) > 12 * 12) return; lights.add(at.immutable());
        if (at.distToCenterSqr(position()) > NEAR * NEAR || stunned() || tickCount < squints || now() == SNEAKOFF) return;
        squints = tickCount + 110 + SQUINT; w.sendParticles(ParticleTypes.FLAME, at.getX() + .5, at.getY() + .7, at.getZ() + .5, 20, .2, .2, .2, .05); playSound(SoundEvents.FOX_SCREECH, 2, 1.5f); stun(110);
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (source.getEntity() instanceof LivingEntity && damageCooldownTime <= 10 && ++blows % BLOWS == 0) { spawnAtLocation(w, new ItemStack(Items.TORCH)); playSound(SoundEvents.ITEM_PICKUP, 1, .8f); }
        return stunned() || !lights.isEmpty() ? amount : (float) (amount * DARK);
    }
    @Override protected void always(ServerLevel w) {
        lights.removeIf(at -> w.getBlockState(at).getLightEmission(w, at) < 10 || at.distToCenterSqr(position()) > 20 * 20);
        gauge(getTarget() == null || stunned() ? null : tickCount < squints ? "It squints. Wait a moment with the next torch" : "It hates light. Place a torch beside it!", Math.max(0, Math.min(1, 1 - (squints - tickCount) / (double) SQUINT)), BossEvent.BossBarColor.YELLOW);
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); if (!lights.isEmpty() && roll < 45) return SNUFF;
        if (up > 3 || dist > 7) return dist < 18 ? roll < 60 ? TOSS : SNEAKOFF : null;
        if (dist > 3.2) return roll < 40 ? TOSS : roll < 60 ? SNEAKOFF : null;
        return roll < 62 ? DIG : roll < 80 ? SNEAKOFF : TOSS;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != SNEAKOFF || k < 9 || k > 32) halt();
        if (m == DIG) {
            if (k < 7 && t != null) face(t.position(), 18); if (k == 2) mark(w, position().add(look().scale(2)), 1.7, 8); if (k == 10) { sweep(w, 3.4, 50, 1.2, .5); playSound(SoundEvents.STONE_BREAK, 2, .8f); dust(w, position().add(look().scale(2)), 20, .5); }
        } else if (m == SNUFF) {                                      // it takes one deep breath
            if (k == 15) { playSound(SoundEvents.BREEZE_SHOOT, 2, 1.2f); w.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1.5, getZ(), 50, .5, .4, .5, .35); for (LivingEntity e : foes(w, 6)) { Vec3 d = e.position().subtract(position()).multiply(1, 0, 1); if (d.length() < 5) shove(e, d.lengthSqr() < .01 ? look() : d.normalize().scale(.6).add(0, .2, 0)); }
                for (BlockPos at : lights) { w.sendParticles(ParticleTypes.LARGE_SMOKE, at.getX() + .5, at.getY() + .7, at.getZ() + .5, 8, .1, .2, .1, .02); w.destroyBlock(at, true, this); } lights.clear(); }
        } else if (m == TOSS) {
            if (t != null) face(t.position(), 12); if ((k == 10 || share() < .5 && (k == 14 || k == 18)) && t != null) { Vec3 at = k == 10 ? t.position() : t.position().add(scatter(3)); lob(w, new Vec3(at.x, floor(w, at), at.z), 1.5, 13, 1, ParticleTypes.CRIT, null); playSound(SoundEvents.SNOWBALL_THROW, 1.5f, .6f); }
        } else if (m == SNEAKOFF) {                                   // down one hole and up another, behind you
            if (k < 12 && k % 3 == 0) { dust(w, position(), 20, .5); playSound(SoundEvents.GRAVEL_BREAK, 1.5f, .9f); }
            if (k == 14 && t != null) { Vec3 back = Vec3.directionFromRotation(0, t.getYRot()).scale(-2.2); double y = Place.search(w, t.position().add(back), 2, 3); to = Double.isNaN(y) ? position() : new Vec3(t.getX() + back.x, y, t.getZ() + back.z); mark(w, to, 1.9, 18); }
            if (k > 14 && k < 32 && k % 4 == 0) w.sendParticles(ParticleTypes.POOF, to.x, to.y + .1, to.z, 6, .4, .1, .4, .02);
            if (k == 24) snapTo(to.x, to.y, to.z, getYRot(), 0); if (k == 32) { strike(w, position(), 2, 1.3, .6); dust(w, position(), 40, .8); playSound(SoundEvents.GRAVEL_BREAK, 2, .6f); if (t != null) face(t.position(), 180); }
        }
    }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.FOX_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.FOX_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.FOX_DEATH; }
    @Override public float getVoicePitch() { return .7f; }
}
