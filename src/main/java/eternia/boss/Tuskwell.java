package eternia.boss;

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
import net.minecraft.world.phys.Vec3;

/**
 * Sir Tuskwell, a walrus who takes chivalry seriously. What no other beast does: he jousts, and a joust has two sides. Run at
 * him while he runs at you, strike as you meet, and it is he who falls.
 */
final class Tuskwell extends Boss {
    private static final Move POKE = new Move("poke", 22), BASH = new Move("bash", 24), FLOP = new Move("flop", 30), READY = new Move("ready", 30), JOUST = new Move("joust", 36);
    private static final List<Move> MOVES = List.of(POKE, BASH, FLOP, READY, JOUST);
    /** What his shield stops from the front, and how long he lies there when he loses. */
    static final float SHIELD = .5f; static final int FALLEN = 130;
    private int since; private Vec3 heading = Vec3.ZERO; private final Set<UUID> run = new HashSet<>();

    Tuskwell(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .17; }
    @Override protected double near() { return 3.6; }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++; if (dist > 6 && dist < 20 || since % 5 == 4) return READY;
        if (dist < 5.4) return since % 4 == 2 ? FLOP : since % 3 == 0 ? BASH : POKE;
        return null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != JOUST) halt();
        if (m == POKE) { if (k < 8 && t != null) face(t.position(), 11); if (k == 6) line(w, position(), look(), 6.5, 5); if (k == 11) { for (LivingEntity e : along(w, position(), look(), 6.5, .9)) hit(w, e, 1.25, .5); playSound(SoundEvents.TRIDENT_THROW.value(), 1.6f, .8f); } }
        else if (m == BASH) { if (k < 9 && t != null) face(t.position(), 11); if (k == 12) { sweep(w, 4.4, 70, 1.15, 1.3); playSound(SoundEvents.SHIELD_BLOCK.value(), 2, .6f); } }
        else if (m == FLOP) { if (k == 2) mark(w, ahead(1.6), 4, 15); if (k == 17) { strike(w, ahead(1.6), 4, 1.45, .8); ring(position(), .45, 9, .6, ParticleTypes.CLOUD); dust(w, position(), 80, 2); playSound(SoundEvents.MACE_SMASH_GROUND, 2, .6f); shake(w, 2, 0xe0f0ff); } }
        else if (m == READY) {
            // He needs room: a few steps back first, if there is ground.
            if (t != null) { face(t.position(), 12); if (k < 12 && distanceTo(t) < 9 && !cliff(w, ahead(-2.4))) { Vec3 b = look().scale(-1); rush(b, .34); } }
            if (k == 2) { playSound(SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(0).value(), 2, 1.1f); gauge("He jousts! Sprint at him and strike", 1, BossEvent.BossBarColor.BLUE); }
            if (k == 16) { heading = look(); } if (k == 18) line(w, position(), heading, 20, 12); if (k > 18) { setYRot((float) Math.toDegrees(Math.atan2(heading.z, heading.x)) - 90); if (k % 4 == 0) dust(w, position(), 10, 1); }
        } else if (m == JOUST) {
            if (cliff(w, position().add(heading.scale(2.6)))) { halt(); begin(NONE); return; }
            rush(heading, .72); dust(w, position(), 8, 1); if (k % 4 == 0) playSound(SoundEvents.HORSE_GALLOP, 2, .6f);
            for (LivingEntity e : foes(w, 4)) {
                Vec3 to = e.position().subtract(position()).multiply(1, 0, 1); double ahead = to.dot(heading), side = to.subtract(heading.scale(ahead)).length(); if (ahead < -1 || ahead > 4 || side > 1.7 || Math.abs(e.getY() - getY()) > 2.5) continue;
                if (meets(e)) { fall(w, e); return; }
                if (ahead < 3 && run.add(e.getUUID())) { crush(w, e, 2, 0); shove(e, heading.scale(1.5).add(0, .5, 0)); playSound(SoundEvents.TRIDENT_HIT, 2, .6f); shake(w, 2, 0xe0f0ff); }
            }
            if (horizontalCollision && k > 2) { playSound(SoundEvents.GOAT_RAM_IMPACT, 2, .6f); stun(60); }
        }
    }
    /** Whether this one rides at him as he rides at them: running, face to face, and striking. */
    private boolean meets(LivingEntity e) { return e.isSprinting() && e.getLookAngle().multiply(1, 0, 1).normalize().dot(heading) < -.5 && e.isSwinging(); }
    private void fall(ServerLevel w, LivingEntity by) {
        playSound(SoundEvents.ANVIL_LAND, 2, .7f); playSound(SoundEvents.GLASS_BREAK, 2, .6f); w.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1.6, getZ(), 60, 1, .8, 1, .6); shake(w, 2, 0xe0f0ff); setDeltaMovement(heading.scale(-.3).add(0, .3, 0));
        by.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20, 3, false, false)); for (ServerPlayer p : fighters(w)) p.sendOverlayMessage(eternia.text.Emphasis.CHAT.of(by == p ? "**You won the joust!**" : "**Sir Tuskwell** lost the joust!")); stun(FALLEN);
    }
    @Override protected void ended(ServerLevel w, Move m) { if (m == READY) { run.clear(); begin(JOUST); } }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (stunned()) return amount;
        if (source.getEntity() instanceof LivingEntity e) {
            if (now() == JOUST && e.isSprinting() && e.distanceTo(this) < 6 && e.getLookAngle().multiply(1, 0, 1).normalize().dot(heading) < -.5) { later(1, () -> { if (!stunned()) fall(w, e); }); return amount * 1.5f; }
            if (e.position().subtract(position()).multiply(1, 0, 1).normalize().dot(look()) > .5) { if (damageCooldownTime <= 10) playSound(SoundEvents.SHIELD_BLOCK.value(), 1, .8f); return amount * (1 - SHIELD); }
        }
        return amount;
    }
    @Override protected void always(ServerLevel w) { if (now() != READY && now() != JOUST) gauge(null, 0, BossEvent.BossBarColor.BLUE); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.RAVAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }
    @Override public float getVoicePitch() { return 1.3f; }
}
