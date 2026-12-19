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
 * Development creature that exercises Eternia's model engine in game: an idle loop, a bite when hurt, and a
 * debug texture that colours every face by direction (north red, east green, south blue, west yellow,
 * up white, down grey). Summon with /summon eternia:rig_test. Not natural content; no drops, no spawning.
 */
public class RigTest extends PathfinderMob implements Animated {
    public RigTest(EntityType<? extends RigTest> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.MOVEMENT_SPEED, 0.22);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override public String modelNamespace() { return "eternia"; }
    @Override public String modelName() { return "rig_test"; }
    @Override public String texturePath() { return "textures/entity/rig_test.png"; }
    @Override public float modelScale() { return 1.5f; }

    @Override
    public void animate(Animator.Layer body, float ageInTicks) {
        body.play(hurtTime > 0 ? "bite" : "idle", ageInTicks);
    }
}
