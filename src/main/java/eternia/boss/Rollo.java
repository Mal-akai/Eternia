package eternia.boss;

import eternia.power.Element;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The Ball Boy. What no other boss does: he serves a ball of clay, and you may send it back. Tests your timing. */
public final class Rollo extends Boss {
    private static final Move SERVE = new Move("serve", 32), VOLLEY = new Move("volley", 12), TOSS = new Move("toss", 26), CHARGE = new Move("charge", 36), KICK = new Move("kick", 32);
    private static final List<Move> MOVES = List.of(SERVE, VOLLEY, TOSS, CHARGE, KICK);
    /** What gets through his shell, how fast a serve rolls, how much faster each return is, and what a lost rally costs him. */
    static final float SHELL = .6f, MISS = .05f; static final double SPEED = .5, FASTER = .12;
    private final Set<UUID> met = new HashSet<>();
    private final java.util.ArrayDeque<Vec3> seen = new java.util.ArrayDeque<>();
    private Prop ball; private Vec3 dir = Vec3.ZERO; private boolean back; private int rally, age, since = 200;

    public Rollo(EntityType<? extends Rollo> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .23; }
    /** He stays where he is while the ball is in play. */
    @Override protected double near() { return ball != null ? 40 : super.near(); }
    /** How many returns beat him: two, and three once he is half beaten. */
    int set() { return share() < .5f ? 3 : 2; }
    int rally() { return rally; }
    boolean playing() { return ball != null; }

