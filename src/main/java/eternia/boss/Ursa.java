package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/**
 * A constellation who was asleep. What no other beast does: she lets stars fall, and the circle on the ground is where somebody
 * has to be, not where nobody may be.
 */
public final class Ursa extends Boss {
    private static final Move CLAW = new Move("claw", 26), FLOP = new Move("flop", 42), YAWN = new Move("yawn", 44), WISH = new Move("wish", 160);
    private static final List<Move> MOVES = List.of(CLAW, FLOP, YAWN, WISH);
    /** How many stars, how many of them must be caught; ticks to the first, from one to the next, and that one takes to fall. Blocks: how near is near enough. */
    static final int STARS = 5, NEED = 4, FIRST = 24, EVERY = 22, FALL = 32, NEXT = 360; static final double CATCH = 1.9;
    private static final int GOLD = 0xffe070;

    private int clock, caught, fallen;
    private final Vec3[] stars = new Vec3[STARS]; private Vec3 from = Vec3.ZERO, land = Vec3.ZERO;

    public Ursa(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double near() { return 3.8; }
    @Override protected double pace() { return .22; }
    /** For the launch test: the star that lands next, and how many were caught. */
    Vec3 next() { return fallen < STARS ? stars[fallen] : null; }
    int caught() { return caught; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (tickCount > clock && dist < 18) return WISH;
        if (dist > near() + 1.5 || up > 2.5) return dist < 13 ? random.nextInt(3) == 0 ? YAWN : FLOP : null;
        return switch (random.nextInt(5)) { case 0 -> YAWN; case 1, 2 -> FLOP; default -> CLAW; };
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m == FLOP) { flop(w, k, t); return; }
        halt();
        if (m == CLAW) { if (t != null && k < 11) face(t.position(), 10); if (k == 5) mark(w, ahead(2.8), 3, 8); if (k == 13) { playSound(SoundEvents.POLAR_BEAR_WARNING, 2, .6f); sweep(w, 5.2, 70, 1.5, .9); for (int i = -6; i <= 6; i++) { Vec3 q = position().add(look().yRot((float) Math.toRadians(i * 10)).scale(4)); w.sendParticles(ParticleTypes.END_ROD, q.x, q.y + 1.2, q.z, 2, .1, .5, .1, .01); } } }
        else if (m == YAWN) {
            // Whoever stands before her gets sleepy, and then it gets loud.
            if (t != null && k < 12) face(t.position(), 9); if (k == 10) for (int i = -1; i <= 1; i++) line(w, position().add(0, 1, 0), look().yRot((float) Math.toRadians(i * 20)), 9, 8);
            if (k == 1) playSound(SoundEvents.POLAR_BEAR_AMBIENT, 3, .5f);
            if (k >= 18 && k <= 34 && k % 8 == 2) { playSound(SoundEvents.POLAR_BEAR_WARNING, 2, .4f); for (LivingEntity e : foes(w, 10)) { Vec3 d = e.position().subtract(position()).multiply(1, 0, 1); if (d.length() < 9.5 && d.normalize().dot(look()) > .8 && harm(w, e, .6, Element.DARKNESS)) e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS, 30, 1, false, false), this); } }
            if (k >= 16 && k <= 34) for (int i = 0; i < 6; i++) { Vec3 d = look().yRot((float) Math.toRadians(random.nextInt(60) - 30)); w.sendParticles(ParticleTypes.WITCH, getX() + d.x * 2, getY() + 2.4, getZ() + d.z * 2, 0, d.x, -.1, d.z, .8); }
        } else wish(w, k);
    }
    private void flop(ServerLevel w, int k, LivingEntity t) {
        if (k < 12) { halt(); if (t != null) face(t.position(), 12); return; }
        if (k == 12) { from = position(); land = landing(w, from, t == null ? ahead(4) : t.position(), 9); mark(w, land, 3.6, 13); playSound(SoundEvents.POLAR_BEAR_WARNING, 3, .6f); }
        if (k <= 25) { leap(from, land, (k - 12) / 13.0, 3.4); return; }
        halt(); if (k == 26) { playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.6f, .7f); shake(w, 3, 0x8890e0); strike(w, position(), 3.6, 1.5, .9); dust(w, position(), 40, 2.4); ring(position(), .5, 11, .85, ParticleTypes.END_ROD); }
    }
    private void wish(ServerLevel w, int k) {
        if (k == 1) { caught = fallen = 0; java.util.Arrays.fill(stars, null); playSound(SoundEvents.BEACON_ACTIVATE, 3, 1.3f); }
        for (int i = 0; i < STARS; i++) {
            int born = FIRST + i * EVERY, lands = born + FALL;
            if (k == born) {
                // Within reach of somebody, but never where anybody stands.
                var all = foes(w, 20); Vec3 c = all.isEmpty() ? position() : all.get(i % all.size()).position(); Vec3 q = c;
                for (int n = 0; n < 12; n++) { double a = random.nextDouble() * Math.PI * 2, r = 4 + random.nextDouble() * 1.8; q = c.add(Math.cos(a) * r, 0, Math.sin(a) * r); double y = Place.search(w, new Vec3(q.x, c.y, q.z), 2, 3); if (!Double.isNaN(y) && q.subtract(position()).horizontalDistance() > 3 && q.subtract(position()).horizontalDistance() < 13) { q = new Vec3(q.x, y, q.z); break; } q = new Vec3(c.x + 4, floor(w, c), c.z); }
                stars[i] = q; w.playSound(null, net.minecraft.core.BlockPos.containing(q), SoundEvents.AMETHYST_BLOCK_CHIME, getSoundSource(), 3, .8f + i * .15f);
            }
            if (stars[i] == null || k < born || k > lands) continue; Vec3 q = stars[i]; double left = (lands - k) / (double) FALL;
            if ((k - born) % 4 == 0) SpellFx.spawn(w, q.add(0, .1, 0), SpellFx.RING, GOLD, (float) CATCH, 6, null, 0, Vfx.Theme.LIGHT);
            if (k % 2 == 0) for (int n = 0; n < 4; n++) w.sendParticles(ParticleTypes.END_ROD, q.x, q.y + n * 1.2, q.z, 1, .05, .3, .05, 0);
            for (int n = 0; n < 3; n++) w.sendParticles(ParticleTypes.WAX_ON, q.x + left * 5, q.y + .5 + left * 16 + n * .3, q.z + left * 3, 2, .15, .15, .15, 0);
            if (k != lands) continue; fallen++; LivingEntity by = null;
            for (LivingEntity e : foes(w, 24)) if (e.position().subtract(q).horizontalDistance() < CATCH + .2 && Math.abs(e.getY() - q.y) < 3) by = e;
            if (by != null) { caught++; by.heal(2); w.playSound(null, by.blockPosition(), SoundEvents.PLAYER_LEVELUP, getSoundSource(), 1.5f, 1 + caught * .15f); SpellFx.spawn(w, q.add(0, 1, 0), SpellFx.FLASH, GOLD, 1.6f, 8, null, 0, Vfx.Theme.LIGHT); }
            else { heal(getMaxHealth() * .01f); w.playSound(null, net.minecraft.core.BlockPos.containing(q), SoundEvents.GENERIC_EXPLODE.value(), getSoundSource(), 2, 1.5f); SpellFx.spawn(w, q.add(0, .1, 0), SpellFx.RING, 0xff6a80, 9, 10, null, 0, Vfx.Theme.LIGHT); for (LivingEntity e : foes(w, 30)) if (e.position().distanceTo(q) < 9) harm(w, e, share() < .5f ? 1 : .8, Element.LIGHT); }
        }
        gauge("Stand where the stars fall: " + caught + " of " + NEED, caught / (double) NEED, BossEvent.BossBarColor.YELLOW);
        if (fallen == STARS) { fallen++; if (caught >= NEED) { playSound(SoundEvents.PLAYER_LEVELUP, 3, .5f); for (Vec3 q : stars) { Vec3 d = position().add(0, 2.5, 0).subtract(q); SpellFx.spawn(w, q.add(0, .5, 0), SpellFx.BEAM, GOLD, .3f, 12, d.normalize(), (float) d.length(), Vfx.Theme.LIGHT); } stun(112); } }
    }
    @Override protected void ended(ServerLevel w, Move m) { if (m == WISH) clock = tickCount + NEXT; }
    @Override protected void begun(ServerLevel w, LivingEntity by) { clock = tickCount + 130; }
    @Override protected void restart(ServerLevel w) { clock = 0; caught = fallen = 0; }
}
