package eternia.boss;

import eternia.power.Element;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/** The Lonely Parasol. What no other boss does: nothing gets through his front, and shots come back. Tests your footwork: he turns slowly. */
public final class Bumbershoot extends Boss {
    private static final Move POKE = new Move("poke", 32), WHIRL = new Move("whirl", 38), DRIFT = new Move("drift", 64), FLAP = new Move("flap", 32);
    private static final List<Move> MOVES = List.of(POKE, WHIRL, DRIFT, FLAP);
    /** What a blow in the back does, how wide his front is, and how slowly he turns. */
    static final float BACK = 1.5f; static final double FRONT = .15; static final float TURN = 2.5f;
    private boolean dodged; private Vec3 over = Vec3.ZERO; private double base;

    public Bumbershoot(EntityType<? extends Bumbershoot> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected float turn() { return TURN; }
    @Override protected int rest() { return 24; }
    /** Folded up, in the air or on his back he has no shield. */
    private boolean open() { return !stunned() && now() != DRIFT && !(now() == POKE && ticksIn() > 12); }

    @Override protected void always(ServerLevel w) { gauge(getTarget() == null ? null : open() ? "Umbrella up: get behind him!" : "Umbrella down: hit him now!", 1, open() ? BossEvent.BossBarColor.PINK : BossEvent.BossBarColor.GREEN); if (tickCount % 8 == 0) w.sendParticles(ParticleTypes.CHERRY_LEAVES, getX(), getY() + 3.6, getZ(), 1, 1.2, .2, 1.2, 0); }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (up > 3 || dist > 9) return DRIFT;
        int roll = random.nextInt(100);
        boolean behind = t.position().subtract(position()).multiply(1, 0, 1).normalize().dot(look()) < FRONT;
        if (behind && dist < 5) return roll < 60 ? WHIRL : null;
        if (dist < 3.4) return roll < 30 ? POKE : roll < 65 ? WHIRL : roll < 90 ? FLAP : DRIFT;
        return dist < 7 ? roll < 60 ? POKE : roll < 80 ? FLAP : null : roll < 15 ? DRIFT : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != DRIFT) halt();
        if (m == POKE) {
            if (k == 1) dodged = false;
            if (k < 9 && t != null) face(t.position(), 6);
            if (k == 9) { line(w, position(), look(), 7, 7); playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 2, 1.4f); }
            if (k == 14) { playSound(SoundEvents.TRIDENT_THROW.value(), 2, .8f); rush(look(), .9); int n = 0; for (LivingEntity e : along(w, position(), look(), 7, .8)) if (hit(w, e, 1.25, .5)) n++; if (dodged || n == 0) { playSound(SoundEvents.TRIDENT_HIT_GROUND, 2, .6f); stun(80); } }
        }
        else if (m == WHIRL) {
            if (k == 3) mark(w, position(), 3.6, 8);
            if (k > 6 && k < 30 && t != null) step(w, t.position(), .17);
            if (k >= 11 && k <= 29 && k % 6 == 5) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6f, .7f); w.sendParticles(ParticleTypes.CHERRY_LEAVES, getX(), getY() + 1.4, getZ(), 30, 2, .6, 2, .1); strike(w, position().add(0, 1, 0), 3.4, .95, .45); }
        }
        else if (m == FLAP) {
            if (k < 10 && t != null) face(t.position(), 6);
            Vec3 d = look(); boolean in = k >= 4 && k < 12;
            if (k == 4) playSound(SoundEvents.BREEZE_INHALE, 2, .7f);
            if (in || k == 14) for (LivingEntity e : foes(w, 9)) { Vec3 to = e.position().subtract(position()).multiply(1, 0, 1); double l = to.length(); if (l > 9 || l > 1 && to.normalize().dot(d) < .6) continue; if (in) { if (l > 2.5 && k % 2 == 0) shove(e, to.normalize().scale(-.22)); } else if (harm(w, e, .8, Element.WIND)) shove(e, d.scale(1.5).add(0, .45, 0)); }
            if (k == 14) { playSound(SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 2, .7f); for (int i = 0; i < 50; i++) { Vec3 v = d.add(scatter(.7)).scale(.5 + random.nextDouble()); w.sendParticles(i % 2 == 0 ? ParticleTypes.CHERRY_LEAVES : ParticleTypes.CLOUD, getX() + d.x * 1.5, getY() + 1.5, getZ() + d.z * 1.5, 0, v.x, .1, v.z, .7); } }
        }
        else if (m == DRIFT) {
            if (k == 1) { over = position(); base = getY(); playSound(SoundEvents.ELYTRA_FLYING, .6f, 1.6f); }
            if (k < 42 && t != null) { Vec3 to = t.position().subtract(over).multiply(1, 0, 1); double l = to.length(); over = over.add(l < .01 ? Vec3.ZERO : to.scale(Math.min(1, .42 / l))); base = floor(w, new Vec3(over.x, t.getY(), over.z)); }
            if (k == 42) mark(w, new Vec3(over.x, base, over.z), 3, 12);
            double high = k < 12 ? k / 12.0 * 6 : k < 48 ? 6 : Math.max(0, 6 - (k - 48)); Vec3 q = new Vec3(over.x, base + high, over.z);
            if (k <= 54) { if (w.noCollision(this, getBoundingBox().move(q.subtract(position())).deflate(.3, .1, .3))) { setDeltaMovement(Vec3.ZERO); setPos(q.x, q.y, q.z); resetFallDistance(); needsSync = true; } }
            if (k == 54) { playSound(SoundEvents.MACE_SMASH_GROUND, 1.6f, .8f); shake(w, 1, 0xffaac8); dust(w, position(), 60, 1.6); strike(w, position(), 3, 1.3, .8); ring(position(), .5, 8, .6, ParticleTypes.CHERRY_LEAVES); }
        }
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (!open()) return amount;
        Vec3 at = source.getSourcePosition(); if (at == null) return amount; Vec3 to = at.subtract(position()).multiply(1, 0, 1); if (to.lengthSqr() < .01) return amount; double d = to.normalize().dot(look());
        if (d < FRONT) { if (d < -.3) { w.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1.8, getZ(), 12, .4, .5, .4, .2); return amount * BACK; } return amount; }
        playSound(SoundEvents.SHIELD_BLOCK.value(), 1.4f, 1.3f); w.sendParticles(ParticleTypes.CHERRY_LEAVES, getX() + look().x, getY() + 1.6, getZ() + look().z, 10, .5, .5, .5, .1);
        if (source.getDirectEntity() instanceof Projectile && source.getEntity() instanceof LivingEntity by && fair(by)) { eternia.vfx.SpellFx.spawn(w, position().add(0, 1.8, 0), eternia.vfx.SpellFx.BEAM, spec().color, .1f, 5, by.getEyePosition().subtract(position().add(0, 1.8, 0)), by.distanceTo(this), Vfx.Theme.WIND); harm(w, by, .5, Element.WIND); }
        return 0;
    }
    @Override protected void answered(ServerPlayer p, String how) { if (now() == POKE && (how.equals("dodge") || how.equals("parry"))) dodged = true; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.BAMBOO_WOOD_HIT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.BAMBOO_WOOD_BREAK; }
    @Override public float getVoicePitch() { return .8f; }
}
