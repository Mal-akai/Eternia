package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Jormungarry, a world serpent for a rather small world. What no other beast does: he swims a ring round you and pulls it
 * tight. Out is through his body. Or stay, and hit him from the inside until he chokes on his own tail.
 */
final class Jormungarry extends Elder implements Minion.Chief {
    private static final Move BITE = new Move("bite", 24), COIL = new Move("coil", 118), SPIT = new Move("spit", 38), WHIP = new Move("whip", 30), SURGE = new Move("surge", 40);
    private static final List<Move> MOVES = List.of(BITE, COIL, SPIT, WHIP, SURGE);
    /** His body: so many pieces, so far apart, and so long. Blows from inside the ring until he chokes. */
    static final int PARTS = 6, CHOKE = 5; static final double GAP = 2.2, LONG = 14.5;
    private final List<Minion> parts = new ArrayList<>(); private final Map<UUID, Integer> touched = new HashMap<>(); private int since, inside; private double angle; private Vec3 middle; private boolean through;

    Jormungarry(EntityType<? extends Boss> type, Level level) { super(type, level); setNoGravity(true); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .3; }
    @Override protected double stroll() { return .12; }
    @Override protected double near() { return 3.4; }
    @Override protected boolean buoyant() { return false; }
    @Override protected String fury() { return "The ring gets smaller"; }
    @Override protected boolean safe(ServerLevel w) { return !w.getFluidState(BlockPos.containing(ahead(3).add(0, .5, 0))).isEmpty(); }
    @Override protected double floor(ServerLevel w, Vec3 at) { return w.getFluidState(BlockPos.containing(at)).isEmpty() ? super.floor(w, at) : at.y; }

