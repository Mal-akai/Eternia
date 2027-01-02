package eternia.boss;

import eternia.model.Pose;
import eternia.power.Element;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The rooster off the spire. What no other beast does: the arrow through him tells where the storm goes. It spins, stops at
 * one of the four winds, and lightning takes that whole side and its neighbours. Only the far end of the arrow is safe, and
 * when nobody is anywhere else the lightning has only him to strike.
 */
public final class Weathercock extends Boss {
    private static final Move PECK = new Move("peck", 24), KICK = new Move("kick", 30), CROW = new Move("crow", 34), FEATHERS = new Move("feathers", 30), VANE = new Move("vane", 70);
    private static final List<Move> MOVES = List.of(PECK, KICK, CROW, FEATHERS, VANE);
    /** Ticks into the move when the arrow stops and when the storm strikes, ticks between two storms, how far it reaches, and how wide the safe side is to either hand. */
    static final int STOPS = 20, STRIKES = 56, NEXT = 260; static final double REACH = 14, SAFE = 50;

    private int storm; private Vec3 to = Vec3.ZERO; private final Set<UUID> hitBy = new HashSet<>();

    public Weathercock(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double range() { return 0; }
    @Override protected int rest() { return 13; }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { return source.is(DamageTypes.LIGHTNING_BOLT) ? 0 : amount; }
    /** Where the arrow points, or null while it spins or sleeps. */
    Direction points() { return state() == 0 ? null : Direction.from2DDataValue(state() - 1); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (tickCount > storm && dist < 10) return VANE;
        if (dist > 8 || up > 3) return random.nextInt(3) == 0 && up < 4 ? KICK : FEATHERS;
        if (dist > near() + 1.2) return switch (random.nextInt(4)) { case 0 -> KICK; case 1 -> FEATHERS; default -> null; };
        return switch (random.nextInt(6)) { case 0 -> CROW; case 1, 2 -> KICK; default -> PECK; };
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != KICK) halt();
        if (m == PECK) { if (t != null && k < 8) face(t.position(), 9); if (k == 11) { playSound(SoundEvents.COPPER_HIT, 2, .7f); sweep(w, 4.4, 45, 1.25, .4); } }
        else if (m == CROW) { if (k == 14) { playSound(SoundEvents.PARROT_IMITATE_PHANTOM, 3, .7f); playSound(SoundEvents.BELL_BLOCK, 2, 1.3f); ring(position(), .42, 13, .9, ParticleTypes.CLOUD); } }
        else if (m == FEATHERS) {
            if (t != null && k < 11) face(t.position(), 9);
            if (k == 6) for (int i = -2; i <= 2; i++) line(w, position().add(0, .4, 0), Vec3.directionFromRotation(0, getYRot() + i * 16), 16, 9);
            if (k == 15) { playSound(SoundEvents.COPPER_BREAK, 2, 1.2f); playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6f, 1.2f); var cut = new HashSet<UUID>(); for (int i = -2; i <= 2; i++) { Vec3 d = Vec3.directionFromRotation(0, getYRot() + i * 16); for (int j = 2; j < 32; j++) { Vec3 q = position().add(d.scale(j * .5)); w.sendParticles(ParticleTypes.WAX_ON, q.x, q.y + .9, q.z, 1, .05, .05, .05, 0); } for (LivingEntity e : along(w, position(), d, 16, .7)) if (cut.add(e.getUUID())) hit(w, e, .9, .2); } }
        } else if (m == KICK) {
            if (k == 2 && t != null) { Vec3 at = t.position(); to = new Vec3(at.x, floor(w, at), at.z); mark(w, to, 2.6, 14); hitBy.clear(); }
            if (k < 7) { halt(); face(to, 20); }
            if (k == 7) { Vec3 d = to.subtract(position()); double l = Math.max(.01, d.horizontalDistance()), s = Math.min(l, 12) / l / 9; setDeltaMovement(d.x * s, .5 + Math.max(0, d.y) * .06, d.z * s); playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.4f, 1.3f); }
            else if (k > 7 && k < 16) ram(w, hitBy, 1.1, .6);
            if (k == 16) { strike(w, position(), 2.4, .7, .4); dust(w, position(), 30, 1.2); playSound(SoundEvents.COPPER_PLACE, 2, .6f); }
            if (k > 16) halt();
        } else vane(w, k);
    }
    private void vane(ServerLevel w, int k) {
        if (k < STOPS) { if (k % 3 == 0) playSound(SoundEvents.COPPER_STEP, 1.5f, 1.6f - k * .03f); return; }
        if (k == STOPS) { state(1 + random.nextInt(4)); playSound(SoundEvents.BELL_BLOCK, 3, .8f); line(w, position(), Vec3.atLowerCornerOf(points().getUnitVec3i()), REACH, STRIKES - STOPS); }
        Direction d = points(); if (d == null) return; Vec3 dir = Vec3.atLowerCornerOf(d.getUnitVec3i());
        if (k < STRIKES && k % 2 == 0) for (int i = 0; i < 9; i++) {
            double a = (random.nextDouble() * 2 - 1) * SAFE, r = 2 + random.nextDouble() * 7; Vec3 q = position().add(dir.scale(-r).yRot((float) Math.toRadians(a))); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, q.x, floor(w, q) + .2, q.z, 1, 0, 0, 0, 0);
            a = (random.nextDouble() * 2 - 1) * (180 - SAFE); r = 2 + random.nextDouble() * (REACH - 2); q = position().add(dir.scale(r).yRot((float) Math.toRadians(a))); w.sendParticles(ParticleTypes.ELECTRIC_SPARK, q.x, floor(w, q) + .2, q.z, 1, 0, .1, 0, 0);
        }
        if (k != STRIKES) return;
        for (int i = -1; i <= 1; i++) { Vec3 q = position().add(dir.yRot((float) Math.toRadians(i * 70)).scale(6 + random.nextDouble() * 4)); Kettledrum.bolt(w, new Vec3(q.x, floor(w, q), q.z)); }
        boolean near = false, all = true;
        for (LivingEntity e : foes(w, REACH)) {
            Vec3 by = e.position().subtract(position()).multiply(1, 0, 1); if (by.length() > REACH) continue; near = true;
            if (!safe(by, dir)) { all = false; harm(w, e, 1.5, Element.LIGHTNING); shove(e, dir.scale(.9).add(0, .35, 0)); }
        }
        if (near && all) { Kettledrum.bolt(w, position()); stun(100); }
    }
    /** Whether somebody over there stands behind the feathers of the arrow. */
    static boolean safe(Vec3 by, Vec3 arrow) { return by.lengthSqr() < .01 || by.normalize().dot(arrow) < -Math.cos(Math.toRadians(SAFE)); }
    @Override protected void ended(ServerLevel w, Move m) { if (m == VANE) storm = tickCount + NEXT; }
    @Override protected void always(ServerLevel w) {
        if (now() != VANE) { if (state() != 0) { state(0); storm = Math.max(storm, tickCount + NEXT); } gauge(null, 0, null); return; }
        Direction d = points(); if (d == null) gauge("The arrow is spinning. Where will it stop?", ticksIn() / (double) STOPS, BossEvent.BossBarColor.BLUE);
        else gauge("Lightning to the " + d.getName().toUpperCase(java.util.Locale.ROOT) + "! Run behind the arrow's feathers", (STRIKES - ticksIn()) / (double) (STRIKES - STOPS), BossEvent.BossBarColor.YELLOW);
    }
    /** From his perch down to whoever woke him. */
    @Override protected void begun(ServerLevel w, LivingEntity by) { storm = tickCount + 120; if (getY() - by.getY() > 3 || getY() - Place.floor(w, position().add(7, 0, 0), 2, 24) > 5) land(w, by); }
    private void land(ServerLevel w, LivingEntity by) {
        for (int i = 0; i < 60; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = i < 30 ? 3 + random.nextDouble() * 3 : 6 + random.nextDouble() * 9; Vec3 c = i < 30 ? by.position() : position(), q = c.add(Math.cos(a) * r, 0, Math.sin(a) * r); q = new Vec3(q.x, Place.floor(w, q, 4, 28), q.z);
            if (getY() - q.y < 5 && getY() - by.getY() < 3 || q.distanceTo(den) > 30 || !w.getFluidState(net.minecraft.core.BlockPos.containing(q)).isEmpty() || !w.noCollision(this, getBoundingBox().move(q.subtract(position())).deflate(.1, 0, .1).move(0, .05, 0))) continue;
            w.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1, getZ(), 40, .8, 1, .8, .1); playSound(SoundEvents.PARROT_IMITATE_PHANTOM, 3, .8f); teleportTo(q.x, q.y, q.z); begin(ARRIVE); return;
        }
    }
    @Override protected void arriving(ServerLevel w, int k) { if (k < 22 && k % 5 == 1) playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.4f, 1.3f); if (k == 21) { dust(w, position(), 50, 1.4); playSound(SoundEvents.COPPER_PLACE, 2, .5f); } }
    /** Back up to where he keeps watch. */
    @Override protected void restart(ServerLevel w) { state(0); storm = 0; if (den != null && position().distanceTo(den) > 3) { teleportTo(den.x, den.y, den.z); begin(ARRIVE); } }

    @Override public void bend(Pose pose, float partial) {
        int v = pose.bone("vane"); if (v < 0) return;
        if (now() == VANE && state() == 0) pose.setRotY(v, (tickCount + partial) * .9f);
        else if (points() != null) pose.setRotY(v, (float) Math.toRadians(net.minecraft.util.Mth.wrapDegrees(net.minecraft.util.Mth.rotLerp(partial, yBodyRotO, yBodyRot) - points().toYRot())));
    }
}
