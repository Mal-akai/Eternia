package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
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

/** The marble judge from some city's square. What no other beast does: he takes your blows down in a file, and they only count if somebody stamps it in time. */
public final class StatueOfLimitations extends Boss {
    private static final Move GAVEL = new Move("gavel", 32), SCALES = new Move("scales", 46), LEAP = new Move("leap", 40), TRIAL = new Move("trial", 250);
    private static final List<Move> MOVES = List.of(GAVEL, SCALES, LEAP, TRIAL);
    /** Ticks: until the seal lies there, until time is up, and before the next case. Blows a case needs, blocks to the seal, how much of a blow goes through at once, how many times the file pays, and the most it pays as a share of his health. */
    static final int UP = 20, LIMIT = 224, NEXT = 360, NEEDS = 5; static final double AWAY = 9; static final float THROUGH = .25f, PAYS = 1.5f, MOST = .15f;
    private static final int GOLD = 0xffd76a;

    private int clock, blows; private float file; private Prop seal; private Vec3 from = Vec3.ZERO, land = Vec3.ZERO; private double turn;

    public StatueOfLimitations(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double near() { return 3.6; }
    @Override protected double pace() { return .2; }
    /** For the launch test. */
    Prop seal() { return seal; }
    float file() { return file; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (tickCount > clock && dist < 15) return TRIAL;
        if (dist > near() + 1.5 || up > 2.5) return dist < 16 ? random.nextInt(3) == 0 ? SCALES : LEAP : null;
        return switch (random.nextInt(5)) { case 0 -> SCALES; case 1 -> LEAP; default -> GAVEL; };
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m == LEAP) { leap(w, k, t); return; }
        halt();
        if (m == GAVEL) { if (t != null && k < 11) face(t.position(), 12); if (k == 4) mark(w, ahead(3.4), 3, 12); if (k == 16) { knock(w, ahead(3.4)); strike(w, ahead(3.4), 3, 1.6, .9); } }
        else if (m == SCALES) {
            // First one side of the scales comes down, then the other.
            if (t != null && k < 8) face(t.position(), 14); int s = k < 24 ? k : k - 16; double side = k < 24 ? -62 : 62; Vec3 d = Vec3.directionFromRotation(0, (float) (getYRot() + side));
            if (k == 6 || k == 22) for (double a = -50; a <= 50; a += 25) line(w, position().add(0, .1, 0), Vec3.directionFromRotation(0, (float) (getYRot() + side + a)), 6.5, 12);
            if (k == 20 || k == 36) { playSound(SoundEvents.ANVIL_LAND, 2, .6f); for (LivingEntity e : foes(w, 6.5)) { Vec3 q = e.position().subtract(position()).multiply(1, 0, 1); if (q.length() < 6.8 && q.normalize().dot(d) > .5) hit(w, e, 1.3, .8); } dust(w, position().add(d.scale(3.5)), 26, 2); }
        } else trial(w, k, t);
    }
    private void knock(ServerLevel w, Vec3 at) { playSound(SoundEvents.ANVIL_LAND, 2, .8f); dust(w, at, 24, 1.5); shake(w, 2, 0xf4f0e8); }
    private void leap(ServerLevel w, int k, LivingEntity t) {
        if (k < 10) { halt(); if (t != null) face(t.position(), 14); return; }
        if (k == 10) { from = position(); land = landing(w, from, t == null ? ahead(5) : t.position(), 13); mark(w, land, 3.4, 16); playSound(SoundEvents.STONE_BREAK, 3, .5f); }
        if (k <= 26) { leap(from, land, (k - 10) / 16.0, 5); return; }
        halt(); if (k == 27) { knock(w, position()); strike(w, position(), 3.4, 1.4, 1); ring(position(), .46, 9, .8, ParticleTypes.CLOUD); }
    }
    private void trial(ServerLevel w, int k, LivingEntity t) {
        if (k == 1) { gone(); playSound(SoundEvents.BELL_BLOCK, 3, .7f); turn = t == null ? 0 : Math.atan2(getZ() - t.getZ(), getX() - t.getX()); from = landing(w, position(), position().add(Math.cos(turn) * AWAY, 0, Math.sin(turn) * AWAY), AWAY); mark(w, from, 1.2, UP); }
        if (k == UP) { seal = prop(w, HighBosses.SEAL, from); dust(w, from, 16, .8); playSound(SoundEvents.ANVIL_PLACE, 2, 1.4f); } if (k < UP) return;
        if (seal == null || seal.isRemoved()) { begin(NONE); return; }
        gauge(blows < NEEDS ? "Hit him " + (NEEDS - blows) + " more times" : "Stamp the file! Hit the golden seal", 1 - (k - UP) / (double) (LIMIT - UP), blows < NEEDS ? BossEvent.BossBarColor.WHITE : BossEvent.BossBarColor.YELLOW);
        if (k % 10 == 0) SpellFx.spawn(w, seal.position().add(0, .1, 0), SpellFx.RING, GOLD, 1.5f, 10, null, 0, Vfx.Theme.LIGHT);
        // He stands on his plinth and lets his gavel speak: a ring to jump, then a bolt of marble for whoever is far.
        int s = (k - UP) % 52; if (k > LIMIT - 20) s = -1; if (s == 30) { knock(w, ahead(2)); ring(position(), .44, 13, .8, ParticleTypes.CLOUD); }
        if (s == 50) for (LivingEntity e : foes(w, 20)) { Vec3 q = new Vec3(e.getX(), floor(w, e.position()), e.getZ()); lob(w, q, 2, 24, 1, ParticleTypes.WHITE_ASH, x -> dust(w, x, 14, 1)); }
        if (k == LIMIT - 24) { mark(w, position(), 8, 24); playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3, .8f); }
        if (k == LIMIT) { gone(); knock(w, position()); playSound(SoundEvents.VILLAGER_NO, 3, .5f); strike(w, position(), 8, 1.7, 1.2); heal(getMaxHealth() * .03f); begin(NONE); clock = tickCount + NEXT; }
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (now() != TRIAL || seal == null) return amount; if (damageCooldownTime > 10) return 0;
        file += Math.min(amount, getMaxHealth() * .04f); blows++; w.sendParticles(ParticleTypes.ENCHANTED_HIT, getX(), getY() + 3.4, getZ(), 10, .8, .8, .8, .1); playSound(SoundEvents.BOOK_PAGE_TURN, 3, 1); return amount * THROUGH;
    }
    /** Not before there is something to stamp. */
    @Override protected boolean touched(ServerLevel w, Prop p, LivingEntity by) { if (p != seal || blows >= NEEDS) return false; w.playSound(null, p.blockPosition(), SoundEvents.VILLAGER_NO, getSoundSource(), 1.5f, .6f); return true; }
    @Override protected void smashed(ServerLevel w, Prop p, LivingEntity by) {
        if (p != seal) return; seal = null; float due = Math.min(file * PAYS, getMaxHealth() * MOST); Vec3 d = position().add(0, 3, 0).subtract(p.position()); SpellFx.spawn(w, p.position().add(0, .6, 0), SpellFx.BEAM, GOLD, .6f, 14, d.normalize(), (float) d.length(), Vfx.Theme.LIGHT);
        playSound(SoundEvents.ANVIL_LAND, 4, .5f); playSound(SoundEvents.STONE_BREAK, 4, .5f); dust(w, position(), 60, 2); w.sendParticles(ParticleTypes.CRIT, getX(), getY() + 3, getZ(), 60, 1, 1.4, 1, .3);
        gone(); setHealth(Math.max(1, getHealth() - due)); clock = tickCount + NEXT; stun(108);
    }
    private void gone() { if (seal != null) seal.discard(); seal = null; file = 0; blows = 0; }
    @Override protected void always(ServerLevel w) { if (seal != null && now() != TRIAL) gone(); }
    @Override protected void ended(ServerLevel w, Move m) { if (m == TRIAL) { clock = tickCount + NEXT; gone(); } }
    @Override protected void begun(ServerLevel w, LivingEntity by) { clock = tickCount + 140; }
    @Override protected void restart(ServerLevel w) { clock = 0; gone(); }
}
