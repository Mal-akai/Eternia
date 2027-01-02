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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A shark in a hat that swims through the ground. What no other beast does: the health it takes is a loan. Hit it within
 * ten seconds and you get it back; let the time run out and it keeps it, with interest. Under the ground nothing touches
 * it, but a bite that meets a raised guard leaves it flapping on dry land. PROVISIONAL BALANCE.
 */
public final class LoanShark extends Boss {
    static final Move AIM = new Move("under", 16), LUNGE = new Move("lunge", 26), BREACH = new Move("breach", 44), SPIT = new Move("spit", 30), TAIL = new Move("tail", 26);
    private static final List<Move> MOVES = List.of(AIM, LUNGE, BREACH, SPIT, TAIL);
    /** Ticks to win a loan back, the share of a blow that comes back, and what the shark gains for each point that was not won back. */
    static final int TERM = 200; static final double BACK = .6, INTEREST = 2.5;
    /** Ticks it stays above the ground after a move. */
    static final int SURFACED = 26;
    private static final class Loan { float owed; int until; }
    private final Map<UUID, Loan> loans = new HashMap<>();
    private final Set<UUID> run = new HashSet<>();
    private Vec3 heading = Vec3.ZERO, to = Vec3.ZERO; private int up, landed;

    public LoanShark(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    /** Only its fin shows, and nothing can hurt it. */
    boolean under() { return state() == 1 && (now() == NONE || now() == AIM); }
    @Override public void animate(eternia.model.Animator.Layer body, float ticks) { if (deathTime == 0 && now() == NONE && state() == 1) { body.speed(1, ticks); body.play("under", ticks); } else super.animate(body, ticks); }
    @Override protected double pace() { return under() ? .33 : .1; }
    @Override protected double near() { return 5; }
    @Override protected float turn() { return under() ? 14 : 5; }
    @Override protected int rest() { return SURFACED + 8; }
    @Override protected boolean buoyant() { return !isInLava(); }

    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (under()) { if (source.getDirectEntity() instanceof LivingEntity) playSound(SoundEvents.NETHERRACK_HIT, 1.4f, .6f); return 0; }
        if (source.getEntity() instanceof ServerPlayer p) { Loan l = loans.get(p.getUUID()); if (l != null && l.owed > 0) {
            float back = (float) Math.min(l.owed, amount * BACK); l.owed -= back; p.heal(back); w.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 1.6, p.getZ(), 3, .3, .3, .3, 0); w.playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, getSoundSource(), .7f, 1.3f);
            if (l.owed <= .01f) loans.remove(p.getUUID());
        } }
        return amount;
    }
    /** What it bit off is only lent. */
    private boolean bite(ServerLevel w, LivingEntity e, double times, double push, boolean heavy) {
        float before = e.getHealth() + e.getAbsorptionAmount(); if (!(heavy ? crush(w, e, times, push) : hit(w, e, times, push))) return false;
        float took = before - e.getHealth() - e.getAbsorptionAmount();
        if (took > 0 && e instanceof ServerPlayer p && p.isAlive()) { Loan l = loans.computeIfAbsent(p.getUUID(), x -> new Loan()); l.owed += took; l.until = tickCount + TERM; w.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.GOLD_NUGGET), p.getX(), p.getY() + 1, p.getZ(), 12, .3, .4, .3, .1); }
        return true;
    }
    float owed(ServerPlayer p) { Loan l = loans.get(p.getUUID()); return l == null ? 0 : l.owed; }
    @Override protected void answered(ServerPlayer p, String how) { if (now() != LUNGE || !how.equals("guard") && !how.equals("parry")) return; int down = how.equals("parry") ? 110 : 70; later(1, () -> { stun(down); playSound(SoundEvents.COD_FLOP, 3, .5f); }); }
    @Override protected void always(ServerLevel w) {
        if (getTarget() == null && now() == NONE) state(0);
        else if (now() == NONE && state() == 0 && !stunned() && ++up > SURFACED) { state(1); dust(w, position(), 60, 1.6); playSound(SoundEvents.NETHERRACK_BREAK, 2, .5f); }
        if (now() != NONE) up = 0;
        if (under() && tickCount % 2 == 0) dust(w, position(), 5, .7);
        float all = 0; int last = 0;
        for (var it = loans.entrySet().iterator(); it.hasNext(); ) { var l = it.next(); if (l.getValue().until <= tickCount) { float keep = (float) (l.getValue().owed * INTEREST); it.remove(); if (getTarget() != null && keep > .5f) { heal(keep); playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 2, .7f); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 2, getZ(), 30, 1.4, .8, 1.4, 0); } continue; } all += l.getValue().owed; last = Math.max(last, l.getValue().until - tickCount); }
        gauge(all > .5f && !duel() ? "It owes hearts to " + names(w, loans.keySet()) + ": hit it to get yours back" : all > .5f ? "It owes you " + Math.max(1, Math.round(all / 2)) + (Math.round(all / 2) > 1 ? " hearts" : " heart") + ": hit it to get them back" : under() && getTarget() != null ? "Nothing reaches it down there. Guard its bite!" : null, all > .5f ? last / (double) TERM : 1, all > .5f ? BossEvent.BossBarColor.GREEN : BossEvent.BossBarColor.WHITE);
    }
    @Override protected void restart(ServerLevel w) { loans.clear(); state(0); }
    @Override protected void begun(ServerLevel w, LivingEntity by) { up = SURFACED - 8; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (state() == 0) return dist < 5 && random.nextInt(6) == 0 ? TAIL : null;      // it has to dive first
        int roll = random.nextInt(100);
        if (up > 2.5 || dist > 15) return roll < 60 ? SPIT : BREACH;
        if (dist > 12) return null;
        return roll < 48 ? AIM : roll < 75 ? BREACH : roll < 90 ? SPIT : dist < 5 ? TAIL : AIM;
    }
    @Override protected void ended(ServerLevel w, Move m) { if (m == AIM) { state(0); begin(LUNGE); } else if (m == STUNNED) state(0); }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != LUNGE && m != BREACH) halt();
        if (m == AIM) {
            if (k < 7 && t != null) face(t.position(), 25);
            if (k == 7) { heading = look(); line(w, position(), heading, 13, 12); playSound(SoundEvents.NOTE_BLOCK_BASS.value(), 3, .5f); }
            dust(w, position(), 8, .9);
        } else if (m == LUNGE) {
            if (k == 1) { run.clear(); dust(w, position(), 80, 1.5); playSound(SoundEvents.PHANTOM_BITE, 3, .5f); setDeltaMovement(getDeltaMovement().add(0, .2, 0)); }
            if (k <= 13) { rush(heading, .95); for (LivingEntity e : foes(w, 3)) if (getBoundingBox().inflate(.7, .3, .7).intersects(e.getBoundingBox()) && run.add(e.getUUID())) bite(w, e, 1.7, .9, false); } else halt();
        } else if (m == BREACH) {
            if (k < 4) halt();
            if (k == 4) { state(0); to = t == null ? position() : t.position(); Vec3 d = to.subtract(position()).multiply(1, 0, 1); if (d.length() > 13) to = position().add(d.normalize().scale(13)); to = new Vec3(to.x, floor(w, to), to.z); landed = 0; mark(w, to, 3.4, 20); dust(w, position(), 90, 1.6); playSound(SoundEvents.DOLPHIN_JUMP, 3, .5f); setDeltaMovement(0, .78, 0); }
            if (k > 4 && landed == 0) {
                Vec3 d = to.subtract(position()).multiply(1, 0, 1); int left = Math.max(1, 24 - k); setDeltaMovement(d.x / left, getDeltaMovement().y, d.z / left);
                if (k > 14 && onGround() || k >= 30) { landed = k; halt(); for (LivingEntity e : foes(w, 5)) if (e.getBoundingBox().distanceToSqr(position()) < 3.5 * 3.5) bite(w, e, 1.8, .9, true); dust(w, position(), 130, 2.2); playSound(SoundEvents.GENERIC_EXPLODE.value(), 1, .9f); shake(w, 2, 0xffc0a0); }
            }
            if (landed > 0) halt();
        } else if (m == SPIT) {
            if (k == 1) { state(0); dust(w, position(), 60, 1.4); }
            if (t != null) face(t.position(), 12);
            if (k == 13) { playSound(SoundEvents.CHAIN_BREAK, 3, .7f); if (t != null) for (int i = 0; i < 6; i++) { Vec3 at = t.position().add(i == 0 ? Vec3.ZERO : scatter(4)); at = new Vec3(at.x, floor(w, at), at.z); lob(w, at, 1.6, 16 + i * 4, .8, new ItemParticleOption(ParticleTypes.ITEM, Items.GOLD_INGOT), null); } }
        } else if (m == TAIL) {
            if (k == 1) { state(0); mark(w, position(), 4.2, 11); dust(w, position(), 60, 1.4); }
            if (k == 12) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .5f); for (LivingEntity e : foes(w, 5)) if (e.position().subtract(position()).horizontalDistance() < 4.4 && Math.abs(e.getY() - getY()) < 2.5) bite(w, e, 1.3, 1.3, false); }
        }
    }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() { return under() ? null : SoundEvents.DOLPHIN_AMBIENT; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.DOLPHIN_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.DOLPHIN_DEATH; }
    @Override public float getVoicePitch() { return .45f; }
}
