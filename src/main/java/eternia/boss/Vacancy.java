package eternia.boss;

import eternia.model.Animated;
import eternia.model.Animator;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * An empty home. Rentfree brings two and moves into the nearest when its own breaks, so smashing them first is half the
 * fight. The Mobile Home item puts one round a player for a moment: that one follows its wearer and cannot be hurt.
 */
public final class Vacancy extends Mob implements Animated {
    private static final EntityDataAccessor<Integer> HOME = SynchedEntityData.defineId(Vacancy.class, EntityDataSerializers.INT);
    /** The entity id of the player inside, plus one. */
    private static final EntityDataAccessor<Integer> WEARER = SynchedEntityData.defineId(Vacancy.class, EntityDataSerializers.INT);
    /** How much it takes to smash one. */
    static final double SOLID = 32;
    private int left, lonely;

    public Vacancy(EntityType<? extends Vacancy> type, Level level) { super(type, level); setNoAi(true); setPersistenceRequired(); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(HOME, 1); b.define(WEARER, 0); }
    Home home() { return Home.of(entityData.get(HOME)); }
    void home(Home h) { entityData.set(HOME, h.ordinal()); }
    /** Whoever is inside, if anyone. */
    Entity wearer() { int id = entityData.get(WEARER); return id == 0 ? null : level().getEntity(id - 1); }
    boolean worn() { return entityData.get(WEARER) != 0; }
    void wear(LivingEntity who, int ticks) { entityData.set(WEARER, who.getId() + 1); left = ticks; follow(who); }
    private void follow(Entity who) { snapTo(who.getX(), who.getY(), who.getZ(), yBodyRot, 0); }

    @Override public void tick() {
        super.tick();
        setDeltaMovement(0, 0, 0);
        Entity who = wearer();
        if (who != null) follow(who);
        if (!(level() instanceof ServerLevel w)) return;
        if (worn()) { if (--left <= 0 || who == null || !who.isAlive()) shatter(w); return; }
        // Nobody has been house hunting here for half a minute: it goes back to being sand.
        if (tickCount % 40 == 0) { lonely = w.getEntitiesOfClass(Rentfree.class, getBoundingBox().inflate(64), Entity::isAlive).isEmpty() ? lonely + 1 : 0; if (lonely > 15) shatter(w); }
    }

    @Override public boolean hurtServer(ServerLevel w, DamageSource source, float amount) {
        if (worn() || source.getEntity() instanceof Rentfree) return false;
        boolean hit = super.hurtServer(w, source, amount);
        if (hit && source.getEntity() instanceof LivingEntity by) for (Rentfree r : w.getEntitiesOfClass(Rentfree.class, getBoundingBox().inflate(48), Entity::isAlive)) r.provoke(by);
        if (hit && !isRemoved()) w.playSound(null, blockPosition(), SoundEvents.DECORATED_POT_HIT, getSoundSource(), 1.5f, .6f);
        return hit;
    }
    /** It never dies like a creature, so nobody earns a soul for breaking a teapot. */
    @Override public void setHealth(float value) {
        if (value <= 0 && level() instanceof ServerLevel w && !isRemoved()) shatter(w); else super.setHealth(value);
    }
    void shatter(ServerLevel w) { debris(w, this, home(), 60); discard(); }
    static void debris(ServerLevel w, Entity at, Home home, int count) {
        Block b = home == Home.BELL ? Blocks.GOLD_BLOCK : home == Home.TEAPOT ? Blocks.QUARTZ_BLOCK : Blocks.OAK_PLANKS;
        w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, b.defaultBlockState()), at.getX(), at.getY() + 1.6, at.getZ(), count, 1, 1, 1, .2);
        w.playSound(null, at.blockPosition(), home == Home.BELL ? SoundEvents.ANVIL_LAND : home == Home.TEAPOT ? SoundEvents.GLASS_BREAK : SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, at.getSoundSource(), 1.5f, .7f);
    }

    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity other) { }
    @Override public boolean isPickable() { return !worn(); }
    @Override public boolean isAttackable() { return !worn(); }
    @Override public boolean shouldBeSaved() { return !worn() && super.shouldBeSaved(); }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) { super.addAdditionalSaveData(out); out.putInt("Home", home().ordinal()); }
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) { super.readAdditionalSaveData(in); home(Home.of(in.getIntOr("Home", 1))); }

    @Override public String modelNamespace() { return "eternia"; }
    @Override public String modelName() { return "boss/vacancy"; }
    @Override public String texturePath() { return "textures/entity/boss/vacancy.png"; }
    @Override public String glowPath() { return "textures/entity/boss/vacancy_glow.png"; }
    /** Big enough to go round whoever is inside, a dragon too, so everyone sees that they are safe. */
    @Override public float modelScale() { if (!worn()) return 1; Entity who = wearer(); return .85f + (who == null ? 0 : Math.max(0, who.getBbWidth() - .6f) * .8f); }
    @Override public void animate(Animator.Layer body, float ticks) { body.play(home() == Home.NONE ? "cottage" : home().id, ticks); }
}
