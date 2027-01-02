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

/** A giant of candle wax from under a crypt. What no other beast does: four candles stand round the field, you light them, he blows them out, and your own back is the only windbreak. */
public final class WaxLyrical extends Boss {
    private static final Move SLAM = new Move("slam", 32), DRIP = new Move("drip", 42), WICK = new Move("wick", 38), VIGIL = new Move("vigil", 330);
    private static final List<Move> MOVES = List.of(SLAM, DRIP, WICK, VIGIL);
    /** Blocks from the middle to each candle. Ticks: until they stand, to the first breath, from one to the next, how long he draws it, until the dark, and before the next vigil. */
    static final double WIDE = 6.5; static final int UP = 16, BREATH = 70, EVERY = 74, DRAWS = 28, DARK = 306, NEXT = 380;
    private static final int FLAME = 0xffb84a;

    private int clock, aim = -1; private final Prop[] candles = new Prop[4]; private final boolean[] lit = new boolean[4]; private Vec3 mid = Vec3.ZERO;

    public WaxLyrical(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double near() { return 3.6; }
    @Override protected double pace() { return .22; }
    /** For the launch test. */
    Prop candle(int i) { return candles[i]; }
    boolean lit(int i) { return lit[i]; }
    int burning() { int n = 0; for (boolean b : lit) if (b) n++; return n; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (tickCount > clock && dist < 15) return VIGIL;
        if (dist > near() + 1.5 || up > 2.5) return dist < 16 ? random.nextBoolean() ? DRIP : WICK : null;
        return switch (random.nextInt(5)) { case 0 -> DRIP; case 1 -> WICK; default -> SLAM; };
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == SLAM) { if (t != null && k < 11) face(t.position(), 12); if (k == 4) mark(w, ahead(3.3), 3.1, 12); if (k == 16) { playSound(SoundEvents.MACE_SMASH_GROUND, 2, .6f); strike(w, ahead(3.3), 3.1, 1.6, .9); dust(w, ahead(3.3), 24, 1.6); wax(w, ahead(3.3), 30); shake(w, 2, FLAME); } }
        else if (m == DRIP) {
            if (t != null && k < 30) face(t.position(), 9);
            if (k >= 8 && k <= 32 && k % 6 == 2) {
                var all = foes(w, 18); Vec3 at = all.isEmpty() ? ahead(5) : all.get(k / 6 % all.size()).position(); if (k % 12 == 2) at = at.add(scatter(3.6)); playSound(SoundEvents.HONEY_BLOCK_BREAK, 2, .6f);
                lob(w, new Vec3(at.x, floor(w, at), at.z), 2.1, 21, .9, ParticleTypes.DRIPPING_HONEY, q -> { w.playSound(null, net.minecraft.core.BlockPos.containing(q), SoundEvents.HONEY_BLOCK_PLACE, getSoundSource(), 1.5f, .7f); wax(w, q, 16); for (LivingEntity e : foes(w, 24)) if (e.position().distanceTo(q) < 2.1) e.igniteForSeconds(3); });
            }
        } else if (m == WICK) {
            // His own flame flares up in two rings. The second comes as you land from the first.
            if (k == 4) playSound(SoundEvents.BLAZE_AMBIENT, 2, .6f); if (k == 12 || k == 26) { playSound(SoundEvents.FIRECHARGE_USE, 2, .7f); ring(position(), .44, 12, .9, ParticleTypes.FLAME); }
        } else vigil(w, k);
    }
    private void wax(ServerLevel w, Vec3 at, int n) { w.sendParticles(ParticleTypes.FALLING_HONEY, at.x, at.y + 1, at.z, n, 1.1, .5, 1.1, 0); }
    private Vec3 stand(ServerLevel w, int i) { double a = Math.PI / 4 + Math.PI / 2 * i; Vec3 q = mid.add(Math.cos(a) * WIDE, 0, Math.sin(a) * WIDE); return new Vec3(q.x, floor(w, q), q.z); }
    private void put(ServerLevel w, int i, boolean on) {
        if (candles[i] != null) candles[i].discard(); Prop p = candles[i] = prop(w, on ? HighBosses.FLAME : HighBosses.WAX, stand(w, i)); lit[i] = on; if (p != null) p.glide(p.position(), 0);
    }
    private void vigil(ServerLevel w, int k) {
        if (k == 1) { gone(); mid = position(); playSound(SoundEvents.BELL_BLOCK, 3, .5f); for (int i = 0; i < 4; i++) mark(w, stand(w, i), 1, UP); }
        if (k == UP) for (int i = 0; i < 4; i++) { put(w, i, false); dust(w, stand(w, i), 14, .5); } if (k < UP) return;
        gauge("Hit the candles to light them: " + burning() + " of 4", 1 - k / (double) DARK, BossEvent.BossBarColor.YELLOW);
        for (int i = 0; i < 4; i++) if (lit[i] && k % 3 == 0) { Vec3 q = stand(w, i); w.sendParticles(ParticleTypes.FLAME, q.x, q.y + 2.5, q.z, 2, .08, .1, .08, .01); }
        for (LivingEntity e : foes(w, 24)) if (burning() < 2 && k % 20 == 0) e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 50, 0, false, false));
        int s = (k - BREATH) % EVERY;
        if (k >= BREATH && s == 0 && k < DARK - DRAWS) { aim = -1; for (int n = 0, i = random.nextInt(4); n < 4; n++, i = (i + 1) % 4) if (lit[i]) aim = i; if (aim < 0) aim = random.nextInt(4); playSound(SoundEvents.BREEZE_INHALE, 3, .6f); }
        if (aim >= 0) {
            Vec3 to = stand(w, aim), d = to.subtract(position()).multiply(1, 0, 1); face(to, 30); if (s == 4) line(w, position().add(0, .2, 0), d.normalize(), d.length(), DRAWS - 4);
            if (s == DRAWS) {
                playSound(SoundEvents.BREEZE_SHOOT, 3, .6f); var all = along(w, position(), d.normalize(), d.length() - .8, 1.1); boolean shielded = false;
                for (LivingEntity e : all) { shielded = true; harm(w, e, .8, Element.NONE); }
                for (double x = 1; x < d.length(); x += .8) { Vec3 q = position().add(d.normalize().scale(x)); w.sendParticles(ParticleTypes.CLOUD, q.x, q.y + 1.6, q.z, 3, .2, .3, .2, .02); }
                if (lit[aim] && !shielded) { put(w, aim, false); Vec3 q = to; w.sendParticles(ParticleTypes.LARGE_SMOKE, q.x, q.y + 2.4, q.z, 12, .1, .2, .1, .02); w.playSound(null, blockPosition(), SoundEvents.CANDLE_EXTINGUISH, getSoundSource(), 3, .7f); } else if (shielded) w.playSound(null, blockPosition(), SoundEvents.SHIELD_BLOCK.value(), getSoundSource(), 2, 1); aim = -1;
            }
        }
        if (k == DARK - 24) { mark(w, position(), 9, 24); playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3, .6f); }
        if (k == DARK) { gone(); playSound(SoundEvents.CANDLE_EXTINGUISH, 4, .4f); playSound(SoundEvents.GENERIC_EXPLODE.value(), 2, .5f); w.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 120, 4, 1, 4, .03); strike(w, position(), 9, 1.7, 1.1); heal(getMaxHealth() * .03f); begin(NONE); clock = tickCount + NEXT; }
    }
    @Override protected void smashed(ServerLevel w, Prop p, LivingEntity by) {
        for (int i = 0; i < 4; i++) if (candles[i] == p) {
            candles[i] = null; if (now() != VIGIL) return; put(w, i, true); Vec3 q = stand(w, i); w.sendParticles(ParticleTypes.LAVA, q.x, q.y + 2.4, q.z, 8, .2, .2, .2, 0); w.playSound(null, p.blockPosition(), SoundEvents.FLINTANDSTEEL_USE, getSoundSource(), 2, 1); w.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), getSoundSource(), 2, .8f + .25f * burning());
            if (burning() == 4) { for (int j = 0; j < 4; j++) SpellFx.spawn(w, stand(w, j).add(0, 2.4, 0), SpellFx.BEAM, FLAME, .3f, 14, position().add(0, 2.4, 0).subtract(stand(w, j).add(0, 2.4, 0)).normalize(), (float) WIDE, Vfx.Theme.FIRE); playSound(SoundEvents.HONEY_BLOCK_SLIDE, 4, .5f); wax(w, position().add(0, 2, 0), 90); clock = tickCount + NEXT; stun(124); gone(); }
            return;
        }
    }
    /** A lit candle can't be knocked out again by whoever lit it. */
    @Override protected boolean touched(ServerLevel w, Prop p, LivingEntity by) { for (int i = 0; i < 4; i++) if (candles[i] == p && lit[i]) return true; return false; }
    private void gone() { aim = -1; for (int i = 0; i < 4; i++) { if (candles[i] != null) candles[i].discard(); candles[i] = null; lit[i] = false; } }
    @Override protected void always(ServerLevel w) { if (now() != VIGIL && candles[0] != null) gone(); if (tickCount % 5 == 0 && !stunned()) w.sendParticles(ParticleTypes.FLAME, getX(), getY() + 5.3, getZ(), 2, .1, .15, .1, .01); }
    @Override protected void ended(ServerLevel w, Move m) { if (m == VIGIL) { clock = tickCount + NEXT; gone(); } }
    @Override protected void begun(ServerLevel w, LivingEntity by) { clock = tickCount + 140; }
    @Override protected void restart(ServerLevel w) { clock = 0; gone(); }
}
