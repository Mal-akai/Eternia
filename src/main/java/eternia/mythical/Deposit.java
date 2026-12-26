package eternia.mythical;

import eternia.model.Animated;
import eternia.model.Animator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

/**
 * A Deposit: crystal Aurelith leaves standing in the ground. Each one earns it energy until it is broken (three blows
 * from anything) or withdrawn. Never saved, and it crumbles after a minute or once its owner is gone.
 */
public final class Deposit extends Mob implements Animated {
    static final int BLOWS = 3, LASTS = 1200;
    int blows;
    public Deposit(EntityType<? extends Deposit> type, Level level) { super(type, level); setNoAi(true); }

    @Override public void tick() {
        super.tick();
        setDeltaMovement(0, 0, 0);
        if (level() instanceof ServerLevel w && (tickCount > LASTS || tickCount % 40 == 0
            && w.getEntitiesOfClass(Aurelith.class, getBoundingBox().inflate(80), Entity::isAlive).isEmpty())) shatter(w);
    }
    @Override public boolean hurtServer(ServerLevel w, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) { shatter(w); return true; }
        if (source.getEntity() == null || source.getEntity() instanceof Aurelith || amount <= 0 || isRemoved()) return false;
        blows++;
        w.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, getSoundSource(), 1.2f, .7f + blows * .2f);
        if (blows >= BLOWS) shatter(w); else w.broadcastDamageEvent(this, source);
        return true;
    }
    void shatter(ServerLevel w) {
        w.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 1, getZ(), 24, .5, .8, .5, 2);
        w.playSound(null, blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, getSoundSource(), 1.4f, .6f);
        discard();
    }
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity other) { }
    @Override public boolean shouldBeSaved() { return false; }

    @Override public String modelNamespace() { return "eternia"; }
    @Override public String modelName() { return "mythical/gold_deposit"; }
    @Override public String texturePath() { return "textures/entity/mythical/gold_deposit.png"; }
    @Override public String glowPath() { return "textures/entity/mythical/gold_deposit_glow_3.png"; }
    @Override public float modelScale() { return 1.15f; }
    @Override public void animate(Animator.Layer body, float ticks) { body.play(ticks < 13 ? "grow" : "idle", ticks); }
}
