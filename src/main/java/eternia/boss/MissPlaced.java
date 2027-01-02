package eternia.boss;

import eternia.power.Element;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The Lost Cat. What no other boss does: she isn't where you see her. Her shadow and her footprints don't lie. Tests what you notice. */
public final class MissPlaced extends Boss {
    private static final Move SWIPE = new Move("swipe", 20), POUNCE = new Move("pounce", 26), VANISH = new Move("vanish", 20), YOWL = new Move("yowl", 38);
    private static final List<Move> MOVES = List.of(SWIPE, POUNCE, VANISH, YOWL);
    /** True hits that break the illusion; how long it stays broken after she is up again; how far off she looks, in pixels to her side and back. */
    static final int HITS = 3, CLEAR = 120; static final int[][] ASIDE = {{0, 0}, {44, 0}, {-44, 0}, {34, 34}, {-34, 34}, {0, 46}, {30, -30}, {-30, -30}};
    private int hits, clear, strikes, paw; private Vec3 from = Vec3.ZERO, to = Vec3.ZERO; private final Set<UUID> met = new HashSet<>();

    public MissPlaced(EntityType<? extends MissPlaced> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .33; }
    @Override protected int rest() { return share() < .5f ? 6 : 10; }
    @Override protected float turn() { return 16; }
    /** Which way she looks displaced; 0 when you see her as she is. */
    int aside() { return state(); }
    private void displace() { int had = state(); do state(1 + random.nextInt(ASIDE.length - 1)); while (state() == had); }

    @Override public void bend(eternia.model.Pose pose, float partial) {
        int s = state(), b = pose.bone("root"); if (b < 0) return; if (deathTime > 0 || s < 0 || s >= ASIDE.length) s = 0;
        off[0] += (ASIDE[s][0] - off[0]) * .12f; off[1] += (ASIDE[s][1] - off[1]) * .12f;
        pose.setPosX(b, pose.posX(b) + off[0]); pose.setPosZ(b, pose.posZ(b) + off[1]);
    }
    private final float[] off = new float[2];

    @Override protected void always(ServerLevel w) {
        boolean on = getTarget() != null && now() != ARRIVE;
        if (!on) { if (state() != 0) state(0); hits = 0; }
        else if (stunned()) clear = CLEAR;
        else if (clear > 0) clear--;
        else if (state() == 0) { displace(); playSound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 2, 1.2f); w.sendParticles(ParticleTypes.WITCH, getX(), getY() + 1, getZ(), 40, .8, .8, .8, 0); }
        gauge(!on ? null : state() == 0 ? "You see her!" : "Watch her footprints: " + hits + " of " + HITS, state() == 0 ? 1 : (double) hits / HITS, state() == 0 ? BossEvent.BossBarColor.GREEN : BossEvent.BossBarColor.PURPLE);
        if (state() != 0 && tickCount % 4 == 0 && onGround()) { Vec3 side = new Vec3(-look().z, 0, look().x).scale((paw++ & 1) == 0 ? .35 : -.35); w.sendParticles(ParticleTypes.SCULK_SOUL, getX() + side.x, getY() + .1, getZ() + side.z, 1, 0, 0, 0, 0); dust(w, position().add(side), 4, .15); }
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (source.getEntity() == null || stunned() || state() == 0) return amount;
        playSound(SoundEvents.AMETHYST_BLOCK_HIT, 2, .7f + hits * .2f); w.sendParticles(ParticleTypes.ENCHANTED_HIT, getX(), getY() + 1, getZ(), 24, .5, .6, .5, .2);
        if (++hits >= HITS) { hits = 0; state(0); playSound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 3, .6f); playSound(SoundEvents.GLASS_BREAK, 2, .7f); stun(90); }
        return amount;
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100);
        if (dist < 3.4) return ++strikes % 5 == 0 ? VANISH : roll < 72 ? SWIPE : YOWL;
        if (dist < 13 && roll < 70) return POUNCE;
        return dist < 24 && roll < 88 ? VANISH : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != POUNCE) halt();
        if (m == SWIPE) { if (k < 6 && t != null) face(t.position(), 20); if (k == 2) mark(w, ahead(1.9), 1.8, 8); if (k == 10) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, 1.3f); w.sendParticles(ParticleTypes.SWEEP_ATTACK, ahead(1.9).x, getY() + 1, ahead(1.9).z, 1, 0, 0, 0, 0); sweep(w, 3.9, 60, 1.1, .3); } }
        else if (m == POUNCE) {
            if (k < 8) { halt(); if (t != null) face(t.position(), 20); if (k == 7) { from = position(); to = landing(w, from, t == null ? ahead(5) : t.position(), 14); mark(w, to, 2.2, 9); met.clear(); playSound(SoundEvents.FOX_SCREECH, 2.5f, .6f); } }
            else if (k <= 16) { leap(from, to, (k - 7) / 9., 2.2); if (k == 16) { dust(w, position(), 30, 1); playSound(SoundEvents.PHANTOM_BITE, 2, .8f); strike(w, position(), 2.3, 1.4, .5); } } else halt();
        }
        else if (m == VANISH) {
            if (k == 2) playSound(SoundEvents.ENDERMAN_TELEPORT, 2, 1.4f);
            if (k == 10) { w.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1, getZ(), 60, .6, .9, .6, .4); if (t != null) { Vec3 back = t.getViewVector(1).multiply(-1, 0, -1); if (back.lengthSqr() < .01) back = look(); Vec3 q = landing(w, t.position(), t.position().add(back.normalize().scale(3)), 3); setPos(q.x, q.y, q.z); needsSync = true; face(t.position(), 360); } if (state() != 0) displace(); w.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1, getZ(), 60, .6, .9, .6, .4); }
        }
        else if (m == YOWL) { if (k == 4) mark(w, position(), 6, 11); if (k == 15) { playSound(SoundEvents.OCELOT_HURT, 4, .35f); shake(w, 1, 0xa090ff); w.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + 1, getZ(), 80, 2.6, .6, 2.6, .05); for (LivingEntity e : foes(w, 7)) if (e.distanceTo(this) < 6.4 && harm(w, e, .9, Element.DARKNESS)) { e.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.DARKNESS, 70, 0, false, false)); shove(e, e.position().subtract(position()).multiply(1, 0, 1).normalize().scale(.8).add(0, .25, 0)); } if (state() != 0) displace(); } }
    }
    /** Out of a vanish she strikes at once. */
    @Override protected void ended(ServerLevel w, Move m) { if (m == VANISH && getTarget() != null) begin(share() < .5f ? random.nextBoolean() ? SWIPE : YOWL : SWIPE); }
    @Override protected void restart(ServerLevel w) { hits = 0; clear = 0; state(0); }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.OCELOT_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.OCELOT_DEATH; }
    @Override public float getVoicePitch() { return .55f; }
}
