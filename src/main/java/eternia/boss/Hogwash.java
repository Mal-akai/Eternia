package eternia.boss;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The Truffle Baron. What no other boss does: he eats in the middle of the fight and grows with every bite. Tests the dodge. */
public final class Hogwash extends Boss {
    private static final Move GORE = new Move("gore", 20), PAW = new Move("paw", 22), CHARGE = new Move("charge", 34), WALLOW = new Move("wallow", 40), SNACK = new Move("snack", 40);
    private static final List<Move> MOVES = List.of(GORE, PAW, CHARGE, WALLOW, SNACK);
    static final int FULL = 3;
    private final Set<UUID> run = new HashSet<>();
    private Vec3 heading = Vec3.ZERO; private Prop meal; private int since, hungry, stuck; private boolean missed;

    public Hogwash(EntityType<? extends Hogwash> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override public float modelScale() { return 1 + .1f * state(); }
    private double might() { return 1 + .15 * state(); }

    @Override protected void always(ServerLevel w) { gauge(getTarget() == null ? null : state() == 0 ? "Hungry" : "Truffles eaten: " + state() + " of " + FULL, state() / (double) FULL, BossEvent.BossBarColor.YELLOW); }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++;
        if (since > 3 && state() < FULL && props(w).isEmpty()) { since = 0; grow(w); }
        if (up > 3) return WALLOW;
        if (dist > 5) { int roll = random.nextInt(100); return roll < 40 ? PAW : roll < 60 ? WALLOW : null; }
        if (dist < 3.6) return random.nextInt(100) < 65 ? GORE : random.nextBoolean() ? PAW : WALLOW;
        return null;
    }
    /** A truffle comes up some way off, and he has smelled it. */
    private void grow(ServerLevel w) {
        for (int i = 0; i < 20; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = 6 + random.nextDouble() * 5; Vec3 q = position().add(Math.cos(a) * r, 0, Math.sin(a) * r); q = new Vec3(q.x, floor(w, q), q.z);
            if (Math.abs(q.y - getY()) > 2.5 || !w.getFluidState(net.minecraft.core.BlockPos.containing(q)).isEmpty() || !w.noCollision(new net.minecraft.world.phys.AABB(q.x - .6, q.y + .1, q.z - .6, q.x + .6, q.y + 1.4, q.z + .6))) continue;
            meal = prop(w, LandBosses.truffle, q); hungry = 0; dust(w, q, 40, .6); playSound(SoundEvents.HOGLIN_AMBIENT, 2, .5f); return;
        }
    }
    @Override protected void fight(ServerLevel w, LivingEntity t) {
        if (meal != null && !meal.isAlive()) meal = null;
        if (meal != null && ++hungry > 30 && hungry < 240) {                       // dinner first
            if (meal.position().subtract(position()).horizontalDistance() < 2.6) { begin(SNACK); return; }
            step(w, meal.position(), .24); return;
        }
        super.fight(w, t);
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != CHARGE) halt();
        if (m == GORE) { if (k < 6 && t != null) face(t.position(), 14); if (k == 11) { playSound(SoundEvents.HOGLIN_ATTACK, 1.6f, .8f); sweep(w, 3.6 + .3 * state(), 60, might(), .8); } }
        else if (m == PAW) {
            if (k < 15 && t != null) face(t.position(), 14);
            if (k % 5 == 0) { dust(w, ahead(1.2), 14, .5); playSound(SoundEvents.HOGLIN_ANGRY, 1.2f, .6f + k * .02f); }
            if (k == 15) { heading = look(); line(w, position(), heading, 20, 10); }
        }
        else if (m == CHARGE) {
            Vec3 was = position(); rush(heading, .82); dust(w, position(), 6, .8); if (k % 3 == 0) playSound(SoundEvents.RAVAGER_STEP, 1.4f, 1);
            ram(w, run, 1.4 * might(), 1.2);
            if (missed) { crash(w, SoundEvents.MUD_FALL); return; }
            stuck = k > 3 && horizontalCollision && was.subtract(xo, getY(), zo).horizontalDistance() < .3 ? stuck + 1 : 0; if (stuck > 1) { crash(w, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR); return; }
            if (Double.isNaN(Place.search(w, ahead(2.2), 4, 6)) || Double.isNaN(Place.search(w, ahead(3.4), 4, 6))) {  // a cliff
                halt(); begin(NONE); wait = 20; }
        }
        else if (m == WALLOW) { if (k >= 10 && k <= 30 && k % 5 == 0) { playSound(SoundEvents.MUD_BREAK, 2, .6f); for (LivingEntity e : foes(w, 22)) lob(w, new Vec3(e.getX(), floor(w, e.position()), e.getZ()).add(k == 10 ? Vec3.ZERO : scatter(2.6)), 1.8, 20, .6 * might(), new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState()), null); } }
        else if (m == SNACK) {
            if (meal == null || !meal.isAlive()) { meal = null; begin(NONE); wait = 10; return; }
            face(meal.position(), 20); if (k % 6 == 0) { playSound(SoundEvents.GENERIC_EAT.value(), 2, .6f); dust(w, meal.position(), 12, .4); }
            if (k == 30) { meal.discard(); meal = null; state(Math.min(FULL, state() + 1)); setHealth(Math.min(getMaxHealth(), getHealth() + getMaxHealth() * .04f)); playSound(SoundEvents.PLAYER_BURP, 2, .5f); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 2, getZ(), 20, 1, .6, 1, 0); }
        }
    }
    @Override protected void ended(ServerLevel w, Move m) { if (m == PAW) { run.clear(); missed = false; stuck = 0; begin(CHARGE); playSound(SoundEvents.HOGLIN_ANGRY, 2, .5f); } else if (m == CHARGE) halt(); }
    /** He hit something harder than himself, or nothing at all, and all he ate comes up again. */
    private void crash(ServerLevel w, net.minecraft.sounds.SoundEvent noise) {
        halt(); playSound(noise, 2, .6f); dust(w, ahead(1.4), 60, 1);
        if (state() > 0) { LandBosses.bits(w, ahead(1.5).add(0, .6, 0), Blocks.ROOTED_DIRT, 50, .6); state(0); }
        stun(90);
    }
    @Override protected void answered(ServerPlayer p, String how) { if (now() == CHARGE && how.equals("dodge")) missed = true; }
    @Override protected void restart(ServerLevel w) { state(0); meal = null; since = 0; }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() { return SoundEvents.HOGLIN_AMBIENT; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.HOGLIN_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.HOGLIN_DEATH; }
    @Override public float getVoicePitch() { return .6f; }
}
