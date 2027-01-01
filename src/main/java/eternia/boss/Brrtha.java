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

/**
 * Brrtha, a shaggy ox in armour of ice. What no other beast does: it grows its armour back. Four plates, each of which
 * only a heavy strike, a plunge or a wall it runs into breaks at once. Without them it is an ox with a cold.
 */
final class Brrtha extends Boss {
    private static final Move GORE = new Move("gore", 26), STOMP = new Move("stomp", 38), PAW = new Move("paw", 30), CHARGE = new Move("charge", 34), REFREEZE = new Move("refreeze", 60);
    private static final List<Move> MOVES = List.of(GORE, STOMP, PAW, CHARGE, REFREEZE);
    /** All four plates: left shoulder 1, right shoulder 2, brow 4, back 8. */
    static final int WHOLE = 15, CHIPS = 6, BARE = 320; static final float THROUGH = .35f;
    private int since, chips, bare, far; private Vec3 heading = Vec3.ZERO; private final Set<UUID> run = new HashSet<>();

    Brrtha(EntityType<? extends Boss> type, Level level) { super(type, level); state(WHOLE); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .19; }
    @Override protected double near() { return 3.2; }
    int plates() { return Integer.bitCount(state()); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++;
        if (plates() == 0 && bare > BARE) return REFREEZE;
        if (dist > 7 && dist < 22) return PAW;
        if (dist < 4.4) return since % 3 == 0 ? STOMP : random.nextInt(4) == 0 ? PAW : GORE;
        return dist < 7 && random.nextInt(3) == 0 ? STOMP : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m == GORE) {
            halt(); if (k < 9 && t != null) face(t.position(), 9);
            if (k == 2) playSound(SoundEvents.RAVAGER_HURT, 1.5f, .5f);
            if (k == 14) { sweep(w, 4.3, 55, 1.15, 1.2); playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .5f); }
        } else if (m == STOMP) {
            halt(); if (k == 3) mark(w, ahead(1.4), 3.4, 20);
            if (k == 23) { strike(w, ahead(1.4), 3.4, 1.2, .8); ring(ahead(1.4), .42, 11, .8, ParticleTypes.SNOWFLAKE); dust(w, ahead(1.4), 90, 2); playSound(SoundEvents.GENERIC_EXPLODE.value(), 1, .9f); shake(w, 2, 0xe4f8ff); }
        } else if (m == PAW) {
            halt(); if (k < 22 && t != null) face(t.position(), 10);
            if (k == 1) playSound(SoundEvents.GOAT_SCREAMING_PREPARE_RAM, 2, .5f);
            if (k == 22) { heading = look(); far = net.minecraft.util.Mth.clamp((int) ((t == null ? 20 : t.position().subtract(position()).horizontalDistance() + 7) / .68), 16, CHARGE.ticks()); line(w, position(), heading, far * .68, 10); }
            if (k % 7 == 0) dust(w, ahead(1.6), 14, .5);
        } else if (m == CHARGE) {
            rush(heading, .68); dust(w, position(), 8, 1); ram(w, run, 1.4, 1.5); if (k % 4 == 0) playSound(SoundEvents.RAVAGER_STEP, 1.5f, .8f);
            if (floor(w, ahead(2.8)) < getY() - 2.5) { halt(); begin(NONE); return; }      // not over the edge
            if (horizontalCollision && k > 2) {      // straight into something solid
                playSound(SoundEvents.GOAT_RAM_IMPACT, 3, .5f); crack(w); stun(60);
            }
        } else if (m == REFREEZE) {
            halt(); w.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 2, getZ(), 12, 2.4, 1.4, 2.4, .05);
            gauge("It is freezing its armour back on! Heavy strike!", 1 - k / 60.0, BossEvent.BossBarColor.BLUE);
            if (k == 2) playSound(SoundEvents.POWDER_SNOW_PLACE, 3, .5f);
            if (k == 18 || k == 32 || k == 44 || k == 56) { state(state() | 1 << (k == 18 ? 0 : k == 32 ? 1 : k == 44 ? 2 : 3)); playSound(SoundEvents.GLASS_PLACE, 2, .6f); }
        }
    }
    @Override protected void ended(ServerLevel w, Move m) { if (m == PAW) { run.clear(); begin(CHARGE, far); } else if (m == REFREEZE) { bare = 0; chips = 0; } }

    /** One plate comes off. */
    void crack(ServerLevel w) {
        if (plates() == 0) return;
        int off; do off = 1 << random.nextInt(4); while ((state() & off) == 0);
        state(state() & ~off); chips = 0; bare = 0; playSound(SoundEvents.GLASS_BREAK, 2.5f, .5f);
        w.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.BLUE_ICE.defaultBlockState()), getX(), getY() + 2.6, getZ(), 70, 1.4, .8, 1.4, .2);
        if (plates() == 0) later(1, () -> stun(80));
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        String kind = eternia.combat.Guard.kind(source); boolean hard = kind.equals("heavy") || kind.equals("plunge") || source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION);
        if (now() == REFREEZE && hard) { later(1, () -> stun(70)); return amount; }
        if (plates() == 0 || stunned() || damageCooldownTime > 10) return amount;
        if (hard) { crack(w); return amount; }
        if (amount >= 3 && ++chips >= CHIPS) crack(w);
        else { w.playSound(null, blockPosition(), SoundEvents.GLASS_HIT, getSoundSource(), 1.4f, .7f); w.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 2.4, getZ(), 6, 1.2, .6, 1.2, .05); }
        return amount * THROUGH;
    }
    @Override protected void always(ServerLevel w) {
        if (plates() == 0) bare++;
        if (now() != REFREEZE) gauge(plates() == 0 || stunned() ? null : "Ice armour: heavy strikes crack it", plates() / 4.0, BossEvent.BossBarColor.BLUE);
    }
    @Override protected void restart(ServerLevel w) { state(WHOLE); chips = bare = 0; }
    @Override public void animateHead(eternia.model.Animator.Layer head, float ticks) { head.play("wear_" + (state() & WHOLE), ticks); }
    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) { super.addAdditionalSaveData(out); out.putInt("Plates", state()); }
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) { super.readAdditionalSaveData(in); state(in.getIntOr("Plates", WHOLE)); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.RAVAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }
    @Override public float getVoicePitch() { return .6f; }
}