    @Override protected void always(ServerLevel w) {
        gauge(ball == null ? null : back ? "It's going back!" : "Hit the ball! " + rally + " of " + set(), (double) rally / set() + .02 > 1 ? 1 : (float) rally / set(), back ? BossEvent.BossBarColor.GREEN : BossEvent.BossBarColor.YELLOW);
        since++; if (ball != null) roll(w);
    }
    private void roll(ServerLevel w) {
        if (ball.isRemoved()) { over(w, false); return; }
        Vec3 from = ball.position(); double speed = (SPEED + FASTER * rally) * (age < 4 ? .7 : 1);
        if (back) dir = position().subtract(from).multiply(1, 0, 1).normalize();
        Vec3 to = from.add(dir.scale(speed)); double y = floor(w, to); to = new Vec3(to.x, y, to.z);
        if (++age > 70 || Math.abs(y - from.y) > 1.3 || !w.noCollision(ball, ball.getBoundingBox().deflate(.25).move(to.subtract(from)).move(0, .5, 0))) { over(w, true); return; }
        ball.glide(to, (float) Math.toDegrees(Math.atan2(dir.z, dir.x)) - 90); dust(w, to, 3, .4); if (age % 6 == 0) ball.playSound(SoundEvents.ROOTED_DIRT_STEP, 1.4f, .6f);
        if (back) {
            if (to.subtract(position()).horizontalDistance() > 2.4) return;
            if (rally < set() && !stunned()) { LivingEntity t = getTarget(); if (t == null) { over(w, true); return; } begin(VOLLEY); playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 2, .7f); send(t); return; }
            over(w, true); hurtServer(w, w.damageSources().magic(), getMaxHealth() * MISS); stun(90); return;
        }
        // Everyone sees it where it was a moment ago, so that is where it hits.
        seen.addLast(to); while (seen.size() > 3) seen.removeFirst(); var box = ball.getBoundingBox().inflate(.1).move(seen.getFirst().subtract(to));
        for (LivingEntity e : foes(w, 40)) if (box.intersects(e.getBoundingBox()) && met.add(e.getUUID())) {
            boolean hurt = hit(w, e, 1.3, 0); if (back || ball == null) return;
            if (hurt) { shove(e, dir.scale(.8).add(0, .35, 0)); over(w, true); return; }
        }
    }
    private void send(LivingEntity t) { back = false; age = 0; met.clear(); seen.clear(); dir = t.position().subtract(ball.position()).multiply(1, 0, 1).normalize(); if (dir.lengthSqr() < .1) dir = look(); }
    private void over(ServerLevel w, boolean crumbs) {
        if (ball != null && crumbs) { w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TERRACOTTA.defaultBlockState()), ball.getX(), ball.getY() + .9, ball.getZ(), 70, .6, .5, .6, .15); ball.playSound(SoundEvents.MUD_BRICKS_BREAK, 2, .6f); }
        if (ball != null) ball.discard(); ball = null; back = false; rally = 0; since = 0;
    }
    /** Somebody sends it back. */
    void back(ServerLevel w) {
        if (ball == null || back) return;
        back = true; age = 0; rally++; ball.playSound(SoundEvents.PLAYER_ATTACK_CRIT, 2, .7f + rally * .15f); w.sendParticles(ParticleTypes.CRIT, ball.getX(), ball.getY() + 1, ball.getZ(), 24, .5, .5, .5, .4); shake(w, 1, 0xffc070);
    }
    @Override protected boolean touched(ServerLevel w, Prop prop, LivingEntity by) { if (prop == ball) back(w); return true; }
    @Override protected void answered(ServerPlayer p, String how) { if (how.equals("parry") && ball != null && now() != CHARGE && now() != TOSS) back((ServerLevel) level()); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (ball != null) return dist < 3.2 ? TOSS : null;
        int roll = random.nextInt(100);
        if (dist < 3.6) return roll < 50 ? TOSS : roll < 80 ? KICK : CHARGE;
        if (since > 40 && up < 2 && dist > 4.5 && dist < 22 && roll < 75) return SERVE;
        return dist < 12 ? roll < 85 ? CHARGE : null : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != CHARGE) halt();
        if (m == SERVE) {
            if (k < 14 && t != null) face(t.position(), 14);
            if (k == 2) { playSound(SoundEvents.ROOTED_DIRT_PLACE, 2, .6f); over(w, false); Vec3 at = ahead(2.3); ball = prop(w, LandBosses.clayBall, new Vec3(at.x, floor(w, at), at.z)); met.clear(); age = -100; dir = Vec3.ZERO; }
            if (k == 15 && ball != null) { playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 2, .6f); dust(w, position(), 30, 1); if (t != null) send(t); else { dir = look(); age = 0; } }
        }
        else if (m == TOSS) { if (k < 9 && t != null) face(t.position(), 10); if (k == 3) mark(w, ahead(2.4), 1.9, 10); if (k == 13) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .6f); for (LivingEntity e : foes(w, 5)) if (e.position().subtract(ahead(2.4)).horizontalDistance() < 2.1 && hit(w, e, 1.15, .2)) shove(e, new Vec3(0, .6, 0)); } }
        else if (m == CHARGE) {
            if (k < 9) { halt(); if (t != null) face(t.position(), 16); if (k == 2) { line(w, position(), look(), 11, 8); playSound(SoundEvents.RAVAGER_STEP, 2, .6f); } if (k == 8) met.clear(); }
            else if (k < 31) { rush(look(), .52); if (k % 4 == 0) dust(w, position(), 10, .8); ram(w, met, 1.2, .9); } else halt();
        }
        else if (m == KICK) {
            if (k == 4) { playSound(SoundEvents.ROOTED_DIRT_BREAK, 2, .5f); mark(w, ahead(-3), 2.6, 8); }
            if (k >= 10 && k <= 24 && k % 7 == 3) { Vec3 d = look().scale(-1); playSound(SoundEvents.SAND_BREAK, 2, .6f); for (int i = 0; i < 24; i++) { Vec3 v = d.add(scatter(.6)); w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.RED_SAND.defaultBlockState()), getX() + v.x * 2, getY() + 1, getZ() + v.z * 2, 1, .2, .3, .2, .2); } for (LivingEntity e : foes(w, 6)) { Vec3 to = e.position().subtract(position()).multiply(1, 0, 1); if (to.length() < 6 && to.normalize().dot(d) > .5 && harm(w, e, .55, Element.EARTH) && e instanceof ServerPlayer p) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false)); } }
        }
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { if (stunned() || source.getEntity() == null) return amount; playSound(SoundEvents.TURTLE_EGG_CRACK, 1, .6f); return amount * SHELL; }
    @Override public void stun(int ticks) { if (ball != null && level() instanceof ServerLevel w) over(w, true); super.stun(ticks); }
    @Override protected void restart(ServerLevel w) { over(w, false); since = 200; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SPIDER_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
    @Override public float getVoicePitch() { return .55f; }
}
