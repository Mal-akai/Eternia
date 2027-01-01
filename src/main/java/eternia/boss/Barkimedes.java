package eternia.boss;

import eternia.power.Element;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The Old Wood. What no other boss does: he shuts you in, and the ring of briars draws closer. Tests what you hit first. */
public final class Barkimedes extends Boss {
    private static final Move LEVER = new Move("lever", 42), SWING = new Move("swing", 38), ROOTS = new Move("roots", 40), EUREKA = new Move("eureka", 52), SHAKE = new Move("shake", 36);
    private static final List<Move> MOVES = List.of(LEVER, SWING, ROOTS, EUREKA, SHAKE);
    /** How wide the ring starts and ends; how many briars it has; how many of them you cut to win free; what that costs him; what gets through his bark. */
    static final double WIDE = 15, TIGHT = 5.5; static final int BRIARS = 26, CUT = 4; static final float PAID = .05f, BARK = .65f;
    private final List<Prop> briars = new ArrayList<>(); private Vec3 mid = Vec3.ZERO; private double wide; private int cut, since = 240;

    public Barkimedes(EntityType<? extends Barkimedes> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .19; }
    @Override protected double near() { return 3.2; }
    @Override protected float turn() { return 6; }
    @Override public float maxUpStep() { return 2; }
    double ring() { return briars.isEmpty() ? 0 : wide; }
    int cut() { return cut; }

    @Override protected void always(ServerLevel w) {
        since++; gauge(briars.isEmpty() ? null : "Cut the briars: " + cut + " of " + CUT, (wide - TIGHT) / (WIDE - TIGHT), BossEvent.BossBarColor.GREEN);
        if (briars.isEmpty()) return;
        since = 0; briars.removeIf(net.minecraft.world.entity.Entity::isRemoved); if (briars.isEmpty()) return;
        if (!stunned()) wide = Math.max(TIGHT, wide - (share() < .5f ? .03 : .02));
        if (tickCount % 4 == 0) for (Prop p : briars) { Vec3 d = p.position().subtract(mid).multiply(1, 0, 1).normalize(), q = mid.add(d.scale(wide)); p.glide(new Vec3(q.x, floor(w, new Vec3(q.x, p.getY(), q.z)), q.z), p.getYRot()); if (random.nextInt(9) == 0) dust(w, p.position(), 5, .5); }
        // Whoever fights him stays inside.
        for (LivingEntity e : foes(w, 40)) { Vec3 d = e.position().subtract(mid).multiply(1, 0, 1); double far = d.length(); if (far > wide - .9 && far < wide + 6 && Math.abs(e.getY() - mid.y) < 7) { if (harm(w, e, .7, Element.EARTH)) w.playSound(null, e.blockPosition(), SoundEvents.SWEET_BERRY_BUSH_BREAK, getSoundSource(), 2, .7f); if (tickCount % 3 == 0) shove(e, d.normalize().scale(far > wide ? -.75 : -.45).add(0, .12, 0)); } }
    }
    void grow(ServerLevel w) {
        wither(w); mid = position(); wide = WIDE; cut = 0;
        for (int i = 0; i < BRIARS; i++) { double a = Math.PI * 2 * i / BRIARS; Vec3 q = mid.add(Math.cos(a) * WIDE, 0, Math.sin(a) * WIDE); Prop p = prop(w, LandBosses.briarRing, new Vec3(q.x, floor(w, q), q.z)); if (p != null) { p.glide(p.position(), (float) Math.toDegrees(a) + 90); p.setNoGravity(true); briars.add(p); dust(w, p.position(), 14, .5); } }
        playSound(SoundEvents.ROOTED_DIRT_BREAK, 4, .4f); playSound(SoundEvents.SWEET_BERRY_BUSH_PLACE, 4, .5f);
    }
    private void wither(ServerLevel w) { for (Prop p : briars) if (!p.isRemoved()) { w.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 1, p.getZ(), 6, .4, .7, .4, .01); p.discard(); } briars.clear(); }
    /** They are his own roots, so cutting them hurts. */
    @Override protected void smashed(ServerLevel w, Prop prop, LivingEntity by) {
        if (!briars.remove(prop) || ++cut < CUT) return;
        playSound(SoundEvents.CREAKING_DEATH, 3, .5f); wither(w); hurtServer(w, w.damageSources().magic(), getMaxHealth() * PAID); stun(130);
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { if (source.getEntity() == null || stunned()) return amount; return source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) ? amount : amount * BARK; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100);
        if (briars.isEmpty() && since > 260 && dist < 11) return ROOTS;
        if (dist < 6.5) return roll < 40 ? LEVER : roll < 72 ? SWING : roll < 86 ? EUREKA : SHAKE;
        return dist < 24 ? roll < 35 ? SHAKE : roll < 65 ? EUREKA : null : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt(); if (t != null && k < 13) face(t.position(), 8);
        if (m == LEVER) { if (k == 6) line(w, position(), look(), 9.5, 17); if (k == 23) { playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 3, .5f); shake(w, 2, 0xa08050); for (int i = 2; i < 10; i += 2) dust(w, ahead(i), 36, 1); for (LivingEntity e : along(w, position(), look(), 9.5, 1.8)) if (crush(w, e, 1.8, .2)) shove(e, new Vec3(0, .95, 0)); } }
        else if (m == SWING) { if (k == 4) mark(w, ahead(1.5), 6.5, 14); if (k == 19) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .4f); for (int i = -3; i < 4; i++) { Vec3 v = look().yRot(i * .4f); w.sendParticles(ParticleTypes.SWEEP_ATTACK, getX() + v.x * 5, getY() + 1.2, getZ() + v.z * 5, 1, 0, 0, 0, 0); } sweep(w, 7.5, 105, 1.35, 1); } }
        else if (m == ROOTS) { if (k == 4) playSound(SoundEvents.CREAKING_ACTIVATE, 4, .5f); if (k == 18) { shake(w, 2, 0x70a050); grow(w); } }
        else if (m == EUREKA) { if (k == 15) { playSound(SoundEvents.PLAYER_LEVELUP, 3, .6f); w.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 7, getZ(), 50, .6, .6, .6, .15); } if (k >= 20 && k <= (share() < .5f ? 48 : 34) && k % 14 == 6) { playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 3, .6f); w.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 6, getZ(), 120, 1.6, .5, 1.6, .2); ring(position(), .5, 18, 1, ParticleTypes.SPLASH); } }
        else if (m == SHAKE) { if (k == 4) playSound(SoundEvents.AZALEA_LEAVES_BREAK, 4, .5f); if (k >= 8 && k <= 26 && k % 3 == 0) for (LivingEntity e : foes(w, 26)) lob(w, new Vec3(e.getX(), floor(w, e.position()), e.getZ()).add(scatter(k == 9 ? 0 : 4.5)), 1.7, 20, .9, ParticleTypes.PALE_OAK_LEAVES, q -> w.sendParticles(ParticleTypes.CRIT, q.x, q.y + .3, q.z, 16, .8, .2, .8, .1)); }
    }
    @Override protected void restart(ServerLevel w) { briars.clear(); since = 240; cut = 0; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.WOOD_HIT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.CREAKING_DEATH; }
    @Override public float getVoicePitch() { return .45f; }
}
