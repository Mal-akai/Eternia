package eternia.creature;

import eternia.power.Status;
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
 * A zombie that fed (docs/EVOLUTIONS.md). Its claws paralyse as in D&D, but never twice in a row: the victim always
 * gets time to answer.
 */
public class Ghoul extends Beast implements Enemy {
    /** PROVISIONAL BALANCE: how long a claw holds, and how long the victim is safe from the next one. */
    static final int HOLD = 30, SAFE = 200;
    /** Kept on the victim, so a pack can't hold someone in turns. */
    private static final String SAFE_UNTIL = "eternia_ghoul_safe";

    public Ghoul(EntityType<? extends Beast> type, Level level) { super(type, level); }

    @Override protected void registerGoals() {
        super.registerGoals();
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, true));
    }

    @Override void carry(LivingEntity t) {
        super.carry(t);
        hold(this, t);
    }

    /** A claw that paralyses, a creature's or a player's. */
    public static void hold(LivingEntity by, LivingEntity t) {
        long now = by.level().getGameTime();
        if (now < t.getPersistentData().getLongOr(SAFE_UNTIL, 0L) || eternia.race.Undeath.is(t)) return;
        t.getPersistentData().putLong(SAFE_UNTIL, now + SAFE);
        t.addEffect(new MobEffectInstance(Status.PARALYSIS, HOLD, 0), by);
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.HUSK_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.HUSK_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.HUSK_DEATH; }
    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(SoundEvents.ZOMBIE_STEP, 0.1f, 1.3f); }
    @Override public float getVoicePitch() { return 0.65f + random.nextFloat() * 0.1f; }
}
