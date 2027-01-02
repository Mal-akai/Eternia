package eternia.boss;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A snail with other people's swords in its shell. What no other beast does: it licks the weapon in your hand, and a slimy
 * weapon does next to nothing to it. Three blows with anything else, fists too, and yours is clean again. It never takes the
 * weapon away, so nothing can be lost. PROVISIONAL BALANCE.
 */
public final class Escargone extends Islander {
    static final Move LICK = new Move("lick", 26), GULP = new Move("gulp", 22), ROLL = new Move("roll", 52), SLAM = new Move("slam", 34), SPIT = new Move("spit", 28);
    private static final List<Move> MOVES = List.of(LICK, GULP, ROLL, SLAM, SPIT);
    /** What a slimy weapon and a shell let through, the least a clean blow does, blows to clean it, and ticks until it dries by itself. */
    static final double SLIPS = .1, SHELL = .35; /** A blow with something clean does at least this much of its full health. */ static final double FIST = .022; static final int WIPES = 3, DRIES = 500;
    private static final class Slime { final Item item; int left = WIPES; final int until; Slime(Item item, int until) { this.item = item; this.until = until; } }
    private final Map<UUID, Slime> slimy = new HashMap<>(); private final Set<UUID> run = new HashSet<>(); private Vec3 heading = Vec3.ZERO;

