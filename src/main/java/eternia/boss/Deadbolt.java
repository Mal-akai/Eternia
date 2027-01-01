package eternia.boss;

import eternia.combat.Guard;
import eternia.model.Animator;
import eternia.model.Pose;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A pangolin that is a safe. What no other beast does: it can only be opened. Four padlocks take most of every blow; a heavy
 * strike or a plunge bursts one at once, other blows wear one down. With all four off, its plates swing open for a while.
 */
public final class Deadbolt extends Boss {
    private static final Move KEY = new Move("key", 26), TAIL = new Move("tail", 32), HAMMER = new Move("hammer", 38), CURL = new Move("curl", 18), ROLL = new Move("roll", 90), UNCURL = new Move("uncurl", 14), LOCKIN = new Move("lockin", 46), RELOCK = new Move("relock", 32);
    private static final List<Move> MOVES = List.of(KEY, TAIL, HAMMER, CURL, ROLL, UNCURL, LOCKIN, RELOCK);
    /** What gets through while a lock holds, what wears a lock down, and how long it lies open. */
    static final float THROUGH = .2f; static final double LOCK = 35; static final int OPEN = 170;
    /** {@link #state}: one bit for each open lock, and whether it is asleep. */
    private static final int ALL = 15, ASLEEP = 16;

    private double strain; private int bounces, rolled, locked; private Vec3 heading = Vec3.ZERO; private final Set<UUID> rammed = new HashSet<>();
    private Vec3 pen; private int penned; private final Set<UUID> inside = new HashSet<>();

