package eternia.boss;

import eternia.model.Animated;
import eternia.model.Animator;
import eternia.vfx.SpellFx;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A cat that walks past twice. What no other beast does: everything happens again. Three seconds after each of its attacks
 * an echo of it makes the same one in the same place, and your blows land on it a second time as well. Meet both halves of
 * one attack, the real and the echo, and it trips over the difference. PROVISIONAL BALANCE.
 */
public final class DejaVu extends Boss {
    static final Move SWIPE = new Move("swipe", 20), POUNCE = new Move("pounce", 30), TAILS = new Move("tails", 24), YOWL = new Move("yowl", 36), DASH = new Move("dash", 22);
    private static final List<Move> MOVES = List.of(SWIPE, POUNCE, TAILS, YOWL, DASH);
    /** Ticks between a thing and its echo, how hard the echo hits, and how much of your blow lands again. */
    static final int AGAIN = 60; static final double FAINT = .7, TWICE = .3;
    private record Frame(Vec3 at, float yaw, int move) { }
    private record Blow(int at, float amount) { }
    private final ArrayDeque<Frame> past = new ArrayDeque<>();
    private final List<Blow> owed = new ArrayList<>();
    private final Map<UUID, Integer> met = new HashMap<>();
    private final Set<UUID> run = new HashSet<>();
    private Echo echo; private Vec3 to = Vec3.ZERO, heading = Vec3.ZERO; private int landed, serial, echoing = -1, falling;

    public DejaVu(EntityType<? extends Boss> type, Level level) { super(type, level); }
    /** The voice of a grown cat. */
    static net.minecraft.world.entity.animal.feline.CatSoundVariant.CatSoundSet cat() { return SoundEvents.CAT_SOUNDS.get(net.minecraft.world.entity.animal.feline.CatSoundVariants.SoundSet.CLASSIC).adultSounds(); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .3; }
    @Override protected double stroll() { return .1; }
    @Override protected double near() { return 2.8; }
    @Override protected float turn() { return 14; }

