package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/**
 * The queen of a board without edges. What no other beast does: she plays by rules you may know. She shows a piece, and every
 * square that piece could take from where she stands is struck. Stand on a square it can't reach, and she is in check.
 * PROVISIONAL BALANCE.
 */
public final class Checkmate extends Islander {
    static final Move PLAY = new Move("play", 64), LANCE = new Move("lance", 28), SWEEP = new Move("sweep", 28), CASTLE = new Move("castle", 38), PAWNS = new Move("pawns", 36);
    private static final List<Move> MOVES = List.of(PLAY, LANCE, SWEEP, CASTLE, PAWNS);
    /** What she plays. State: 0 nothing, else one more than the ordinal. */
    enum Piece {
        ROOK("Rook: straight lines"), BISHOP("Bishop: diagonals"), KNIGHT("Knight: two and one"), QUEEN("Queen: lines and diagonals");
        final String says; Piece(String says) { this.says = says; }
        /** Whether it takes a square so many squares away. The square she stands on is never safe. */
        boolean takes(int i, int j) {
            int a = Math.abs(i), b = Math.abs(j); if (a > SQUARES || b > SQUARES) return false; if (a + b == 0) return true;
            boolean line = a == 0 || b == 0, slope = a == b; return switch (this) { case ROOK -> line; case BISHOP -> slope; case KNIGHT -> a + b == 3 && a * b == 2; case QUEEN -> line || slope; };
        }
    }
    /** Blocks to a side of a square, squares to each side of her, and the tick her move is made on. */
    static final int SIDE = 3, SQUARES = 4, FALLS = 52;
    private Piece piece = Piece.ROOK; private int next, marching, more; private Vec3 heading = Vec3.ZERO, board = Vec3.ZERO; private boolean taken;

    public Checkmate(EntityType<? extends Boss> type, Level level) { super(type, level); soft = 1.7; }
    @Override protected List<Move> moves() { return MOVES; }
    @Override public void animateHead(eternia.model.Animator.Layer head, float ticks) { head.play("plays_" + Math.min(4, state()), ticks); }
    @Override protected double pace() { return .21; }
    @Override protected int rest() { return more > 0 ? 2 : share() < .5 ? 10 : 16; }
    @Override protected void begun(ServerLevel w, LivingEntity by) { next = tickCount + 80; }
    @Override protected void restart(ServerLevel w) { state(0); more = 0; }
    static int square(double d) { return (int) Math.floor(d / SIDE + .5); }
    boolean takes(Vec3 at) { return piece.takes(square(at.x - board.x), square(at.z - board.z)); }
    void play(Piece p) { piece = p; taken = false; begin(PLAY); }

