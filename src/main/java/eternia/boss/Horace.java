package eternia.boss;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The Night Rider. What no other boss does: his head fights somewhere else. While it is out he rides blind, and only the head can be beaten. Tests where you run. */
public final class Horace extends Boss {
    private static final Move THROW = new Move("throw", 32), SLASH = new Move("slash", 26), REAR = new Move("rear", 36), GALLOP = new Move("gallop", 62), WHISTLE = new Move("whistle", 26);
    private static final List<Move> MOVES = List.of(THROW, SLASH, REAR, GALLOP, WHISTLE);
    /** What gets through with his head on, and off; how long it stays out; what a smashed one costs him. */
    static final float SEES = .6f, BLIND = .35f, SMASHED = .04f; static final int OUT = 300;
    private final Set<UUID> rammed = new HashSet<>(); private Prop head; private int out, since = 200, rides; private Vec3 way = Vec3.ZERO;

    public Horace(EntityType<? extends Horace> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .36; }
    @Override protected float turn() { return 12; }
    @Override public float maxUpStep() { return 2; }
    /** Whether his head is somewhere else. */
    boolean headless() { return state() == 1; }
    Prop head() { return head; }

    @Override protected void always(ServerLevel w) {
        since++; gauge(!headless() || stunned() ? null : "Smash his head!", 1 - (double) out / OUT, BossEvent.BossBarColor.YELLOW); if (!headless()) return;
        since = 0; if (head == null || head.isRemoved() || ++out > OUT) { if (now() == NONE || head == null || head.isRemoved()) back(w); return; }
        LivingEntity near = null; double best = 26; for (LivingEntity e : foes(w, 40)) if (e.distanceTo(head) < best) { best = e.distanceTo(head); near = e; } if (near == null) return;
        Vec3 d = near.position().subtract(head.position()); head.glide(head.position(), (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90);
        if (out % 30 == 20) w.playSound(null, head.blockPosition(), SoundEvents.WITCH_CELEBRATE, getSoundSource(), 2.4f, .6f);
        if (out % (share() < .5f ? 30 : 44) == 25) { w.playSound(null, head.blockPosition(), SoundEvents.BLAZE_SHOOT, getSoundSource(), 2, .7f); Vec3 at = new Vec3(near.getX(), floor(w, near.position()), near.getZ()); LivingEntity e = near; lob(w, at, 2, 17, 1, ParticleTypes.FLAME, q -> { if (e.position().distanceTo(q) < 2.4) e.igniteForSeconds(3); }); }
    }
    void lose(ServerLevel w, Vec3 at) {
        head = prop(w, LandBosses.pumpkinHead, new Vec3(at.x, floor(w, at), at.z)); if (head == null) return; out = 0; state(1); dust(w, head.position(), 30, .8); w.sendParticles(ParticleTypes.FLAME, at.x, at.y + .5, at.z, 40, .6, .4, .6, .05);
    }
    private void back(ServerLevel w) { if (head != null && !head.isRemoved()) { w.sendParticles(ParticleTypes.FLAME, head.getX(), head.getY() + .6, head.getZ(), 30, .4, .4, .4, .06); head.discard(); } head = null; state(0); since = 0; if (now() == NONE) begin(WHISTLE); }
    @Override protected void smashed(ServerLevel w, Prop prop, LivingEntity by) { if (prop != head) return; head = null; state(0); since = 0; playSound(SoundEvents.PUMPKIN_CARVE, 3, .5f); playSound(SoundEvents.SKELETON_HORSE_HURT, 3, .6f); hurtServer(w, w.damageSources().magic(), getMaxHealth() * SMASHED); stun(110); }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { return stunned() || source.getEntity() == null ? amount : amount * (headless() ? BLIND : SEES); }
    @Override public void bend(eternia.model.Pose pose, float partial) { if (state() != 1 && !stunned()) return; int b = pose.bone("pumpkin"); if (b >= 0) pose.setScale(b, 0, 0, 0); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); if (!headless() && since > 240 && dist < 18) return THROW;
        if (headless()) return dist < 5 && roll < 40 ? SLASH : GALLOP;
        if (dist < 5) return roll < 55 ? SLASH : roll < 85 ? REAR : GALLOP;
        return dist > 7 && dist < 24 ? GALLOP : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != GALLOP) halt(); if (t != null && k < 9 && m != GALLOP) face(t.position(), 14);
        if (m == THROW) { if (k == 2) playSound(SoundEvents.WITCH_CELEBRATE, 3, .5f); if (k == 6 && t != null) { Vec3 d = t.position().subtract(position()).multiply(1, 0, 1).normalize(); way = position().add(d.yRot(random.nextBoolean() ? .9f : -.9f).scale(9)); way = new Vec3(way.x, floor(w, way), way.z); mark(w, way, 2.4, 14); } if (k == 15) { playSound(SoundEvents.BLAZE_SHOOT, 2, .5f); state(1); out = 0; Vec3 at = way, a = position().add(0, 3, 0); for (int i = 0; i < 6; i++) { Vec3 q = a.lerp(at, i / 6.).add(0, Math.sin(i * Math.PI / 6) * 2, 0); w.sendParticles(ParticleTypes.FLAME, q.x, q.y, q.z, 10, .2, .2, .2, .02); } lose(w, at); strike(w, at, 2.4, 1.1, .5); } }
        else if (m == SLASH) { if (k == 3) mark(w, ahead(2.6), 2.8, 11); if (k == 14) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .6f); w.sendParticles(ParticleTypes.FLAME, ahead(2.6).x, getY() + 1.4, ahead(2.6).z, 24, 1.2, .5, 1.2, .03); sweep(w, 5.6, 75, 1.3, .6); } }
        else if (m == REAR) { if (k == 2) playSound(SoundEvents.SKELETON_HORSE_HURT, 3, .5f); if (k == 5) mark(w, ahead(2.2), 3.2, 14); if (k == 19) { playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2, .7f); shake(w, 2, 0xff9030); dust(w, ahead(2.2), 80, 2); for (LivingEntity e : foes(w, 7)) if (e.position().subtract(ahead(2.2)).horizontalDistance() < 3.3 && e.getY() - getY() < 1) crush(w, e, 1.6, .9); ring(ahead(2.2), .55, 13, .9, ParticleTypes.FLAME); } }
        else if (m == GALLOP) {
            if (k < 14) { halt(); if (k == 1) { rammed.clear(); playSound(SoundEvents.HORSE_ANGRY, 3, .5f); } if (k < 8 && t != null) face(t.position(), 24); if (k == 8) { way = look(); line(w, position(), way, 24, 8); } return; }
            if (k > 44 || cliff(w, position().add(way.scale(2.6))) || horizontalCollision && k > 18) { halt(); if (k > 44 || k > 18) { begin(NONE); wait = 12; if (headless() && out <= OUT && ++rides % 3 != 0 && getTarget() != null) begin(GALLOP); } return; }
            rush(way, headless() ? .8 : .7); if (k % 4 == 0) playSound(SoundEvents.HORSE_GALLOP, 2, .6f); w.sendParticles(ParticleTypes.FLAME, getX(), getY() + .2, getZ(), 5, .6, .1, .6, .01); ram(w, rammed, 1.5, 1.2);
        }
        else if (m == WHISTLE && k == 8) playSound(SoundEvents.NOTE_BLOCK_FLUTE.value(), 3, 1.6f);
    }
    @Override protected void restart(ServerLevel w) { state(0); head = null; out = 0; since = 200; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SKELETON_HORSE_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.SKELETON_HORSE_DEATH; }
    @Override public float getVoicePitch() { return .6f; }
}
