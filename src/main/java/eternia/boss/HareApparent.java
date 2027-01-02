package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/** The prince of the moon. What no other beast does: he makes everybody as light as on the moon, and hangs it up where only a jump like that will reach it. */
public final class HareApparent extends Boss {
    private static final Move POUND = new Move("pound", 32), HOPS = new Move("hops", 64), CAKES = new Move("cakes", 40), MOON = new Move("moon", 220);
    private static final List<Move> MOVES = List.of(POUND, HOPS, CAKES, MOON);
    /** Ticks: until the moon hangs there, until it falls, and before the next one. Blocks: how high it hangs, how far from him it wanders, and how wide it lands. */
    static final int UP = 24, FALLS = 190, NEXT = 400; static final double HIGH = 4.6, AWAY = 4.5, WIDE = 7;
    private static final int PALE = 0xe8f0ff;

    private int clock; private double turn; private Prop moon; private Vec3 from = Vec3.ZERO, land = Vec3.ZERO;

    public HareApparent(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double near() { return 3.6; }
    @Override protected double pace() { return .27; }
    /** For the launch test. */
    Prop moon() { return moon; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (tickCount > clock && dist < 15) return MOON;
        if (dist > near() + 1.5 || up > 2.5) return dist < 16 ? random.nextInt(3) == 0 ? CAKES : HOPS : null;
        return switch (random.nextInt(5)) { case 0 -> CAKES; case 1 -> HOPS; default -> POUND; };
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m == HOPS) { hops(w, k, t); return; }
        halt();
        if (m == POUND) { if (t != null && k < 11) face(t.position(), 12); if (k == 4) mark(w, ahead(3.4), 3, 12); if (k == 16) pound(w, 1.6); }
        else if (m == CAKES) {
            if (t != null && k < 30) face(t.position(), 9);
            if (k >= 8 && k <= 29 && k % 7 == 1) {
                // Warm rice cake. It is delicious, and you can't walk in it.
                var all = foes(w, 18); Vec3 at = all.isEmpty() ? ahead(5) : all.get(k / 7 % all.size()).position(); if (k % 14 == 1) at = at.add(scatter(3.6)); Vec3 q = new Vec3(at.x, floor(w, at), at.z); playSound(SoundEvents.SLIME_BLOCK_BREAK, 2, 1.4f);
                lob(w, q, 2.2, 20, .9, ParticleTypes.ITEM_SNOWBALL, x -> { w.playSound(null, net.minecraft.core.BlockPos.containing(x), SoundEvents.SLIME_BLOCK_PLACE, getSoundSource(), 1.5f, .8f); for (LivingEntity e : foes(w, 24)) if (e.position().distanceTo(x) < 2.3) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 2, false, false), this); });
            }
        } else moon(w, k, t);
    }
    private void pound(ServerLevel w, double times) { Vec3 at = ahead(3.4); playSound(SoundEvents.MACE_SMASH_GROUND, 2, .8f); strike(w, at, 3, times, .9); shake(w, 2, PALE); dust(w, at, 30, 1.6); ring(at, .48, 11, .8, ParticleTypes.END_ROD); }
    /** Three hops, and he comes down where you were. */
    private void hops(ServerLevel w, int k, LivingEntity t) {
        int s = (k - 5) % 18; if (k < 5 || k > 58) { halt(); if (t != null) face(t.position(), 20); return; }
        if (s == 0) { from = position(); land = landing(w, from, t == null ? ahead(4) : t.position(), 11); mark(w, land, 2.7, 13); playSound(SoundEvents.RABBIT_JUMP, 3, .5f); if (t != null) face(t.position(), 90); }
        if (s <= 13) { leap(from, land, s / 13.0, 4.4); return; }
        halt(); if (s == 14) { playSound(SoundEvents.MACE_SMASH_GROUND, 1.5f, 1.2f); strike(w, position(), 2.7, 1.1, .6); dust(w, position(), 20, 1.5); }
    }
    private Vec3 hang(ServerLevel w, double high) { Vec3 q = position().add(Math.cos(turn) * AWAY, 0, Math.sin(turn) * AWAY); return new Vec3(q.x, floor(w, q) + high, q.z); }
    private void moon(ServerLevel w, int k, LivingEntity t) {
        if (k == 1) { gone(); turn = t == null ? 0 : Math.atan2(t.getZ() - getZ(), t.getX() - getX()) + .8; playSound(SoundEvents.BEACON_ACTIVATE, 3, .6f); }
        if (k == 6) { moon = prop(w, HighBosses.MOON, hang(w, 12)); if (moon != null) { moon.setNoGravity(true); moon.noPhysics = true; } }
        if (moon == null || moon.isRemoved()) { if (k > 6) begin(NONE); return; }
        turn += .011; double down = k < UP ? 1 - k / (double) UP : 0, fall = k > FALLS ? (k - FALLS) / 12.0 : 0;
        if (k <= FALLS) moon.glide(hang(w, HIGH + 9 * down * down + .25 * Math.sin(k * .1)), 0);
        for (LivingEntity e : foes(w, 24)) { e.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 12, 3, false, false)); e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 12, 0, false, false)); if (k % 5 == 0) w.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + .1, e.getZ(), 1, .3, 0, .3, .01); }
        gauge("Jump and hit the moon!", 1 - k / (double) FALLS, BossEvent.BossBarColor.WHITE); Vec3 under = new Vec3(moon.getX(), floor(w, position()), moon.getZ());
        if (k % 8 == 0 && k < FALLS - 20) SpellFx.spawn(w, under.add(0, .1, 0), SpellFx.RING, PALE, 1.5f, 8, null, 0, Vfx.Theme.LIGHT);
        // He keeps pounding. A jump on the moon is a long one, so it clears the ring, if you go at the right time.
        if (k > UP && k < FALLS - 20 && k % 44 == 0) { playSound(SoundEvents.MACE_SMASH_GROUND, 2, .8f); dust(w, ahead(3), 20, 1.4); ring(position(), .42, 13, .8, ParticleTypes.END_ROD); }
        if (k == FALLS - 24) { mark(w, under, WIDE, 36); playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3, .6f); land = moon.position(); }
        if (k >= FALLS - 24) turn -= .011; if (k > FALLS) moon.glide(new Vec3(land.x, land.y - HIGH * Math.min(1, fall * fall), land.z), 0);
        if (k == FALLS + 12) { Vec3 at = moon.position(); gone(); crash(w, at); strike(w, at, WIDE, 1.7, 1.2); heal(getMaxHealth() * .03f); begin(NONE); clock = tickCount + NEXT; }
    }
    private void crash(ServerLevel w, Vec3 at) { playSound(SoundEvents.GENERIC_EXPLODE.value(), 3, .6f); w.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 1, at.z, 6, 2, .6, 2, 0); w.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1, at.z, 50, 1.6, .8, 1.6, .15); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.RING, PALE, (float) WIDE, 12, null, 0, Vfx.Theme.LIGHT); shake(w, 3, PALE); }
    private void gone() { if (moon != null) moon.discard(); moon = null; }
    @Override protected void smashed(ServerLevel w, Prop p, LivingEntity by) {
        if (p != moon) return; Vec3 at = p.position(), d = position().add(0, 3, 0).subtract(at); moon = null; crash(w, position().add(0, 2.5, 0)); SpellFx.spawn(w, at, SpellFx.BEAM, PALE, .6f, 12, d.normalize(), (float) d.length(), Vfx.Theme.LIGHT); clock = tickCount + NEXT; stun(116);
    }
    @Override protected void always(ServerLevel w) { if (moon != null && now() != MOON) gone(); }
    @Override protected void ended(ServerLevel w, Move m) { if (m == MOON) { clock = tickCount + NEXT; gone(); } }
    @Override protected void begun(ServerLevel w, LivingEntity by) { clock = tickCount + 140; }
    @Override protected void restart(ServerLevel w) { clock = 0; gone(); }
}