    public Escargone(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .15; }
    @Override protected double stroll() { return .05; }
    @Override protected double near() { return 3.4; }
    @Override protected float turn() { return 6; }
    boolean slimy(ServerPlayer p) { return slimy.containsKey(p.getUUID()); }

    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (source.getDirectEntity() instanceof ServerPlayer p && slimy.get(p.getUUID()) instanceof Slime s) {
            if (p.getMainHandItem().is(s.item)) { w.sendParticles(ParticleTypes.ITEM_SLIME, p.getX(), p.getY() + 1.2, p.getZ(), 8, .3, .3, .3, 0); playSound(SoundEvents.SLIME_SQUISH, 1.5f, .8f); return (float) (amount * SLIPS); }
            if (damageCooldownTime <= 10) { amount = (float) Math.max(amount, FIST * getMaxHealth() * (.4f + .6f * p.getAttackStrengthScale(.5f))); if (--s.left <= 0) { slimy.remove(p.getUUID()); DeepGear.tell(p, "Your " + s.item.getDefaultInstance().getHoverName().getString() + " is clean again!"); w.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, getSoundSource(), 1, 1.6f); } else w.playSound(null, p.blockPosition(), SoundEvents.SPONGE_ABSORB, getSoundSource(), 1.5f, 1.2f); }
        }
        return now() == ROLL && ticksIn() < 44 || now() == SLAM && ticksIn() < 26 ? (float) (amount * SHELL) : amount;
    }
    void slime(ServerLevel w, LivingEntity e) {
        w.sendParticles(ParticleTypes.ITEM_SLIME, e.getX(), e.getY() + 1, e.getZ(), 30, .4, .5, .4, 0); if (!(e instanceof ServerPlayer p) || p.getMainHandItem().isEmpty()) return;
        slimy.put(p.getUUID(), new Slime(p.getMainHandItem().getItem(), tickCount + DRIES)); DeepGear.tell(p, "Your weapon is slimy! Hit it " + WIPES + " times with something else, or your fists"); w.playSound(null, p.blockPosition(), SoundEvents.SLIME_BLOCK_PLACE, getSoundSource(), 2, .6f);
    }
    /** It missed, and the tongue is stuck to the floor. */
    @Override protected void answered(ServerPlayer p, String how) { if (now() == LICK && (how.equals("dodge") || how.equals("parry"))) later(1, () -> { stun(80); playSound(SoundEvents.SLIME_ATTACK, 3, .5f); }); }
    @Override protected void always(ServerLevel w) {
        comeBack(w); slimy.values().removeIf(s -> s.until <= tickCount); if (getTarget() != null && tickCount % 4 == 0 && getDeltaMovement().horizontalDistanceSqr() > .002) w.sendParticles(ParticleTypes.ITEM_SLIME, getX(), getY() + .1, getZ(), 3, .8, 0, .8, 0);
        Slime s = slimy.isEmpty() ? null : slimy.values().iterator().next();
        gauge(getTarget() == null || stunned() ? null : s == null ? "Dodge its tongue" : !duel() ? "Slimy weapon: " + names(w, slimy.keySet()) : s.item.getDefaultInstance().getHoverName().getString() + ": slimy! Hit it " + s.left + (s.left == 1 ? " time" : " times") + " with something else, or your fists", s == null ? 1 : s.left / (double) WIPES, s == null ? BossEvent.BossBarColor.WHITE : BossEvent.BossBarColor.GREEN);
    }
    @Override protected void restart(ServerLevel w) { slimy.clear(); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); boolean clean = !(t instanceof ServerPlayer p) || !slimy(p);
        if (up > 3) return dist < 20 ? SPIT : null;
        if (dist > 9) return dist < 18 ? roll < 50 ? ROLL : SPIT : null;
        if (clean && roll < 45) return LICK;
        if (dist > 5) return roll < 75 ? ROLL : SPIT;
        return roll < 65 ? GULP : roll < 85 ? SLAM : ROLL;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != ROLL) halt();
        if (m == LICK) {
            if (k < 7 && t != null) face(t.position(), 22);
            if (k == 7) { heading = look(); line(w, position(), heading, 9, 8); playSound(SoundEvents.FROG_STEP, 3, .5f); }
            if (k == 14) { playSound(SoundEvents.FROG_TONGUE, 3, .5f); for (LivingEntity e : along(w, position(), heading, 9, .9)) if (hit(w, e, .8, 0)) slime(w, e); }
        } else if (m == GULP) {
            if (k < 6 && t != null) face(t.position(), 16);
            if (k == 2) mark(w, ahead(2.4), 2.3, 9);
            if (k == 11) { playSound(SoundEvents.PHANTOM_BITE, 3, .5f); strike(w, ahead(2.4).add(0, .5, 0), 2.3, 1.3, .6); }
        } else if (m == ROLL) {
            if (k < 9) { halt(); if (t != null) face(t.position(), 22); }
            if (k == 9) { heading = look(); run.clear(); line(w, position(), heading, 12, 7); playSound(SoundEvents.SHULKER_CLOSE, 3, .5f); }
            if (k > 12 && k < 44) {
                if (horizontalCollision || !solid(w, position().add(heading.scale(2.6)))) { Vec3 d = t == null ? heading.scale(-1) : t.position().subtract(position()).multiply(1, 0, 1); heading = d.lengthSqr() < .01 || !solid(w, position().add(d.normalize().scale(2.6))) ? heading.scale(-1) : d.normalize(); run.clear(); playSound(SoundEvents.SHULKER_HURT_CLOSED, 3, .6f); }
                if (solid(w, position().add(heading.scale(2.6)))) { face(position().add(heading), 180); rush(heading, .62); } else halt();
                ram(w, run, 1.3, .9); if (k % 3 == 0) dust(w, position(), 10, .8); if (k % 6 == 0) playSound(SoundEvents.DEEPSLATE_TILES_STEP, 2, .5f);
            } else halt();
        } else if (m == SLAM) {
            if (k == 7) { mark(w, position(), 4.2, 13); playSound(SoundEvents.SHULKER_CLOSE, 3, .6f); }
            if (k == 20) { for (LivingEntity e : foes(w, 5)) if (e.position().subtract(position()).horizontalDistance() < 4.2 && Math.abs(e.getY() - getY()) < 2.5) crush(w, e, 1.5, .8); ring(position(), .42, 12, .8, ParticleTypes.PORTAL); dust(w, position(), 110, 2); playSound(SoundEvents.GENERIC_EXPLODE.value(), 1, .7f); shake(w, 2, 0xd0a0ff); }
        } else if (m == SPIT) {
            if (t != null && k < 14) face(t.position(), 16);
            if (k == 15) { playSound(SoundEvents.LLAMA_SPIT, 3, .5f); if (t != null) for (int i = 0; i < 5; i++) { Vec3 at = t.position().add(i == 0 ? Vec3.ZERO : scatter(4.5)); at = new Vec3(at.x, floor(w, at), at.z); lob(w, at, 1.9, 14 + i * 4, .9, new ItemParticleOption(ParticleTypes.ITEM, Items.SLIME_BALL), null); } }
        }
    }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() { return SoundEvents.SHULKER_AMBIENT; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return now() == ROLL || now() == SLAM ? SoundEvents.SHULKER_HURT_CLOSED : SoundEvents.SLIME_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.SHULKER_DEATH; }
    @Override public float getVoicePitch() { return .5f; }
}
