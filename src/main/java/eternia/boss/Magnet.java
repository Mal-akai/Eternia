package eternia.boss;

import eternia.vfx.SpellFx;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/**
 * A golem with a horseshoe for a head. What no other beast does: everybody in the fight has a pole. He draws in and is open to those
 * with the other one; he can't take hold of those with his own, and their blows slide off. A switch turns yours round. PROVISIONAL BALANCE.
 */
public final class Magnet extends Boss {
    static final Move CLAP = new Move("clap", 28), ATTRACT = new Move("attract", 52), SCRAP = new Move("scrapthrow", 38), POUND = new Move("pound", 30), FLIP = new Move("flip", 32);
    private static final List<Move> MOVES = List.of(CLAP, ATTRACT, SCRAP, POUND, FLIP);
    /** What a blow of the same pole does, and one of the other. */
    static final double SAME = .45, OTHER = 1.25;
    private boolean plus = true; private int next; private final Map<UUID, Boolean> poles = new HashMap<>(); private final Map<UUID, Integer> turned = new HashMap<>();

    public Magnet(EntityType<? extends Boss> type, Level level) { super(type, level); soft = 1.7; }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .22; }
    @Override protected int rest() { return share() < .5 ? 11 : 16; }
    @Override protected void begun(ServerLevel w, LivingEntity by) { next = tickCount + 130; switches(w); }
    @Override protected void restart(ServerLevel w) { poles.clear(); turned.clear(); plus = true; }
    boolean plus() { return plus; }
    /** Whoever joins has the other pole at first. */
    boolean plus(LivingEntity e) { return poles.computeIfAbsent(e.getUUID(), id -> !plus); }
    boolean same(LivingEntity e) { return plus(e) == plus; }
    private void switches(ServerLevel w) {
        if (props(w).size() >= 2) return; double g = random.nextDouble() * Math.PI * 2; for (int i = 0; i < 10 && props(w).size() < 2; i++) { g += Math.PI * (i % 2 == 0 ? 1 : .37); Vec3 at = position().add(Math.cos(g) * 6, 0, Math.sin(g) * 6); double y = Place.search(w, at, 3, 4); if (!Double.isNaN(y)) prop(w, DeepBosses.POLE, new Vec3(at.x, y, at.z)); }
    }
    @Override protected boolean touched(ServerLevel w, Prop prop, LivingEntity by) {
        if (tickCount - turned.getOrDefault(by.getUUID(), -99) < 8) return true; turned.put(by.getUUID(), tickCount); poles.put(by.getUUID(), !plus(by)); w.playSound(null, prop.blockPosition(), SoundEvents.LEVER_CLICK, getSoundSource(), 2, plus(by) ? 1.4f : .7f); show(w, by, 24);
        if (by instanceof ServerPlayer p) DeepGear.tell(p, plus(p) ? "You are **plus**" : "You are **minus**"); return true;
    }
    private void show(ServerLevel w, LivingEntity e, int n) { w.sendParticles(new DustParticleOptions(plus(e) ? 0xff5838 : 0x38a0ff, 1.3f), e.getX(), e.getY() + e.getBbHeight() + .4, e.getZ(), n, .2, .1, .2, 0); }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (stunned() || !(source.getEntity() instanceof LivingEntity by)) return amount; if (!same(by)) return (float) (amount * OTHER);
        if (damageCooldownTime <= 10 && by.distanceTo(this) < 5) { Vec3 d = by.position().subtract(position()).multiply(1, 0, 1); later(1, () -> shove(by, (d.lengthSqr() < .01 ? look() : d.normalize()).scale(.5).add(0, .1, 0))); playSound(SoundEvents.SHIELD_BLOCK.value(), 1, 1.6f); } return (float) (amount * SAME);
    }
    @Override protected void always(ServerLevel w) {
        if (getTarget() != null) { if (tickCount % 4 == 0) for (LivingEntity e : foes(w, 30)) show(w, e, 2); if (tickCount % 100 == 0) switches(w); }
        gauge(getTarget() == null || stunned() ? null : "He is " + (plus ? "PLUS" : "MINUS") + ". Hit him with the other pole, hide with the same one", now() == ATTRACT ? 1 - ticksIn() / 52. : 1, plus ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.BLUE);
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); if (tickCount > next && dist < 13) { next = tickCount + (share() < .5 ? 190 : 260); return roll < 65 ? ATTRACT : FLIP; }
        if (up > 4 || dist > 8) return dist < 20 ? SCRAP : null; if (dist > 4.6) return roll < 45 ? SCRAP : null;
        return roll < 45 ? CLAP : roll < 80 ? POUND : SCRAP;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == CLAP) {
            if (k < 8 && t != null) face(t.position(), 15); if (k == 2) mark(w, position().add(look().scale(3)), 2.1, 10); if (k == 12) { sweep(w, 5, 45, 1.4, .8); playSound(SoundEvents.ANVIL_LAND, 2, 1.2f); w.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX() + look().x * 3, getY() + 1.8, getZ() + look().z * 3, 40, .4, .4, .4, .4); }
        } else if (m == POUND) {
            if (k < 9 && t != null) face(t.position(), 12); if (k == 3) mark(w, position().add(look().scale(3.2)), 2.8, 12); if (k == 15) { Vec3 at = position().add(look().scale(3.2)); strike(w, at, 2.8, 1.6, .7); ring(at, .44, 9, .9, ParticleTypes.ELECTRIC_SPARK); dust(w, at, 80, 1.4); playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2, .7f); shake(w, 2, 0xd0e0ff); }
        } else if (m == SCRAP) {
            if (t != null) face(t.position(), 10); if (k >= 13 && k <= 25 && k % 4 == 1 && t != null) { Vec3 at = k == 13 ? t.position() : t.position().add(scatter(3.4)); lob(w, new Vec3(at.x, floor(w, at), at.z), 1.7, 14, 1, ParticleTypes.CRIT, null); playSound(SoundEvents.TRIDENT_THROW.value(), 2, .6f); }
        } else if (m == FLIP) {
            if (k == 12) { plus = !plus; playSound(SoundEvents.LEVER_CLICK, 3, .5f); playSound(SoundEvents.BEACON_POWER_SELECT, 2, plus ? 1.4f : .8f); SpellFx.spawn(w, position().add(0, .2, 0), SpellFx.RING, plus ? 0xff5838 : 0x38a0ff, 6, 12, null, 0, Vfx.Theme.LIGHTNING); }
        } else if (m == ATTRACT) {                                    // opposites attract. So does he
            if (k == 2) { mark(w, position(), 4.2, 42); playSound(SoundEvents.BEACON_ACTIVATE, 3, .6f); for (LivingEntity e : foes(w, 20)) if (e instanceof ServerPlayer p) DeepGear.tell(p, same(p) ? "Same pole: **he can't pull you**" : "**He pulls you in!** Hit a switch or run"); }
            if (k >= 10 && k <= 40) for (LivingEntity e : foes(w, 18)) { Vec3 d = position().subtract(e.position()).multiply(1, 0, 1); double far = d.length(); if (far > 16 || far < .1) continue; if (!same(e)) { if (far > 2) shove(e, d.normalize().scale(e.onGround() ? .13 : .055)); } else if (far < 6) shove(e, d.normalize().scale(-.09)); if (k % 3 == 0) w.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + 1, e.getZ(), 3, .3, .4, .3, .05); }
            if (k == 43) { boolean any = false; for (LivingEntity e : foes(w, 8)) if (!same(e) && e.position().subtract(position()).horizontalDistance() < 4.2 && Math.abs(e.getY() - getY()) < 3.5) { any = true; crush(w, e, 1.8, 1.5); }
                playSound(SoundEvents.ANVIL_LAND, 3, .5f); dust(w, position(), 120, 2.2); boolean all = true; for (LivingEntity e : foes(w, 16)) if (!same(e)) all = false;
                if (!any && all && !foes(w, 16).isEmpty()) later(1, () -> { playSound(SoundEvents.IRON_GOLEM_DAMAGE, 3, .5f); w.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 2, getZ(), 6, 1, 1, 1, 0); stun(120); }); }
        }
    }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.BEACON_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.IRON_GOLEM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.IRON_GOLEM_DEATH; }
    @Override public float getVoicePitch() { return .7f; }
}
