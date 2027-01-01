package eternia.boss;

import java.util.ArrayList;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Octavian, an octopus with too many hands and something in each. What no other beast does: every one of his attacks
 * belongs to a thing he holds, and it can be knocked out of that hand for good. Empty-handed he has no idea what to do.
 */
final class Octavian extends Boss {
    private static final Move CUTLASS = new Move("cutlass", 22), TRIDENT = new Move("trident", 24), ANCHOR = new Move("anchor", 34), FLURRY = new Move("flurry", 56), INK = new Move("ink", 28);
    private static final List<Move> MOVES = List.of(CUTLASS, TRIDENT, ANCHOR, FLURRY, INK);
    /** What he holds, in the order of the clips: cutlass 1, anchor 2, frying pan 4, trident 8, hatch 16, bottle 32. */
    static final int ALL = 63; private static final String[] THINGS = {"cutlass", "anchor", "frying pan", "trident", "hatch", "bottle"};
    static final int BARE = 260;
    private int since, bare, hits;

    Octavian(EntityType<? extends Boss> type, Level level) { super(type, level); state(ALL); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .2; }
    @Override protected double near() { return 3.4; }
    private boolean has(int i) { return (state() & 1 << i) != 0; }
    int things() { return Integer.bitCount(state()); }
    private int other() { var l = new ArrayList<Integer>(); for (int i : new int[]{2, 4, 5}) if (has(i)) l.add(i); return l.isEmpty() ? -1 : l.get(random.nextInt(l.size())); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++; var can = new ArrayList<Move>();
        if (dist < 4.8) { if (has(0)) can.add(CUTLASS); if (has(1)) can.add(ANCHOR); if (other() >= 0) can.add(FLURRY); if (can.isEmpty() || since % 5 == 0) can.add(INK); }
        else if (dist < 15 && has(3)) can.add(TRIDENT); else if (dist < 9) can.add(INK);
        return can.isEmpty() ? null : can.get(random.nextInt(can.size()));
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == CUTLASS) { if (k < 8 && t != null) face(t.position(), 12); if (k == 3) playSound(SoundEvents.ARMOR_EQUIP_IRON.value(), 1.5f, .8f); if (k == 12) { sweep(w, 4.8, 65, 1.1, .5); playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .9f); } }
        else if (m == TRIDENT) {
            if (k < 8 && t != null) face(t.position(), 14); if (k == 8) { line(w, position(), look(), 15, 6); playSound(SoundEvents.TRIDENT_THROW.value(), 2, .7f); }
            if (k == 14) { Vec3 d = look(); for (int i = 2; i < 15; i++) { Vec3 q = position().add(d.scale(i)); w.sendParticles(ParticleTypes.CRIT, q.x, q.y + 1.2, q.z, 4, .1, .1, .1, .05); w.sendParticles(ParticleTypes.BUBBLE_POP, q.x, q.y + 1.2, q.z, 3, .2, .2, .2, .02); } for (LivingEntity e : along(w, position(), d, 15, .8)) hit(w, e, 1.2, .8); playSound(SoundEvents.TRIDENT_HIT, 2, .8f); }
        } else if (m == ANCHOR) {
            if (k < 12 && t != null) face(t.position(), 7); if (k == 6) { playSound(SoundEvents.CHAIN_PLACE, 3, .5f); } if (k == 8) mark(w, ahead(3), 3, 13);
            if (k == 21) { for (LivingEntity e : foes(w, 8)) if (e.getBoundingBox().distanceToSqr(ahead(3)) < 9) crush(w, e, 1.7, .9); dust(w, ahead(3), 90, 1.6); playSound(SoundEvents.ANVIL_LAND, 1.8f, .5f); shake(w, 2, 0xffe0c0); }
        } else if (m == FLURRY) {
            if (t != null) face(t.position(), 6);
            for (int[] h : new int[][]{{11, 0}, {20, 3}, {29, 2}, {38, 5}, {48, 1}}) if (k == h[0]) { boolean holds = has(h[1]); sweep(w, 4.6, 40, holds ? .8 : .35, .25); playSound(holds ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.SLIME_ATTACK, 1.6f, .8f + h[0] * .01f); }
        } else if (m == INK) {
            if (k == 3) { mark(w, position(), 6, 10); playSound(SoundEvents.SQUID_AMBIENT, 2, .5f); }
            if (k == 13) { w.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1.4, getZ(), 180, 2.4, .8, 2.4, .25); playSound(SoundEvents.SQUID_SQUIRT, 3, .6f); for (LivingEntity e : foes(w, 6)) if (e.distanceTo(this) < 6.6 && harm(w, e, .6, eternia.power.Element.WATER)) e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0)); }
        }
    }
    /** One of his things flies off. */
    void drop(ServerLevel w, int i) {
        if (i < 0 || !has(i) || stunned()) return;
        state(state() & ~(1 << i)); bare = 0; hits = 0; playSound(SoundEvents.ITEM_BREAK.value(), 1.6f, .7f); playSound(SoundEvents.ANVIL_PLACE, 1, 1.6f);
        w.sendParticles(ParticleTypes.CRIT, getX(), getY() + 2, getZ(), 30, 1, .6, 1, .4); for (ServerPlayer p : fighters(w)) p.sendOverlayMessage(eternia.text.Emphasis.CHAT.of("There goes his **" + THINGS[i] + "**!"));
        if (things() == 0) later(1, () -> stun(110));
    }
    @Override protected void answered(ServerPlayer p, String how) {
        if (!how.equals("parry")) return; Move m = now(); int i = m == CUTLASS ? 0 : m == ANCHOR ? 1 : m == TRIDENT ? 3 : m == FLURRY ? other() : -1; later(1, () -> drop((ServerLevel) level(), i));
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        String kind = eternia.combat.Guard.kind(source); if (stunned() || damageCooldownTime > 10) return amount;
        if (kind.equals("heavy") || kind.equals("plunge") || amount >= 3 && ++hits >= 8) { var l = new ArrayList<Integer>(); for (int i = 0; i < 6; i++) if (has(i)) l.add(i); if (!l.isEmpty()) drop(w, l.get(random.nextInt(l.size()))); }
        return amount * (1 - .1f * things());
    }
    @Override protected void always(ServerLevel w) {
        if (things() == 0 && !stunned() && ++bare > BARE) { bare = 0; state(ALL); playSound(SoundEvents.CHEST_OPEN, 2, .7f); playSound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 2, .8f); }
        gauge(stunned() ? null : things() == 0 ? "Empty-handed! He is looking for new things" : "Parry or strike hard to disarm him", things() / 6.0, BossEvent.BossBarColor.RED);
    }
    @Override protected void restart(ServerLevel w) { state(ALL); bare = hits = 0; }
    @Override public void animateHead(eternia.model.Animator.Layer head, float ticks) { head.play("wear_" + (state() & ALL), ticks); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SQUID_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SQUID_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SQUID_DEATH; }
    @Override public float getVoicePitch() { return .6f; }
}
