package eternia.boss;

import eternia.model.Animator;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The Tower of Stones. What no other boss does: pieces can be knocked out of him, and he puts them back. Tests the heavy strike. State = stones he has lost. */
public final class Wobbly extends Boss {
    private static final Move TOPPLE = new Move("topple", 60), TOSS = new Move("toss", 30), SPIN = new Move("spin", 44), STOMP = new Move("stomp", 28), RESTACK = new Move("restack", 60);
    private static final List<Move> MOVES = List.of(TOPPLE, TOSS, SPIN, STOMP, RESTACK);
    static final int STONES = 5;
    /** What a blow does with one, two... five stones left, how much health costs him a stone by itself, and ticks of peace before he stacks up. */
    private static final float[] DOES = {1.25f, 1.1f, .9f, .75f, .6f}; static final double CHIP = .2; static final int PEACE = 260;
    private double worn; private int peace;

    public Wobbly(EntityType<? extends Wobbly> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    int stones() { return Math.max(1, STONES - state()); }
    @Override public void animateHead(Animator.Layer head, float ticks) { head.play("stack" + stones(), ticks); }
    @Override protected EntityDimensions getDefaultDimensions(Pose pose) { var d = super.getDefaultDimensions(pose); return state() == 0 ? d : EntityDimensions.scalable(d.width(), d.height() - .55f * state()).withEyeHeight((d.height() - .55f * state()) * .8f); }
    @Override protected double pace() { return .14 + .035 * state(); }
    @Override protected int rest() { return 22 - 3 * state(); }

    @Override protected void always(ServerLevel w) { if (getTarget() != null) peace++; gauge(getTarget() == null ? null : "Stones: " + stones() + " of " + STONES, stones() / (double) STONES, BossEvent.BossBarColor.WHITE); }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (state() > 0 && peace > PEACE) return RESTACK;
        if (up > 3 || dist > 9) return TOSS;
        int roll = random.nextInt(100);
        if (dist < 3.4) return roll < 40 ? SPIN : roll < 70 ? STOMP : TOPPLE;
        if (dist < reach() + 1) return roll < 55 ? TOPPLE : roll < 75 ? TOSS : null;
        return roll < 20 ? TOSS : null;
    }
    private double reach() { return 2.2 + stones(); }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == TOPPLE) {
            if (k < 12 && t != null) face(t.position(), 9);
            if (k == 12) { line(w, position(), look(), reach(), 10); playSound(SoundEvents.GRINDSTONE_USE, 1.5f, .5f); }
            if (k == 22) { playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2, .6f); shake(w, 2, 0xdfffee); Vec3 d = look(); for (double r = 1; r < reach(); r++) dust(w, ahead(r), 20, .8); for (LivingEntity e : along(w, position(), d, reach(), 1)) crush(w, e, 1.5, .5); }
        }
        else if (m == TOSS) {
            if (t != null) face(t.position(), 10);
            if (k == 14) { playSound(SoundEvents.STONE_BREAK, 2, .5f); for (LivingEntity e : foes(w, 24)) for (int i = 0; i < 2; i++) lob(w, new Vec3(e.getX(), floor(w, e.position()), e.getZ()).add(i == 0 ? Vec3.ZERO : scatter(3)), 2, 20 + i * 6, .9, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), q -> w.playSound(null, net.minecraft.core.BlockPos.containing(q), SoundEvents.STONE_BREAK, getSoundSource(), 1.5f, .6f)); }
        }
        else if (m == SPIN) {
            if (k == 2) mark(w, position(), 3.8, 12);
            if (k > 8 && k < 40 && t != null) step(w, t.position(), .1);
            if (k == 14 || k == 24 || k == 34) { playSound(SoundEvents.GRINDSTONE_USE, 1.4f, .7f); playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, .5f); strike(w, position().add(0, 1, 0), 3.8, .7, .5); }
        }
        else if (m == STOMP) { if (k == 15) { playSound(SoundEvents.MACE_SMASH_GROUND, 2, .6f); shake(w, 1, 0xdfffee); dust(w, position(), 60, 1.5); strike(w, position(), 2.2, 1, .6); ring(position(), .5, 11, .8, ParticleTypes.POOF); } }
        else if (m == RESTACK) {
            if (k % 8 == 0) { playSound(SoundEvents.STONE_PLACE, 2, .6f); dust(w, position(), 20, 2); }
            if (k == 52) { state(Math.max(0, state() - 2)); worn = 0; peace = 0; playSound(SoundEvents.STONE_PLACE, 3, .4f); }
        }
    }
    /** One stone flies out of the pile. */
    void knock(ServerLevel w, boolean hard) {
        if (state() >= STONES - 1) return;
        state(state() + 1); worn = 0; peace = 0; playSound(SoundEvents.DEEPSLATE_BREAK, 3, .5f); LandBosses.bits(w, position().add(0, getBbHeight() * .5, 0), Blocks.STONE, 70, .8); shake(w, 1, 0xdfffee);
        if (now() == RESTACK) stun(70); else if (hard && state() == STONES - 1) stun(90);
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        String kind = eternia.combat.Guard.kind(source); float does = amount * DOES[stones() - 1]; if (lying() || stunned()) does = amount * 1.2f;
        if (kind.equals("heavy") || kind.equals("plunge")) knock(w, true);
        else if ((worn += does / getMaxHealth()) > CHIP) knock(w, false);
        return does;
    }
    /** On his face, before he has pulled himself up again. */
    private boolean lying() { return now() == TOPPLE && ticksIn() > 22 && ticksIn() < 48; }
    @Override protected void restart(ServerLevel w) { state(0); worn = 0; peace = 0; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.STONE_HIT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.DEEPSLATE_BREAK; }
    @Override public float getVoicePitch() { return .5f; }
}