    @Override protected void always(ServerLevel w) {
        comeBack(w); if (now() != PLAY && state() != 0) state(0);
        for (Prop p : props(w)) {                                     // pawns march, one step at a time
            LivingEntity t = getTarget(); if (t == null) continue; Vec3 d = t.position().subtract(p.position()); double far = d.horizontalDistance();
            if (far < 1.3 && Math.abs(d.y) < 2.5) { p.discard(); w.sendParticles(ParticleTypes.EXPLOSION, p.getX(), p.getY() + .7, p.getZ(), 3, .3, .3, .3, 0); w.sendParticles(ParticleTypes.WITCH, p.getX(), p.getY() + .7, p.getZ(), 40, .8, .6, .8, .1); w.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), getSoundSource(), 1.5f, 1.2f); strike(w, p.position(), 2.4, 1, .6); continue; }
            Vec3 to = p.position().add(d.multiply(1, 0, 1).normalize().scale(.11)); double y = Place.search(w, to, 2, 3); if (!Double.isNaN(y)) { p.snapTo(to.x, y, to.z, (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90, 0); p.setYBodyRot(p.getYRot()); p.setYHeadRot(p.getYRot()); }
        }
        gauge(getTarget() == null || stunned() || now() != PLAY ? null : piece.says, 1 - Math.min(1, ticksIn() / (double) FALLS), BossEvent.BossBarColor.PURPLE);
    }
    @Override protected void smashed(ServerLevel w, Prop prop, LivingEntity by) { w.sendParticles(ParticleTypes.WITCH, prop.getX(), prop.getY() + .8, prop.getZ(), 20, .3, .4, .3, .1); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); boolean late = share() < .5;
        if ((tickCount > next || more > 0) && dist < 13) { if (more > 0) more--; else { more = late ? 1 : 0; taken = false; } Piece was = piece; do piece = Piece.values()[random.nextInt(late ? 4 : 3)]; while (piece == was); return PLAY; }
        if (tickCount > marching && props(w).isEmpty()) { marching = tickCount + 360; return PAWNS; }
        if (dist > 12 || up > 3) return dist < 24 ? CASTLE : null;
        if (dist > 5) return roll < 55 ? LANCE : roll < 75 ? CASTLE : null;
        return roll < 45 ? SWEEP : roll < 85 ? LANCE : CASTLE;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == PLAY) {
            if (k == 1) { board = position(); state(piece.ordinal() + 1); playSound(SoundEvents.STONE_PLACE, 4, .5f); playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 3, .6f); }
            boolean late = share() < .5; if (k == (late ? 32 : 16)) squares(w, q -> { mark(w, q, 1.5, FALLS - k); return true; });
            if (k >= (late ? 32 : 16) && k < FALLS && k % 6 == 0) squares(w, q -> { for (int i = 0; i < 4; i++) { double a = i * Math.PI / 2; w.sendParticles(ParticleTypes.WITCH, q.x + Math.cos(a) * 1.3, q.y + .15, q.z + Math.sin(a) * 1.3, 1, .05, 0, .05, 0); } return true; });
            if (k == FALLS) {
                squares(w, q -> { SpellFx.spawn(w, q, SpellFx.PILLAR, 0xb060ff, 1.2f, 10, null, 4.5f, Vfx.Theme.EARTH); return true; }); playSound(SoundEvents.STONE_BREAK, 4, .4f); playSound(SoundEvents.GENERIC_EXPLODE.value(), 2, .8f); shake(w, 2, 0xe0c0ff);
                int near = 0; for (LivingEntity e : foes(w, SQUARES * SIDE + 3)) { if (Math.abs(e.getY() - board.y) > 5) continue; near++; if (takes(e.position()) && harm(w, e, 2.1, Element.NONE)) { taken = true; shove(e, new Vec3(0, .55, 0)); } }
                if (taken) more = 0; if (near > 0 && !taken && more == 0) { next = tickCount + 300; later(3, () -> { stun(100); playSound(SoundEvents.TOTEM_USE, 2, .7f); }); } else if (more == 0) next = tickCount + 220;
            }
        } else if (m == LANCE) {
            if (k < 9 && t != null) face(t.position(), 14);
            if (k == 9) { heading = look(); line(w, position(), heading, 8.5, 6); }
            if (k == 15) { playSound(SoundEvents.TRIDENT_THROW.value(), 3, .7f); for (LivingEntity e : along(w, position(), heading, 8.5, .9)) crush(w, e, 1.4, .9); for (double d = 2; d < 8.5; d += .5) { Vec3 q = position().add(heading.scale(d)); w.sendParticles(ParticleTypes.WITCH, q.x, q.y + 1.5, q.z, 2, .1, .1, .1, 0); } }
        } else if (m == SWEEP) {
            if (k < 8 && t != null) face(t.position(), 14);
            if (k == 3) mark(w, ahead(1.4), 4.4, 12);
            if (k == 15) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .5f); sweep(w, 5.6, 100, 1.3, 1.1); }
        } else if (m == CASTLE) {
            if (k == 2) playSound(SoundEvents.ILLUSIONER_PREPARE_MIRROR, 3, .7f);
            if (k == 11) {
                Vec3 mine = position(), yours = t == null ? mine : t.position();
                if (t != null && t.getVehicle() == null && mine.distanceTo(yours) < 26 && solid(w, yours) && w.noCollision(this, getBoundingBox().move(yours.subtract(mine)).deflate(.2, 0, .2).move(0, .1, 0))) { teleportTo(yours.x, yours.y, yours.z); t.teleportTo(mine.x, mine.y, mine.z); }
                else if (t != null) mine = yours;
                for (Vec3 q : new Vec3[]{mine, yours}) { w.sendParticles(ParticleTypes.REVERSE_PORTAL, q.x, q.y + 1, q.z, 60, .5, .9, .5, .1); w.playSound(null, net.minecraft.core.BlockPos.containing(q), SoundEvents.ENDERMAN_TELEPORT, getSoundSource(), 2, .7f); }
                Vec3 at = new Vec3(mine.x, floor(w, mine), mine.z); mark(w, at, 3, 18); heading = at;
            }
            if (k == 29) { for (LivingEntity e : foes(w, 30)) if (e.getBoundingBox().distanceToSqr(heading) < 9) crush(w, e, 1.8, .6); SpellFx.spawn(w, heading, SpellFx.PILLAR, 0xe8d8ff, 2.6f, 14, null, 7, Vfx.Theme.EARTH); dust(w, heading, 140, 1.8); w.playSound(null, net.minecraft.core.BlockPos.containing(heading), SoundEvents.GENERIC_EXPLODE.value(), getSoundSource(), 2, .6f); shake(w, 2, 0xe0c0ff); ring(heading, .4, 8, .8, ParticleTypes.WITCH); }
        } else if (m == PAWNS && k == 12) {
            playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 2, .8f);
            for (int i = -1; i <= 1; i++) { Vec3 l = look(), q = position().add(l.scale(2.6)).add(new Vec3(l.z, 0, -l.x).scale(i * 2.6)); double y = Place.search(w, q, 3, 4); if (!Double.isNaN(y)) { prop(w, DeepBosses.PAWN, new Vec3(q.x, y, q.z)); w.sendParticles(ParticleTypes.REVERSE_PORTAL, q.x, y + .7, q.z, 24, .3, .5, .3, .05); } }
        }
    }
    private interface Square { boolean at(Vec3 middle); }
    private void squares(ServerLevel w, Square what) { for (int i = -SQUARES; i <= SQUARES; i++) for (int j = -SQUARES; j <= SQUARES; j++) if (piece.takes(i, j)) { double y = Place.search(w, board.add(i * SIDE, 0, j * SIDE), 3, 5); if (!Double.isNaN(y)) what.at(new Vec3(board.x + i * SIDE, y, board.z + j * SIDE)); } }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ILLUSIONER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.STONE_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ILLUSIONER_DEATH; }
    @Override public float getVoicePitch() { return .7f; }
}
