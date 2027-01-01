package eternia.boss;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Gulpepper, a catfish that is mostly mouth. What no other beast does: it swallows you whole, and you fight on from the
 * inside. It eats anything it can pull in, so the quickest way to win is to feed it something that disagrees with it.
 */
final class Gulpepper extends Boss {
    private static final Move SLAP = new Move("slap", 26), INHALE = new Move("inhale", 60), GULP = new Move("gulp", 18), FULL = new Move("full", 90), SPIT = new Move("spit", 20);
    private static final List<Move> MOVES = List.of(SLAP, INHALE, GULP, FULL, SPIT);
    /** What disagrees with it: the item tag eternia:boss/nasty. */
    static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> NASTY = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia", "boss/nasty"));
    /** Blows from the inside until it gives up, and how far it pulls. */
    static final int KICKS = 3; static final double PULL = 12;
    private int kicks, since;

    Gulpepper(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return isInWater() ? .32 : .17; }
    @Override protected double stroll() { return isInWater() ? .12 : .06; }
    @Override protected double near() { return 3; }
    /** It is at home in water and can haul itself over land. */
    @Override protected boolean safe(ServerLevel w) { return !w.getFluidState(BlockPos.containing(ahead(3).add(0, -.5, 0))).isEmpty() || super.safe(w) && !isInWater(); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++;
        if (dist < 4.5 && since % 3 != 0) return random.nextInt(100) < 55 ? SLAP : GULP;
        if (dist < PULL + 1 && Math.abs(up) < 5) return INHALE;
        return null;
    }
    private Vec3 mouth() { return ahead(2.5).add(0, .9, 0); }

    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != FULL) halt();
        if (m == SLAP) {
            if (k == 1) { mark(w, position(), 4.6, 14); playSound(SoundEvents.FISH_SWIM, 2, .5f); }
            if (k == 14) { strike(w, position(), 4.6, 1.1, 1.1); splash(w, position(), 60, 2.5); playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 2, .6f); shake(w, 1, 0xd8e0b0); }
        } else if (m == INHALE) inhale(w, k, t);
        else if (m == GULP) {
            if (k < 4 && t != null) face(t.position(), 12);
            if (k == 3) playSound(SoundEvents.RAVAGER_ATTACK, 1.6f, .6f);
            if (k >= 5 && k <= 7) { rush(look(), .5); for (LivingEntity e : foes(w, 4)) if (e.getBoundingBox().distanceToSqr(mouth()) < 1.7 * 1.7) { if (hit(w, e, .6, 0) && swallow(w, e)) break; } }
        } else if (m == FULL) full(w, k, t);
        else if (m == SPIT) { if (k == 8) spit(w, .9); }
    }
    private void inhale(ServerLevel w, int k, LivingEntity t) {
        if (t != null) face(t.position(), k < 12 ? 10 : 1.3f);
        if (k == 4) playSound(SoundEvents.RAVAGER_ROAR, 1.6f, .5f);
        if (k < 14 || k > 50) return;
        Vec3 mouth = mouth(), look = look();
        for (int i = 0; i < 5; i++) { Vec3 q = mouth.add(look.scale(2 + random.nextDouble() * 8)).add(scatter(2.2)).add(0, random.nextDouble() * 1.6 - .6, 0), to = mouth.subtract(q).normalize(); w.sendParticles(isInWater() ? ParticleTypes.BUBBLE : ParticleTypes.POOF, q.x, q.y, q.z, 0, to.x, to.y, to.z, .5); }
        if (k % 8 == 0) playSound(SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, 1.6f, .7f);
        for (Entity e : w.getEntities(this, getBoundingBox().inflate(PULL), e -> e instanceof LivingEntity l ? fair(l) && !(l instanceof Boss) : e instanceof net.minecraft.world.entity.item.ItemEntity || e instanceof net.minecraft.world.entity.item.PrimedTnt)) {
            Vec3 to = mouth.subtract(e.position().add(0, e.getBbHeight() * .4, 0)); double d = to.length();
            if (d > PULL || d > 2 && to.scale(-1 / d).dot(look) < .78) continue;
            if (d < 1.9 && !(e instanceof LivingEntity)) { if (taste(w, e)) return; continue; }
            if (d < 1.9 && k > 18 && e instanceof LivingEntity l && foes(w, PULL).contains(l)) { begin(GULP); return; }
            Vec3 by = to.scale((e instanceof LivingEntity ? .13 : .2) / d);
            if (e instanceof LivingEntity l) { if (foes(w, PULL).contains(l)) shove(l, by); } else { e.push(by.x, by.y + .04, by.z); e.needsSync = true; }
        }
    }
    /** Eats something that lies about. True when it regrets it. */
    private boolean taste(ServerLevel w, Entity e) {
        boolean bomb = e instanceof net.minecraft.world.entity.item.PrimedTnt, bad = bomb || e instanceof net.minecraft.world.entity.item.ItemEntity i && i.getItem().is(NASTY);
        if (!bad) { if (tickCount % 4 == 0) playSound(SoundEvents.GENERIC_EAT.value(), 1, .6f); return false; }          // not what it was after: the thing stays where it is
        LivingEntity by = bomb ? ((net.minecraft.world.entity.item.PrimedTnt) e).getOwner() : e instanceof net.minecraft.world.entity.item.ItemEntity i && i.getOwner() instanceof LivingEntity l ? l : null;
        if (e instanceof net.minecraft.world.entity.item.ItemEntity i && i.getItem().getCount() > 1) i.getItem().shrink(1); else e.discard();
        sick(w, by, bomb ? 34 : 18); return true;
    }
    private void sick(ServerLevel w, LivingEntity by, float amount) {
        playSound(SoundEvents.PLAYER_BURP, 3, .4f); w.sendParticles(ParticleTypes.ITEM_SLIME, mouth().x, mouth().y, mouth().z, 40, .8, .5, .8, .1);
        stun(90); hurtServer(w, by == null ? damageSources().magic() : damageSources().indirectMagic(by, by), amount / (float) soft);
    }

    // ---- inside ------------------------------------------------------------------------------------------------
    boolean holds(Entity e) { return now() == FULL && isAlive() && e.isAlive() && e.getVehicle() == this; }
    private boolean swallow(ServerLevel w, LivingEntity e) {
        if (!getPassengers().isEmpty() || e.getBbWidth() > 2.2f || !e.startRiding(this, true, true)) return false;
        kicks = 0; begin(FULL); playSound(SoundEvents.GENERIC_EAT.value(), 2, .4f); return true;
    }
    private void full(ServerLevel w, int k, LivingEntity t) {
        if (getPassengers().isEmpty()) { begin(NONE); return; }
        // It waddles off with its dinner, which its friends may want to do something about.
        if (getTarget() != null && getTarget().getVehicle() == this) { if (k % 30 == 1) goal = position().add(scatter(9)); if (goal != null) step(w, goal, pace() * .6); }
        else halt();
        gauge("Somebody is inside! Hit it from in there: " + (KICKS - kicks) + " more", 1 - (double) kicks / KICKS, BossEvent.BossBarColor.GREEN);
        for (Entity e : getPassengers()) if (e instanceof LivingEntity l) {
            l.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 50, 0, false, false));
            if (k % 20 == 15) harm(w, l, .35, eternia.power.Element.WATER);
        }
        if (k % 14 == 0) playSound(SoundEvents.SLIME_SQUISH, 1.3f, .5f);
        if (k >= 89) begin(SPIT);
    }
    private void spit(ServerLevel w, double times) {
        Vec3 out = mouth().add(look().scale(.8));
        for (Entity e : List.copyOf(getPassengers())) { e.stopRiding(); e.teleportTo(out.x, out.y, out.z); if (e instanceof LivingEntity l) { l.removeEffect(MobEffects.DARKNESS); if (times > 0) hit(w, l, times, 0); shove(l, look().scale(1.5).add(0, .5, 0)); } }
        playSound(SoundEvents.PLAYER_BURP, 2.4f, .5f); splash(w, out, 40, .6);
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (now() != FULL || source.getEntity() == null || source.getEntity().getVehicle() != this || damageCooldownTime > 10) return amount;
        if (amount >= 1 && ++kicks >= KICKS) later(1, () -> { spit(w, 0); stun(90); });
        return amount * 1.5f;
    }
    @Override protected void always(ServerLevel w) {
        if (now() == FULL) return;
        gauge(null, 0, BossEvent.BossBarColor.GREEN);
        if (now() != SPIT && !getPassengers().isEmpty()) spit(w, 0);
    }
    @Override protected void arriving(ServerLevel w, int k) { if (k < 20 && k % 2 == 0) splash(w, position(), 30, 1.6); if (k == 4) playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 3, .6f); }
    private void splash(ServerLevel w, Vec3 at, int n, double r) { if (isInWater() || now() == SPIT) w.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 1, at.z, n, r, .4, r, .2); else dust(w, at, n, r); }
    @Override public boolean canRiderInteract() { return true; }
    @Override protected boolean canAddPassenger(Entity e) { return getPassengers().isEmpty(); }
    @Override public boolean dismountsUnderwater() { return false; }
    @Override public boolean canBeRiddenUnderFluidType(net.neoforged.neoforge.fluids.FluidType type, Entity rider) { return true; }
    @Override public LivingEntity getControllingPassenger() { return null; }
    @Override protected Vec3 getPassengerAttachmentPoint(Entity e, net.minecraft.world.entity.EntityDimensions d, float scale) { return new Vec3(0, .25, 0); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.COD_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PUFFER_FISH_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.PUFFER_FISH_DEATH; }
    @Override public float getVoicePitch() { return .4f; }
}
