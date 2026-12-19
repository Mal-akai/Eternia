package eternia.creature;

import eternia.model.Animated;
import eternia.model.Animator;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Development stand-in for Dragonkind while it is ported: the placeholder dragon model and its full animation
 * set, walking and idling, biting when hurt. Not natural content; no spawning, drops or combat.
 * Summon with /summon eternia:graybox_dragon.
 */
public class GrayboxDragon extends PathfinderMob implements Animated {
    public GrayboxDragon(EntityType<? extends GrayboxDragon> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 120.0).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override public String modelNamespace() { return "eternia"; }
    @Override public String modelName() { return "graybox_dragon"; }
    @Override public String texturePath() { return "textures/entity/graybox_dragon.png"; }

    @Override
    public void animate(Animator.Layer body, float ageInTicks) {
        double dx = getX() - xo, dz = getZ() - zo;
        double speed = Math.sqrt(dx * dx + dz * dz);   // blocks per tick
        if (hurtTime > 0) { body.play("animation.dragon.bite", ageInTicks); body.speed(1f, ageInTicks); }
        else if (speed > 0.01) {
            body.play(speed > 0.18 ? "animation.dragon.run" : "animation.dragon.walk", ageInTicks);
            // Feet keep pace with the ground: authored stride covers roughly 0.1 blocks per tick at speed 1.
            body.speed((float) Math.max(0.5, Math.min(2.5, speed / 0.1)), ageInTicks);
        } else { body.play("animation.dragon.idle", ageInTicks); body.speed(1f, ageInTicks); }
    }
}
