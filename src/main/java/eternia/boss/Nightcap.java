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
import eternia.power.Vfx;

/**
 * Nightcap, an anglerfish who sells light by the minute. What no other beast does: it turns the lights out. Then four
 * little lights swim round you. Three are tricks; the one that flickers has teeth behind it.
 */
final class Nightcap extends Boss {
    private static final Move BITE = new Move("bite", 22), SNUFF = new Move("snuff", 28), HIDE = new Move("hide", 90), FLASH = new Move("flash", 30);
    private static final List<Move> MOVES = List.of(BITE, SNUFF, HIDE, FLASH);
    static final int TRICKS = 3; private int since; private Prop real;

    Nightcap(EntityType<? extends Boss> type, Level level) { super(type, level); setNoGravity(true); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .24; }
    @Override protected double near() { return 3.2; }
    @Override protected boolean buoyant() { return false; }
    @Override protected boolean safe(ServerLevel w) { return !w.getFluidState(BlockPos.containing(ahead(3).add(0, .5, 0))).isEmpty(); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++; if (since % 5 == 3) return SNUFF;
        if (dist < 4.6 && Math.abs(up) < 3.5) return since % 4 == 0 ? FLASH : BITE;
        return dist < 12 && random.nextInt(3) == 0 ? FLASH : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == BITE) {
            if (k < 8 && t != null) face(t.position(), 11); if (k == 2) playSound(SoundEvents.GUARDIAN_AMBIENT, 2, .5f);
            if (k >= 10 && k < 13) rush(look(), .4); if (k == 12) { sweep(w, 4.3, 45, 1.6, .3); playSound(SoundEvents.EVOKER_FANGS_ATTACK, 2, .6f); }
        } else if (m == SNUFF) { if (k == 4) playSound(SoundEvents.BEACON_DEACTIVATE, 2, .6f); if (k == 15) { playSound(SoundEvents.CANDLE_EXTINGUISH, 3, .5f); for (LivingEntity e : foes(w, 26)) e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, HIDE.ticks() + 60, 0, false, false)); } }
        else if (m == FLASH) {
            if (k < 16 && t != null) face(t.position(), 8);
            if (k == 3) { playSound(SoundEvents.BEACON_ACTIVATE, 2, 1.4f); gauge("Look away!", 1, BossEvent.BossBarColor.YELLOW); }
            if (k == 20) {
                Vec3 lamp = ahead(2).add(0, 3.4, 0); eternia.vfx.SpellFx.spawn(w, lamp, eternia.vfx.SpellFx.FLASH, 0xffe488, 4, 12, null, 0, Vfx.Theme.LIGHT); playSound(SoundEvents.FIREWORK_ROCKET_TWINKLE, 3, .6f);
                for (LivingEntity e : foes(w, 14)) { Vec3 to = lamp.subtract(e.getEyePosition()); if (to.length() < 16 && (!(e instanceof ServerPlayer) || e.getLookAngle().dot(to.normalize()) > .35) && harm(w, e, 1.3, eternia.power.Element.LIGHT)) e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0)); }
            }
        } else if (m == HIDE) hide(w, k, t);
    }
    private void hide(ServerLevel w, int k, LivingEntity t) {
        if (k == 1 && t != null) {
            dark(w);
            double turn = random.nextDouble() * Math.PI * 2; int is = random.nextInt(TRICKS + 1);
            for (int i = 0; i <= TRICKS; i++) {
                double a = turn + i * Math.PI * 2 / (TRICKS + 1); Vec3 q = t.position().add(Math.cos(a) * 4.6, .6, Math.sin(a) * 4.6); Prop p = prop(w, i == is ? SeaBosses.LURE : SeaBosses.FALSE_LURE, q);
                if (p != null) { p.setNoGravity(true); if (i == is) real = p; }
            }
        }
        gauge("Strike the light that flickers", 1 - k / (double) HIDE.ticks(), BossEvent.BossBarColor.YELLOW);
        if (real == null || real.isRemoved()) { if (k > 2) begin(NONE); return; }
        if (k == HIDE.ticks() - 24) { mark(w, real.position(), 3.6, 24); playSound(SoundEvents.WARDEN_NEARBY_CLOSEST, 2, 1.2f); }
        if (k == HIDE.ticks() - 1) { teleportTo(real.getX(), real.getY() - .4, real.getZ()); for (LivingEntity e : foes(w, 8)) if (e.getBoundingBox().distanceToSqr(position().add(0, 1, 0)) < 3.6 * 3.6) crush(w, e, 1.8, .6); playSound(SoundEvents.EVOKER_FANGS_ATTACK, 3, .4f); shake(w, 2, 0xffe488); }
    }
    private void dark(ServerLevel w) { for (Prop p : props(w)) p.discard(); real = null; }
    @Override protected void smashed(ServerLevel w, Prop p, LivingEntity by) {
        if (now() != HIDE) return;
        if (p == real) { teleportTo(p.getX(), p.getY() - .4, p.getZ()); dark(w); for (LivingEntity e : foes(w, 30)) e.removeEffect(MobEffects.DARKNESS); playSound(SoundEvents.ELDER_GUARDIAN_HURT, 2, .6f); later(1, () -> stun(100)); return; }
        w.sendParticles(ParticleTypes.EXPLOSION, p.getX(), p.getY() + .4, p.getZ(), 2, .2, .2, .2, 0); w.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), getSoundSource(), .8f, 1.5f);
        for (LivingEntity e : foes(w, 30)) if (e.distanceTo(p) < 3.2) harm(w, e, .8, eternia.power.Element.LIGHT);
    }
    @Override protected void ended(ServerLevel w, Move m) { if (m == SNUFF) begin(HIDE); else if (m == HIDE) dark(w); }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { return now() == HIDE ? 0 : amount; }
    @Override public boolean isPickable() { return now() != HIDE && super.isPickable(); }
    @Override protected void always(ServerLevel w) {
        if (now() != HIDE && now() != FLASH) { gauge(null, 0, BossEvent.BossBarColor.YELLOW); if (real != null) dark(w); }
        if (now() == HIDE) return;
        level(w, this, getTarget(), den);
    }
    /** It swims at the height of whoever it hunts, but not out of the water by itself. */
    static void level(ServerLevel w, Boss b, LivingEntity t, Vec3 den) {
        double want = t != null ? t.getY() - .6 : den == null ? b.getY() : den.y; if (w.getFluidState(BlockPos.containing(b.getX(), want + 1, b.getZ())).isEmpty()) want = Math.min(want, b.floor(w, b.position()) + .2);
        Vec3 v = b.getDeltaMovement(); b.setDeltaMovement(v.x, net.minecraft.util.Mth.clamp((want - b.getY()) * .12, -.25, .25), v.z);
    }
    @Override protected double floor(ServerLevel w, Vec3 at) { return w.getFluidState(BlockPos.containing(at)).isEmpty() ? super.floor(w, at) : at.y; }
    @Override protected void arriving(ServerLevel w, int k) { if (k % 3 == 0) w.sendParticles(ParticleTypes.GLOW, getX(), getY() + 2, getZ(), 10, 1, 1, 1, .02); if (k == 20) playSound(SoundEvents.ELDER_GUARDIAN_AMBIENT, 2, .6f); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.GUARDIAN_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.GUARDIAN_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ELDER_GUARDIAN_DEATH; }
    @Override public float getVoicePitch() { return .5f; }
}
