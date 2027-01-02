package eternia.boss;

import eternia.power.Element;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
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

/**
 * A boar of solid gold with other people's savings in it. What no other beast does: it has to be paid. Every blow knocks a coin
 * out of it; whoever carries five of them cracks it with the next blow, and whoever is hit drops them all. PROVISIONAL BALANCE.
 */
public final class PiggyBank extends Boss {
    static final Move GORE = new Move("gore", 26), CHARGE = new Move("charge", 52), BELLY = new Move("belly", 38), SNORT = new Move("snort", 36), SHAKEOUT = new Move("shakeout", 40);
    private static final List<Move> MOVES = List.of(GORE, CHARGE, BELLY, SNORT, SHAKEOUT);
    /** Coins that make a payment, payments that break it open, coins that may lie about, how long they do, and how much of a blow gets through the gold. */
    static final int PAYS = 5, BREAKS = 3, LIE = 12, LASTS = 240; static final double GOLD = .65;
    private int cracks; private Vec3 heading = Vec3.ZERO; private final Map<UUID, Integer> purse = new HashMap<>(); private final Set<UUID> hit = new HashSet<>();

    public PiggyBank(EntityType<? extends Boss> type, Level level) { super(type, level); soft = 1.8; }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .25; }
    @Override protected int rest() { return share() < .5 ? 9 : 14; }
    @Override protected void restart(ServerLevel w) { cracks = 0; purse.clear(); }
    int cracks() { return cracks; }
    int purse(LivingEntity p) { return purse.getOrDefault(p.getUUID(), 0); }
    private void toss(ServerLevel w, Vec3 from, double least, double more) {
        if (props(w).size() >= LIE) return; for (int i = 0; i < 6; i++) { double g = random.nextDouble() * Math.PI * 2, r = least + random.nextDouble() * more; Vec3 at = from.add(Math.cos(g) * r, 0, Math.sin(g) * r); double y = Place.search(w, at, 3, 4); if (Double.isNaN(y)) continue; prop(w, DeepBosses.LUCKY_COIN, new Vec3(at.x, y, at.z)); playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.5f, 1.6f); return; }
    }
    void take(ServerLevel w, LivingEntity p) {
        int n = Math.min(PAYS, purse(p) + 1); purse.put(p.getUUID(), n); w.playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, getSoundSource(), 1, .6f + n * .2f);
        if (p instanceof ServerPlayer s) DeepGear.tell(s, n >= PAYS ? "**Pay him! Your next hit cracks the gold.**" : "**" + n + "** of " + PAYS + " coins");
    }
    @Override protected void smashed(ServerLevel w, Prop prop, LivingEntity by) { take(w, by); }

    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (stunned() || !(source.getEntity() instanceof LivingEntity by) || damageCooldownTime > 10) return amount;
        if (purse(by) < PAYS) { toss(w, position(), 3.4, 3); return (float) (amount * (GOLD + (1 - GOLD) * cracks / BREAKS)); }
        purse.remove(by.getUUID()); cracks++; w.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 2, getZ(), 60, 1.4, 1, 1.4, 1); playSound(SoundEvents.ANVIL_LAND, 2, 1.4f); playSound(SoundEvents.PLAYER_LEVELUP, 2, 1.2f);
        if (cracks >= BREAKS) later(1, () -> { cracks = 0; for (int i = 0; i < 6; i++) w.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 2, getZ(), 1, 1.2, .8, 1.2, 0); playSound(SoundEvents.TOTEM_USE, 2, .8f); stun(130); });
        return amount * 1.6f;
    }
    @Override protected void always(ServerLevel w) {
        for (Prop c : props(w)) {
            if (c.tickCount > LASTS) { c.discard(); continue; } if (c.tickCount < 8) continue;
            for (ServerPlayer p : w.getEntitiesOfClass(ServerPlayer.class, c.getBoundingBox().inflate(.7, .6, .7), p -> p.isAlive() && !p.isSpectator() && purse(p) < PAYS)) { c.discard(); take(w, p); break; }
        }
        // A blow from him, and it all rolls away.
        for (LivingEntity e : foes(w, 30)) if (purse(e) > 0 && e.hurtTime >= 8 && e.getLastHurtByMob() == this) { int n = purse(e); purse.remove(e.getUUID()); for (int i = 0; i < Math.min(n, 3); i++) toss(w, e.position(), 2, 2.5); if (e instanceof ServerPlayer p) DeepGear.tell(p, "**You dropped your coins!**"); }
        gauge(getTarget() == null || stunned() ? null : "Pick up " + PAYS + " coins, then hit him. Cracks: " + cracks + " of " + BREAKS, cracks / (double) BREAKS, BossEvent.BossBarColor.YELLOW);
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); if (up > 4) return dist < 16 ? SHAKEOUT : null;
        if (dist > 7) return dist < 18 ? roll < 55 ? CHARGE : roll < 85 ? BELLY : SHAKEOUT : null;
        if (dist > 4.6) return roll < 35 ? SNORT : roll < 65 ? BELLY : roll < 85 ? SHAKEOUT : null;
        return roll < 42 ? GORE : roll < 64 ? SNORT : roll < 84 ? BELLY : SHAKEOUT;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m == GORE) {
            halt(); if (k < 9 && t != null) face(t.position(), 14); if (k == 3) mark(w, position().add(look().scale(3.2)), 2.2, 10);
            if (k == 13) { sweep(w, 5, 55, 1.4, .9); for (LivingEntity e : foes(w, 5)) if (e.hurtTime > 8) shove(e, new Vec3(0, .35, 0)); playSound(SoundEvents.HOGLIN_ATTACK, 2, .6f); }
        } else if (m == CHARGE) {
            if (k < 13) { halt(); if (k < 10 && t != null) face(t.position(), 16); heading = look(); if (k % 4 == 0) { playSound(SoundEvents.HOGLIN_STEP, 2, .6f); dust(w, position(), 12, 1); } if (k == 9) line(w, position(), heading, 18, 8); hit.clear(); return; }
            if (k < 44 && !horizontalCollision && !cliff(w, position().add(heading.scale(2.6)))) { rush(heading, .62); ram(w, hit, 1.5, 1.4); if (k % 5 == 0) playSound(SoundEvents.IRON_GOLEM_STEP, 2, .6f); if (k % 9 == 0) toss(w, position().subtract(heading.scale(3)), 0, 1); } else halt();
        } else if (m == BELLY) {
            if (k < 5) halt(); if (k == 4) { Vec3 to = t == null ? position() : t.position(); Vec3 d = to.subtract(position()).multiply(1, 0, 1); heading = position().add(d.length() > 9 ? d.normalize().scale(9) : d); if (Double.isNaN(Place.search(w, heading, 3, 4))) heading = position(); mark(w, new Vec3(heading.x, floor(w, heading), heading.z), 4, 15); playSound(SoundEvents.HOGLIN_ANGRY, 2, .5f); }
            if (k >= 5 && k < 18) { Vec3 d = heading.subtract(position()).multiply(1, 0, 1); d = d.scale(1. / Math.max(1, 18 - k)); setDeltaMovement(d.x, getDeltaMovement().y, d.z); }
            if (k >= 18) halt(); if (k == 19) { strike(w, position(), 4, 1.6, .8); ring(position(), .42, 11, .9, ParticleTypes.WAX_ON); dust(w, position(), 140, 2.4); playSound(SoundEvents.ANVIL_LAND, 3, .5f); shake(w, 2, 0xffe080); }
        } else if (m == SNORT) {
            halt(); if (k < 10 && t != null) { face(t.position(), 14); heading = look(); } if (k == 4) for (int i = -1; i < 2; i++) line(w, position(), look().yRot(i * .45f), 9, 10);
            if (k >= 13 && k <= 25) { for (int i = 0; i < 8; i++) { Vec3 d = heading.yRot((random.nextFloat() - .5f) * 1.1f), from = position().add(heading.scale(2.6)).add(0, 1.5, 0); w.sendParticles(ParticleTypes.FLAME, from.x, from.y, from.z, 0, d.x, -.05, d.z, .7); } if (k % 6 == 1) { playSound(SoundEvents.BLAZE_SHOOT, 2, .5f); for (LivingEntity e : foes(w, 10)) { Vec3 to = e.position().subtract(position()).multiply(1, 0, 1); if (to.length() < 9 && Math.abs(e.getY() - getY()) < 3.5 && to.normalize().dot(heading) > .84 && harm(w, e, .8, Element.FIRE)) e.igniteForSeconds(2); } } }
        } else if (m == SHAKEOUT) {
            halt(); if (k >= 6 && k <= 30 && k % 4 == 2) { Vec3 at = (t == null || k % 8 == 2 ? position().add(scatter(7)) : t.position().add(scatter(2))); lob(w, new Vec3(at.x, floor(w, at), at.z), 1.7, 15, .9, ParticleTypes.FLAME, null); playSound(SoundEvents.CHAIN_BREAK, 2, .7f); } if (k == 12 || k == 20 || k == 28) toss(w, position(), 4, 3);
        }
    }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.HOGLIN_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.IRON_GOLEM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.HOGLIN_DEATH; }
    @Override public float getVoicePitch() { return .55f; }
}
