package eternia.mythical;

import eternia.model.Animated;
import eternia.model.Animator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

/** The ribs Pindrop sends up out of the ground. Only a look: they do their harm in {@link Pindrop}, touch no block, cannot be hit and are gone in two seconds. */
public final class RibCage extends Mob implements Animated {
    static final int LASTS = 40;
    public RibCage(EntityType<? extends RibCage> type, Level level) { super(type, level); setNoAi(true); noPhysics = true; setNoGravity(true); setPermanentlyInvulnerable(true); }
    @Override public void tick() { super.tick(); setDeltaMovement(0, 0, 0); if (!level().isClientSide() && tickCount > LASTS) discard(); }
    @Override public boolean hurtServer(ServerLevel w, DamageSource source, float amount) { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity other) { }
    @Override public boolean shouldBeSaved() { return false; }

    @Override public String modelNamespace() { return "eternia"; }
    @Override public String modelName() { return "mythical/rib_cage"; }
    @Override public String texturePath() { return "textures/entity/mythical/rib_cage.png"; }
    @Override public void animate(Animator.Layer body, float ticks) { body.play("snap", ticks); }
}
