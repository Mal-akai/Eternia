package eternia.boss;

import eternia.model.Animator;
import eternia.power.Element;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The Mane Event. What no other boss does: his armour is a mane of seeds that he sows himself, and it grows back from the flowers. Tests whether you look around you. State 1 = bare. */
public final class Dandelion extends Boss {
    private static final Move SWIPE = new Move("swipe", 22), POUNCE = new Move("pounce", 30), ROAR = new Move("roar", 44);
    private static final List<Move> MOVES = List.of(SWIPE, POUNCE, ROAR);
    /** Flowers from one roar, ticks until they are ripe, ticks he stays bare when none is left, and what a blow does to him with and without his mane. */
    static final int SOWN = 4, RIPE = 260, BARE = 220; static final float MANE = .5f, NAKED = 1.2f;
    private int since, ripe, flowers; private Vec3 from = Vec3.ZERO, land = Vec3.ZERO;

    public Dandelion(EntityType<? extends Dandelion> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override public void animateHead(Animator.Layer head, float ticks) { head.play(state() == 0 ? "full" : "bare", ticks); }
    @Override protected double pace() { return state() == 0 ? .22 : .26; }

    @Override protected void always(ServerLevel w) {
        if (state() == 1) {
            if (tickCount % 5 == 0) flowers = props(w).size();
            if (!stunned() && --ripe <= 0 && now() != ROAR) {
                setHealth(Math.min(getMaxHealth(), getHealth() + getMaxHealth() * .025f * flowers)); for (Prop p : props(w)) { w.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 8, .3, .4, .3, 0); p.discard(); }
                flowers = 0; state(0); since = 0; playSound(SoundEvents.FIREWORK_ROCKET_TWINKLE, 2, 1.4f); w.sendParticles(ParticleTypes.POOF, getX(), getY() + 2, getZ(), 40, 1, 1, 1, .05);
            }
        }
        gauge(getTarget() == null ? null : state() == 0 ? "Mane: blows do half" : flowers > 0 ? "Stomp his flowers: " + flowers + " left" : "Bare: hit him now!", state() == 0 ? 1 : Math.clamp(ripe / (double) RIPE, 0, 1), state() == 0 ? BossEvent.BossBarColor.WHITE : BossEvent.BossBarColor.YELLOW);
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++;
        if (state() == 0 && since >= 3 && dist < 12) return ROAR;
        if (up > 3 || dist > 7) return POUNCE;
        return dist < 4 ? random.nextInt(3) > 0 ? SWIPE : POUNCE : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != POUNCE) halt();
        if (m == SWIPE) { if (k < 7 && t != null) face(t.position(), 14); if (k == 11) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6f, .6f); sweep(w, 4, 65, 1, .6); } }
        else if (m == POUNCE) {
            if (k < 8 && t != null) face(t.position(), 20);
            if (k == 6) { from = position(); land = t == null ? from : t.position(); land = landing(w, from, land, 13); mark(w, land, 2.6, 12); playSound(SoundEvents.RAVAGER_ROAR, 1.2f, 1.3f); }
            if (k > 9 && k <= 18) leap(from, land, (k - 9) / 9.0, 3);
            if (k == 18) { playSound(SoundEvents.MACE_SMASH_GROUND, 1.2f, .9f); dust(w, position(), 50, 1.4); strike(w, position(), 2.6, 1.15, .7); }
            if (k > 18) halt();
        }
        else if (m == ROAR) {
            if (k < 15 && t != null) face(t.position(), 10);
            if (k == 4) { playSound(SoundEvents.BREEZE_INHALE, 3, .5f); line(w, position(), look(), 10, 12); }
            if (k == 17) { playSound(SoundEvents.RAVAGER_ROAR, 3, .7f); playSound(SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 2, .6f); shake(w, 1, 0xfff2b0); state(1); ripe = RIPE; }
            if (k >= 17 && k < 34) {
                Vec3 d = look(); for (int i = 0; i < 9; i++) { Vec3 v = d.add(scatter(.7)).scale(.5 + random.nextDouble() * .5); w.sendParticles(i % 3 == 0 ? ParticleTypes.CLOUD : ParticleTypes.END_ROD, getX() + d.x * 2, getY() + 1.9, getZ() + d.z * 2, 0, v.x, .08, v.z, .8); }
                for (LivingEntity e : foes(w, 10)) { Vec3 to = e.position().subtract(position()).multiply(1, 0, 1); double l = to.length(); if (l > 10 || l > .1 && to.normalize().dot(d) < .55) continue; if (k % 2 == 0) shove(e, d.scale(.3)); if (k % 6 == 0) harm(w, e, .4, Element.WIND); }
            }
            if (k == 34) sow(w);
        }
    }
    private void sow(ServerLevel w) {
        double turn = random.nextDouble() * 6; flowers = 0;
        for (int i = 0; i < SOWN; i++) for (int go = 0; go < 6; go++) {
            double a = turn + (i + random.nextDouble() * .5) * Math.PI * 2 / SOWN, r = 3.5 + random.nextDouble() * 3; Vec3 q = position().add(Math.cos(a) * r, 0, Math.sin(a) * r); q = new Vec3(q.x, floor(w, q), q.z);
            if (Math.abs(q.y - getY()) > 3 || !w.getFluidState(BlockPos.containing(q)).isEmpty()) continue;
            if (prop(w, LandBosses.sprout, q) != null) { flowers++; w.sendParticles(ParticleTypes.HAPPY_VILLAGER, q.x, q.y + .5, q.z, 10, .3, .3, .3, 0); } break;
        }
    }
    @Override protected void smashed(ServerLevel w, Prop prop, LivingEntity by) {
        flowers = (int) props(w).stream().filter(p -> p != prop).count(); playSound(SoundEvents.GRASS_BREAK, 2, .8f);
        if (flowers == 0 && state() == 1) { ripe = BARE; playSound(SoundEvents.CAT_AMBIENT_BABY.value(), 2, .7f); stun(90); }
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (state() == 0 && !stunned()) { w.sendParticles(ParticleTypes.POOF, getX(), getY() + 2, getZ(), 4, .6, .6, .6, .03); return amount * MANE; }
        return stunned() ? amount : amount * NAKED;
    }
    @Override protected void restart(ServerLevel w) { state(0); since = 0; flowers = 0; }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return state() == 0 ? SoundEvents.WOOL_HIT : SoundEvents.RAVAGER_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }
    @Override public float getVoicePitch() { return 1.2f; }
}
