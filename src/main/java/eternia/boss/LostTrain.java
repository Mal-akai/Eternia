package eternia.boss;

import eternia.power.Element;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A ghost train that has forgotten where it was going. What no other beast does: it runs by the rules of the railway. Before each
 * run of its express a signal stands beside the track, and struck to red in time it stops the train dead. PROVISIONAL BALANCE.
 */
public final class LostTrain extends Boss {
    static final Move EXPRESS = new Move("express", 112), WHISTLE = new Move("whistle", 48), COAL = new Move("coal", 40), STEAM = new Move("steam", 38), BUMP = new Move("bump", 28);
    private static final List<Move> MOVES = List.of(EXPRESS, WHISTLE, COAL, STEAM, BUMP);
    /** Ticks of one run, and after how many of them it starts to move. */
    static final int RUN = 37, LEAVES = 23;
    private int next; private double length; private boolean stopped; private Vec3 heading = Vec3.ZERO; private final Set<UUID> hit = new HashSet<>();

    public LostTrain(EntityType<? extends Boss> type, Level level) { super(type, level); soft = 1.8; }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .26; }
    @Override protected int rest() { return share() < .5 ? 10 : 14; }
    @Override protected void begun(ServerLevel w, LivingEntity by) { next = tickCount + 120; }

    @Override protected void smashed(ServerLevel w, Prop prop, LivingEntity by) {
        w.sendParticles(ParticleTypes.LAVA, prop.getX(), prop.getY() + 2, prop.getZ(), 20, .2, .3, .2, 0); if (now() != EXPRESS) return;
        for (Prop p : props(w)) p.discard(); halt(); playSound(SoundEvents.ANVIL_LAND, 3, .5f); w.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 1, getZ(), 50, 1.4, .4, 1.4, .03); later(1, () -> stun(120)); next = tickCount + 420;
    }
    @Override protected void always(ServerLevel w) {
        if (now() != EXPRESS) for (Prop p : props(w)) p.discard(); int left = next - tickCount;
        gauge(getTarget() == null || stunned() ? null : now() == EXPRESS ? "All aboard! Hit the signal beside the track" : left > 0 ? "It is building up steam" : "Mind the gap!", now() == EXPRESS ? 1 - ticksIn() / 112. : Math.max(0, Math.min(1, 1 - left / 300.)), now() == EXPRESS ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.BLUE);
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); if (tickCount > next && dist < 20 && up < 4) { next = tickCount + 112 + (share() < .5 ? 200 : 300); return EXPRESS; }
        if (up > 4 || dist > 9) return dist < 20 && (up > 4 || roll < 55) ? COAL : null;
        if (dist > 5) return roll < 30 ? COAL : roll < 65 ? WHISTLE : null;
        return roll < 42 ? BUMP : roll < 74 ? STEAM : WHISTLE;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m == EXPRESS) {
            int run = k % RUN;
            if (run == 1) {
                for (Prop p : props(w)) p.discard(); if (k > RUN * 3 || t == null) return; stopped = false; hit.clear(); heading = t.position().subtract(position()).multiply(1, 0, 1); double dist = heading.length(); heading = dist < .1 ? look() : heading.normalize(); length = Math.min(24, dist + 9); setYRot((float) Math.toDegrees(Math.atan2(heading.z, heading.x)) - 90);
                line(w, position(), heading, length, LEAVES); Vec3 off = heading.yRot((float) Math.PI / 2).scale(3); mark(w, position().add(heading.scale(Math.max(3, dist))), 2, LEAVES);
                for (int side : random.nextBoolean() ? new int[]{1, -1} : new int[]{-1, 1}) { Vec3 at = position().add(heading.scale(Math.max(3, dist + 1))).add(off.scale(side)); double y = Place.search(w, at, 3, 4); if (Double.isNaN(y)) continue; prop(w, DeepBosses.RAIL_SIGNAL, new Vec3(at.x, y, at.z)); break; }
                playSound(SoundEvents.BELL_BLOCK, 3, .8f); playSound(SoundEvents.GHAST_WARN, 2, .5f);
            }
            if (run < LEAVES) { halt(); face(position().add(heading.scale(5)), 30); if (run % 6 == 0) { playSound(SoundEvents.BLAZE_SHOOT, 1, .5f); w.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 4.5, getZ(), 5, .2, .2, .2, .02); } return; }
            if (stopped || cliff(w, position().add(heading.scale(3)))) { stopped = true; halt(); return; }
            rush(heading, Math.min(1.7, length / (RUN - LEAVES - 1))); ram(w, hit, 1.5, 1.6); w.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + .3, getZ(), 8, 1, .1, 1, .02); if (run % 4 == 0) playSound(SoundEvents.MINECART_RIDING, 2, .6f);
            if (horizontalCollision) { stopped = true; dust(w, position().add(heading.scale(2)), 60, 1.5); playSound(SoundEvents.ANVIL_LAND, 2, .6f); }
            return;
        }
        halt();
        if (m == WHISTLE) {
            if (k == 12 || k == 22 || k == 32) { ring(position(), .42, 13, .95, ParticleTypes.SOUL_FIRE_FLAME); playSound(SoundEvents.GHAST_SCREAM, 2, .5f + k * .01f); }
        } else if (m == COAL) {
            if (t != null) face(t.position(), 8);
            if ((k == 7 || k == 16 || k == 25) && t != null) { Vec3 at = k == 7 ? t.position() : t.position().add(scatter(2.5)); lob(w, new Vec3(at.x, floor(w, at), at.z), 2, 15, 1, ParticleTypes.LAVA, q -> { for (LivingEntity e : foes(w, 30)) if (e.distanceToSqr(q) < 4) e.igniteForSeconds(2); }); playSound(SoundEvents.DISPENSER_LAUNCH, 2, .6f); }
        } else if (m == STEAM) {                                      // out to both sides: stand before it or behind it
            Vec3 side = look().yRot((float) Math.PI / 2); if (k == 3) { line(w, position(), side, 7, 10); line(w, position(), side.scale(-1), 7, 10); playSound(SoundEvents.FIRE_EXTINGUISH, 2, .5f); }
            if (k >= 13 && k <= 22) { for (int s = -1; s < 2; s += 2) for (int i = 0; i < 6; i++) { Vec3 from = position().add(look().scale(random.nextDouble() * 3.6 - 1.8)).add(0, .7, 0); w.sendParticles(ParticleTypes.CLOUD, from.x, from.y, from.z, 0, side.x * s, .05, side.z * s, .8); }
                if (k % 6 == 1) { playSound(SoundEvents.FIRE_EXTINGUISH, 3, .7f); for (int s = -1; s < 2; s += 2) for (LivingEntity e : along(w, position(), side.scale(s), 7, 2)) harm(w, e, .9, Element.FIRE); } }
        } else if (m == BUMP) {
            if (k < 9 && t != null) face(t.position(), 14); if (k == 3) mark(w, position().add(look().scale(3.4)), 2.4, 10);
            if (k >= 11 && k <= 13 && !cliff(w, position().add(look().scale(3)))) rush(look(), .5); if (k == 13) { sweep(w, 5.4, 50, 1.4, 1.6); playSound(SoundEvents.ANVIL_LAND, 2, .7f); dust(w, position().add(look().scale(3)), 40, 1); }
        }
    }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.BLAZE_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.IRON_GOLEM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.GHAST_DEATH; }
    @Override public float getVoicePitch() { return .5f; }
}
