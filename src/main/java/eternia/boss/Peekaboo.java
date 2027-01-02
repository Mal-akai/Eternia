package eternia.boss;

import eternia.vfx.SpellFx;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/**
 * A statue that plays peekaboo. What no other beast does: it only moves while nobody looks. Watched, it is stone and blows
 * hardly mark it. So look away, listen to it scrape closer, and turn round the moment it uncovers its face: caught in the
 * act, it is soft and helpless. Stare for too long and it puts out the light. PROVISIONAL BALANCE.
 */
public final class Peekaboo extends Boss {
    static final Move BOO = new Move("boo", 30), SLAM = new Move("slam", 32), SWIPE = new Move("swipe", 24);
    private static final List<Move> MOVES = List.of(BOO, SLAM, SWIPE);
    /** Ticks it stands being looked at before it puts out the light, how long that lasts, and what a blow does to stone. */
    static final int PATIENCE = 90, DARK = 40; static final double STONE = .25;
    /** The ticks of a boo in which turning round catches it: after the first scrape, before the hands come down. */
    static final int FIRST = 3, LAST = 15;
    private int watched, dark, unseen; private boolean seenNow, sulking, doubled;

    public Peekaboo(EntityType<? extends Boss> type, Level level) { super(type, level); soft = 2; }
    @Override protected List<Move> moves() { return MOVES; }
    @Override public void animate(eternia.model.Animator.Layer body, float ticks) { if (deathTime == 0 && now() == NONE && state() == 1) { body.speed(1, ticks); body.play("hide", ticks); } else super.animate(body, ticks); }
    @Override protected double stroll() { return 0; }
    @Override protected double range() { return 0; }
    @Override protected float turn() { return 30; }

