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
 * Crocodial, a crocodile who swallowed a grandfather clock. What no other beast does: he turns back time. Blows push the
 * hand on his clock; the one that lands at twelve jams it, the one that lands at eleven wakes the alarm. PROVISIONAL BALANCE.
 */
final class Crocodial extends Elder {
    private static final Move CHOMP = new Move("chomp", 26), TAIL = new Move("tail", 30), ROLL = new Move("roll", 34), COGS = new Move("cogs", 32), REWIND = new Move("rewind", 40);
    private static final List<Move> MOVES = List.of(CHOMP, TAIL, ROLL, COGS, REWIND);
    /** How long an hour lasts, how long eleven and twelve last, and how much of his health he can get back at most. */
    static final int HOUR = 40, WAIT = 34, NOON = 30; static final float BACK = .1f;
    private static final String[] HOURS = {"TWELVE! Strike now!", "One o'clock", "Two o'clock", "Three o'clock", "Four o'clock", "Five o'clock", "Six o'clock", "Seven o'clock", "Eight o'clock", "Nine o'clock", "Ten o'clock", "ELEVEN. Hands off!"};
    private int beat, since; private float then = 1; private Vec3 was, heading = Vec3.ZERO; private final Set<UUID> run = new HashSet<>();

    Crocodial(EntityType<? extends Boss> type, Level level) { super(type, level); hour(1); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .2; }
    @Override protected double near() { return 4; }
    @Override protected String fury() { return "Everything happens twice"; }
    /** Where the hand stands: 0 is twelve. Clients turn it. */
    int hour() { return state() >> 1; }
    void hour(int h) { state((state() & 1) | h << 1); beat = 0; }
    @Override public void animateHead(eternia.model.Animator.Layer head, float ticks) { head.play("hour_" + Math.min(11, hour()), ticks); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++; if (dist < 5.4) return since % 3 == 0 ? TAIL : CHOMP; return dist < 20 ? since % 2 == 0 ? ROLL : COGS : null;
    }
    /** In the second half his blows fall a second time, where they fell. */
    private void again(ServerLevel w, Vec3 at, double r) { if (!furious()) return; mark(w, at, r, 17); later(17, () -> { strike(w, at, r, .8, .5); w.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + .8, at.z, 70, r * .4, .6, r * .4, .05); w.playSound(null, BlockPos.containing(at), SoundEvents.EVOKER_FANGS_ATTACK, getSoundSource(), 1.4f, .5f); }); }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != ROLL) halt();
        if (m == CHOMP) { if (k < 9 && t != null) face(t.position(), 11); if (k == 12) { sweep(w, 5.6, 42, 1.25, .6); playSound(SoundEvents.EVOKER_FANGS_ATTACK, 2, .6f); again(w, ahead(3.6), 2.4); } }
        else if (m == TAIL) { if (k == 2) mark(w, position(), 5.6, 13); if (k == 15) { for (LivingEntity e : foes(w, 7)) if (e.distanceTo(this) < 5.8) hit(w, e, 1.05, 1.5); dust(w, position(), 60, 3); playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .5f); again(w, position(), 5); } }
        else if (m == ROLL) {
            if (k < 9) { halt(); if (t != null) face(t.position(), 20); return; } if (k == 9) { halt(); run.clear(); heading = look(); line(w, position(), heading, 13, 3); playSound(SoundEvents.RAVAGER_ROAR, 1.4f, 1.2f); }
            if (k >= 12 && k < 28) { if (cliff(w, position().add(heading.scale(3)))) { halt(); return; } rush(heading, .72); ram(w, run, 1.5, 1); dust(w, position(), 14, 1.6); if (k % 4 == 0) playSound(SoundEvents.GENERIC_SPLASH, 1.4f, .6f); if (k == 20) again(w, position(), 2.6); } else halt();
        } else if (m == COGS) {
            if (k < 10 && t != null) face(t.position(), 11); if (k == 11) { playSound(SoundEvents.DISPENSER_LAUNCH, 2, .6f); for (LivingEntity e : foes(w, 24)) for (int i = 0; i < 3; i++) { Vec3 q = e.position().add(i == 0 ? Vec3.ZERO : scatter(4)); q = new Vec3(q.x, floor(w, q), q.z); lob(w, q, 1.9, 18 + i * 5, 1.1, ParticleTypes.WAX_ON, at -> w.playSound(null, BlockPos.containing(at), SoundEvents.ANVIL_LAND, getSoundSource(), .8f, 1.7f)); } }
        } else if (m == REWIND) {
            if (k == 1) { playSound(SoundEvents.BELL_RESONATE, 3, .6f); mark(w, position(), 6, 30); } if (k % 5 == 0) playSound(SoundEvents.NOTE_BLOCK_HAT.value(), 2, 1.8f - k * .02f);
            if (k < 30) for (int i = 0; i < 6; i++) { double a = -k * .5 - i * 1.047; w.sendParticles(ParticleTypes.REVERSE_PORTAL, getX() + Math.cos(a) * (6 - k * .15), getY() + .4 + k * .1, getZ() + Math.sin(a) * (6 - k * .15), 2, .1, .1, .1, 0); }
            if (k == 31) {
                float more = Math.min(BACK, then - share()); if (more > 0) heal(getMaxHealth() * more); strike(w, position(), 6, 1.6, 1.2); shake(w, 2, 0x68ecf0); playSound(SoundEvents.BELL_BLOCK, 4, .5f); SpellFx.spawn(w, position().add(0, 2, 0), SpellFx.FLASH, 0x68ecf0, 5, 12, null, 0, Vfx.Theme.LIGHT);
                if (was != null && was.distanceTo(position()) < 24 && was.distanceTo(position()) > 3) { w.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1, getZ(), 90, 1.4, 1, 1.4, .1); teleportTo(was.x, was.y, was.z); } struckTwelve();
            }
        }
    }
    /** A new round of the clock: this is what the next rewind goes back to. */
    private void struckTwelve() { hour(1); then = share(); was = position(); }
    /** A blow reaches the clock. */
    void push() {
        int h = hour(); if (now() == REWIND || stunned()) return;
        if (h == 0) { playSound(SoundEvents.ANVIL_LAND, 2, .6f); playSound(SoundEvents.BELL_BLOCK, 3, 1.4f); later(1, () -> { stun(furious() ? 110 : 140); struckTwelve(); }); hour(1); }
        else if (h == 11) { playSound(SoundEvents.BELL_BLOCK, 3, 2); later(1, () -> begin(REWIND)); hour(0); beat = -60; for (ServerPlayer p : fighters((ServerLevel) level())) SeaGear.say(p, "You woke the **alarm**. At **eleven**, wait."); }
        else { hour(h + 1); playSound(SoundEvents.NOTE_BLOCK_HAT.value(), 2, .8f + h * .08f); if (h + 1 == 11) playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 3, .7f); }
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { if (stunned()) return amount; if (source.getEntity() instanceof LivingEntity && damageCooldownTime <= 10) push(); return amount * .6f; }
    @Override protected void always(ServerLevel w) {
        super.always(w); if (getTarget() == null || stunned()) { gauge(null, 0, BossEvent.BossBarColor.YELLOW); return; } if (was == null) was = position(); int h = hour();
        if (now() != REWIND && ++beat >= (h == 0 ? NOON : h == 11 ? WAIT : furious() ? HOUR * 2 / 3 : HOUR)) { if (h == 0) { begin(REWIND); beat = -60; } else { hour((h + 1) % 12); playSound(h == 11 ? SoundEvents.BELL_BLOCK : SoundEvents.NOTE_BLOCK_HAT.value(), h == 11 ? 3 : 1.4f, 1); } }
        h = hour(); gauge(now() == REWIND ? "He turns back time" : HOURS[h], h == 0 ? 1 : h / 12.0, h == 0 ? BossEvent.BossBarColor.GREEN : h == 11 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW);
    }
    @Override protected void restart(ServerLevel w) { super.restart(w); hour(1); then = 1; was = null; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.NOTE_BLOCK_HAT.value(); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.RAVAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }
    @Override public float getVoicePitch() { return .6f; }
}
