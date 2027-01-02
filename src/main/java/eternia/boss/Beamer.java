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
import eternia.power.Vfx;

/**
 * Old Beamer, a lighthouse who got tired of standing there. What no other beast does: his light burns, and it goes round.
 * But light is only light: a shield or a sword held up at the right moment throws it back into his own lamp.
 */
final class Beamer extends Elder {
    private static final Move PUNCH = new Move("punch", 28), STOMP = new Move("stomp", 32), BEAM = new Move("beam", 120), HORN = new Move("horn", 38), ROCKS = new Move("rocks", 36);
    private static final List<Move> MOVES = List.of(PUNCH, STOMP, BEAM, HORN, ROCKS);
    /** What a guard and a parry throw back, and how much blinds him. How far the light reaches, and degrees a tick. */
    static final int GUARD = 1, PARRY = 2, BLIND = 3; static final double REACH = 24, SPEED = 3.2;
    private int since, back; private double at, way; private final Map<UUID, Integer> burnt = new HashMap<>();

    Beamer(EntityType<? extends Boss> type, Level level) { super(type, level); soft = 2; }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .15; }
    @Override protected double near() { return 3.6; }
    @Override protected String fury() { return "Twice as bright"; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++; if (since % 4 == 2 && dist < 20) return BEAM; if (dist < 5) return since % 3 == 0 ? STOMP : PUNCH;
        return dist < 24 ? since % 2 == 0 && dist < 13 ? HORN : ROCKS : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == PUNCH) { if (k < 10 && t != null) face(t.position(), 11); if (k == 14) { sweep(w, 5.2, 50, 1.5, 1.4); playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 2, .5f); dust(w, ahead(3), 30, 1); } }
        else if (m == STOMP) { if (k == 2) { mark(w, position(), 4.6, 17); playSound(SoundEvents.IRON_GOLEM_STEP, 2, .4f); } int n = furious() ? 3 : 1; if (k >= 19 && k < 19 + 4 * n && (k - 19) % 4 == 0) { if (k == 19) { for (LivingEntity e : foes(w, 6)) if (e.distanceTo(this) < 5) crush(w, e, 1.7, .8); dust(w, position(), 110, 2.4); shake(w, 3, 0xffdc60); playSound(SoundEvents.MACE_SMASH_GROUND, 3, .4f); } ring(position(), .5, 13, .8, ParticleTypes.CLOUD); } }
        else if (m == BEAM) beam(w, k, t);
        else if (m == HORN) {
            if (k < 12 && t != null) face(t.position(), 11); if (k == 5) for (int i = -2; i <= 2; i++) line(w, position(), Vec3.directionFromRotation(0, getYRot() + i * 16), 13, 12);
            if (k == 17) { playSound(SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(3).value(), 4, .4f); playSound(SoundEvents.WARDEN_SONIC_BOOM, 1, .6f); for (LivingEntity e : foes(w, 14)) { Vec3 off = e.position().subtract(position()).multiply(1, 0, 1); if (off.length() < 13.5 && off.normalize().dot(look()) > .76 && harm(w, e, 1.2, Element.WIND)) { Boss.shove(e, off.normalize().scale(1.5).add(0, .35, 0)); e.addEffect(new MobEffectInstance(furious() ? MobEffects.BLINDNESS : MobEffects.SLOWNESS, 40, 0)); } } for (int i = 2; i < 13; i++) { Vec3 q = ahead(i); w.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, q.x, q.y + 1.4, q.z, 5, i * .28, .5, i * .28, .01); } }
        } else if (m == ROCKS) { if (k < 8 && t != null) face(t.position(), 11); if (k == 15) { playSound(SoundEvents.STONE_BREAK, 3, .4f); var stone = new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()); for (LivingEntity e : foes(w, 26)) for (int i = 0; i < (furious() ? 6 : 3); i++) { Vec3 q = e.position().add(i == 0 ? Vec3.ZERO : scatter(5)); lob(w, new Vec3(q.x, floor(w, q), q.z), 2.2, 17 + i * 4, 1.25, stone, x -> playSound(SoundEvents.STONE_BREAK, 2, .5f)); } } }
    }
    /** His lamp, where the light comes from. */
    Vec3 lamp() { return position().add(0, 6.1, 0); }
    private void beam(ServerLevel w, int k, LivingEntity t) {
        if (k == 1) { back = 0; burnt.clear(); playSound(SoundEvents.BEACON_ACTIVATE, 3, .6f); } if (k < 14 && t != null) face(t.position(), 9);
        if (k == 14) { way = random.nextBoolean() ? 1 : -1; at = getYRot() - way * 80; } gauge("Guard the light, throw it back: " + back + " of " + BLIND, back / (double) BLIND, BossEvent.BossBarColor.YELLOW);
        if (k < 18 || k > 110) { if (k < 18) w.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 6.1, getZ(), 6, .5, .4, .5, .02); return; }
        // To and fro across whoever he hunts, a little faster each time.
        at += way * SPEED * (furious() ? 1.25 : 1); if (t != null) { Vec3 off = t.position().subtract(position()); float want = (float) Math.toDegrees(Math.atan2(off.z, off.x)) - 90; if (Mth.wrapDegrees(at - want) * way > 75) way = -way; }
        for (int i = 0; i < (furious() ? 2 : 1); i++) ray(w, at - way * 48 * i, k); if (k % 6 == 0) playSound(SoundEvents.BEACON_AMBIENT, 2, 1.6f);
    }
    private void ray(ServerLevel w, double yaw, int k) {
        Vec3 d = Vec3.directionFromRotation(0, (float) yaw), lamp = lamp(), foot = position().add(d.scale(REACH)); if (k % 2 == 0) { Vec3 to = foot.subtract(lamp); SpellFx.spawn(w, lamp, SpellFx.BEAM, 0xfff0a0, .85f, 4, to.normalize(), (float) to.length(), Vfx.Theme.LIGHT); for (int j = 3; j < REACH; j += 2) { Vec3 q = position().add(d.scale(j)); w.sendParticles(ParticleTypes.FLAME, q.x, q.y + .2, q.z, 1, .15, .05, .15, .005); } }
        for (LivingEntity e : along(w, position(), d, REACH, .75)) {
            if (tickCount - burnt.getOrDefault(e.getUUID(), -99) < 16 || !hasLineOfSight(e)) continue; burnt.put(e.getUUID(), tickCount); if (hit(w, e, 1.1, 0)) e.igniteForSeconds(3);
        }
    }
    @Override protected void answered(ServerPlayer p, String how) { if (now() == BEAM && (how.equals("guard") || how.equals("parry"))) reflect(p, how.equals("parry") ? PARRY : GUARD); }
    void reflect(LivingEntity p, int much) {
        if (now() != BEAM || !(level() instanceof ServerLevel w)) return; back += much; Vec3 eye = p.getEyePosition(), to = lamp().subtract(eye); SpellFx.spawn(w, eye, SpellFx.BEAM, 0xffffff, .5f, 10, to.normalize(), (float) to.length(), Vfx.Theme.LIGHT); w.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, getSoundSource(), 3, 1.4f);
        if (back >= BLIND) { back = 0; playSound(SoundEvents.GLASS_BREAK, 3, .5f); later(1, () -> stun(furious() ? 110 : 140)); }
    }
    /** He is built to last, until he is dazzled. */
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { return stunned() ? amount : amount * .5f; }
    @Override protected void always(ServerLevel w) { super.always(w); if (now() != BEAM) gauge(null, 0, BossEvent.BossBarColor.YELLOW); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.IRON_GOLEM_STEP; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.IRON_GOLEM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.IRON_GOLEM_DEATH; }
    @Override public float getVoicePitch() { return .5f; }
}
