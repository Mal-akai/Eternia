package eternia.death;

import eternia.model.Animated;
import eternia.model.Animator;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The hunter of the Soul Run. It has no mind of its own: {@link SoulRun} moves it, and it can neither hurt nor be hurt. */
public final class Reaper extends LivingEntity implements Animated {
    static final DeferredHolder<EntityType<?>, EntityType<Reaper>> TYPE = Death.ENTITIES.register("reaper", () ->
        EntityType.Builder.<Reaper>of(Reaper::new, MobCategory.MISC).sized(.8f, 2.4f).noSave().noSummon().fireImmune().clientTrackingRange(10).updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE, Death.id("reaper"))));
    private static final EntityDataAccessor<Boolean> HUNTING = SynchedEntityData.defineId(Reaper.class, EntityDataSerializers.BOOLEAN);

    public Reaper(EntityType<? extends Reaper> type, Level level) { super(type, level); setNoGravity(true); noPhysics = true; }

    void hunting(boolean on) { entityData.set(HUNTING, on); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(HUNTING, false); }
    @Override public void tick() { noPhysics = true; super.tick(); if (!level().isClientSide() && tickCount > SoulRun.READY + SoulRun.LIMIT + 200) discard(); }
    @Override public void travel(Vec3 input) { }
    @Override public boolean hurtServer(ServerLevel l, DamageSource src, float amount) { if (src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) discard(); return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isPickable() { return false; }
    @Override protected void pushEntities() { }
    @Override public ItemStack getItemBySlot(EquipmentSlot slot) { return ItemStack.EMPTY; }
    @Override public void setItemSlot(EquipmentSlot slot, ItemStack stack) { }
    @Override public HumanoidArm getMainArm() { return HumanoidArm.RIGHT; }

    @Override public String modelNamespace() { return "eternia"; }
    @Override public String modelName() { return "reaper"; }
    @Override public String texturePath() { return "textures/entity/death/reaper.png"; }
    @Override public String glowPath() { return "textures/entity/death/reaper_glow.png"; }
    @Override public float modelScale() { return 1.35f; }
    @Override public void animate(Animator.Layer body, float age) { body.play(entityData.get(HUNTING) ? "chase" : "wait", age); }
}
