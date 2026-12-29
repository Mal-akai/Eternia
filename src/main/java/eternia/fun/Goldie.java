package eternia.fun;

import eternia.model.Animated;
import eternia.model.Animator;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Goldie, a golden piggy bank in a top hat. She runs from players, but never far, and spills treasure at every hit; the
 * eighth breaks the bank. A hit is a hit, whatever the weapon, so a new player has the same fun as a strong one.
 */
public final class Goldie extends PathfinderMob implements Animated {
    static final int HITS = 8, STAY = 20 * 100, BETWEEN = 8;
    private static final EntityDataAccessor<Boolean> TAUNT = SynchedEntityData.defineId(Goldie.class, EntityDataSerializers.BOOLEAN);
    int hits;
    private int age, lastHit = -BETWEEN;

    public Goldie(EntityType<? extends Goldie> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, .3).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.KNOCKBACK_RESISTANCE, .5);
    }

    static boolean send(ServerPlayer p) {
        var l = (ServerLevel) p.level();
        BlockPos at = Fun.ground(p, 7, 12);
        var g = at == null ? null : Fun.GOLDIE.get().create(l, EntitySpawnReason.EVENT);
        if (g == null) return false;
        g.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, p.getYRot() + 180, 0);
        l.addFreshEntity(g);
        Fun.confetti(l, g.position().add(0, 1, 0), 40);
        Fun.sound(l, p.position(), SoundEvents.PIG_AMBIENT_BABY.value(), 1.6f, 1.4f);
        Fun.cheer(p, "A GOLDEN PIG!", "{+Hit her} before she gets away!", 0xffdd63);
        return true;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(TAUNT, false); }
    @Override protected void registerGoals() { goalSelector.addGoal(0, new FloatGoal(this)); goalSelector.addGoal(1, new Scamper()); }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel l)) return;
        age++;
        if (age % 3 == 0) l.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + .7, getZ(), 2, .5, .4, .5, .5);
        if (age % 40 == 0) playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.6f);   // easy to find by ear
        if (age >= STAY) leave(l);
    }

    private void leave(ServerLevel l) {
        l.sendParticles(ParticleTypes.POOF, getX(), getY() + .5, getZ(), 20, .4, .4, .4, .05);
        for (var p : l.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(24))) Fun.cheer(p, "BYE BYE!", "Goldie got away. **She will be back!**", 0xf7b49a);
        discard();
    }

    @Override public boolean hurtServer(ServerLevel l, DamageSource src, float amount) {
        if (src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) { discard(); return true; }
        if (!(src.getEntity() instanceof ServerPlayer p) || isRemoved() || age - lastHit < BETWEEN) return false;
        lastHit = age;
        hits++;
        Vec3 at = position().add(0, 1, 0);
        l.broadcastEntityEvent(this, (byte) 2);
        hurtTime = hurtDuration = 10;
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new Coach.Hint("", "**" + "★".repeat(hits) + "**" + "☆".repeat(Math.max(0, HITS - hits)), 40, true));
        if (hits < HITS) {
            Fun.fountain(l, at, Fun.loot(l, p, "goldie_hit"), .3);
            Fun.confetti(l, at, 18);
            // One step up the scale for every hit, so it sounds like it is going somewhere.
            Fun.sound(l, at, SoundEvents.NOTE_BLOCK_BELL.value(), 1.4f, (float) Math.pow(2, (new int[]{0, 0, 2, 4, 5, 7, 9, 11}[hits] - 5) / 12.0));
            playSound(SoundEvents.PIG_HURT_BABY.value(), 1f, 1.1f);
            Vec3 away = position().subtract(p.position()).multiply(1, 0, 1).normalize();
            setDeltaMovement(away.x * .5, .4, away.z * .5);
        } else {
            Fun.fountain(l, at, Fun.loot(l, p, "goldie_jackpot"), .45);
            Fun.confetti(l, at, 160);
            Fun.pop(l, at);
            Fun.sound(l, at, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            Fun.cheer(p, "JACKPOT!", "You broke the bank! {+Grab it all!}", 0xffdd63);
            for (var near : l.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(24), n -> n != p)) Fun.cheer(near, "JACKPOT!", "**" + p.getScoreboardName() + "** broke the bank!", 0xffdd63);
            discard();
        }
        return true;
    }

    @Override public boolean causeFallDamage(double distance, float scale, DamageSource src) { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean canBeLeashed() { return false; }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() { return SoundEvents.PIG_AMBIENT_BABY.value(); }
    @Override public int getAmbientSoundInterval() { return 50; }

    /** Runs from whoever is near, in short legs so she stays in the game; with nobody near she stops and shows off. */
    private final class Scamper extends Goal {
        Scamper() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return true; }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void tick() {
            Player near = level().getNearestPlayer(getX(), getY(), getZ(), 32, e -> !e.isSpectator());
            boolean calm = near == null || distanceTo(near) > 9;
            entityData.set(TAUNT, calm && getNavigation().isDone());
            if (calm) { if (near != null) getLookControl().setLookAt(near); return; }
            if (!getNavigation().isDone()) return;
            Vec3 to = DefaultRandomPos.getPosAway(Goldie.this, 9, 4, near.position());
            if (to == null) to = DefaultRandomPos.getPos(Goldie.this, 9, 4);
            if (to != null) getNavigation().moveTo(to.x, to.y, to.z, 1.1);   // about 4.7 blocks a second: a sprint (5.6) catches her, a walk (4.3) does not
        }
    }

    @Override public String modelNamespace() { return "eternia"; }
    @Override public String modelName() { return "goldie"; }
    @Override public String texturePath() { return "textures/entity/fun/goldie.png"; }
    @Override public String glowPath() { return "textures/entity/fun/goldie_glow.png"; }
    @Override public void animate(Animator.Layer body, float age) { body.play(entityData.get(TAUNT) ? "taunt" : walkAnimation.speed() > .15f ? "walk" : "idle", age); }
}
