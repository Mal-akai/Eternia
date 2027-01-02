package eternia.boss;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A door that stands in a cave and belongs to nothing. What no other beast does: it is opened and shut. Shut, it is a thick door; open,
 * somebody reaches out of it, and whoever slams it then, by hand, catches his fingers. PROVISIONAL BALANCE.
 */
public final class KnockKnock extends Boss {
    static final Move KNOCKING = new Move("knocking", 34), GRAB = new Move("grab", 60), HOP = new Move("hop", 32), TOPPLE = new Move("topple", 40), POST = new Move("post", 36);
    private static final List<Move> MOVES = List.of(KNOCKING, GRAB, HOP, TOPPLE, POST);
    /** When the door stands open in {@link #GRAB}, and what gets through it while it is shut. */
    static final int OPENS = 15, SHUTS = 50; static final double WOOD = .6;
    private Vec3 to = Vec3.ZERO; private final Set<UUID> caught = new HashSet<>();

    public KnockKnock(EntityType<? extends Boss> type, Level level) { super(type, level); soft = 1.7; }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .22; }
    @Override protected int rest() { return share() < .5 ? 12 : 18; }
    boolean open() { return now() == GRAB && ticksIn() >= OPENS && ticksIn() <= SHUTS; }

    @Override protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !open() || distanceTo(p) > 6) return InteractionResult.PASS; if (level() instanceof ServerLevel w) slam(w, p); return InteractionResult.SUCCESS;
    }
    void slam(ServerLevel w, LivingEntity by) {
        if (!open()) return; playSound(SoundEvents.WOODEN_DOOR_CLOSE, 3, .5f); playSound(SoundEvents.ENDERMAN_SCREAM, 1.5f, .6f); w.sendParticles(ParticleTypes.CRIT, getX() + look().x, getY() + 1.6, getZ() + look().z, 30, .5, .6, .5, .3); provoke(by); stun(130);
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { return stunned() ? amount : open() ? amount * 1.3f : (float) (amount * WOOD); }
    @Override protected void always(ServerLevel w) { gauge(getTarget() == null || stunned() ? null : open() ? "It is open! Right-click to slam the door" : "Shut. Wait until somebody reaches out", open() ? 1 - (ticksIn() - OPENS) / (double) (SHUTS - OPENS) : 0, open() ? BossEvent.BossBarColor.GREEN : BossEvent.BossBarColor.WHITE); }
    @Override protected void ended(ServerLevel w, Move m) { if (m == KNOCKING) begin(GRAB); }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); if (up > 4 || dist > 8) return dist < 18 ? roll < 50 ? POST : HOP : null;
        if (dist > 4.5) return roll < 30 ? KNOCKING : roll < 60 ? HOP : roll < 80 ? POST : null;
        return roll < 45 ? KNOCKING : roll < 78 ? TOPPLE : HOP;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != HOP) halt();
        if (m == KNOCKING) {                                          // who's there?
            if (t != null) face(t.position(), 10); if (k == 6 || k == 14 || k == 22) { playSound(SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 2, .8f); ring(position(), .5, 5, .5, ParticleTypes.CRIT); }
        } else if (m == GRAB) {
            if (k == 1) caught.clear(); if (k < 12 && t != null) face(t.position(), 6); if (k == 3) line(w, position(), look(), 7, 12); if (k == OPENS) playSound(SoundEvents.WOODEN_DOOR_OPEN, 3, .5f);
            if (k >= OPENS + 2 && k <= SHUTS - 6) for (LivingEntity e : along(w, position(), look(), 7, 1.6)) {
                double far = e.position().subtract(position()).horizontalDistance(); if (far > 2.4) shove(e, position().subtract(e.position()).multiply(1, 0, 1).normalize().scale(e.onGround() ? .11 : .04)); else if (k % 10 == 7 && hit(w, e, 1, .2)) caught.add(e.getUUID());
            }
            if (k == SHUTS) { playSound(SoundEvents.WOODEN_DOOR_CLOSE, 3, .6f); for (LivingEntity e : along(w, position(), look(), 4, 2)) hit(w, e, 1.2, 1.4); }
        } else if (m == HOP) {
            if (k < 5) halt(); if (k == 4) { Vec3 d = t == null ? Vec3.ZERO : t.position().subtract(position()).multiply(1, 0, 1); to = position().add(d.length() > 8 ? d.normalize().scale(8) : d); if (Double.isNaN(Place.search(w, to, 3, 4))) to = position(); mark(w, new Vec3(to.x, floor(w, to), to.z), 2.6, 13); }
            if (k >= 5 && k < 17) { Vec3 d = to.subtract(position()).multiply(1, 0, 1).scale(1. / Math.max(1, 17 - k)); setDeltaMovement(d.x, getDeltaMovement().y, d.z); } if (k >= 17) halt(); if (k == 18) { strike(w, position(), 2.7, 1.4, .8); dust(w, position(), 60, 1.2); playSound(SoundEvents.MACE_SMASH_GROUND, 2, .6f); }
        } else if (m == TOPPLE) {                                     // flat on its face, and on yours
            if (k < 9 && t != null) face(t.position(), 12); if (k == 9) line(w, position(), look(), 5, 7); if (k == 17) { for (LivingEntity e : along(w, position(), look(), 5.2, 1.7)) crush(w, e, 1.7, .6); dust(w, position().add(look().scale(3)), 90, 1.4); playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2, .8f); shake(w, 2, 0xcc7440); }
        } else if (m == POST) {
            if (t != null) face(t.position(), 10); if (k >= 8 && k <= 26 && k % 6 == 2 && t != null) { Vec3 at = k == 8 ? t.position() : t.position().add(scatter(3)); lob(w, new Vec3(at.x, floor(w, at), at.z), 1.6, 14, .9, ParticleTypes.WHITE_ASH, null); playSound(SoundEvents.BOOK_PAGE_TURN, 2, .7f); }
        }
    }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.WOODEN_DOOR_OPEN; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return stunned() || open() ? SoundEvents.ENDERMAN_HURT : SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR; }
    @Override public float getVoicePitch() { return .6f; }
}
