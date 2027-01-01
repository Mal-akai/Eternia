package eternia.boss;

import eternia.power.Element;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Her Buzzesty. What no other boss does: her swarm hunts one of you, and stings whatever gets in between. Tests your running. */
public final class Beatrix extends Boss {
    private static final Move STING = new Move("sting", 26), DECREE = new Move("decree", 36), HONEY = new Move("honey", 36), WALTZ = new Move("waltz", 40);
    private static final List<Move> MOVES = List.of(STING, DECREE, HONEY, WALTZ);
    private record Puddle(Vec3 at, int until) { }
    /** How fast a swarm flies (a walk is .22, a run .28), how long it is angry, and what her own swarm does to her. */
    static final double SWARM = .25; static final int ANGRY = 240; static final float OWN = .04f;
    private final List<Puddle> puddles = new ArrayList<>();
    private Prop swarm; private LivingEntity hunted; private int left, since = 120, stung;

    public Beatrix(EntityType<? extends Beatrix> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return swarm != null ? .1 : .24; }
    @Override protected int rest() { return 12; }
    @Override protected double near() { return swarm != null ? 5 : 2.6; }
    boolean hunting() { return swarm != null; }
    Prop swarm() { return swarm; }

    @Override protected void always(ServerLevel w) {
        since++; gauge(swarm == null ? null : "Lead the swarm into the queen!", (float) left / ANGRY, BossEvent.BossBarColor.YELLOW); if (swarm != null) buzz(w);
        puddles.removeIf(q -> q.until <= tickCount);
        if (tickCount % 5 == 0) for (Puddle q : puddles) { w.sendParticles(ParticleTypes.FALLING_HONEY, q.at.x, q.at.y + .15, q.at.z, 5, .8, 0, .8, 0); for (LivingEntity e : foes(w, 30)) if (e.position().subtract(q.at).horizontalDistance() < 1.7 && Math.abs(e.getY() - q.at.y) < .6) e.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.SLOWNESS, 12, 2, false, false)); }
    }
    private void buzz(ServerLevel w) {
        if (swarm.isRemoved() || --left <= 0 || hunted == null || !fair(hunted) || hunted.level() != w) { home(w); return; }
        Vec3 from = swarm.position(), to = hunted.position().add(0, .3, 0).subtract(from); double l = to.length(); Vec3 at = l < .3 ? from : from.add(to.scale(Math.min(1, SWARM / l)));
        swarm.glide(at, (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90); if (tickCount % 10 == 0) swarm.playSound(SoundEvents.BEE_LOOP_AGGRESSIVE, 2, 1.2f);
        if (stung > 0) stung--;
        if (left < ANGRY - 30 && swarm.getBoundingBox().inflate(.3).intersects(getBoundingBox())) { playSound(SoundEvents.BEE_STING, 3, .6f); home(w); hurtServer(w, w.damageSources().magic(), getMaxHealth() * OWN); stun(70); return; }
        if (stung == 0) for (LivingEntity e : foes(w, 40)) if (swarm.getBoundingBox().inflate(.1).intersects(e.getBoundingBox())) { stung = 12; if (harm(w, e, .7, Element.EARTH)) swarm.playSound(SoundEvents.BEE_STING, 2, 1); }
    }
    private void home(ServerLevel w) { if (swarm != null) { w.sendParticles(ParticleTypes.POOF, swarm.getX(), swarm.getY() + .8, swarm.getZ(), 12, .5, .5, .5, .05); swarm.discard(); } swarm = null; hunted = null; since = 0; }
    /** The swarm is a hundred bees: swatting does nothing. */
    @Override protected boolean touched(ServerLevel w, Prop prop, LivingEntity by) { return true; }

    /** While her swarm is out she keeps her distance from whoever it hunts, and flies backward for it. */
    @Override protected void fight(ServerLevel w, LivingEntity t) {
        super.fight(w, t); if (swarm == null || now() != NONE) return;
        Vec3 away = position().subtract(t.position()).multiply(1, 0, 1); if (away.length() > 6 || away.lengthSqr() < .01) return;
        rush(away.normalize(), .17); if (horizontalCollision && onGround()) setDeltaMovement(getDeltaMovement().add(0, .5, 0));
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100);
        if (swarm == null && since > 160 && dist < 20) return DECREE;
        if (dist < 3.6) return roll < 60 ? STING : WALTZ;
        return dist < 20 && roll < 50 || up > 3 ? HONEY : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != WALTZ && m != STING) halt();
        if (m == STING) { if (k < 9) { halt(); if (t != null) face(t.position(), 14); } if (k == 5) { line(w, position(), look(), 5, 6); playSound(SoundEvents.BEE_LOOP_AGGRESSIVE, 2, .8f); } if (k > 9 && k < 14) rush(look(), .4); if (k == 13) { playSound(SoundEvents.BEE_STING, 2, .5f); for (LivingEntity e : along(w, position(), look(), 3.6, .9)) if (hit(w, e, 1.3, .4)) e.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.POISON, 50, 0)); } if (k >= 14) halt(); }
        else if (m == DECREE) {
            if (t != null && k < 16) face(t.position(), 12);
            if (k == 4) playSound(SoundEvents.BELL_BLOCK, 2, 1.6f);
            if (k == 16 && swarm == null) { hunted = t; var all = fighters(w); all.removeIf(p -> p.distanceTo(this) > 24); if (!all.isEmpty()) hunted = all.get(random.nextInt(all.size())); if (hunted == null) return; Vec3 at = ahead(-3); swarm = prop(w, LandBosses.swarm, at.add(0, .6, 0)); if (swarm != null) { swarm.setNoGravity(true); swarm.setGlowingTag(true); } left = ANGRY; stung = 0; playSound(SoundEvents.BEEHIVE_EXIT, 3, .6f); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, hunted.getX(), hunted.getY() + 1, hunted.getZ(), 30, .4, .6, .4, 0); if (hunted instanceof ServerPlayer p) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.GLOWING, ANGRY, 0, false, false)); }
        }
        else if (m == HONEY) { if (k < 10 && t != null) face(t.position(), 12); if (k >= 12 && k <= 24 && k % 6 == 0) { playSound(SoundEvents.HONEY_BLOCK_BREAK, 2, .7f); for (LivingEntity e : foes(w, 24)) lob(w, new Vec3(e.getX(), floor(w, e.position()), e.getZ()).add(k == 12 ? Vec3.ZERO : scatter(3)), 1.7, 16, .6, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.HONEY_BLOCK.defaultBlockState()), q -> puddles.add(new Puddle(q, tickCount + 120))); } }
        else if (m == WALTZ) { if (k == 2) mark(w, position(), 3.4, 8); if (k > 8 && k < 34 && t != null) step(w, t.position(), .16); else halt(); if (k == 12 || k == 20 || k == 28) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, 1); strike(w, position().add(0, 1, 0), 3.3, 1, .5); } }
    }
    @Override public void stun(int ticks) { if (swarm != null && level() instanceof ServerLevel w) home(w); super.stun(ticks); }
    @Override protected void arriving(ServerLevel w, int k) { if (k % 5 == 0) playSound(SoundEvents.BEE_LOOP_AGGRESSIVE, 2, .6f); }
    @Override protected void restart(ServerLevel w) { home(w); puddles.clear(); since = 120; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.BEE_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.BEE_DEATH; }
    @Override public float getVoicePitch() { return .6f; }
}
