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
 * Proteus, the old man of the sea, and the last boss of water and ice. What no other beast does: he is several beasts. A
 * shape can't be held, but the moment he changes back can: strike then, through three changes in a row. PROVISIONAL BALANCE.
 */
final class Proteus extends Elder {
    private static final Move FORK = new Move("fork", 30), WAVE = new Move("wave", 36), CRAB = new Move("crab", 56), SHARK = new Move("shark", 52), EEL = new Move("eel", 56);
    private static final List<Move> MOVES = List.of(FORK, WAVE, CRAB, SHARK, EEL);
    /** How long he takes to change back, and how many times in a row somebody has to hold on. */
    static final int SLIP = 20, HOLDS = 3; private int since, held, chain; private boolean caught; private Move last = EEL; private Vec3 heading = Vec3.ZERO; private final Set<UUID> run = new HashSet<>();

    Proteus(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .22; }
    @Override protected double near() { return 4.2; }
    @Override protected String fury() { return "One shape is not enough"; }
    /** What he looks like: 0 himself, 1 a crab, 2 a shark, 3 an eel. Clients show that one alone. */
    int form() { return state() >> 1; }
    private void form(ServerLevel w, int f) { if (form() == f) return; state((state() & 1) | f << 1); w.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 1.6, getZ(), 160, 1.4, 1.4, 1.4, .3); w.sendParticles(ParticleTypes.BUBBLE_POP, getX(), getY() + 1.6, getZ(), 60, 1.2, 1.4, 1.2, .05); playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2, f == 0 ? .6f : 1); }
    private static boolean shape(Move m) { return m == CRAB || m == SHARK || m == EEL; }
    /** Whether he is changing back right now. */
    boolean slipping() { return shape(now()) && ticksIn() > now().ticks() - slip(); }
    private int slip() { return furious() ? SLIP * 4 / 5 : SLIP; }
    int holds() { return held; }
    @Override public void animateHead(eternia.model.Animator.Layer head, float ticks) { head.play("form_" + Math.min(3, form()), ticks); }

    private Move next(double dist) { last = last == EEL ? dist < 9 ? CRAB : SHARK : last == CRAB ? SHARK : EEL; return last; }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++; if (dist > 22) return null; if (since % 2 == 1) { chain = 0; return next(dist); } return dist < 7 && since % 4 == 0 ? FORK : WAVE;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (k < 1) return; if (m != SHARK) halt();
        if (shape(m)) { if (k == 1) { caught = false; form(w, m == CRAB ? 1 : m == SHARK ? 2 : 3); } if (k == m.ticks() - slip()) form(w, 0); if (slipping()) { halt(); for (int i = 0; i < 4; i++) { double a = k * .7 + i * 1.57; w.sendParticles(ParticleTypes.GLOW, getX() + Math.cos(a) * 1.8, getY() + .4 + (k % 10) * .4, getZ() + Math.sin(a) * 1.8, 1, .05, .1, .05, 0); } return; } }
        if (m == FORK) { if (k < 10 && t != null) face(t.position(), 11); if (k == 10) line(w, position(), look(), 8, 4); if (k == 14) { Vec3 d = look(); for (LivingEntity e : along(w, position(), d, 8, 1)) hit(w, e, 1.5, 1); playSound(SoundEvents.TRIDENT_RIPTIDE_2.value(), 2, .6f); for (double u = 2; u < 8; u += .5) w.sendParticles(ParticleTypes.SPLASH, getX() + d.x * u, getY() + 1.4, getZ() + d.z * u, 6, .2, .2, .2, .1); } }
        else if (m == WAVE) { if (k == 2) playSound(SoundEvents.ELDER_GUARDIAN_AMBIENT, 2, .5f); if (k == 19 || k == 29 && furious()) { ring(position(), .55, 17, 1.1, ParticleTypes.SPLASH); if (k == 19) strike(w, position(), 3.4, 1.2, 1.2); shake(w, 2, 0x60c4dc); playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 3, .5f); } }
        else if (m == CRAB) {
            if (k < 12 && t != null) face(t.position(), 11); if (k > 22 && k < 28 && t != null) face(t.position(), 11);
            for (int i = 0; i < 2; i++) { int at = 21 + i * 14, s = i == 0 ? 1 : -1; if (k == at - 9) { Vec3 q = claw(s); mark(w, q, 2.2, 9); heading = q; } if (k == at) { for (LivingEntity e : foes(w, 9)) if (e.position().distanceTo(heading) < 2.3 + e.getBbWidth() * .5) crush(w, e, 1.4, .6); dust(w, heading, 50, 1.2); playSound(SoundEvents.ANVIL_LAND, 1.6f, .5f); } }
        } else if (m == SHARK) {
            if (k < 14) { halt(); if (t != null) face(t.position(), 20); return; } if (k == 14) { halt(); run.clear(); heading = look(); line(w, position(), heading, 16, 8); playSound(SoundEvents.RAVAGER_ROAR, 2, .9f); }
            if (k >= 22 && k < 32) { if (cliff(w, position().add(heading.scale(3)))) { halt(); return; } rush(heading, 1.15); ram(w, run, 1.5, .9); w.sendParticles(ParticleTypes.SPLASH, getX(), getY() + .6, getZ(), 24, 1, .4, 1, .2); if (k == 22) playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2, .9f); } else halt();
        } else if (m == EEL) {
            if (k < 16 && t != null) face(t.position(), 11); if (k >= 10 && k < 28 && k % 6 == 4) for (LivingEntity e : foes(w, 24)) { Vec3 q = e.position(); mark(w, q, 1.9, 12); later(12, () -> { Vec3 a = position().add(0, 3.6, 0), b = q.add(0, .6, 0); SpellFx.spawn(w, a, SpellFx.ARC, 0xffe860, .6f, 9, b.subtract(a).normalize(), (float) a.distanceTo(b), Vfx.Theme.LIGHTNING); for (LivingEntity f : foes(w, 30)) if (f.position().distanceTo(q) < 2) harm(w, f, .8, Element.LIGHTNING); w.sendParticles(ParticleTypes.ELECTRIC_SPARK, q.x, q.y + .4, q.z, 40, .7, .3, .7, .3); w.playSound(null, BlockPos.containing(q), SoundEvents.TRIDENT_THUNDER.value(), getSoundSource(), .5f, 1.8f); }); }
        }
    }
    private Vec3 claw(int side) { Vec3 d = look(), s = new Vec3(d.z, 0, -d.x); return position().add(d.scale(3.4)).add(s.scale(side * .9)); }
    /** Somebody struck him while he was changing. */
    void grab(ServerLevel w) {
        if (caught) return; caught = true; held++; playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 3, .7f + held * .3f); SpellFx.spawn(w, position().add(0, 2.4, 0), SpellFx.FLASH, 0x90fff8, 3, 8, null, 0, Vfx.Theme.SOUND);
        if (held >= HOLDS) { held = 0; later(1, () -> { form(w, 0); stun(furious() ? 140 : 170); playSound(SoundEvents.ELDER_GUARDIAN_HURT_LAND, 3, .5f); }); }
    }
    @Override protected void ended(ServerLevel w, Move m) {
        if (!shape(m)) return; form(w, 0); if (!caught && held > 0) { held = 0; for (ServerPlayer p : fighters(w)) SeaGear.say(p, "He **slipped away**. Start again: strike him **as he changes back**."); }
        LivingEntity t = getTarget(); if (furious() && chain++ < 1 && t != null) begin(next(distanceTo(t)));
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (stunned() || damageCooldownTime > 10 && slipping()) return amount; if (slipping()) { if (source.getEntity() instanceof LivingEntity) grab(w); return amount; } return amount * (form() == 0 ? .3f : .6f);
    }
    @Override protected void always(ServerLevel w) {
        super.always(w); if (!shape(now()) && form() != 0) form(w, 0);
        gauge(stunned() || getTarget() == null ? null : slipping() && !caught ? "NOW! Hold on to him!" : "You held on: " + held + " of " + HOLDS, slipping() && !caught ? 1 : held / (double) HOLDS, slipping() && !caught ? BossEvent.BossBarColor.GREEN : BossEvent.BossBarColor.BLUE);
    }
    @Override protected void restart(ServerLevel w) { super.restart(w); held = 0; chain = 0; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ELDER_GUARDIAN_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.ELDER_GUARDIAN_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ELDER_GUARDIAN_DEATH; }
    @Override public float getVoicePitch() { return .5f; }
}
