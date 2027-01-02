package eternia.boss;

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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/**
 * Voltaire, a storm that learned to drift. What no other beast does: it puts the whole sea under power. Before every big
 * discharge it sheds pads of jelly that carry people and throw them up. Whoever touches neither water nor ground when it
 * lets go is safe, and if it catches nobody at all, it has shorted itself out.
 */
final class Voltaire extends Boss {
    private static final Move LASH = new Move("lash", 24), SHED = new Move("shed", 28), CHARGE = new Move("charge", 60), BOLT = new Move("bolt", 24);
    private static final List<Move> MOVES = List.of(LASH, SHED, CHARGE, BOLT);
    static final double SEA = 22; static final int LETS_GO = 45, SPARK = 0x3cc8ff;
    private int since, caught;

    Voltaire(EntityType<? extends Boss> type, Level level) { super(type, level); setNoGravity(true); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .2; }
    @Override protected double near() { return 4.3; }
    @Override protected boolean buoyant() { return false; }
    @Override protected boolean safe(ServerLevel w) { Vec3 q = ahead(3); return !w.getFluidState(BlockPos.containing(q.x, floor(w, q) - .5, q.z)).isEmpty(); }
    /** The top of the water, or the ground where there is none. */
    @Override protected double floor(ServerLevel w, Vec3 at) { return surface(w, at); }
    static double surface(ServerLevel w, Vec3 at) {
        var q = new BlockPos.MutableBlockPos(net.minecraft.util.Mth.floor(at.x), net.minecraft.util.Mth.floor(at.y) + 13, net.minecraft.util.Mth.floor(at.z));
        for (int i = 0; i < 30; i++, q.move(0, -1, 0)) {
            if (!eternia.world.Loaded.at(w, q)) return at.y;
            var f = w.getFluidState(q); if (!f.isEmpty() && w.getFluidState(q.above()).isEmpty()) return q.getY() + f.getHeight(w, q);
            var shape = w.getBlockState(q).getCollisionShape(w, q); if (!shape.isEmpty() && w.getBlockState(q.above()).getCollisionShape(w, q.above()).isEmpty()) return q.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
        }
        return at.y;
    }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++;
        if (since >= (share() < .5f ? 3 : 4)) { since = 0; return SHED; }
        if (dist < 4.8 && Math.abs(up) < 4) return LASH;
        return dist < 24 && random.nextInt(3) > 0 ? BOLT : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == LASH) {
            if (k < 7 && t != null) face(t.position(), 10);
            if (k == 2) playSound(SoundEvents.GUARDIAN_ATTACK, 1, 1.6f);
            if (k == 12) { sweep(w, 5, 75, 1, .9); playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .6f); Vec3 q = ahead(3); w.sendParticles(ParticleTypes.ELECTRIC_SPARK, q.x, q.y + 1, q.z, 30, 1.6, .7, 1.6, .2); }
        } else if (m == BOLT) {
            if (k == 2) for (LivingEntity e : foes(w, 24)) { bolt(w, e.position(), 20); if (share() < .5f) bolt(w, e.position().add(scatter(4)), 26); }
        } else if (m == SHED) {
            if (k == 3) playSound(SoundEvents.SLIME_JUMP, 2, .5f);
            if (k == 16) for (LivingEntity e : foes(w, 24)) { pad(w, e.position().add(scatter(1.6))); pad(w, e.position().add(position().subtract(e.position()).multiply(.5, 0, .5)).add(scatter(2.5))); }
        } else if (m == CHARGE) charge(w, k);
    }
    private void bolt(ServerLevel w, Vec3 at, int lead) {
        Vec3 p = new Vec3(at.x, surface(w, at), at.z); mark(w, p, 1.9, lead);
        later(lead, () -> {
            eternia.vfx.SpellFx.spawn(w, p.add(0, 14, 0), eternia.vfx.SpellFx.ARC, SPARK, .6f, 7, new Vec3(0, -1, 0), 14, Vfx.Theme.LIGHTNING); w.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y + .4, p.z, 30, .8, .4, .8, .3);
            w.playSound(null, BlockPos.containing(p), SoundEvents.LIGHTNING_BOLT_IMPACT, getSoundSource(), 1.2f, 1.3f);
            for (LivingEntity e : foes(w, 30)) if (e.position().subtract(p).horizontalDistance() < 1.9 + e.getBbWidth() * .5 && e.getY() < p.y + 3 && e.getY() > p.y - 9) harm(w, e, 1.1, eternia.power.Element.LIGHTNING);
        });
    }
    private void pad(ServerLevel w, Vec3 at) { JellyPad.put(w, new Vec3(at.x, surface(w, at) + .02, at.z), JellyPad.LASTS); }
    /** In a boat, on a pad, or in the air: whatever does not touch the water or the ground. */
    static boolean grounded(LivingEntity e) { return !e.isPassenger() && (e.isInWater() || e.onGround() || !e.level().getFluidState(e.blockPosition()).isEmpty()) && !JellyPad.under(e); }

    private void charge(ServerLevel w, int k) {
        if (k <= LETS_GO) gauge("Get off the water and the ground! Jelly carries you", (double) k / LETS_GO, BossEvent.BossBarColor.BLUE); else gauge(null, 0, BossEvent.BossBarColor.BLUE);
        if (k == 1) { caught = 0; eternia.vfx.SpellFx.spawn(w, position().add(0, .2, 0), eternia.vfx.SpellFx.ZONE, SPARK, (float) SEA, LETS_GO, null, 0, Vfx.Theme.LIGHTNING); playSound(SoundEvents.BEACON_ACTIVATE, 3, .6f); }
        if (k < LETS_GO && k % 3 == 0) for (int i = 0; i < 8; i++) { Vec3 q = position().add(scatter(SEA * .7)); w.sendParticles(ParticleTypes.ELECTRIC_SPARK, q.x, getY() + .3, q.z, 3, .4, .1, .4, .1); }
        if (k == 15 || k == 27 || k == 37) playSound(SoundEvents.BEACON_POWER_SELECT, 3, .5f + k * .02f);
        if (k != LETS_GO) return;
        shake(w, 3, 0xd4faff); playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 3, 1.3f); eternia.vfx.SpellFx.spawn(w, position().add(0, .4, 0), eternia.vfx.SpellFx.RING, SPARK, (float) SEA, 16, null, 0, Vfx.Theme.LIGHTNING);
        for (int i = 0; i < 10; i++) { double a = i / 10.0 * Math.PI * 2; eternia.vfx.SpellFx.spawn(w, position().add(0, .5, 0), eternia.vfx.SpellFx.ARC, SPARK, .4f, 9, new Vec3(Math.cos(a), 0, Math.sin(a)), (float) SEA * .8f, Vfx.Theme.LIGHTNING); }
        for (LivingEntity e : foes(w, SEA)) if (e.position().subtract(position()).horizontalDistance() < SEA && grounded(e)) { caught++; harm(w, e, 2.1, eternia.power.Element.LIGHTNING); }
    }
    @Override protected void ended(ServerLevel w, Move m) {
        if (m == SHED) begin(CHARGE);
        else if (m == CHARGE && caught == 0) { playSound(SoundEvents.BEACON_DEACTIVATE, 3, .7f); stun(100); }
    }
    @Override protected void always(ServerLevel w) {
        if (now() != CHARGE) gauge(null, 0, BossEvent.BossBarColor.BLUE);
        // It keeps its distance, so that nobody ends up inside the bell.
        if (now() == NONE && getTarget() != null) { Vec3 off = position().subtract(getTarget().position()).multiply(1, 0, 1); if (off.length() < 3.4 && off.length() > .05) setDeltaMovement(getDeltaMovement().add(off.normalize().scale(.06))); }
        double top = surface(w, position()); if (getTarget() != null && getTarget().getY() < top - 2 && now() != SHED) top = Math.max(top - 12, getTarget().getY());      // it sinks after divers
        double want = top + .1 - getY(); Vec3 v = getDeltaMovement(); setDeltaMovement(v.x, net.minecraft.util.Mth.clamp(want * .25, -.5, .5), v.z);
    }
    @Override protected void arriving(ServerLevel w, int k) { if (k % 3 == 0) w.sendParticles(ParticleTypes.SPLASH, getX(), getY() + .5, getZ(), 40, 1.6, .3, 1.6, .2); if (k == 3) playSound(SoundEvents.GENERIC_SPLASH, 3, .5f); if (k == 30) playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 1.5f, 1.6f); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.GLOW_SQUID_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SLIME_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ELDER_GUARDIAN_DEATH; }
    @Override public float getVoicePitch() { return .6f; }
}
