package eternia.boss;

import eternia.power.Element;
import java.util.List;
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
 * A hydra. What no other beast does: it gets stronger the harder you hit it. Enough harm cuts off a head, and two grow back
 * unless the stump is struck shut in time. So keep your best blows for the moment a head falls. PROVISIONAL BALANCE.
 */
public final class HeadCount extends Boss {
    static final Move BITES = new Move("bites", 40), BREATH = new Move("breath", 48), STOMP = new Move("stomp", 34), TAIL = new Move("tail", 30), THRASH = new Move("thrash", 40);
    private static final List<Move> MOVES = List.of(BITES, BREATH, STOMP, TAIL, THRASH);
    /** Heads it starts with and may have, the share of its health that costs it one, blows that shut a stump (half of them more for each friend), and ticks until the stump grows. */
    static final int HEADS = 3, MOST = 5, SHUTS = 4, GROWS = 110; static final double CUTS = .05;
    private int heads = HEADS, open, shut, blows; private double lost; private Vec3 heading = Vec3.ZERO;

    public HeadCount(EntityType<? extends Boss> type, Level level) { super(type, level); soft = 1.8; state(HEADS * 2); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override public void animateHead(eternia.model.Animator.Layer head, float ticks) { int n = Math.min(MOST, state() / 2); head.play("heads_" + n + "_" + state() % 2, ticks); }
    @Override protected double pace() { return .2; }
    @Override protected int rest() { return 20 - 2 * heads; }
    @Override protected void restart(ServerLevel w) { heads = HEADS; open = shut = blows = 0; lost = 0; shown(); }
    private void shown() { state(heads * 2 + (open > 0 ? 1 : 0)); }
    int heads() { return heads; }
    boolean bleeding() { return open > 0; }
    private int needs(ServerLevel w) { return SHUTS + 2 * Math.max(0, fighters(w).size() - 1); }

    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (stunned() || source.getEntity() == null) return amount;
        if (open > 0) {
            if (damageCooldownTime > 10) return amount; blows++; w.sendParticles(ParticleTypes.LAVA, getX(), getY() + 3, getZ(), 8, .6, .4, .6, 0); playSound(SoundEvents.FIRE_EXTINGUISH, 1.5f, 1.4f);
            if (blows >= needs(w)) { open = 0; shut++; playSound(SoundEvents.PLAYER_LEVELUP, 2, .6f); shown(); if (heads == 0) later(1, () -> { stun(140); playSound(SoundEvents.TOTEM_USE, 2, .7f); }); }
            return amount;
        }
        lost += amount; if (heads > 0 && lost >= getMaxHealth() * CUTS) later(1, () -> cut(w)); return amount;
    }
    void cut(ServerLevel w) {
        if (open > 0 || heads == 0 || stunned()) return; lost = 0; heads--; open = GROWS; blows = 0; shown(); begin(THRASH);
        Vec3 at = position().add(look().scale(1)).add(0, 3, 0); w.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 3, .6, .4, .6, 0); w.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 40, .6, .4, .6, 0); playSound(SoundEvents.ENDER_DRAGON_HURT, 3, .8f); playSound(SoundEvents.PLAYER_ATTACK_CRIT, 3, .6f);
    }
    /** A head that was shut out stays out; the others come back by two. */
    @Override protected void always(ServerLevel w) {
        if (open > 0 && getTarget() != null && --open == 0) { heads = Math.min(MOST, heads + 2); shown(); playSound(SoundEvents.ENDER_DRAGON_GROWL, 2, 1.2f); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 4, getZ(), 50, 1.2, .8, 1.2, .1); heal(getMaxHealth() * .01f); }
        if (heads == 0 && open == 0 && !stunned() && now() != STUNNED && tickCount % 20 == 0) { heads = HEADS; shut = 0; shown(); playSound(SoundEvents.ENDER_DRAGON_GROWL, 2, 1); }
        int n = needs(w); gauge(getTarget() == null || stunned() ? null : open > 0 ? "A head fell! Hit the stump " + (n - blows) + " more times, or two grow back" : heads + (heads == 1 ? " head" : " heads") + ". More hits cut one off", open > 0 ? open / (double) GROWS : Math.min(1, lost / (getMaxHealth() * CUTS)), open > 0 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.GREEN);
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); if (heads == 0) return roll < 50 ? STOMP : TAIL;
        if (up > 4 || dist > 9) return dist < 18 ? BREATH : null;
        if (dist > 5.5) return roll < 60 ? BREATH : roll < 80 ? BITES : null;
        return roll < 45 ? BITES : roll < 62 ? STOMP : roll < 80 ? TAIL : BREATH;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == BITES) {                                             // one bite for every head, each where you were a moment ago
            if (k < 30 && t != null) face(t.position(), 6);
            for (int i = 0; i < heads; i++) { int at = 2 + i * 4; if (k == at && t != null) { Vec3 to = t.position().subtract(position()).multiply(1, 0, 1); Vec3 q = position().add(to.normalize().scale(Math.min(6.5, Math.max(2.5, to.length())))); Vec3 f = new Vec3(q.x, floor(w, q), q.z); mark(w, f, 1.7, 11); later(11, () -> { strike(w, f, 1.7, 1.05, .25); w.sendParticles(ParticleTypes.CRIT, f.x, f.y + .6, f.z, 14, .5, .4, .5, .2); playSound(SoundEvents.EVOKER_FANGS_ATTACK, 2, .7f); }); } }
        } else if (m == BREATH) {
            if (k < 14 && t != null) { face(t.position(), 12); heading = look(); }
            if (k == 5) for (int i = 0; i < heads; i++) line(w, position(), look().yRot(fan(i)), 12, 14);
            if (k >= 19 && k <= 37) { if (k % 4 == 3) playSound(SoundEvents.BLAZE_SHOOT, 2, .5f); for (int i = 0; i < heads; i++) { Vec3 d = heading.yRot(fan(i)), from = position().add(d.scale(2)).add(0, 1.6, 0); for (int j = 0; j < 3; j++) w.sendParticles(ParticleTypes.FLAME, from.x, from.y, from.z, 0, d.x + (random.nextFloat() - .5) * .12, -.05, d.z + (random.nextFloat() - .5) * .12, .9); if (k % 9 == 2) for (LivingEntity e : along(w, position(), d, 12, .8)) if (e.damageCooldownTime <= 10 && harm(w, e, .8, Element.FIRE)) e.igniteForSeconds(3); } }
        } else if (m == STOMP) {
            if (k == 3) mark(w, position(), 5, 15);
            if (k == 18) { strike(w, position(), 5, 1.4, .9); ring(position(), .42, 12, .9, ParticleTypes.CLOUD); dust(w, position(), 160, 3); playSound(SoundEvents.GENERIC_EXPLODE.value(), 2, .6f); shake(w, 2, 0xffe0a0); }
        } else if (m == TAIL) {
            if (k == 2) mark(w, position(), 6.5, 10);
            if (k == 13) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .4f); for (LivingEntity e : foes(w, 8)) if (e.position().subtract(position()).horizontalDistance() < 6.5 && e.getY() - getY() < 1.1) hit(w, e, 1.2, 1.6); }
        } else if (m == THRASH && k % 10 == 5) {
            for (int i = 0; i < 3; i++) { Vec3 q = position().add(scatter(6)); lob(w, new Vec3(q.x, floor(w, q), q.z), 1.6, 14, .8, ParticleTypes.LAVA, null); } playSound(SoundEvents.ENDER_DRAGON_HURT, 1, 1.2f);
        }
    }
    private float fan(int i) { return (float) Math.toRadians(new int[]{0, 32, -32, 62, -62}[i]); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENDER_DRAGON_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.POLAR_BEAR_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_GROWL; }
    @Override public float getVoicePitch() { return .7f; }
}
