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

/** A hot-air balloon that thinks it is a jester. What no other beast does: it goes up where nobody can reach it, and its anchor drags over the field until somebody nails that down. */
public final class HotAirBuffoon extends Boss {
    private static final Move BUMP = new Move("bump", 34), BURN = new Move("burn", 52), BAGS = new Move("bags", 44), ALOFT = new Move("aloft", 290);
    private static final List<Move> MOVES = List.of(BUMP, BURN, BAGS, ALOFT);
    /** Ticks: until it is up, until it has had enough, and before the next flight. Blocks: how high, how wide the anchor goes round, and how far it goes in a tick at first. */
    static final int UP = 30, ENOUGH = 250, NEXT = 380; static final double HIGH = 10, WIDE = 7, DRAG = .17;
    private static final int HOT = 0xff8a3c;

    private int clock, blows; private double turn, floor; private Prop anchor; private Vec3 mid = Vec3.ZERO;

    public HotAirBuffoon(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double near() { return 3.6; }
    @Override protected double pace() { return .25; }
    /** For the launch test. */
    Prop anchor() { return anchor; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (tickCount > clock && dist < 15) return ALOFT;
        if (dist > near() + 1.5 || up > 2.5) return dist < 16 ? random.nextBoolean() ? BAGS : BURN : null;
        return switch (random.nextInt(5)) { case 0 -> BAGS; case 1 -> BURN; default -> BUMP; };
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m == ALOFT) { aloft(w, k, t); return; }
        halt();
        if (m == BUMP) { if (t != null && k < 12) face(t.position(), 12); if (k == 4) mark(w, ahead(2.6), 3.3, 14); if (k == 18) { playSound(SoundEvents.SLIME_BLOCK_FALL, 3, .5f); strike(w, ahead(2.6), 3.3, 1.5, 1.5); dust(w, ahead(2.6), 24, 1.6); } }
        else if (m == BURN) {
            // The burner points down for once, and sweeps from one side to the other. Walk the way it does not.
            if (t != null && k < 10) face(t.position(), 14); double a = -60 + 120 * (k - 18) / 28.0; if (k == 6) { playSound(SoundEvents.FIRECHARGE_USE, 2, .5f); for (int i = -60; i <= 60; i += 30) line(w, position().add(0, .1, 0), Vec3.directionFromRotation(0, getYRot() + i), 7.5, 12); }
            if (k >= 18 && k <= 46) { Vec3 d = Vec3.directionFromRotation(0, (float) (getYRot() + a)); for (double x = 1.5; x < 7.5; x += .7) { Vec3 q = position().add(d.scale(x)); w.sendParticles(ParticleTypes.FLAME, q.x, q.y + .6, q.z, 2, .2, .2, .2, .02); } if (k % 2 == 0) for (LivingEntity e : along(w, position(), d, 7.5, .8)) if (harm(w, e, .8, Element.FIRE)) e.igniteForSeconds(3); if (k % 6 == 0) playSound(SoundEvents.BLAZE_SHOOT, 2, .5f); }
        } else { if (t != null) face(t.position(), 9); if (k >= 8 && k <= 32 && k % 6 == 2) bag(w, k / 6, k % 12 == 2 ? 3.6 : 0); }
    }
    private void bag(ServerLevel w, int n, double off) {
        var all = foes(w, 24); Vec3 at = all.isEmpty() ? ahead(5) : all.get(n % all.size()).position(); if (off > 0) at = at.add(scatter(off)); playSound(SoundEvents.SAND_BREAK, 2, .7f);
        lob(w, new Vec3(at.x, floor(w, at), at.z), 2.2, 24, 1, ParticleTypes.WHITE_ASH, q -> { w.playSound(null, net.minecraft.core.BlockPos.containing(q), SoundEvents.SAND_PLACE, getSoundSource(), 2, .5f); w.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, q.x, q.y + .3, q.z, 6, .8, .1, .8, .01); });
    }
    private Vec3 drag(ServerLevel w) { Vec3 q = mid.add(Math.cos(turn) * WIDE, 0, Math.sin(turn) * WIDE); return new Vec3(q.x, Place.floor(w, new Vec3(q.x, floor, q.z), 4, 12), q.z); }
    private void aloft(ServerLevel w, int k, LivingEntity t) {
        if (k == 1) { gone(); mid = position(); floor = getY(); turn = t == null ? 0 : Math.atan2(t.getZ() - getZ(), t.getX() - getX()) + .6; playSound(SoundEvents.BLAZE_SHOOT, 4, .4f); playSound(SoundEvents.WITCH_CELEBRATE, 3, .6f); mark(w, drag(w), 1.2, UP); }
        setNoGravity(true); setDeltaMovement(Vec3.ZERO); double up = Math.min(1, k / (double) UP); up = up * up * (3 - 2 * up);
        Vec3 over = mid.add(Math.cos(turn - .5) * 2.5 * up, 0, Math.sin(turn - .5) * 2.5 * up); setPos(over.x, floor + HIGH * up + .3 * Math.sin(k * .08) * up, over.z); needsSync = true; resetFallDistance(); if (t != null) face(t.position(), 6);
        if (k % 6 == 0) { w.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.9, getZ(), 6, .2, .3, .2, .03); } if (k < UP) return;
        if (k == UP) { anchor = prop(w, HighBosses.ANCHOR, drag(w)); blows = 0; playSound(SoundEvents.ANVIL_LAND, 3, .7f); if (anchor != null) { anchor.setNoGravity(true); anchor.noPhysics = true; } }
        if (anchor == null || anchor.isRemoved()) { if (k > UP) down(w); return; }
        turn += DRAG * (1 - .14 * blows) / WIDE; Vec3 q = drag(w); anchor.glide(q, (float) Math.toDegrees(turn)); gauge("Nail the anchor down: " + blows + " of 5", 1 - (k - UP) / (double) (ENOUGH - UP), BossEvent.BossBarColor.RED);
        if (k % 4 == 0) { dust(w, q, 4, .4); Vec3 d = position().add(0, .4, 0).subtract(q.add(0, 1, 0)); for (double x = 0; x < 1; x += .07) { Vec3 r = q.add(0, 1, 0).add(d.scale(x)); w.sendParticles(ParticleTypes.CRIT, r.x, r.y, r.z, 1, 0, 0, 0, 0); } }
        if (k % 16 == 0 && k < ENOUGH - 30) bag(w, k / 16, k % 32 == 0 ? 3.4 : 0);
        // Whoever gets in the way of the anchor is dragged along.
        if (k % 10 == 0) for (LivingEntity e : foes(w, 24)) if (e.position().distanceTo(q) < .9 && e.getY() < q.y + 1) { harm(w, e, .5, Element.NONE); shove(e, new Vec3(-Math.sin(turn), .15, Math.cos(turn)).scale(.5)); }
        if (k == ENOUGH) { anchor.discard(); anchor = null; playSound(SoundEvents.WITCH_CELEBRATE, 4, .5f); for (LivingEntity e : foes(w, 24)) { Vec3 at = new Vec3(e.getX(), Place.floor(w, e.position(), 4, 12), e.getZ()); lob(w, at, 4.5, 30, 1.7, ParticleTypes.FLAME, x -> { w.sendParticles(ParticleTypes.EXPLOSION, x.x, x.y + .5, x.z, 4, 1.4, .3, 1.4, 0); w.playSound(null, net.minecraft.core.BlockPos.containing(x), SoundEvents.GENERIC_EXPLODE.value(), getSoundSource(), 2, .7f); }); } heal(getMaxHealth() * .03f); clock = tickCount + NEXT; down(w); }
    }
    /** Back to the ground, gently. */
    private void down(ServerLevel w) { begin(NONE); wait = 46; }
    @Override protected boolean touched(ServerLevel w, Prop p, LivingEntity by) { if (p == anchor) { blows++; playSound(SoundEvents.ANVIL_PLACE, 3, .7f + .12f * blows); } return false; }
    @Override protected void smashed(ServerLevel w, Prop p, LivingEntity by) {
        if (p != anchor) return; anchor = null; Vec3 at = new Vec3(getX(), floor, getZ()); setPos(at.x, Place.floor(w, at, 4, 12), at.z); setNoGravity(false); needsSync = true; playSound(SoundEvents.GENERIC_EXPLODE.value(), 3, .6f); playSound(SoundEvents.SLIME_BLOCK_FALL, 4, .4f); dust(w, position(), 60, 2.4);
        w.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 2, getZ(), 50, 1.6, 1, 1.6, .12); shake(w, 3, HOT); clock = tickCount + NEXT; stun(120);
    }
    private void gone() { if (anchor != null) anchor.discard(); anchor = null; blows = 0; }
    @Override protected void always(ServerLevel w) { if (now() == ALOFT) return; if (anchor != null) gone(); if (isNoGravity()) { double y = Place.search(w, position(), 1, 24); if (!Double.isNaN(y) && getY() - y > .05) { setDeltaMovement(getDeltaMovement().multiply(1, 0, 1)); setPos(getX(), Math.max(y, getY() - .28), getZ()); needsSync = true; resetFallDistance(); } else setNoGravity(false); } }
    @Override protected void ended(ServerLevel w, Move m) { if (m == ALOFT) { clock = tickCount + NEXT; gone(); } }
    @Override protected void begun(ServerLevel w, LivingEntity by) { clock = tickCount + 140; }
    @Override protected void restart(ServerLevel w) { clock = 0; gone(); }
}