    /** Whether this one has it in view: in front of them, and nothing in between. */
    boolean sees(LivingEntity e) {
        if (!(e instanceof ServerPlayer) || e.distanceToSqr(this) > 40 * 40 || e.hasEffect(MobEffects.BLINDNESS)) return false;
        Vec3 to = position().add(0, getBbHeight() * .6, 0).subtract(e.getEyePosition());
        return to.normalize().dot(e.getLookAngle()) > (to.length() < 5 ? .35 : .55) && e.hasLineOfSight(this);
    }
    private boolean seen(ServerLevel w) { for (ServerPlayer p : w.players()) if (fair(p) && sees(p)) return true; return false; }

    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (stunned() || now() != NONE || state() == 0) return amount;
        w.playSound(null, blockPosition(), SoundEvents.DEEPSLATE_TILES_HIT, getSoundSource(), 1.2f, .6f); return (float) (amount * STONE);
    }
    @Override protected void always(ServerLevel w) {
        if (getTarget() == null && !stunned() && now() == NONE) state(1);
        if (dark > 0) dark--;
        gauge(getTarget() == null || stunned() ? null : dark > 0 ? "It put out the light. Listen!" : seenNow ? "It stands still while you look. Turn your back" : "You can't see it. Turn round when it scrapes!", dark > 0 ? 0 : 1 - (double) watched / PATIENCE, BossEvent.BossBarColor.WHITE);
        if (!doubled && getTarget() != null && share() < .5f) { doubled = true; friends(w); }
    }
    /** At half its health it hides among two others just like it. They are hollow. */
    private void friends(ServerLevel w) {
        for (int i = 0; i < 2; i++) for (int n = 0; n < 20; n++) {
            double a = random.nextDouble() * Math.PI * 2; Vec3 q = position().add(Math.cos(a) * 5, 0, Math.sin(a) * 5); q = new Vec3(q.x, floor(w, q), q.z);
            if (Math.abs(q.y - getY()) < 2 && w.noCollision(this, getBoundingBox().move(q.subtract(position())).move(0, .05, 0))) { prop(w, DeepBosses.HOLLOW, q); dust(w, q, 40, 1); break; }
        }
        darken(w);
    }
    @Override protected void smashed(ServerLevel w, Prop prop, LivingEntity by) { playSound(SoundEvents.WITCH_CELEBRATE, 2, .5f); }
    @Override protected void restart(ServerLevel w) { watched = dark = unseen = 0; doubled = sulking = false; state(1); }
    @Override protected void begun(ServerLevel w, LivingEntity by) { playSound(SoundEvents.WITCH_CELEBRATE, 2, .5f); }

    private void darken(ServerLevel w) {
        dark = DARK; watched = 0;
        for (ServerPlayer p : w.players()) if (fair(p) && p.distanceToSqr(this) < 24 * 24) { p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false), this); w.playSound(null, p.blockPosition(), SoundEvents.CANDLE_EXTINGUISH, getSoundSource(), 2, .6f); }
    }
    /** Behind somebody's back, if there is room. */
    private boolean behind(ServerLevel w, LivingEntity t) {
        for (int i = 0; i < 16; i++) {
            Vec3 q = t.position().add(Vec3.directionFromRotation(0, t.getYRot() + 180 + (i % 2 == 0 ? 1 : -1) * i * 7).scale(2.8 + (i % 3) * .6)); q = new Vec3(q.x, floor(w, q), q.z);
            if (Math.abs(q.y - t.getY()) < 2.5 && w.noCollision(this, getBoundingBox().move(q.subtract(position())).deflate(.1, 0, .1).move(0, .05, 0))) { teleportTo(q.x, q.y, q.z); return true; }
        }
        return false;
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) { return null; }
    @Override protected void fight(ServerLevel w, LivingEntity t) {
        if (sulking) { sulking = false; face(t.position(), 180); state(0); begin(SLAM); return; }
        seenNow = dark <= 0 && seen(w); double dist = t.position().subtract(position()).horizontalDistance();
        if (seenNow) {
            halt(); state(1); unseen = 0;
            if (++watched > PATIENCE) darken(w);
            return;
        }
        watched = Math.max(0, watched - 2); unseen++;
        if (dark > 0) { state(1); halt(); if (dark == 18) { if (behind(w, t)) playSound(SoundEvents.DEEPSLATE_TILES_STEP, 2, .5f); } if (dark == 1) { face(t.position(), 360); state(0); scrape(w); begin(t instanceof ServerPlayer p && !sees(p) && dist < 5 ? BOO : SLAM); } return; }
        state(0); face(t.position(), 30);
        if (dist < 3.4 && Math.abs(t.getY() - getY()) < 3) { if (--wait <= 0 && unseen > 6) { scrape(w); begin(t instanceof ServerPlayer ? BOO : SWIPE); } else halt(); return; }
        if (unseen > 120) { unseen = 0; if (behind(w, t)) return; }
        step(w, t.position(), .36); if (tickCount % 5 == 0) playSound(SoundEvents.DEEPSLATE_TILES_STEP, 2.4f, .55f);
    }
    private void scrape(ServerLevel w) { w.playSound(null, blockPosition(), SoundEvents.GRINDSTONE_USE, getSoundSource(), 2, .5f); }
    @Override protected void ended(ServerLevel w, Move m) { wait = 24; if (m == STUNNED) sulking = true; }
    @Override protected int rest() { return 24; }

    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == BOO) {
            if (k < 12 && t != null) face(t.position(), 20);
            if (k >= FIRST && k <= LAST && t != null && sees(t)) { caught(w); return; }
            if (k == 8) playSound(SoundEvents.WARDEN_ROAR, 1.2f, 1.6f);
            if (k == 16) { w.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX() + look().x, getY() + 3, getZ() + look().z, 30, .5, .5, .5, .08); playSound(SoundEvents.ENDER_DRAGON_GROWL, 1, 1.5f); shake(w, 2, 0x9ffff0); sweep(w, 4.4, 70, 1.9, 1.3); }
        } else if (m == SLAM) {
            if (k < 8 && t != null) face(t.position(), 14);
            if (k == 5) mark(w, ahead(2), 3.6, 14);
            if (k == 19) { strike(w, ahead(2), 3.6, 1.4, .8); dust(w, ahead(2), 90, 1.8); playSound(SoundEvents.GENERIC_EXPLODE.value(), .9f, 1); shake(w, 2, 0xd0fff8); }
        } else if (k == 13) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, .6f); sweep(w, 4.2, 55, 1, .7); }
    }
    /** Somebody turned round in time. */
    void caught(ServerLevel w) {
        stun(90); watched = 0; playSound(SoundEvents.VILLAGER_NO, 2, .5f); w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE_TILES.defaultBlockState()), getX(), getY() + 2, getZ(), 80, .8, 1, .8, .1); SpellFx.spawn(w, position().add(0, .1, 0), SpellFx.RING, 0x9ffff0, 4, 12, null, 0, Vfx.Theme.LIGHT);
    }
    @Override protected net.minecraft.network.chat.Component title() { return getType().getDescription(); }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() { return null; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.DEEPSLATE_TILES_BREAK; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.WITCH_DEATH; }
    @Override public float getVoicePitch() { return .5f; }
}
