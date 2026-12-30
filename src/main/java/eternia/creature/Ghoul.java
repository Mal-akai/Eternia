package eternia.creature;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A zombie that fed (docs/EVOLUTIONS.md). Its grave chill weakens the living, without immobilising them.
 */
public class Ghoul extends Beast implements Enemy {
    /** PROVISIONAL BALANCE: how long a claw holds, and how long the victim is safe from the next one. */
    static final int CHILL = 80, SAFE = 160;
    /** Kept on the victim, so a pack can't hold someone in turns. */
    private static final String SAFE_UNTIL = "eternia_ghoul_safe";

    public Ghoul(EntityType<? extends Beast> type, Level level) { super(type, level); }

    @Override protected void registerGoals() {
        super.registerGoals();
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, true));
    }

    @Override void carry(LivingEntity t) {
        super.carry(t);
        graveChill(this, t);
    }

    /** An undead claw briefly saps living strength. */
    public static void graveChill(LivingEntity by, LivingEntity t) {
        long now = by.level().getGameTime();
        if (now < t.getPersistentData().getLongOr(SAFE_UNTIL, 0L) || eternia.race.Undeath.is(t)) return;
        t.getPersistentData().putLong(SAFE_UNTIL, now + SAFE);
        t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, CHILL, 1), by);
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.HUSK_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.HUSK_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.HUSK_DEATH; }
    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(SoundEvents.ZOMBIE_STEP, 0.1f, 1.3f); }
    @Override public float getVoicePitch() { return 0.65f + random.nextFloat() * 0.1f; }
}