    /** The ring this many ticks into the move: the clip bends his body by the same angle at each joint. */
    static double ring(int k) { return 57.3 / (11.2 + 7.8 * Mth.clamp((k / 20.0 - 1.2) / 4, 0, 1)); }
    Vec3 middle() { return middle; }
    /** Where his body is, so many blocks behind his head. */
    private Vec3 body(double back) {
        if (now() != COIL || middle == null || ticksIn() < 14) return position().subtract(look().scale(back)); double r = ring(ticksIn()), a = angle - back / r; return middle.add(Math.cos(a) * r, 0, Math.sin(a) * r);
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++; if (since % 5 == 2 && dist < 14) return COIL;
        if (dist < 4.8 && Math.abs(up) < 3.5) return since % 3 == 0 ? WHIP : BITE;
        return dist < 20 ? since % 2 == 0 ? SPIT : SURGE : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != COIL) halt();
        if (m == BITE) { if (k < 9 && t != null) face(t.position(), 12); if (k >= 10 && k < 14) rush(look(), .55); if (k == 12) { sweep(w, 4.6, 45, 1.5, .5); playSound(SoundEvents.EVOKER_FANGS_ATTACK, 2, .5f); } }
        else if (m == COIL) coil(w, k, t);
        else if (m == SPIT) {
            if (k < 10 && t != null) face(t.position(), 12); int n = furious() ? 5 : 3;
            for (int i = 0; i < n; i++) { int at = 15 + i * (furious() ? 4 : 6); if (k == at - 7 && t != null) { face(t.position(), 40); Vec3 d = look(); line(w, position(), d, 18, 7); later(7, () -> jet(w, d)); } }
        } else if (m == WHIP) {
            if (k == 2 && t != null) { face(t.position(), 360); for (int i = -2; i <= 2; i++) line(w, position(), Vec3.directionFromRotation(0, getYRot() + i * 26), 11, 11); playSound(SoundEvents.ELDER_GUARDIAN_FLOP, 2, .5f); }
            if (k == 15) { sweep(w, 11, 62, 1.35, 1.5); playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .4f); for (int i = -6; i <= 6; i++) { Vec3 q = position().add(Vec3.directionFromRotation(0, getYRot() + i * 10).scale(8)); w.sendParticles(ParticleTypes.BUBBLE, q.x, q.y + 1, q.z, 12, .6, .4, .6, .1); } }
        } else if (m == SURGE) { int n = furious() ? 3 : 1; if (k == 3) { mark(w, position(), 3.6, 15); playSound(SoundEvents.ELDER_GUARDIAN_AMBIENT, 3, .5f); } if (k >= 20 && k < 20 + n * 6 && (k - 20) % 6 == 0) { if (k == 20) strike(w, position(), 3.8, 1.5, 1); ring(position(), .6, 15, .9, ParticleTypes.BUBBLE_POP); playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2, .5f); shake(w, 1, 0x44c494); } }
    }
    private void jet(ServerLevel w, Vec3 d) { playSound(SoundEvents.DROWNED_SHOOT, 2, .5f); for (int j = 1; j < 18; j++) { Vec3 q = position().add(d.scale(j)); w.sendParticles(ParticleTypes.BUBBLE, q.x, q.y + 1, q.z, 5, .2, .2, .2, .02); w.sendParticles(ParticleTypes.SPLASH, q.x, q.y + 1.2, q.z, 5, .2, .2, .2, .1); } for (LivingEntity e : along(w, position(), d, 18, .8)) hit(w, e, 1.15, .8); }
    private void coil(ServerLevel w, int k, LivingEntity t) {
        if (k == 1) { if (t == null) { begin(NONE); return; } middle = t.position(); Vec3 off = position().subtract(middle); angle = Math.atan2(off.z, off.x); inside = 0; touched.clear(); playSound(SoundEvents.ELDER_GUARDIAN_AMBIENT, 3, .4f); }
        double r = ring(k); angle += .44 / r; Vec3 to = middle.add(Math.cos(angle) * r, 0, Math.sin(angle) * r).subtract(position()); Vec3 v = new Vec3(to.x, Mth.clamp(to.y, -.3, .3), to.z); if (k < 14 && v.length() > 1.1) v = v.normalize().scale(1.1); setDeltaMovement(v);
        setYRot((float) Math.toDegrees(angle)); if (k < 14) return; // along the ring: the way round is toward larger angles
        gauge("Inside: " + inside + " of " + CHOKE + " blows", inside / (double) CHOKE, BossEvent.BossBarColor.GREEN);
        for (LivingEntity e : foes(w, 24)) {
            Vec3 off = e.position().subtract(middle); double d = off.horizontalDistance(); if (Math.abs(off.y) > 2.4) continue;
            if (furious() && d < 15 && d > r) Boss.shove(e, off.multiply(1, 0, 1).normalize().scale(-.05));
            double back = Mth.positiveModulo(angle - Math.atan2(off.z, off.x), Math.PI * 2) * r; if (Math.abs(d - r) < 1.1 + e.getBbWidth() * .5 && back < LONG && tickCount - touched.getOrDefault(e.getUUID(), -99) > 14) { touched.put(e.getUUID(), tickCount); if (hit(w, e, .8, 0)) Boss.shove(e, off.multiply(1, 0, 1).normalize().scale(d < r ? -.5 : .8)); }
        }
        if (k % 4 == 0) { playSound(SoundEvents.PLAYER_SWIM, 1.4f, .5f); for (int i = 0; i < PARTS; i++) { Vec3 q = body(i * GAP); w.sendParticles(ParticleTypes.BUBBLE, q.x, q.y + 1.4, q.z, 3, .3, .2, .3, .02); } }
        if (k == 88) { mark(w, middle, 3.4, 24); playSound(SoundEvents.WARDEN_NEARBY_CLOSEST, 2, 1.2f); }
        if (k == 112) { for (LivingEntity e : foes(w, 9)) if (e.position().subtract(middle).horizontalDistance() < 3.2 && Math.abs(e.getY() - middle.y) < 2.4) crush(w, e, 2.4, .3); shake(w, 3, 0x209870); playSound(SoundEvents.WARDEN_SONIC_BOOM, 1, 1.4f); }
    }
    boolean within(net.minecraft.world.entity.Entity e) { return now() == COIL && middle != null && e != null && e.position().subtract(middle).horizontalDistance() < ring(ticksIn()) + .2; }

    @Override public void command(ServerLevel w, Minion m) { Vec3 q = body(1.9 + m.job * GAP); m.setNoGravity(true); m.setDeltaMovement(Vec3.ZERO); m.snapTo(q.x, q.y, q.z, getYRot(), 0); }
    /** His body is as good a place to hit as his head. */
    @Override public void struck(ServerLevel w, Minion m, LivingEntity by, float amount) { through = true; try { hurtServer(w, by instanceof ServerPlayer p ? damageSources().playerAttack(p) : damageSources().mobAttack(by), amount); } finally { through = false; } }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (stunned() || now() != COIL) return amount; if (!within(source.getEntity())) return amount * .3f;
        if (damageCooldownTime <= 10 || through) if (++inside >= CHOKE) { inside = -99; later(1, () -> { stun(furious() ? 100 : 130); playSound(SoundEvents.ELDER_GUARDIAN_HURT, 3, .5f); }); } return amount;
    }
    List<Minion> parts() { return parts; }
    @Override protected void always(ServerLevel w) {
        super.always(w); parts.removeIf(m -> m.isRemoved()); while (isAlive() && parts.size() < PARTS) { Minion m = Minion.put(w, SeaBosses.SERPENT.get(), this, position(), Integer.MAX_VALUE); if (m == null) break; m.job = parts.size(); parts.add(m); } for (int i = 0; i < parts.size(); i++) parts.get(i).job = i;
        if (now() != COIL) { gauge(null, 0, BossEvent.BossBarColor.GREEN); middle = null; Nightcap.level(w, this, getTarget(), den); }
    }
    @Override protected void arriving(ServerLevel w, int k) { if (k % 3 == 0) w.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + 1, getZ(), 30, 1.4, 1, 1.4, .1); if (k == 20) playSound(SoundEvents.ELDER_GUARDIAN_AMBIENT, 3, .4f); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ELDER_GUARDIAN_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.ELDER_GUARDIAN_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ELDER_GUARDIAN_DEATH; }
    @Override public float getVoicePitch() { return .5f; }
}
