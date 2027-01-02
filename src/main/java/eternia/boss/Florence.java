package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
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
 * A plant that plays nurse. What no other beast does: she tests your memory. Her flowers ring one after the other; strike
 * them in the same order and she gets a taste of her own medicine, get it wrong and you do. PROVISIONAL BALANCE.
 */
public final class Florence extends Boss {
    static final Move JAB = new Move("jab", 22), DOUBLE = new Move("double", 30), VINES = new Move("vines", 44), POLLEN = new Move("pollen", 32), ROUNDS = new Move("rounds", 86);
    private static final List<Move> MOVES = List.of(JAB, DOUBLE, VINES, POLLEN, ROUNDS);
    /** Ticks between two bells, ticks to answer, how much of a blow her petals let through, and what she mends when it goes wrong. */
    static final int BEAT = 13, ANSWER = 320; static final double PETALS = .55, MENDS = .04;
    private static final int[] TONES = {0xff5cc8, 0xffc040, 0x60ff90, 0x58c8ff, 0xc080ff};
    /** The flowers in the order they ring. */
    private final List<Prop> bells = new ArrayList<>(); private int step, until, next; private Vec3 heading = Vec3.ZERO;

    public Florence(EntityType<? extends Boss> type, Level level) { super(type, level); soft = 2; }
    @Override protected List<Move> moves() { return MOVES; }
    List<Prop> bells() { return bells; }
    @Override protected double pace() { return .2; }
    @Override protected int rest() { return bells.isEmpty() ? 18 : 40; }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { return stunned() ? amount : (float) (amount * PETALS); }

