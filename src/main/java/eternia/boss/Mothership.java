package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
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
 * The Mothership, an ice moth as big as a house. What no other beast does: she cannot leave a light alone. Smash a lantern
 * and she throws herself into the flame, whatever else she was doing. PROVISIONAL BALANCE.
 */
final class Mothership extends Elder {
    private static final Move GUST = new Move("gust", 32), POWDER = new Move("powder", 36), SWOOP = new Move("swoop", 38), STARE = new Move("stare", 44), DRAWN = new Move("drawn", 48);
    private static final List<Move> MOVES = List.of(GUST, POWDER, SWOOP, STARE, DRAWN);
    /** How many lanterns stand at once, and how long until the next one. */
    static final int LAMPS = 2, NEXT = 150; private int since, next = 40; private Vec3 flame, from, heading = Vec3.ZERO; private final Set<UUID> run = new HashSet<>();

    Mothership(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .25; }
    @Override protected double near() { return 4; }
    @Override protected String fury() { return "She puts the lights out"; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++; if (since % 5 == 3) return POWDER; if (dist < 5.4) return since % 3 == 0 ? STARE : GUST; return dist < 20 ? since % 2 == 0 ? SWOOP : STARE : null;
    }
    private void cold(LivingEntity e) { e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 1)); e.setTicksFrozen(Math.min(200, e.getTicksFrozen() + 60)); }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m == GUST) { halt(); if (k < 10 && t != null) face(t.position(), 11); if (k == 15) { sweep(w, 7, 50, 1.25, 1.9); playSound(SoundEvents.ENDER_DRAGON_FLAP, 3, .7f); for (int i = 0; i < 50; i++) { Vec3 d = Vec3.directionFromRotation(0, getYRot() + random.nextInt(90) - 45); w.sendParticles(ParticleTypes.SNOWFLAKE, getX() + d.x * 2, getY() + .5 + random.nextDouble() * 2.5, getZ() + d.z * 2, 0, d.x, .05, d.z, .9); } } }
        else if (m == POWDER) {
            halt(); if (k % 3 == 0) playSound(SoundEvents.PHANTOM_FLAP, 1.4f, 1.6f);
            if (k == 12) for (LivingEntity e : foes(w, 24)) for (int i = 0; i < (furious() ? 5 : 3); i++) { Vec3 q = e.position().add(i == 0 ? Vec3.ZERO : scatter(5)); q = new Vec3(q.x, floor(w, q), q.z); lob(w, q, 2.1, 20 + i * 4, 1, ParticleTypes.SNOWFLAKE, at -> { for (LivingEntity f : foes(w, 30)) if (f.position().distanceTo(at) < 2.2) cold(f); }); }
            if (k == 30 && furious()) for (Prop p : props(w)) if (random.nextBoolean()) { w.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 1.6, p.getZ(), 20, .2, .3, .2, .02); w.playSound(null, p.blockPosition(), SoundEvents.FIRE_EXTINGUISH, getSoundSource(), 1, .8f); p.discard(); }
        } else if (m == SWOOP) {
            if (k < 15) { halt(); if (t != null) face(t.position(), 16); return; } if (k == 15) { halt(); run.clear(); heading = look(); line(w, position(), heading, 15, 5); playSound(SoundEvents.PHANTOM_SWOOP, 3, .6f); }
            if (k >= 20 && k < 34) { if (cliff(w, position().add(heading.scale(3)))) { halt(); return; } rush(heading, .95); ram(w, run, 1.5, 1.1); w.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.4, getZ(), 14, 1.6, .5, 1.6, .02); } else halt();
        } else if (m == STARE) {
            // Three beams of cold light: one from each false eye, and one from her.
            halt(); if (k < 14 && t != null) face(t.position(), 11); int n = furious() ? 2 : 1;
            for (int j = 0; j < n; j++) { int at = 8 + j * 14; if (k == at) { Vec3 d = look(), side = new Vec3(-d.z, 0, d.x); playSound(SoundEvents.ILLUSIONER_PREPARE_BLINDNESS, 2, 1.3f); for (int i = -1; i <= 1; i++) { Vec3 q = position().add(side.scale(i * 3)); Vec3 to = j == 0 ? d : d.add(side.scale(-i * .35)).normalize(); line(w, q, to, 17, 14); later(14, () -> { for (double u = 0; u < 17; u += .7) w.sendParticles(ParticleTypes.END_ROD, q.x + to.x * u, q.y + 1, q.z + to.z * u, 2, .1, .3, .1, .01); for (LivingEntity e : along(w, q, to, 17, .8)) if (hit(w, e, 1.1, .2)) cold(e); playSound(SoundEvents.GLASS_BREAK, 1.6f, .6f); }); } } }
        } else if (m == DRAWN) {
            if (flame == null) { begin(NONE); return; } face(flame, 30); if (k == 1) { playSound(SoundEvents.PHANTOM_AMBIENT, 3, .5f); mark(w, flame, 3.4, 30); from = null; }
            if (k % 2 == 0) w.sendParticles(ParticleTypes.FLAME, flame.x, flame.y + 1 + k * .03, flame.z, 8, .25, .5, .25, .02);
            if (k < 20) { Vec3 off = flame.subtract(position()).multiply(1, 0, 1); if (off.length() > 4) rush(off.normalize(), Math.min(.9, off.length() * .1)); else halt(); return; }
            if (k == 20) from = position(); if (k <= 31) { leap(from, flame, (k - 19) / 12.0, 3); return; }
            if (k == 32) { strike(w, flame, 3.4, 1.7, 1); w.sendParticles(ParticleTypes.FLAME, flame.x, flame.y + 1, flame.z, 120, 1, .8, 1, .12); w.sendParticles(ParticleTypes.LARGE_SMOKE, flame.x, flame.y + 1.6, flame.z, 40, 1, .8, 1, .04); playSound(SoundEvents.FIRECHARGE_USE, 3, .6f); shake(w, 3, 0xffc040); flame = null; later(1, () -> stun(furious() ? 110 : 140)); }
        }
    }
    /** Somebody broke a lantern: nothing else matters to her now. */
    @Override protected void smashed(ServerLevel w, Prop prop, LivingEntity by) { light(w, prop.position()); }
    void light(ServerLevel w, Vec3 at) { if (stunned() || now() == DRAWN || isDeadOrDying()) return; calm(); flame = at; SpellFx.spawn(w, at.add(0, 1.4, 0), SpellFx.FLASH, 0xffc040, 3, 14, null, 0, Vfx.Theme.LIGHT); begin(DRAWN); for (ServerPlayer p : fighters(w)) SeaGear.say(p, "She **sees the light**. **Get away from it!**"); }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { return stunned() ? amount : amount * .5f; }
    @Override protected void always(ServerLevel w) {
        super.always(w); LivingEntity t = getTarget(); if (t == null || stunned() || now() == DRAWN) return; if (--next > 0 || props(w).size() >= LAMPS) return; next = NEXT;
        for (int i = 0; i < 8; i++) { double a = random.nextDouble() * 6.28, r = 5 + random.nextDouble() * 4; Vec3 q = t.position().add(Math.cos(a) * r, 0, Math.sin(a) * r); if (cliff(w, q)) continue; q = new Vec3(q.x, floor(w, q), q.z); prop(w, SeaBosses.MOTHLIGHT, q); w.sendParticles(ParticleTypes.FLAME, q.x, q.y + 1.4, q.z, 20, .2, .3, .2, .03); w.playSound(null, BlockPos.containing(q), SoundEvents.FLINTANDSTEEL_USE, getSoundSource(), 2, .8f); return; }
    }
    @Override protected void restart(ServerLevel w) { super.restart(w); flame = null; next = 40; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.PHANTOM_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PHANTOM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.PHANTOM_DEATH; }
    @Override public float getVoicePitch() { return .5f; }
}
