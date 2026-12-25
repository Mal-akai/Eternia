package eternia.creature;

import eternia.model.Animator;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Look sample of a heavy, rock-plated fire dragon on the shared dragon rig, so every dragon animation fits it.
 * It only wanders and bites back in animation: no spawning, drops, combat or tank stats until the design is approved.
 * Summon with /summon eternia:slagback_dragon. Art comes from tools/generate_slagback.py.
 */
public class SlagbackDragon extends GrayboxDragon {
    static final float SCALE = 1.6f;

    public SlagbackDragon(EntityType<? extends SlagbackDragon> type, Level level) { super(type, level); }

    /** A summoned sample stays until it is removed. */
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public String modelName() { return "slagback_dragon"; }
    @Override public String texturePath() { return "textures/entity/slagback_dragon.png"; }
    @Override public String glowPath() { return "textures/entity/slagback_dragon_glow.png"; }
    @Override public float modelScale() { return SCALE; }

    @Override
    public void animate(Animator.Layer body, float ageInTicks) {
        if (isNoGravity() && hurtTime == 0) { body.play("animation.dragon.fly", ageInTicks); body.speed(0.8f, ageInTicks); }
        else super.animate(body, ageInTicks);
    }
}