    public Deadbolt(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double range() { return 0; }
    int open() { return Integer.bitCount(state() & ALL); }

    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (stunned()) return amount;
        if (now() == ROLL) { playSound(SoundEvents.SHIELD_BLOCK.value(), 1, .7f); return 0; }
        String kind = Guard.kind(source);
        if (kind.equals("heavy") || kind.equals("plunge") || (strain += amount) >= LOCK * crowd()) burst(w);
        else { playSound(SoundEvents.CHAIN_HIT, 1.4f, .7f); w.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1.6, getZ(), 6, .8, .4, .8, .1); }
        return amount * THROUGH;
    }
    /** One lock less. The last one opens it up. */
    private void burst(ServerLevel w) {
        strain = 0; int s = state(); for (int i = 0; i < 4; i++) if ((s & 1 << i) == 0) { state(s | 1 << i); break; }
        playSound(SoundEvents.ANVIL_LAND, 1, 1.5f); w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GOLD_BLOCK.defaultBlockState()), getX(), getY() + 1.8, getZ(), 30, .8, .4, .8, .1);
        if (open() == 4) { pen = null; stun(OPEN); playSound(SoundEvents.VAULT_OPEN_SHUTTER, 2, .7f); }
    }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (pen == null && tickCount > locked && dist < 7) return LOCKIN;
        if (tickCount > rolled && dist > 3 && random.nextInt(3) > 0) return CURL;
        if (dist > near() + 3.5) return tickCount > rolled ? CURL : null;
        if (dist > near() + .8) return KEY;
        return switch (random.nextInt(3)) { case 0 -> KEY; case 1 -> TAIL; default -> HAMMER; };
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != ROLL) halt();
        if (m == KEY) {
            if (k < 8 && t != null) face(t.position(), 10);
            if (k == 8) line(w, position(), look(), 7, 6);
            if (k == 14) { playSound(SoundEvents.TRIDENT_THROW.value(), 1.6f, .8f); for (LivingEntity e : along(w, position(), look(), 7, .8)) hit(w, e, 1.1, .4); }
        } else if (m == TAIL) { if (k < 8 && t != null) face(t.position(), 8); if (k == 19) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6f, .5f); sweep(w, 5, 120, 1, .8); } }
        else if (m == HAMMER) {
            if (k < 14 && t != null) face(t.position(), 8);
            if (k == 10) mark(w, ahead(3.2), 2.8, 14);
            if (k == 24) { Vec3 at = ahead(3.2); strike(w, at, 2.8, 1.5, .5); dust(w, at, 50, 1.4); shake(w, 1, 0xffd080); playSound(SoundEvents.ANVIL_LAND, 1.2f, .5f); ring(at, .4, 7, .6, ParticleTypes.CRIT); }
        } else if (m == CURL) { if (t != null) face(t.position(), 20); if (k == 10) { heading = look(); line(w, position(), heading, 14, 10); } }
        else if (m == ROLL) roll(w, k, t);
        else if (m == LOCKIN) {
            if (k == 2 && t != null) { pen = t.position(); mark(w, pen, 5.5, 18); playSound(SoundEvents.CHAIN_PLACE, 2, .6f); }
            if (k == 20 && pen != null) { penned = tickCount + 90; locked = tickCount + 420; inside.clear(); for (LivingEntity e : foes(w, 16)) if (e.position().subtract(pen).horizontalDistance() < 5.5) inside.add(e.getUUID()); playSound(SoundEvents.VAULT_CLOSE_SHUTTER, 2, .6f); }
        } else if (m == RELOCK && k % 7 == 5) { int s = state() & ALL; if (s != 0) { state(state() & ~Integer.highestOneBit(s)); playSound(SoundEvents.CHAIN_PLACE, 2, 1); } }
    }
    private void roll(ServerLevel w, int k, LivingEntity t) {
        if (k == 1) { bounces = 0; rammed.clear(); rolled = tickCount + 200; }
        boolean edge = cliff(w, position().add(heading.scale(2.2)));      // a cliff turns it round like a wall does
        if (edge) halt(); else rush(heading, .62);
        setYRot((float) Math.toDegrees(Math.atan2(heading.z, heading.x)) - 90); ram(w, rammed, 1.3, .9);
        if (k % 3 == 0) { dust(w, position(), 8, .8); playSound(SoundEvents.STONE_HIT, 1.2f, .5f); }
        if (k < 3) return;
        boolean wall = horizontalCollision || edge, far = k % 28 == 0;
        if (!wall && !far) return;
        if (wall) { playSound(SoundEvents.ANVIL_LAND, .8f, .7f); shake(w, 1, 0xffd080); }
        if (++bounces > 2 || t == null) { begin(UNCURL); return; }
        rammed.clear(); heading = t.position().subtract(position()).multiply(1, 0, 1).normalize(); line(w, position(), heading, 14, 8);
    }
    @Override protected void ended(ServerLevel w, Move m) {
        if (m == CURL) begin(ROLL); else if (m == ROLL) begin(UNCURL); else if (m == STUNNED) { if (open() > 0) begin(RELOCK); } else if (m == RELOCK) { state(state() & ~ALL); strain = 0; }
    }
    @Override protected void always(ServerLevel w) {
        boolean sleeps = kept() && getTarget() == null && now() == NONE && den.subtract(position()).horizontalDistance() < 1.6;
        if (sleeps != ((state() & ASLEEP) != 0)) state(sleeps ? state() | ASLEEP : state() & ~ASLEEP);
        if (sleeps && tickCount % 40 == 0) playSound(SoundEvents.CHAIN_STEP, .7f, .5f);
        if (getTarget() == null) gauge(null, 0, null);
        else if (stunned()) gauge("Wide open!", 1, BossEvent.BossBarColor.GREEN);
        else gauge("Locks left: " + (4 - open()) + ". A heavy strike opens one", (4 - open() - strain / (LOCK * crowd())) / 4, BossEvent.BossBarColor.YELLOW);
        if (pen != null) pen(w);
    }
    /** The ring of chains: who is in it stays in it. */
    private void pen(ServerLevel w) {
        if (penned == 0) return;
        if (tickCount > penned) { pen = null; penned = 0; return; }
        if (tickCount % 3 == 0) for (int i = 0; i < 28; i++) { double a = (i + tickCount * .05) / 28. * Math.PI * 2; w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.IRON_CHAIN.defaultBlockState()), pen.x + Math.cos(a) * 5.5, pen.y + .3 + (i % 3) * .6, pen.z + Math.sin(a) * 5.5, 1, 0, .1, 0, 0); }
        for (LivingEntity e : foes(w, 24)) {
            Vec3 off = e.position().subtract(pen).multiply(1, 0, 1); double d = off.length();
            if (d > 9) inside.remove(e.getUUID()); else if (d > 5.1 && inside.contains(e.getUUID())) { Vec3 v = e.getDeltaMovement(), in = off.normalize().scale(-.35); e.setDeltaMovement(in.x, v.y, in.z); shove(e, Vec3.ZERO); }
        }
    }
    private boolean kept() { return asleep; }
    private boolean asleep;
    @Override public void hold(Vec3 home, double leash) { super.hold(home, leash); asleep = true; }
    @Override protected void begun(ServerLevel w, LivingEntity by) { if ((state() & ASLEEP) != 0) { state(0); begin(UNCURL); } locked = Math.max(locked, tickCount + 100); rolled = tickCount + 80; }
    @Override protected void restart(ServerLevel w) { state(0); strain = 0; pen = null; penned = 0; }
    @Override public void animate(Animator.Layer body, float ticks) { if ((state() & ASLEEP) != 0 && deathTime == 0) { body.speed(1, ticks); body.play("asleep", ticks); } else super.animate(body, ticks); }
    @Override public void bend(Pose pose, float partial) { for (int i = 0; i < 4; i++) if ((state() & 1 << i) != 0) { int b = pose.bone("lock" + i); if (b >= 0) pose.setScale(b, 0, 0, 0); } }
    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) { super.addAdditionalSaveData(out); out.putBoolean("Sleeps", asleep); }
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) { super.readAdditionalSaveData(in); asleep = in.getBooleanOr("Sleeps", false); }
}
