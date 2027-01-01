package eternia.boss;

import eternia.power.Element;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The Fungus Symphony. What no other boss does: he keeps the beat, once a second, and blows on the beat hit harder. Tests your timing. */
public final class Morel extends Boss {
    private static final Move LUNGE = new Move("lunge", 32), CUE = new Move("cue", 72), DRUMROLL = new Move("drumroll", 64), ENCORE = new Move("encore", 36);
    private static final List<Move> MOVES = List.of(LUNGE, CUE, DRUMROLL, ENCORE);
    /** Ticks between beats, ticks before and after one that still count, what a blow does on and off it, and blows in a row that make him lose count. */
    static final int BEAT = 20, EARLY = 3, LATE = 6, BRAVO = 5; static final float ON = 1.5f, OFF = .6f;
    private int streak;

    public Morel(EntityType<? extends Morel> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    private int phase() { return Math.floorMod(tickCount, BEAT); }
    boolean onBeat() { return phase() <= LATE || phase() >= BEAT - EARLY; }

    @Override protected void always(ServerLevel w) {
        boolean on = getTarget() != null && !stunned();
        if (on && phase() == 0) { playSound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 3, .8f); playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 1.4f, 1); w.sendParticles(ParticleTypes.NOTE, getX(), getY() + getBbHeight() + .4, getZ(), 3, .6, .2, .6, 1); }
        gauge(on ? onBeat() ? "NOW!" : "Hit on the beat" + (streak > 0 ? ": " + streak + " of " + BRAVO : "") : null, phase() / (double) BEAT, onBeat() ? BossEvent.BossBarColor.GREEN : BossEvent.BossBarColor.BLUE);
    }
    /** He starts everything on a beat. */
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (phase() > 4) return null;
        int roll = random.nextInt(100);
        if (up > 3 || dist > 9) return CUE;
        if (dist < 4) return roll < 50 ? LUNGE : roll < 70 ? ENCORE : roll < 86 ? DRUMROLL : CUE;
        return roll < 35 ? CUE : roll < 55 ? DRUMROLL : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == LUNGE) { if (t != null && (k < 8 || k > 12 && k < 18)) face(t.position(), 16); if (k == 4) line(w, position(), look(), 5, 6); if (k == 10 || k == 20) { playSound(SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 2, k == 10 ? .8f : 1.2f); rush(look(), .6); sweep(w, 5, 26, .85, .3); } }
        else if (m == CUE) {
            if (t != null) face(t.position(), 8);
            if (k == 5 || k == 25 || k == 45) { playSound(SoundEvents.NOTE_BLOCK_CHIME.value(), 3, .6f + k * .012f); for (LivingEntity e : foes(w, 26)) for (int i = 0; i < 3; i++) lob(w, new Vec3(e.getX(), floor(w, e.position()), e.getZ()).add(i == 0 ? Vec3.ZERO : scatter(4)), 1.8, 20, .75, ParticleTypes.NOTE, null); }
        }
        else if (m == DRUMROLL) { if (k == 14 || k == 34 || k == 54) { playSound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 4, .5f); shake(w, 1, 0x58e090); ring(position(), .45, 11, .75, ParticleTypes.WARPED_SPORE); } }
        else if (m == ENCORE) {
            if (k == 2) mark(w, position(), 5, 18);
            if (k == 20) { playSound(SoundEvents.PUFFER_FISH_BLOW_OUT, 3, .5f); w.sendParticles(ParticleTypes.SNEEZE, getX(), getY() + 2, getZ(), 120, 2.6, 1, 2.6, .05); w.sendParticles(ParticleTypes.WARPED_SPORE, getX(), getY() + 2, getZ(), 120, 2.6, 1.4, 2.6, .1); for (LivingEntity e : foes(w, 6)) if (e.position().subtract(position()).horizontalDistance() < 5 + e.getBbWidth() * .5) harm(w, e, 1, Element.EARTH); }
        }
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (stunned() || !source.is(DamageTypes.PLAYER_ATTACK) || !(source.getEntity() instanceof ServerPlayer p)) return amount;
        return beat(p) ? amount * ON : amount * OFF;
    }
    /** A player struck him just now. */
    boolean beat(ServerPlayer p) {
        if (!onBeat()) { streak = 0; playSound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 1.4f, .5f); return false; }
        playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 2, 1 + .2f * ++streak);
        if (streak >= BRAVO) { streak = 0; playSound(SoundEvents.PLAYER_LEVELUP, 2, .8f); for (ServerPlayer q : fighters((ServerLevel) level())) q.sendOverlayMessage(Component.literal("Bravo! He lost count.").withStyle(net.minecraft.ChatFormatting.GREEN)); stun(70); }
        return true;
    }
    @Override protected void restart(ServerLevel w) { streak = 0; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.FUNGUS_HIT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.VILLAGER_DEATH; }
    @Override public float getVoicePitch() { return .8f; }
}
