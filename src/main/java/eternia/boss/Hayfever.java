package eternia.boss;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The Scarecrow King. What no other boss does: he stands still among copies of himself, and you have to find him. Tests the guard, and your eyes. */
public final class Hayfever extends Boss {
    private static final Move RAKE = new Move("rake", 22), FLURRY = new Move("flurry", 50), CROWS = new Move("crows", 30), SHUFFLE = new Move("shuffle", 20), POSE = new Move("pose", 130), BOO = new Move("boo", 26);
    private static final List<Move> MOVES = List.of(RAKE, FLURRY, CROWS, SHUFFLE, POSE, BOO);
    private int met, since; private float hidAt = 1;

    public Hayfever(EntityType<? extends Hayfever> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected Component title() { return now() == POSE ? Component.literal("Which one is he?") : super.title(); }
    @Override protected double near() { return 3; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (++since > 5 && dist < 16 && up < 4 && up > -4 || share() < hidAt - .25) { since = 0; hidAt = share(); return SHUFFLE; }
        if (up > 3 || dist > 11) return CROWS;
        if (dist < 4.4) return random.nextInt(100) < 50 ? FLURRY : random.nextInt(3) == 0 ? CROWS : RAKE;
        return dist > 6 && random.nextInt(8) == 0 ? CROWS : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == RAKE) { if (k < 7 && t != null) face(t.position(), 14); if (k == 11) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6f, .6f); sweep(w, 4.8, 70, 1, .6); } }
        else if (m == FLURRY) {
            if (k == 1) met = 0;
            if (t != null && (k < 11 || k > 16 && k < 23 || k > 28 && k < 35)) face(t.position(), 12);
            if (k == 14 || k == 26 || k == 38) { playSound(SoundEvents.TRIDENT_THROW.value(), 1.4f, .8f + k * .01f); rush(look(), .35); sweep(w, 5.2, 28, .75, .15); }
            if (k == 40 && met >= 3) { playSound(SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 1.5f, .7f); stun(70); }
        }
        else if (m == CROWS) {
            if (t != null) face(t.position(), 10);
            if (k == 10) { playSound(SoundEvents.PARROT_IMITATE_PHANTOM, 2, .6f); for (LivingEntity e : foes(w, 24)) for (int i = 0; i < 4; i++) { int q = i; later(1 + i * 9, () -> { if (e.isAlive()) lob(w, new Vec3(e.getX(), floor(w, e.position()), e.getZ()).add(q == 0 ? Vec3.ZERO : scatter(2)), 1.7, 18, .7, ParticleTypes.SQUID_INK, null); }); } }
        }
        else if (m == SHUFFLE) { if (k % 3 == 0) { LandBosses.bits(w, position().add(0, 1.8, 0), Blocks.HAY_BLOCK, 20, .8); playSound(SoundEvents.GRASS_BREAK, 2, .7f); } }
        else if (m == POSE) { if (k % 30 == 10) playSound(SoundEvents.SCAFFOLDING_STEP, .8f, .6f); }
        else if (m == BOO) {
            if (k == 1 && t != null) mark(w, position(), 4.2, 13);
            if (k == 13) { playSound(SoundEvents.RAVAGER_ROAR, 1.2f, 1.4f); shake(w, 1, 0xffc94f); LandBosses.bits(w, position().add(0, .5, 0), Blocks.HAY_BLOCK, 80, 2); strike(w, position(), 4.2, 1.3, .9); }
        }
    }
    /** Behind the straw he and his doubles take their places in a ring round whoever he fights. */
    @Override protected void ended(ServerLevel w, Move m) {
        if (m == POSE) { props(w).forEach(p -> { LandBosses.bits(w, p.position().add(0, 1.5, 0), Blocks.HAY_BLOCK, 30, .6); p.discard(); }); LivingEntity t = getTarget(); if (t != null) { beside(w, t); begin(BOO); } return; }
        if (m != SHUFFLE) return;
        LivingEntity t = getTarget(); Vec3 mid = t == null ? position() : t.position(); var spots = new ArrayList<Vec3>(); double turn = random.nextDouble() * 6;
        for (int i = 0; i < 4; i++) for (double r = 7; r > 2.5; r -= 1) {
            double a = turn + i * Math.PI / 2 + (random.nextDouble() - .5) * .7; Vec3 q = mid.add(Math.cos(a) * r, 0, Math.sin(a) * r); q = new Vec3(q.x, floor(w, q), q.z);
            if (Math.abs(q.y - mid.y) < 3 && room(w, q)) { spots.add(q); break; }
        }
        if (spots.size() < 2) return;
        java.util.Collections.shuffle(spots); Vec3 mine = spots.removeFirst(); teleportTo(mine.x, mine.y, mine.z);
        for (Vec3 q : spots) { Prop p = prop(w, LandBosses.strawMan, q); if (p != null) aimAt(p, mid); }
        aimAt(this, mid); for (LivingEntity e : foes(w, 20)) if (e instanceof ServerPlayer p) p.sendOverlayMessage(Component.literal("Which one is he? Look for the one that moves!").withStyle(net.minecraft.ChatFormatting.GOLD));
        begin(POSE);
    }
    private static void aimAt(LivingEntity e, Vec3 at) { float yaw = (float) Math.toDegrees(Math.atan2(at.z - e.getZ(), at.x - e.getX())) - 90; e.setYRot(yaw); e.setYBodyRot(yaw); e.setYHeadRot(yaw); }
    private boolean room(ServerLevel w, Vec3 q) { return w.noCollision(this, getBoundingBox().move(q.subtract(position())).deflate(.1, 0, .1).move(0, .6, 0)); }
    private void beside(ServerLevel w, LivingEntity t) {
        for (int i = 0; i < 16; i++) { double a = random.nextDouble() * Math.PI * 2; Vec3 q = t.position().add(Math.cos(a) * 2.6, 0, Math.sin(a) * 2.6); q = new Vec3(q.x, floor(w, q), q.z); if (Math.abs(q.y - t.getY()) < 3 && room(w, q)) { LandBosses.bits(w, position().add(0, 1.5, 0), Blocks.HAY_BLOCK, 40, .6); teleportTo(q.x, q.y, q.z); aimAt(this, t.position()); return; } }
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (now() == SHUFFLE) return 0;
        if (now() == POSE) { props(w).forEach(p -> { LandBosses.bits(w, p.position().add(0, 1.5, 0), Blocks.HAY_BLOCK, 30, .6); p.discard(); }); playSound(SoundEvents.VILLAGER_HURT, 1.6f, .5f); stun(100); }
        return amount;
    }
    @Override protected void smashed(ServerLevel w, Prop prop, LivingEntity by) {
        playSound(SoundEvents.WITCH_CELEBRATE, 2, .6f); harm(w, by, .5, eternia.power.Element.WIND);
        for (int i = 0; i < 3; i++) { int q = i; later(4 + i * 8, () -> { if (by.isAlive()) lob(w, new Vec3(by.getX(), floor(w, by.position()), by.getZ()).add(q == 0 ? Vec3.ZERO : scatter(1.6)), 1.6, 16, .6, ParticleTypes.SQUID_INK, null); }); }
    }
    @Override protected void answered(ServerPlayer p, String how) { if (now() == FLURRY && (how.equals("guard") || how.equals("parry"))) met++; }
    @Override protected void restart(ServerLevel w) { hidAt = 1; since = 0; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.GRASS_HIT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.VILLAGER_DEATH; }
    @Override public float getVoicePitch() { return .6f; }
}