    private void ask(ServerLevel w) {
        forget(); int n = share() < .5 ? 5 : 4; double turn = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < n; i++) for (int tries = 0; tries < 10; tries++) {
            double a = turn + (i + (tries > 5 ? random.nextDouble() : 0)) * Math.PI * 2 / n, r = 4.5 + random.nextDouble() * 2; Vec3 q = position().add(Math.cos(a) * r, 0, Math.sin(a) * r); q = new Vec3(q.x, floor(w, q), q.z); Vec3 at = q;
            if (Math.abs(q.y - getY()) > 3 || !w.noCollision(DeepBosses.NIGHT_BELL.type().get().getDimensions().makeBoundingBox(q).deflate(.05).move(0, .1, 0)) || bells.stream().anyMatch(b -> b.distanceToSqr(at) < 4)) continue;
            Prop b = prop(w, DeepBosses.NIGHT_BELL, q); if (b != null) { bells.add(b); dust(w, q, 24, .4); } break;
        }
        if (bells.size() < 3) { forget(); return; }      // no room for the game here
        java.util.Collections.shuffle(bells, new java.util.Random(random.nextLong())); step = 0; until = tickCount + 16 + bells.size() * BEAT + ANSWER;
        for (int i = 0; i < bells.size(); i++) { int k = i; later(12 + i * BEAT, () -> { if (k < bells.size()) ring(w, bells.get(k), k); }); }
    }
    private void ring(ServerLevel w, Prop b, int k) {
        SpellFx.spawn(w, b.position(), SpellFx.PILLAR, TONES[k], .9f, 12, null, 4, Vfx.Theme.SOUND); SpellFx.spawn(w, b.position().add(0, 1, 0), SpellFx.FLASH, TONES[k], 1.6f, 8, null, 0, Vfx.Theme.SOUND);
        w.playSound(null, b.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), getSoundSource(), 3, tone(k)); b.setGlowingTag(true); later(BEAT - 1, () -> b.setGlowingTag(false));
    }
    private static float tone(int k) { return (float) Math.pow(2, new int[]{0, 4, 7, 12, 16}[k] / 12. - .5); }
    private void forget() { for (Prop b : bells) b.discard(); bells.clear(); step = 0; next = tickCount + 180; }
    /** The wrong flower, or too late: the medicine goes round, and she feels better. */
    private void wrong(ServerLevel w, LivingEntity who) {
        forget(); heal((float) (getMaxHealth() * MENDS)); playSound(SoundEvents.NOTE_BLOCK_BASS.value(), 3, .5f); playSound(SoundEvents.WITCH_CELEBRATE, 2, .8f); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 2, getZ(), 30, 1, 1, 1, 0);
        if (who != null && harm(w, who, 1, Element.EARTH)) sick(who, 80);
    }
    private void sick(LivingEntity e, int ticks) { if (e.isAlive()) e.addEffect(new MobEffectInstance(MobEffects.POISON, ticks, 0, false, true), this); }
    @Override protected void smashed(ServerLevel w, Prop prop, LivingEntity by) {
        if (!bells.contains(prop)) return;
        if (bells.get(step) != prop) { later(1, () -> wrong(w, by)); return; }
        w.playSound(null, prop.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), getSoundSource(), 3, tone(step)); SpellFx.spawn(w, prop.position(), SpellFx.PILLAR, TONES[step], .9f, 10, null, 4, Vfx.Theme.SOUND);
        if (++step < bells.size()) return;
        forget(); next = tickCount + 260; stun(112); playSound(SoundEvents.PLAYER_LEVELUP, 2, .7f); w.sendParticles(ParticleTypes.WITCH, getX(), getY() + 3, getZ(), 50, .8, .8, .8, .1);
    }
    @Override protected void always(ServerLevel w) {
        if (!bells.isEmpty() && tickCount > until) wrong(w, null);
        int n = bells.size(); gauge(getTarget() == null || stunned() ? null : now() == ROUNDS && n > 0 ? "Remember the order!" : n > 0 ? "Hit the flowers in the order they rang: " + step + " of " + n : "Her petals soak up hits. Wait for the flowers", now() != ROUNDS && n > 0 ? (until - tickCount) / (double) ANSWER : 1, n > 0 ? BossEvent.BossBarColor.PINK : BossEvent.BossBarColor.GREEN);
    }
    @Override protected void restart(ServerLevel w) { forget(); }
    @Override protected void begun(ServerLevel w, LivingEntity by) { next = tickCount + 90; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100);
        if (bells.isEmpty() && tickCount > next && dist < 14) return ROUNDS;
        if (up > 3 || dist > 6) return dist < 18 ? VINES : null;
        if (dist > 4) return roll < 50 ? VINES : roll < 80 ? JAB : null;
        return roll < 40 ? JAB : roll < 65 ? DOUBLE : roll < 85 ? POLLEN : VINES;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == JAB) {
            if (k < 7 && t != null) face(t.position(), 16);
            if (k == 7) { heading = look(); line(w, position(), heading, 5.6, 6); }
            if (k == 12) { playSound(SoundEvents.BEE_STING, 2, .7f); for (LivingEntity e : along(w, position(), heading, 5.6, .9)) if (hit(w, e, 1.2, .3)) sick(e, 50); }
        } else if (m == DOUBLE) {
            if (k < 9 && t != null) face(t.position(), 12);
            if (k == 2) mark(w, ahead(1.8), 3.2, 14);
            if (k == 16) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .8f); sweep(w, 4.8, 80, 1.3, .8); }
        } else if (m == VINES) {
            if (t != null) face(t.position(), 8);
            if (t != null && (k == 10 || k == 18 || k == 26)) { Vec3 at = new Vec3(t.getX(), floor(w, t.position()), t.getZ()); mark(w, at, 1.9, 13); playSound(SoundEvents.ROOTED_DIRT_BREAK, 2, .6f); later(13, () -> { strike(w, at, 1.9, 1, .2); dust(w, at, 50, .8); SpellFx.spawn(w, at, SpellFx.PILLAR, 0x50a040, .8f, 8, null, 2.4f, Vfx.Theme.NATURE); w.playSound(null, net.minecraft.core.BlockPos.containing(at), SoundEvents.AZALEA_LEAVES_BREAK, getSoundSource(), 2, .6f); }); }
        } else if (m == POLLEN) {
            if (k == 2) { mark(w, position(), 4.8, 16); playSound(SoundEvents.PLAYER_BREATH, 3, .5f); }
            if (k == 18) { w.sendParticles(ParticleTypes.WITCH, getX(), getY() + 1, getZ(), 120, 2.4, .8, 2.4, .05); playSound(SoundEvents.PUFFER_FISH_BLOW_OUT, 3, .6f); for (LivingEntity e : foes(w, 6)) if (e.position().subtract(position()).horizontalDistance() < 4.8 && Math.abs(e.getY() - getY()) < 3.5 && harm(w, e, .9, Element.EARTH)) sick(e, 60); }
        } else if (m == ROUNDS) {
            if (k == 2) { playSound(SoundEvents.BELL_BLOCK, 3, .9f); ask(w); if (bells.isEmpty()) { begin(VINES); return; } }
            if (k > 14 + bells.size() * BEAT) begin(NONE);
        }
    }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() { return SoundEvents.WITCH_AMBIENT; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.WITCH_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.WITCH_DEATH; }
    @Override public float getVoicePitch() { return .7f; }
}
