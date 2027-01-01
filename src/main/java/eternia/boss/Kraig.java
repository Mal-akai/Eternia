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
 * Kraig, a kraken. What no other beast does: he has his arms everywhere but at home. Six of them come out of the ground
 * round whoever he dislikes. While three or more are up he hides behind them; cut them all and he is only a head.
 */
final class Kraig extends Elder implements Minion.Chief {
    private static final Move CALL = new Move("call", 32), BITE = new Move("bite", 24), SPIN = new Move("spin", 32), INK = new Move("ink", 36);
    private static final List<Move> MOVES = List.of(CALL, BITE, SPIN, INK);
    static final int ARMS = 6, TOUGH = 4, SLAM = 1, GRAB = 2, HOLD = 3, GROW = 4;
    /** How long an arm may hold somebody: as short as any hold in this world. */
    static final int HELD = 30;
    private final List<Minion> arms = new ArrayList<>(); private final Map<Minion, LivingEntity> held = new HashMap<>(); private int since; private boolean grown;

    Kraig(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .07; }
    @Override protected double stroll() { return .04; }
    @Override protected double near() { return 3.4; }
    @Override protected String fury() { return "Now he means it"; }
    List<Minion> arms() { arms.removeIf(m -> m.isRemoved() || !m.isAlive()); held.keySet().retainAll(arms); return arms; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++; if (arms().isEmpty()) return CALL;
        if (dist < 4.4) return since % 3 == 0 ? SPIN : BITE;
        return dist < 24 && since % 2 == 0 ? INK : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == CALL) { if (k == 4) playSound(SoundEvents.ELDER_GUARDIAN_AMBIENT, 3, .5f); if (k == 16) { playSound(SoundEvents.RAVAGER_ROAR, 3, .5f); shake(w, 2, 0x5c74cc); grow(w, t); } }
        else if (m == BITE) { if (k < 8 && t != null) face(t.position(), 12); if (k == 11) { sweep(w, 4.8, 50, 1.3, .8); playSound(SoundEvents.EVOKER_FANGS_ATTACK, 2, .5f); } }
        else if (m == SPIN) { if (k == 2) mark(w, position(), 5, 11); if (k == 13 || k == 20) { for (LivingEntity e : foes(w, 6)) if (e.distanceTo(this) < 5.4) hit(w, e, 1, 1.3); playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .5f); dust(w, position(), 60, 3); } }
        else if (m == INK) {
            if (k < 12 && t != null) face(t.position(), 10);
            if (k == 15) {
                playSound(SoundEvents.SQUID_SQUIRT, 3, .5f); int n = furious() ? 4 : 2;
                for (LivingEntity e : foes(w, 24)) for (int i = 0; i < n; i++) { Vec3 q = e.position().add(i == 0 ? Vec3.ZERO : scatter(5)); q = new Vec3(q.x, floor(w, q), q.z); lob(w, q, 2.3, 18 + i * 5, 1.1, ParticleTypes.SQUID_INK, at -> { for (LivingEntity f : foes(w, 30)) if (f.position().distanceTo(at) < 2.4) f.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0)); }); }
            }
        }
    }
    private void grow(ServerLevel w, LivingEntity t) {
        Vec3 c = t == null ? position() : t.position(); arms(); double turn = random.nextDouble() * 6.28;
        for (int i = arms.size(); i < ARMS; i++) {
            double a = turn + i * Math.PI * 2 / ARMS; Vec3 q = c.add(Math.cos(a) * 5, 0, Math.sin(a) * 5); if (cliff(w, q)) q = position().add(Math.cos(a) * 3.4, 0, Math.sin(a) * 3.4); q = new Vec3(q.x, floor(w, q), q.z);
            Minion m = Minion.put(w, SeaBosses.KRAKARM.get(), this, q, 24000); if (m == null) continue; m.blows = (int) Math.round(TOUGH * Math.sqrt(crowd() * Ladder.HEALTH / alone())); m.job = GROW; m.ticks = 14 + i * 9; m.look(c.subtract(q)); arms.add(m); dust(w, q, 40, .6);
        }
        grown = true;
    }
    /** An arm waits, turns up next to somebody, and comes down on them; later it also takes hold. */
    @Override public void command(ServerLevel w, Minion m) {
        m.setDeltaMovement(0, m.getDeltaMovement().y, 0); if (stunned() || getTarget() == null) { let(m); return; }
        LivingEntity t = null; double best = 30 * 30; for (LivingEntity e : foes(w, 30)) if (e.distanceToSqr(m) < best) { best = e.distanceToSqr(m); t = e; }
        switch (m.job) {
            case SLAM -> { // 26 ticks: it falls in the 20th
                if (m.ticks == 7) {
                    Vec3 at = m.position(); dust(w, at.add(m.heading.scale(3)), 50, 1.4); m.playSound(SoundEvents.MACE_SMASH_GROUND, 1.4f, .7f);
                    for (LivingEntity e : along(w, at, m.heading, 5.6, .9)) hit(w, e, 1, .5);
                }
                if (m.ticks <= 0) { m.pose(0); m.job = 0; m.ticks = (furious() ? 14 : 30) + random.nextInt(30); }
            }
            case GRAB -> {
                if (m.ticks > 0) return; m.job = 0; m.ticks = 30; m.pose(0);
                for (LivingEntity e : foes(w, 30)) if (e.position().distanceTo(m.heading) < 1.8 && !held.containsValue(e)) { m.snapTo(m.heading.x, m.heading.y, m.heading.z, m.getYRot(), 0); held.put(m, e); m.job = HOLD; m.ticks = HELD; m.pose(2); m.playSound(SoundEvents.SLIME_ATTACK, 2, .5f); if (e instanceof ServerPlayer p) SeaGear.say(p, "He has you! **Dodge**, or **strike the arm**."); return; }
                m.snapTo(m.heading.x, m.heading.y, m.heading.z, m.getYRot(), 0); dust(w, m.heading, 40, .8);
            }
            case HOLD -> {
                LivingEntity e = held.get(m); if (e == null || !e.isAlive() || e.distanceTo(m) > 9) { let(m); return; }
                if (m.ticks > 0) { Vec3 up = m.position().add(0, Math.min(2.6, (HELD - m.ticks) * .3), 0).subtract(e.position()); Vec3 v = up.scale(.4); e.setDeltaMovement(v); e.resetFallDistance(); Boss.shove(e, Vec3.ZERO); return; }
                let(m); hit(w, e, 1.4, 0); Boss.shove(e, m.position().subtract(position()).multiply(1, 0, 1).normalize().scale(.9).add(0, .7, 0)); m.playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 2, .6f);
            }
            default -> {
                if (m.ticks > 0 || t == null || now() == CALL) return; m.job = 0; Vec3 to = t.position().subtract(m.position()).multiply(1, 0, 1); double d = to.length();
                int busy = 0; for (Minion o : arms) if (o.job != 0 && o.job != GROW) busy++; if (busy >= (furious() ? 3 : 2)) { m.ticks = 6; return; }
                if (d > 5.2) { // Down here, up there.
                    double a = random.nextDouble() * 6.28; Vec3 q = t.position().add(Math.cos(a) * 3.8, 0, Math.sin(a) * 3.8); if (cliff(w, q)) { m.ticks = 10; return; } q = new Vec3(q.x, floor(w, q), q.z);
                    dust(w, m.position(), 30, .6); m.snapTo(q.x, q.y, q.z, m.getYRot(), 0); m.look(t.position().subtract(q)); dust(w, q, 40, .6); m.playSound(SoundEvents.GUARDIAN_FLOP, 1.5f, .5f); m.job = GROW; m.ticks = 10; return;
                }
                if (furious() && random.nextInt(3) == 0) { m.job = GRAB; m.ticks = 22; m.heading = new Vec3(t.getX(), floor(w, t.position()), t.getZ()); mark(w, m.heading, 1.8, 22); m.pose(0); m.playSound(SoundEvents.SCULK_CLICKING, 2, .5f); return; }
                m.heading = to.normalize(); m.look(m.heading); m.job = SLAM; m.ticks = 26; m.pose(1); line(w, m.position(), m.heading, 5.6, 19); m.playSound(SoundEvents.SQUID_AMBIENT, 1.6f, .5f);
            }
        }
    }
    private void let(Minion m) { held.remove(m); if (m.job != GROW) m.job = 0; if (m.ticks < 30) m.ticks = 30; m.pose(0); }
    LivingEntity held(Minion m) { return held.get(m); }
    @Override public void struck(ServerLevel w, Minion m, LivingEntity by, float amount) {
        w.sendParticles(ParticleTypes.SQUID_INK, m.getX(), m.getY() + 1.6, m.getZ(), 12, .3, .6, .3, .05); m.playSound(SoundEvents.SQUID_HURT, 1.6f, .6f); if (held.containsKey(m)) let(m);
        if (--m.blows > 0) return; dust(w, m.position(), 40, .6); w.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 1.5, m.getZ(), 30, .4, 1.2, .4, .05); m.playSound(SoundEvents.SQUID_DEATH, 2, .5f); m.discard();
        if (arms().isEmpty() && grown) { grown = false; later(1, () -> stun(140)); playSound(SoundEvents.ELDER_GUARDIAN_DEATH, 2, .7f); }
    }
    @Override protected void watched(ServerPlayer p, String move) { if (move.equals("dodge")) for (Minion m : List.copyOf(held.keySet())) if (held.get(m) == p) let(m); }
    /** What reaches his head past so many arms. */
    static float past(int arms) { return arms >= 3 ? .1f : arms > 0 ? .5f : 1; }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (stunned()) return amount; int n = arms().size();
        if (n > 0 && damageCooldownTime <= 10 && source.getEntity() instanceof ServerPlayer p) { playSound(SoundEvents.SLIME_SQUISH, 1.4f, .5f); SeaGear.say(p, "His **arms** take the blow. **Cut them off** first."); } return amount * past(n);
    }
    @Override protected void always(ServerLevel w) { super.always(w); int n = arms().size(); gauge(stunned() || n == 0 ? null : "Arms: " + n, n / (double) ARMS, BossEvent.BossBarColor.BLUE); }
    private void drop() { for (Minion m : List.copyOf(arms())) m.discard(); arms.clear(); held.clear(); grown = false; }
    @Override protected void restart(ServerLevel w) { super.restart(w); drop(); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SQUID_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.ELDER_GUARDIAN_HURT_LAND; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ELDER_GUARDIAN_DEATH; }
    @Override public float getVoicePitch() { return .4f; }
}
