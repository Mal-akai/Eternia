package eternia.boss;

import eternia.model.Animated;
import eternia.model.Animator;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Somebody who works for a boss: a penguin guard, a rolling ball of snow. It has no mind of its own, its boss moves it. */
public final class Minion extends Mob implements Animated {
    /** A boss that has such help. */
    interface Chief {
        /** One tick of one of them. */
        void command(ServerLevel w, Minion m);
        /** Somebody struck one of them. */
        void struck(ServerLevel w, Minion m, LivingEntity by, float amount);
    }
    private static final EntityDataAccessor<Integer> POSE = SynchedEntityData.defineId(Minion.class, EntityDataSerializers.INT);
    private static final String[] POSES = {"idle", "walk", "slide"};
    /** Those that can do more than walk and slide. */
    private static final java.util.Map<String, String[]> MORE = java.util.Map.of("krakarm", new String[]{"idle", "slam", "hold"}, "boris", new String[]{"idle", "walk", "bite", "pounce", "curtain", "crouch", "dash", "stunned"}, "bombshell", new String[]{"idle", "walk", "slide"});
    private final String id; private Boss boss; private int left = 1200;
    /** For its boss: what it is doing, for how many ticks more, where to, and how much it still takes. */
    int job, ticks, blows; Vec3 heading = Vec3.ZERO; final java.util.Set<java.util.UUID> hit = new java.util.HashSet<>();

    public Minion(EntityType<? extends Minion> type, Level level) { super(type, level); setNoAi(true); id = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath(); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(POSE, 0); }
    void pose(int p) { entityData.set(POSE, p); }

    /** Sets one down. Without a boss it only lasts for so many ticks. */
    static Minion put(ServerLevel w, EntityType<Minion> type, Boss by, Vec3 at, int lasts) {
        Minion m = type.create(w, EntitySpawnReason.EVENT); if (m == null) return null;
        m.boss = by; m.left = lasts; m.snapTo(at.x, at.y, at.z, by == null ? 0 : by.getYRot(), 0); w.addFreshEntity(m); return m;
    }
    static List<Minion> of(ServerLevel w, Boss b) { return w.getEntitiesOfClass(Minion.class, new AABB(b.blockPosition()).inflate(64), m -> m.isAlive() && m.boss == b); }
    Boss boss() { return boss; }

    @Override public void tick() {
        super.tick(); if (!(level() instanceof ServerLevel w)) return;
        if (--left <= 0 || boss != null && (boss.isRemoved() || boss.isDeadOrDying())) { w.sendParticles(net.minecraft.core.particles.ParticleTypes.SNOWFLAKE, getX(), getY() + .6, getZ(), 20, .4, .5, .4, .05); discard(); return; }
        if (ticks > 0) ticks--;
        if (boss instanceof Chief c) c.command(w, this);
        // Without a mind nothing else carries it.
        if (!isNoGravity()) setDeltaMovement(getDeltaMovement().add(0, -.08, 0)); move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement()); setDeltaMovement(getDeltaMovement().multiply(.6, .98, .6));
    }
    /** Straight on for one tick. */
    void run(double speed) { setDeltaMovement(heading.x * speed, getDeltaMovement().y, heading.z * speed); look(heading); }
    void look(Vec3 to) { if (to.horizontalDistanceSqr() < 1e-4) return; float y = (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90; setYRot(y); setYBodyRot(y); setYHeadRot(y); }

    @Override public boolean hurtServer(ServerLevel w, DamageSource source, float amount) {
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) { discard(); return true; }
        if (isRemoved() || source.getEntity() instanceof Boss || !(source.getEntity() instanceof LivingEntity by) || amount < 1 || damageCooldownTime > 10 || boss == null) return false;
        damageCooldownTime = 20; hurtTime = hurtDuration = 10; w.broadcastDamageEvent(this, source); boss.provoke(by); if (boss instanceof Chief c) c.struck(w, this, by, amount); return true;
    }
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity other) { }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean causeFallDamage(double fall, float by, DamageSource source) { return false; }
    @Override public String modelNamespace() { return "eternia"; }
    @Override public String modelName() { return "boss/" + id; }
    @Override public String texturePath() { return "textures/entity/boss/" + id + ".png"; }
    @Override public String glowPath() { return "textures/entity/boss/" + id + "_glow.png"; }
    @Override public void animate(Animator.Layer body, float ticks) { body.play(id.equals("snowball") && entityData.get(POSE) > 0 ? "walk" : MORE.getOrDefault(id, POSES)[entityData.get(POSE)], ticks); }
}
