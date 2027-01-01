package eternia.boss;

import eternia.power.Element;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The Hungry Garden. What no other boss does: she is rooted to the spot, and she eats you. Tests your distance. */
public final class Snapdragon extends Boss {
    private static final Move SNAP = new Move("snap", 26), GULP = new Move("gulp", 38), CHEW = new Move("chew", 30), WHIP = new Move("whip", 30), BLOOM = new Move("bloom", 40), DIG = new Move("dig", 24);
    private static final List<Move> MOVES = List.of(SNAP, GULP, CHEW, WHIP, BLOOM, DIG);
    /** The share of her health that, lost while she chews, makes her spit you out and choke. */
    static final double CHOKE = .07;
    private LivingEntity meal; private double sore; private boolean fed;

    public Snapdragon(EntityType<? extends Snapdragon> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected int rest() { return 12; }
    @Override protected double near() { return 6; }
    @Override protected double range() { return 0; }
    @Override protected boolean step(ServerLevel w, Vec3 to, double speed) { halt(); if (getTarget() != null) face(to, turn()); return true; }
    @Override public boolean isPushable() { return false; }
    /** She has no legs: she goes down and comes up somewhere else. */
    @Override protected boolean catchUp(ServerLevel w, LivingEntity t) { begin(DIG); playSound(SoundEvents.ROOTED_DIRT_BREAK, 3, .5f); return true; }
    @Override protected Component title() { return now() == CHEW ? Component.literal("Swallowed! Hit her!") : super.title(); }
    @Override protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions d, float scale) { return new Vec3(0, 3, 0); }
    @Override public boolean shouldRiderSit() { return false; }

    @Override protected void always(ServerLevel w) { if (now() == CHEW) gauge("Hit her to get out", 1 - sore / CHOKE, BossEvent.BossBarColor.PINK); else { gauge(null, 0, null); if (!getPassengers().isEmpty()) out(w, false); } }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100);
        if (up > 4 || dist > 8) return roll < 60 ? BLOOM : null;
        if (dist > 5.6) return roll < 50 ? SNAP : BLOOM;
        if (fed) { fed = false; return roll < 50 ? SNAP : WHIP; }
        return roll < 32 ? GULP : roll < 60 ? SNAP : roll < 84 ? WHIP : BLOOM;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == SNAP) { if (k < 8 && t != null) face(t.position(), 14); if (k == 8) line(w, position(), look(), 7.5, 6); if (k == 13) { playSound(SoundEvents.EVOKER_FANGS_ATTACK, 2, .6f); for (LivingEntity e : along(w, position(), look(), 7.5, .9)) hit(w, e, 1.25, .4); } }
        else if (m == GULP) {
            if (k < 12 && t != null) face(t.position(), 12);
            if (k == 3) playSound(SoundEvents.SNIFFER_SNIFFING, 3, .6f);
            if (k == 12) mark(w, ahead(4.4), 2, 7);
            if (k == 19) {
                playSound(SoundEvents.EVOKER_FANGS_ATTACK, 2.4f, .4f); Vec3 at = ahead(4.4);
                for (LivingEntity e : foes(w, 8)) if (e.position().subtract(at).horizontalDistance() < 2 + e.getBbWidth() * .5 && Math.abs(e.getY() - getY()) < 3.5 && hit(w, e, .9, 0) && e.isAlive() && e.startRiding(this, true, true)) { meal = e; fed = true; sore = 0; begin(CHEW); playSound(SoundEvents.PLAYER_BURP, 1.5f, .4f); break; }
            }
        }
        else if (m == CHEW) {
            if (meal == null || meal.getVehicle() != this) { meal = null; begin(NONE); wait = 16; return; }
            if (k % 8 == 0) { playSound(SoundEvents.GENERIC_EAT.value(), 2, .5f); harm(w, meal, .6, Element.WATER); }
        }
        else if (m == WHIP) { if (k == 3) mark(w, position(), 5.2, 11); if (k == 14) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .5f); dust(w, position(), 60, 3); strike(w, position().add(0, .5, 0), 5.2, 1.15, 1); } }
        else if (m == BLOOM) { if (k >= 8 && k <= 29 && k % 7 == 1) { playSound(SoundEvents.ROOTED_DIRT_BREAK, 2, .7f); for (LivingEntity e : foes(w, 26)) lob(w, new Vec3(e.getX(), floor(w, e.position()), e.getZ()).add(k == 8 ? Vec3.ZERO : scatter(1.6)), 1.7, 17, .8, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MOSS_BLOCK.defaultBlockState()), q -> playSound(SoundEvents.EVOKER_FANGS_ATTACK, 1, .8f)); } }
        else if (m == DIG) { dust(w, position(), 16, 1.6); }
    }
    @Override protected void ended(ServerLevel w, Move m) {
        if (m == CHEW) { out(w, true); wait = 24; }
        else if (m == DIG && getTarget() != null) super.catchUp(w, getTarget());
    }
    private void out(ServerLevel w, boolean spat) {
        LivingEntity e = meal; meal = null; ejectPassengers(); if (e == null || !e.isAlive()) return;
        Vec3 to = ahead(2.4).add(0, 1, 0); if (w.noCollision(e, e.getBoundingBox().move(to.subtract(e.position())))) e.teleportTo(to.x, to.y, to.z); shove(e, look().scale(.9).add(0, .35, 0)); playSound(SoundEvents.LLAMA_SPIT, 3, .5f); if (spat) hit(w, e, .6, 0);
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (now() == CHEW && (sore += amount / getMaxHealth()) >= CHOKE) { out(w, false); playSound(SoundEvents.PANDA_SNEEZE, 3, .5f); stun(70); }
        return amount;
    }
    /** A dodge slips out of anything that holds you. */
    @Override protected void watched(ServerPlayer p, String move) { if (now() == CHEW && p == meal && move.equals("dodge")) { out((ServerLevel) level(), false); begin(NONE); wait = 20; } }
    @Override protected void restart(ServerLevel w) { ejectPassengers(); meal = null; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.AZALEA_LEAVES_HIT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.WITCH_DEATH; }
    @Override public float getVoicePitch() { return .7f; }
}
