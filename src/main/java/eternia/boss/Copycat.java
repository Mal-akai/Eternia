package eternia.boss;

import eternia.combat.Guard;
import eternia.model.Animator;
import eternia.model.Pose;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A stone cat that guards labyrinths. What no other beast does: it fights with the players' own moves. Three stones over its
 * head show the last three it saw, and then it plays them back. Three different ones trip it up, three of a kind make it laugh.
 */
public final class Copycat extends Boss {
    private static final Move QUICK = new Move("quick", 14), HEAVY = new Move("heavy", 36), GUARD = new Move("guard", 46), DODGE = new Move("dodge", 16), LAUGH = new Move("laugh", 36);
    private static final List<Move> MOVES = List.of(QUICK, HEAVY, GUARD, DODGE, LAUGH), COPIES = List.of(QUICK, HEAVY, GUARD, DODGE);
    private static final String[] SIGNS = {"quick", "heavy", "guard", "dodge"};
    /** {@link #state}: three signs of 3 bits each (0 is an empty stone), then whether it plays them, then whether it stands as a statue. */
    private static final int PLAYS = 1 << 9, STATUE = 1 << 10;

    private int seen, step, heard; private double force = 1; private boolean mixed;

    public Copycat(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double range() { return 0; }
    private int sign(int i) { return state() >> i * 3 & 7; }
    private boolean plays() { return (state() & PLAYS) != 0; }

    /** It saw a move: 0 quick, 1 heavy, 2 guard, 3 dodge. */
    void learn(int what) {
        if (plays() || stunned() || now() == ARRIVE || seen >= 3 || tickCount < heard) return;
        heard = tickCount + 5; state(state() | (what + 1) << seen++ * 3); playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2, .7f + .25f * seen);
    }
    int seen() { return seen; }
    @Override protected void watched(ServerPlayer p, String move) { if (move.equals("dodge")) learn(3); else if (move.equals("guard") || move.equals("parry")) learn(2); }

    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        String kind = Guard.kind(source); boolean strong = kind.equals("heavy") || kind.equals("plunge");
        if (now() == GUARD && up()) {
            if (strong) { playSound(SoundEvents.GLASS_BREAK, 2, .6f); w.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2, getZ(), 40, 1, 1, 1, .1); stun(80); return amount; }
            playSound(SoundEvents.SHIELD_BLOCK.value(), 1.4f, 1.3f);
            if (source.getEntity() instanceof LivingEntity by && by != this) hit(w, by, Math.min(.8, amount * .5 / getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)), .2);
            return 0;
        }
        if (now() == HEAVY && since() < 21 && kind.equals("quick")) { stun(70); return amount; }
        learn(strong ? 1 : kind.equals("quick") || kind.equals("rushed") || kind.equals("riposte") ? 0 : source.getEntity() instanceof ServerPlayer ? 3 : 0);
        return amount;
    }
    private int began; private int since() { return tickCount - began; }
    private boolean up() { return since() > 5 && since() < 41; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (seen >= 3) {
            int a = sign(0), b = sign(1), c = sign(2); step = 0; state(state() | PLAYS); mixed = a != b && b != c && a != c; force = a == b && b == c ? 1.5 : 1;
            return force > 1 ? LAUGH : copy(0);
        }
        return dist < near() + 1.2 ? start(QUICK) : dist > 9 ? start(DODGE) : null;
    }
    private Move start(Move m) { began = tickCount; return m; }
    private Move copy(int i) { step = i + 1; return start(COPIES.get(sign(i) - 1)); }
    @Override protected int rest() { return 12; }

    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (k == 1) began = tickCount - 1;
        halt(); double more = plays() ? force : 1;
        if (m == QUICK) { if (t != null && k < 6) { face(t.position(), 14); if (t.position().subtract(position()).horizontalDistance() > near()) rush(look(), .45); } if (k == 7) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, .8f); sweep(w, 4.2, 60, .9 * more, .3); } }
        else if (m == HEAVY) {
            if (t != null && k < 14) { face(t.position(), 10); if (t.position().subtract(position()).horizontalDistance() > near() + 1) rush(look(), .3); }
            if (k == 2) w.sendParticles(ParticleTypes.ENCHANTED_HIT, getX(), getY() + 3, getZ(), 20, .8, .5, .8, .1);
            if (k == 12) mark(w, ahead(2.8), 3.2, 11);
            if (k == 23) { Vec3 at = ahead(2.8); for (LivingEntity e : foes(w, 8)) if (e.getBoundingBox().distanceToSqr(at) < 3.2 * 3.2) crush(w, e, 1.5 * more, .8); dust(w, at, 50, 1.6); shake(w, 1, 0xffe0a0); playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.4f, .8f); }
        } else if (m == GUARD) {
            if (t != null) face(t.position(), 5);
            if (k == 5) playSound(SoundEvents.ARMOR_EQUIP_GOLD.value(), 2, .7f);
            if (up() && k % 4 == 0) { Vec3 at = ahead(1.8); w.sendParticles(ParticleTypes.END_ROD, at.x, getY() + 1.6, at.z, 2, .6, .7, .6, 0); }
        } else if (m == DODGE && t != null) {
            if (k == 5) {
                Vec3 back = t.position().subtract(position()).multiply(1, 0, 1).normalize();
                for (double d : new double[]{2.6, 2, -2.6}) { Vec3 q = t.position().add(back.scale(d)); q = new Vec3(q.x, floor(w, q), q.z); if (Math.abs(q.y - t.getY()) < 3 && w.noCollision(this, getBoundingBox().move(q.subtract(position())).deflate(.1, 0, .1).move(0, .05, 0))) { w.sendParticles(ParticleTypes.POOF, getX(), getY() + 1, getZ(), 20, .6, .6, .6, .03); teleportTo(q.x, q.y, q.z); playSound(SoundEvents.ENDER_DRAGON_FLAP, 1, 1.4f); break; } }
                face(t.position(), 360);
            }
            if (k == 14) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 1); sweep(w, 4, 70, more, .4); }
        } else if (m == LAUGH && k % 7 == 3) playSound(SoundEvents.WITCH_CELEBRATE, 2.4f, .5f + random.nextFloat() * .15f);
    }
    @Override protected void ended(ServerLevel w, Move m) {
        if (m == ARRIVE || m == STUNNED) { if (m == STUNNED) forget(); return; }
        if (!plays()) return;
        if (m == LAUGH) begin(copy(0));
        else if (step < 3) begin(copy(step));
        else { boolean trip = mixed; forget(); if (trip) { playSound(SoundEvents.STONE_BREAK, 2, .5f); stun(90); } }
    }
    private void forget() { seen = step = 0; force = 1; mixed = false; state(state() & STATUE); }
    @Override protected void begun(ServerLevel w, LivingEntity by) { if ((state() & STATUE) != 0) { state(0); begin(ARRIVE); } }
    @Override protected void restart(ServerLevel w) { forget(); }
    @Override protected void always(ServerLevel w) {
        boolean still = getTarget() == null && now() == NONE && den != null && den.subtract(position()).horizontalDistance() < 1.6;
        if (still != ((state() & STATUE) != 0)) state(still ? state() | STATUE : state() & ~STATUE);
        if (getTarget() == null) gauge(null, 0, null);
        else if (plays()) gauge(mixed ? "Three different moves! It will trip over them" : force > 1 ? "Three the same! Its copies hit 50% harder" : "It copies your last moves", 1 - step / 4., BossEvent.BossBarColor.PURPLE);
        else gauge("It is watching your moves: mix them up", seen / 3., BossEvent.BossBarColor.YELLOW);
    }
    @Override public void animate(Animator.Layer body, float ticks) { if ((state() & STATUE) != 0 && deathTime == 0) { body.speed(1, ticks); body.play("statue", ticks); } else super.animate(body, ticks); }
    @Override public void bend(Pose pose, float partial) {
        for (int i = 0; i < 3; i++) for (int s = 0; s < 4; s++) { int b = pose.bone("glyph" + i + "_" + SIGNS[s]); if (b >= 0 && sign(i) != s + 1) pose.setScale(b, 0, 0, 0); }
    }
}
