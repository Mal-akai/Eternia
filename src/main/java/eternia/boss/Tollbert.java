package eternia.boss;

import eternia.power.Element;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The Bridge Troll. What no other boss does: he mends as fast as he is hurt, until he burns. Tests what you bring and what you use. */
public final class Tollbert extends Boss {
    private static final Move SLAM = new Move("slam", 32), SWEEP = new Move("sweep", 30), ROCK = new Move("rock", 36), TOLL = new Move("toll", 40), LIGHT = new Move("light", 36);
    private static final List<Move> MOVES = List.of(SLAM, SWEEP, ROCK, TOLL, LIGHT);
    /** The share of his health he mends each second, how long a burn stops that, and what a lantern does to him. */
    static final float MEND = .005f, LAMP = .05f; static final int BURN = 240;
    private int burnt, since = 100;

    public Tollbert(EntityType<? extends Tollbert> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .2; }
    @Override protected double near() { return 3; }
    boolean mends() { return burnt <= 0; }

    @Override protected void always(ServerLevel w) {
        since++; if (burnt > 0) burnt--; if (isOnFire()) scorch(w);
        gauge(getTarget() == null ? null : burnt > 0 ? "Burnt: he can't heal!" : "He heals! Burn him!", burnt > 0 ? (float) burnt / BURN : 1, burnt > 0 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.GREEN);
        if (burnt > 0) { if (tickCount % 4 == 0) w.sendParticles(ParticleTypes.SMALL_FLAME, getX(), getY() + 2, getZ(), 2, .7, .8, .7, .01); return; }
        if (getTarget() != null && tickCount % 20 == 0 && getHealth() < getMaxHealth()) { heal(getMaxHealth() * MEND); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 2, getZ(), 6, .8, 1, .8, 0); }
    }
    private void scorch(ServerLevel w) { if (burnt <= 0) { playSound(SoundEvents.GENERIC_EXTINGUISH_FIRE, 2, .6f); playSound(SoundEvents.RAVAGER_HURT, 2, 1.2f); } burnt = BURN; }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { if (source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) || eternia.power.Hit.of(source).element() == Element.FIRE || source.getWeaponItem() != null && source.getWeaponItem().is(net.minecraft.world.item.Items.TORCH)) scorch(w); return amount; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100);
        if (burnt <= 0 && since > 220 && dist < 14 && props(w).isEmpty()) return LIGHT;
        if (up > 3 || dist > 8) return roll < 55 ? ROCK : null;
        if (dist < 4.6) return roll < 45 ? SLAM : roll < 82 ? SWEEP : TOLL;
        return roll < 25 ? TOLL : roll < 45 ? ROCK : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == SLAM) { if (k < 11 && t != null) face(t.position(), 9); if (k == 8) mark(w, ahead(3.2), 2.2, 9); if (k == 17) { Vec3 at = ahead(3.2); playSound(SoundEvents.MACE_SMASH_GROUND, 1.6f, .7f); shake(w, 1, 0xc8b090); dust(w, at, 60, 1.2); for (LivingEntity e : foes(w, 7)) if (e.position().subtract(at).horizontalDistance() < 2.3 && Math.abs(e.getY() - getY()) < 2.5) crush(w, e, 1.35, .5); } }
        else if (m == SWEEP) { if (k < 10 && t != null) face(t.position(), 9); if (k == 6) playSound(SoundEvents.RAVAGER_STEP, 2, .5f); if (k == 15) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .5f); sweep(w, 5, 80, 1.1, 1.1); } }
        else if (m == ROCK) { if (k < 16 && t != null) face(t.position(), 12); if (k == 7) { playSound(SoundEvents.ROOTED_DIRT_BREAK, 2, .5f); dust(w, ahead(1.5), 30, .5); } if (k == 20 && t != null) { playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 2, .5f); Vec3 v = t.getKnownMovement().multiply(1, 0, 1).scale(10), q = t.position().add(v.length() > 3 ? v.normalize().scale(3) : v); lob(w, new Vec3(q.x, floor(w, q), q.z), 2.1, 14, 1.2, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MOSSY_COBBLESTONE.defaultBlockState()), x -> playSound(SoundEvents.STONE_BREAK, 2, .5f)); } }
        else if (m == TOLL) {
            if (t != null && k < 12) face(t.position(), 9);
            if (k == 14 && paid(w)) return;
            if (k == 15) { playSound(SoundEvents.RAVAGER_ROAR, 2.4f, .7f); shake(w, 1, 0xa8d0a0); ring(position(), .55, 11, .8, ParticleTypes.CLOUD); }
        }
        else if (m == LIGHT) { if (k == 18) { since = 0; Vec3 at = ahead(2.2); playSound(SoundEvents.LANTERN_PLACE, 3, .6f); prop(w, LandBosses.lantern, new Vec3(at.x, floor(w, at), at.z)); } }
    }
    /** An emerald on the ground in front of him is a toll paid: he takes it and lets you be for a moment. */
    private boolean paid(ServerLevel w) {
        for (var i : w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, getBoundingBox().inflate(6), x -> x.isAlive() && x.getItem().is(net.minecraft.world.item.Items.EMERALD))) {
            i.getItem().shrink(1); if (i.getItem().isEmpty()) i.discard(); playSound(SoundEvents.VILLAGER_YES, 3, .5f); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 4.4, getZ(), 20, .6, .3, .6, 0); stun(60); return true;
        }
        return false;
    }
    @Override protected void smashed(ServerLevel w, Prop prop, LivingEntity by) {
        Vec3 at = prop.position(); w.sendParticles(ParticleTypes.FLAME, at.x, at.y + .5, at.z, 90, 1.6, .5, 1.6, .08); w.sendParticles(ParticleTypes.LAVA, at.x, at.y + .5, at.z, 14, 1, .3, 1, 0); playSound(SoundEvents.FIRECHARGE_USE, 2, .7f);
        if (getBoundingBox().distanceToSqr(at.add(0, .5, 0)) > 3.5 * 3.5) return;
        scorch(w); hurtServer(w, w.damageSources().magic(), getMaxHealth() * LAMP); stun(80);
    }
    @Override protected void restart(ServerLevel w) { burnt = 0; since = 100; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.RAVAGER_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }
    @Override public float getVoicePitch() { return .6f; }
}
