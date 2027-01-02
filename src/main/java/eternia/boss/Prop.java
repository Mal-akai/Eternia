package eternia.boss;

import eternia.model.Animated;
import eternia.model.Animator;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

/**
 * Something a boss sets down and players can smash: a grave, a nest, a totem. It stands still, takes a fixed number of
 * blows however strong they are, and is gone when its boss is. Its model is boss/&lt;id&gt; with the clip "idle".
 * Made by {@link BossSpec#prop}; what it does, its boss decides.
 */
public final class Prop extends Mob implements Animated {
    private UUID owner; private Boss boss; private int alone;
    private final String id; private final BossSpec.PropType kind;

    public Prop(EntityType<? extends Prop> type, Level level) {
        super(type, level); setNoAi(true); setPersistenceRequired(); id = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath(); kind = BossSpec.PROPS.get(id);
    }
    void own(Boss b) { boss = b; owner = b.getUUID(); }
    /** Its boss moves it: to this point, facing this way. */
    void glide(net.minecraft.world.phys.Vec3 to, float yaw) { setPos(to.x, to.y, to.z); setYRot(yaw); setYBodyRot(yaw); setYHeadRot(yaw); needsSync = true; }
    Boss owner() { if (boss == null && owner != null && level() instanceof ServerLevel w && w.getEntity(owner) instanceof Boss b) boss = b; return boss; }

    @Override public void tick() {
        super.tick(); setDeltaMovement(0, isNoGravity() ? 0 : getDeltaMovement().y, 0);
        if (!(level() instanceof ServerLevel w) || tickCount % 20 != 0) return;
        Boss b = owner(); alone = b == null || b.isRemoved() || b.isDeadOrDying() ? alone + 1 : 0; if (alone > 2) discard();
    }
    @Override public boolean hurtServer(ServerLevel w, DamageSource source, float amount) {
        if (isRemoved() || source.getEntity() instanceof Boss || !(source.getEntity() instanceof LivingEntity by) || amount < 1 || damageCooldownTime > 10) return false;
        damageCooldownTime = 20; hurtTime = hurtDuration = 10; if (owner() != null) owner().provoke(by);
        if (owner() != null && owner().touched(w, this, by)) { damageCooldownTime = 0; return true; }
        w.broadcastDamageEvent(this, source);
        var bits = new BlockParticleOption(ParticleTypes.BLOCK, kind.bits().get().defaultBlockState()); var sound = kind.bits().get().defaultBlockState().getSoundType();
        w.playSound(null, blockPosition(), sound.getBreakSound(), getSoundSource(), 1.4f, .7f);
        float left = getHealth() - getMaxHealth() / kind.blows(); boolean gone = left <= .01f;
        w.sendParticles(bits, getX(), getY() + getBbHeight() * .5, getZ(), gone ? 60 : 16, getBbWidth() * .4, getBbHeight() * .3, getBbWidth() * .4, .1);
        if (!gone) { setHealth(left); return true; }
        discard(); if (owner() != null && owner().isAlive()) owner().smashed(w, this, by);
        return true;
    }
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity other) { }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }

    @Override public String modelNamespace() { return "eternia"; }
    @Override public String modelName() { return "boss/" + id; }
    @Override public String texturePath() { return "textures/entity/boss/" + id + ".png"; }
    @Override public String glowPath() { return kind.glows() ? "textures/entity/boss/" + id + "_glow.png" : null; }
    @Override public void animate(Animator.Layer body, float ticks) { body.play("idle", ticks); }
}
