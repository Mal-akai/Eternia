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
 * A smith who is his own smithy. What no other beast does: in the middle of a fight he makes himself a better weapon, on the
 * anvil that is his arm. Strike him while the iron is hot and the work is spoiled. PROVISIONAL BALANCE.
 */
public final class Smelvin extends Boss {
    static final Move HAMMER = new Move("hammer", 30), ANVIL = new Move("anvil", 32), BREATH = new Move("breath", 40), FORGE = new Move("forge", 100), SLASH = new Move("slash", 30), QUAKE = new Move("quake", 38), VOLLEY = new Move("volley", 38);
    private static final List<Move> MOVES = List.of(HAMMER, ANVIL, BREATH, FORGE, SLASH, QUAKE, VOLLEY);
    /** Blows that spoil his work (one more for each friend), how long a weapon lasts, and the ticks at which his hammer falls. */
    static final int SPOILS = 4, LASTS = 420; private static final Set<Integer> STROKES = Set.of(18, 32, 46, 60, 74, 88);
    /** State: 0 empty-handed, 1 at work, 2 a sword, 3 a star on a pole, 4 spears. */
    private int next, until, blows, last; private Vec3 heading = Vec3.ZERO;

    public Smelvin(EntityType<? extends Boss> type, Level level) { super(type, level); soft = 1.7; }
    @Override protected List<Move> moves() { return MOVES; }
    @Override public void animateHead(eternia.model.Animator.Layer head, float ticks) { head.play("held_" + Math.min(4, state()), ticks); }
    @Override protected double pace() { return .2; }
    @Override protected int rest() { return state() > 1 ? 10 : 20; }
    @Override protected void begun(ServerLevel w, LivingEntity by) { next = tickCount + 120; }
    @Override protected void restart(ServerLevel w) { state(0); next = 0; }
    int needs() { return SPOILS + Math.max(0, level() instanceof ServerLevel w ? fighters(w).size() - 1 : 0); }

    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (now() == FORGE && ticksIn() > 8 && source.getEntity() != null && damageCooldownTime <= 10) {
            w.sendParticles(ParticleTypes.LAVA, getX(), getY() + 2, getZ(), 14, .8, .6, .8, 0); playSound(SoundEvents.ANVIL_LAND, 1.4f, 1.3f + blows * .1f);
            if (++blows >= needs()) later(1, () -> { if (now() != FORGE) return; state(0); next = tickCount + 260; stun(110); playSound(SoundEvents.ANVIL_DESTROY, 3, .8f); w.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 2, getZ(), 5, 1, .6, 1, 0); });
        }
        return amount;
    }
    @Override protected void always(ServerLevel w) {
        if (state() > 1 && tickCount > until && now() == NONE) { state(0); next = tickCount + 160; playSound(SoundEvents.ITEM_BREAK.value(), 3, .6f); }
        if (state() == 1 && now() != FORGE) state(0);
        if (tickCount % 6 == 0) for (int s : new int[]{1, -1}) { Vec3 l = look(), q = position().add(l.scale(-.5)).add(new Vec3(l.z, 0, -l.x).scale(.8 * s)); w.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, q.x, q.y + 4.4, q.z, 0, 0, .07, 0, 1); }
        boolean on = getTarget() != null && !stunned(); int n = needs();
        gauge(!on ? null : now() == FORGE ? "Spoil his work! Hit him " + (n - blows) + " more times" : state() > 1 ? "His new weapon holds for a while" : null, now() == FORGE ? 1 - blows / (double) n : (until - tickCount) / (double) LASTS, now() == FORGE ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.RED);
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100), s = state();
        if (s == 0 && tickCount > next && dist < 14) return FORGE;
        if (s == 4 && dist > 4) return roll < 75 ? VOLLEY : BREATH;
        if (s == 3 && dist < 9) return roll < 60 ? QUAKE : roll < 80 ? ANVIL : BREATH;
        if (s == 2 && dist < 6.5) return roll < 65 ? SLASH : HAMMER;
        if (up > 3 || dist > 8) return s == 4 ? VOLLEY : null;
        if (dist > 4.6) return roll < 60 ? BREATH : null;
        return roll < 40 ? HAMMER : roll < 70 ? ANVIL : s == 4 ? VOLLEY : BREATH;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == HAMMER) {
            if (k < 9 && t != null) face(t.position(), 13);
            if (k == 9) { heading = ahead(3.2); heading = new Vec3(heading.x, floor(w, heading), heading.z); mark(w, heading, 2.5, 9); }
            if (k == 18) { for (LivingEntity e : foes(w, 7)) if (e.getBoundingBox().distanceToSqr(heading) < 2.5 * 2.5) crush(w, e, 1.6, .8); blast(w, heading, 1); }
        } else if (m == ANVIL) {
            if (k < 10 && t != null) face(t.position(), 13);
            if (k == 20) { Vec3 at = ahead(2.4); strike(w, at, 2.4, 1.2, .6); ring(at, .45, 11, .9, ParticleTypes.FLAME); blast(w, at, 1.4); playSound(SoundEvents.ANVIL_LAND, 3, .5f); }
        } else if (m == BREATH) {
            if (k < 13 && t != null) face(t.position(), 10);
            if (k == 3) { line(w, position(), look(), 9, 13); playSound(SoundEvents.PLAYER_BREATH, 3, .4f); }
            if (k >= 18 && k <= 30) {
                Vec3 mouth = position().add(0, 2.2, 0); if (k % 3 == 0) playSound(SoundEvents.BLAZE_SHOOT, 2, .5f);
                for (int i = 0; i < 12; i++) { Vec3 d = look().yRot((random.nextFloat() - .5f) * .9f); w.sendParticles(ParticleTypes.FLAME, mouth.x + d.x, mouth.y - .6, mouth.z + d.z, 0, d.x, -.06, d.z, .75); }
                if (k % 6 == 0) for (LivingEntity e : foes(w, 9)) { Vec3 to = e.position().subtract(position()).multiply(1, 0, 1); if (to.length() < 9 && Math.abs(e.getY() - getY()) < 4 && to.normalize().dot(look()) > .86 && harm(w, e, .7, Element.FIRE)) e.igniteForSeconds(3); }
            }
        } else if (m == FORGE) {
            if (k == 1) { blows = 0; state(1); playSound(SoundEvents.FIRECHARGE_USE, 3, .5f); }
            if (STROKES.contains(k)) { Vec3 at = ahead(1.4); playSound(SoundEvents.ANVIL_USE, 3, .7f + k * .004f); w.sendParticles(ParticleTypes.LAVA, at.x, at.y + 2.2, at.z, 24, .4, .2, .4, 0); w.sendParticles(ParticleTypes.CRIT, at.x, at.y + 2.4, at.z, 24, .3, .3, .3, .5); ring(position(), .38, 7, .6, ParticleTypes.FLAME); }
            if (k == 96) { last = (last + 1 + random.nextInt(2)) % 3; state(2 + last); until = tickCount + LASTS; playSound(SoundEvents.SMITHING_TABLE_USE, 3, .6f); playSound(SoundEvents.PLAYER_LEVELUP, 2, .5f); SpellFx.spawn(w, position().add(0, 2.4, 0), SpellFx.FLASH, 0xffc050, 3, 14, null, 0, Vfx.Theme.FIRE); }
        } else if (m == SLASH) {
            if (k < 9 && t != null) face(t.position(), 13);
            if (k == 5) mark(w, ahead(2.6), 5.2, 12);
            if (k == 17) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .4f); if (sweep(w, 7.4, 85, 1.7, 1.2) > 0) playSound(SoundEvents.ANVIL_LAND, 1, 1.4f); for (int i = -6; i <= 6; i++) { Vec3 q = position().add(look().yRot(i * .22f).scale(6)); w.sendParticles(ParticleTypes.FLAME, q.x, q.y + 1, q.z, 6, .3, .3, .3, .03); } }
        } else if (m == QUAKE) {
            if (k < 12 && t != null) face(t.position(), 13);
            if (k == 12) { heading = ahead(3.4); mark(w, heading, 3, 11); }
            if (k == 23) { for (LivingEntity e : foes(w, 9)) if (e.getBoundingBox().distanceToSqr(heading) < 9) crush(w, e, 1.8, 1); blast(w, heading, 2); Vec3 at = heading; ring(at, .42, 14, 1, ParticleTypes.FLAME); later(11, () -> { ring(at, .42, 14, 1, ParticleTypes.FLAME); playSound(SoundEvents.GENERIC_EXPLODE.value(), 1, .7f); }); }
        } else if (m == VOLLEY) {
            if (t != null) face(t.position(), 11);
            if (k == 5 || k == 13 || k == 21) { Vec3 dir = look(), from = position(); line(w, from, dir, 20, 8); later(8, () -> { playSound(SoundEvents.TRIDENT_THROW.value(), 3, .6f); for (double d = 1; d < 20; d += .8) w.sendParticles(ParticleTypes.CRIT, from.x + dir.x * d, from.y + 1.4, from.z + dir.z * d, 2, .05, .05, .05, .05); for (LivingEntity e : along(w, from, dir, 20, .7)) hit(w, e, 1.3, .6); }); }
        }
    }
    private void blast(ServerLevel w, Vec3 at, double r) { dust(w, at, 110, r); w.sendParticles(ParticleTypes.LAVA, at.x, at.y + .3, at.z, 16, r * .6, .1, r * .6, 0); playSound(SoundEvents.GENERIC_EXPLODE.value(), 1, .7f); shake(w, 2, 0xffc080); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.BLASTFURNACE_FIRE_CRACKLE; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.IRON_GOLEM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.IRON_GOLEM_DEATH; }
    @Override public float getVoicePitch() { return .6f; }
}