    /** Now, and again from the same spot three seconds later. */
    private void twice(ServerLevel w, double times, java.util.function.DoubleConsumer what) {
        int n = serial; what.accept(times); later(AGAIN, () -> { echoing = n; try { what.accept(times * FAINT); } finally { echoing = -1; } });
    }
    @Override protected void answered(ServerPlayer p, String how) {
        if (how.equals("smashed") || how.equals("broken")) return;
        if (echoing < 0) { met.put(p.getUUID(), serial); return; }
        if (Integer.valueOf(echoing).equals(met.remove(p.getUUID()))) later(1, () -> { stun(80); playSound(cat().hurtSound().value(), 2, .6f); });
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (source.getEntity() instanceof ServerPlayer && damageCooldownTime <= 10) owed.add(new Blow(tickCount + AGAIN, (float) (amount * TWICE * (stunned() ? soft : 1))));
        return amount;
    }
    @Override protected void always(ServerLevel w) {
        for (var it = owed.iterator(); it.hasNext(); ) { Blow b = it.next(); if (b.at > tickCount) continue; it.remove(); if (getTarget() != null || stunned()) { setHealth(Math.max(1, getHealth() - b.amount)); hurtTime = hurtDuration = 6; w.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1.6, getZ(), 24, .5, .6, .5, .1); w.sendParticles(ParticleTypes.ENCHANTED_HIT, getX(), getY() + 1.8, getZ(), 10, .5, .5, .5, .2); playSound(SoundEvents.AMETHYST_BLOCK_HIT, 1.2f, 1.4f); } }
        boolean on = getTarget() != null;
        if (on) { past.add(new Frame(position(), getYRot(), stunned() || now() == ARRIVE ? 0 : 1 + MOVES.indexOf(now()))); if (past.size() > AGAIN) follow(w, past.poll()); } else { past.clear(); vanish(); }
        int next = owed.size(); gauge(!on ? null : stunned() ? null : next > 0 ? "Your hits land again after 3 seconds" : "Everything it does happens twice. Dodge both!", next > 0 ? Math.max(0, (owed.getFirst().at - tickCount) / (double) AGAIN) : 1, BossEvent.BossBarColor.PURPLE);
        // The End is full of edges.
        falling = onGround() ? 0 : falling + 1; if (den != null && (getY() < den.y - 14 || falling > 30 && Double.isNaN(Place.search(w, position(), 1, 20)))) { falling = 0; setDeltaMovement(Vec3.ZERO); teleportTo(den.x, den.y, den.z); playSound(SoundEvents.ENDERMAN_TELEPORT, 2, .7f); }
    }
    private void follow(ServerLevel w, Frame f) {
        if (echo == null || echo.isRemoved()) { echo = DeepBosses.ECHO.get().create(w, EntitySpawnReason.EVENT); if (echo == null) return; echo.snapTo(f.at.x, f.at.y, f.at.z, f.yaw, 0); w.addFreshEntity(echo); }
        echo.seen = tickCount; echo.show(f.at, f.yaw, f.move, this);
    }
    private void vanish() { if (echo != null) { echo.discard(); echo = null; } }
    @Override protected void restart(ServerLevel w) { owed.clear(); met.clear(); past.clear(); vanish(); }
    @Override public void remove(RemovalReason why) { super.remove(why); vanish(); }
    @Override protected void tickDeath() { if (deathTime == 0) vanish(); super.tickDeath(); }

    private boolean solid(ServerLevel w, Vec3 at) { return !Double.isNaN(Place.search(w, at, 3, 6)); }
    @Override protected boolean step(ServerLevel w, Vec3 at, double speed) { if (onGround() && !solid(w, position().add(at.subtract(position()).multiply(1, 0, 1).normalize().scale(1.6)))) { face(at, turn()); halt(); return false; } return super.step(w, at, speed); }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        serial++; int roll = random.nextInt(100); boolean firm = solid(w, t.position());
        if (up > 3 || dist > 12) return firm && dist < 14 && up < 5 ? POUNCE : dist < 16 ? YOWL : null;
        if (dist > 4.5) return roll < 45 && firm ? POUNCE : roll < 80 && solid(w, ahead(5)) && solid(w, ahead(10)) ? DASH : YOWL;
        return roll < 50 ? SWIPE : roll < 75 ? TAILS : roll < 90 ? YOWL : firm ? POUNCE : SWIPE;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != POUNCE && m != DASH) halt();
        if (m == SWIPE) {
            if (k < 7 && t != null) face(t.position(), 14);
            if (k == 11) { Vec3 from = position(), look = look(); twice(w, 1, x -> { w.playSound(null, net.minecraft.core.BlockPos.containing(from), SoundEvents.PLAYER_ATTACK_SWEEP, getSoundSource(), 1.4f, 1.3f); w.sendParticles(ParticleTypes.SWEEP_ATTACK, from.x + look.x * 2.4, from.y + 1.2, from.z + look.z * 2.4, 3, .5, .2, .5, 0); for (LivingEntity e : near(w, from, 4)) if (e.position().subtract(from).multiply(1, 0, 1).normalize().dot(look) > .45) hit(w, e, x, .5); }); warn(w, from.add(look.scale(2.2)), 2.2); }
        } else if (m == POUNCE) {
            if (k < 10) { halt(); if (t != null) face(t.position(), 18); }
            if (k == 10) { to = t == null ? position() : t.position(); Vec3 d = to.subtract(position()).multiply(1, 0, 1); if (d.length() > 14) to = position().add(d.normalize().scale(14)); to = new Vec3(to.x, floor(w, to), to.z); landed = 0; mark(w, to, 2.8, 11); playSound(cat().hissSound().value(), 2, .6f); setDeltaMovement(0, .48, 0); }
            if (k > 10 && landed == 0) { Vec3 d = to.subtract(position()).multiply(1, 0, 1); int left = Math.max(1, 21 - k); setDeltaMovement(d.x / left, getDeltaMovement().y, d.z / left); if (k > 15 && onGround() || k >= 24) { landed = k; halt(); Vec3 at = position(); twice(w, 1.3, x -> { strike(w, at, 2.9, x, .6); w.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + .3, at.z, 50, 1.2, .2, 1.2, .2); dust(w, at, 50, 1.4); w.playSound(null, net.minecraft.core.BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE.value(), getSoundSource(), .7f, 1.4f); }); warn(w, at, 2.9); } }
            if (landed > 0) halt();
        } else if (m == TAILS) {
            if (k == 1) mark(w, position(), 4, 11);
            if (k == 12) { Vec3 at = position(); twice(w, 1, x -> { for (LivingEntity e : near(w, at, 4.2)) hit(w, e, x, 1); w.playSound(null, net.minecraft.core.BlockPos.containing(at), SoundEvents.PLAYER_ATTACK_SWEEP, getSoundSource(), 2, .7f); SpellFx.spawn(w, at.add(0, .5, 0), SpellFx.RING, 0xa85cf0, 4, 8, null, 0); }); warn(w, at, 4); }
        } else if (m == YOWL) {
            if (k == 5) playSound(cat().strayAmbientSound().value(), 3, .5f);
            if (k == 14) { Vec3 at = position(); twice(w, .8, x -> { ring(at, .4, 13, x, ParticleTypes.WITCH); w.playSound(null, net.minecraft.core.BlockPos.containing(at), cat().hurtSound().value(), getSoundSource(), 3, .4f); }); }
        } else if (m == DASH) {
            if (k < 8) { halt(); if (t != null) face(t.position(), 18); }
            if (k == 8) { heading = look(); run.clear(); Vec3 from = position(), dir = heading; line(w, from, dir, 11, 6); later(AGAIN - 2, () -> line(w, from, dir, 11, 8)); later(AGAIN + 6, () -> { echoing = serial; try { for (LivingEntity e : along(w, from, dir, 11, 1.2)) hit(w, e, 1.1 * FAINT, .6); } finally { echoing = -1; } }); playSound(SoundEvents.ENDERMAN_TELEPORT, 1.6f, .6f); }
            if (k >= 13 && k < 19 && solid(w, position().add(heading.scale(2)))) { rush(heading, 1.8); ram(w, run, 1.1, .6); w.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1, getZ(), 12, .5, .6, .5, .05); } else halt();
        }
    }
    /** Where the echo will strike shows shortly before it does. */
    private void warn(ServerLevel w, Vec3 at, double r) { later(AGAIN - 14, () -> mark(w, new Vec3(at.x, floor(w, at), at.z), r, 14)); }
    private List<LivingEntity> near(ServerLevel w, Vec3 at, double r) { var out = new ArrayList<LivingEntity>(); for (LivingEntity e : foes(w, at.distanceTo(position()) + r)) if (e.position().subtract(at).horizontalDistance() < r + e.getBbWidth() * .5 && Math.abs(e.getY() - at.y) < 2.6) out.add(e); return out; }

    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() { return cat().purreowSound().value(); }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return cat().hurtSound().value(); }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return cat().deathSound().value(); }
    @Override public float getVoicePitch() { return .5f; }

    /** What it did three seconds ago. A picture only: the blows are the cat's own. */
    public static final class Echo extends Entity implements Animated {
        private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(Echo.class, EntityDataSerializers.INT);
        private DejaVu of; int seen;
        public Echo(EntityType<? extends Echo> type, Level level) { super(type, level); noPhysics = true; setNoGravity(true); }
        void show(Vec3 at, float yaw, int move, DejaVu by) { of = by; setPos(at); setYRot(yaw); entityData.set(MOVE, move); }
        @Override public void tick() { super.tick(); if (level() instanceof ServerLevel w) { if (of == null || of.isRemoved() || of.isDeadOrDying() || of.tickCount - seen > 10) discard(); else if (tickCount % 3 == 0) w.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1.4, getZ(), 2, .5, .6, .5, 0); } }
        @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(MOVE, 0); }
        @Override public boolean hurtServer(ServerLevel w, DamageSource s, float amount) { return false; }
        @Override public boolean shouldBeSaved() { return false; }
        @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) { }
        @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) { }
        @Override public String modelNamespace() { return "eternia"; }
        @Override public String modelName() { return "boss/deja_vu"; }
        @Override public String texturePath() { return "textures/entity/boss/deja_vu_echo.png"; }
        @Override public String glowPath() { return "textures/entity/boss/deja_vu_echo.png"; }
        @Override public void animate(Animator.Layer body, float ticks) {
            body.speed(1, ticks); int m = entityData.get(MOVE); if (m > 0 && m <= MOVES.size()) { body.play(MOVES.get(m - 1).id(), ticks); return; }
            double dx = getX() - xo, dz = getZ() - zo; body.play(dx * dx + dz * dz > .0004 ? "walk" : "idle", ticks);
        }
    }
}
