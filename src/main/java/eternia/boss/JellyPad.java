package eternia.boss;

import eternia.model.Animated;
import eternia.model.Animator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A round of jelly that floats where it is put. It can be stood on, and whoever lands on it is thrown up, unless they sneak. */
public final class JellyPad extends Mob implements Animated {
    static final int LASTS = 400;
    private int left = LASTS;
    public JellyPad(EntityType<? extends JellyPad> type, Level level) { super(type, level); setNoAi(true); setNoGravity(true); }

    static JellyPad put(ServerLevel w, Vec3 at, int lasts) {
        JellyPad p = SeaBosses.JELLY_PAD.get().create(w, EntitySpawnReason.EVENT); if (p == null) return null;
        p.left = lasts; p.snapTo(at.x, at.y, at.z, 0, 0); w.addFreshEntity(p); w.playSound(null, p.blockPosition(), SoundEvents.SLIME_BLOCK_PLACE, p.getSoundSource(), 1.2f, .8f); return p;
    }
    private AABB top() { AABB b = getBoundingBox(); return new AABB(b.minX, b.maxY - .15, b.minZ, b.maxX, b.maxY + .35, b.maxZ); }
    /** Whether this one stands on jelly. */
    static boolean under(Entity e) { return !e.level().getEntitiesOfClass(JellyPad.class, e.getBoundingBox().inflate(.3, .6, .3), p -> p.top().intersects(e.getBoundingBox())).isEmpty(); }

    @Override public void tick() {
        super.tick(); setDeltaMovement(Vec3.ZERO);
        if (!(level() instanceof ServerLevel w)) return;
        if (--left <= 0) { w.sendParticles(ParticleTypes.ITEM_SLIME, getX(), getY() + .3, getZ(), 24, .8, .2, .8, .05); w.playSound(null, blockPosition(), SoundEvents.SLIME_BLOCK_BREAK, getSoundSource(), 1, 1); discard(); return; }
        for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, top(), e -> !(e instanceof JellyPad) && !(e instanceof Boss) && !e.isSpectator() && e.isAlive())) {
            e.resetFallDistance();
            if (e.isShiftKeyDown() || !e.onGround() || e.getY() < getBoundingBox().maxY - .2) continue;
            e.setDeltaMovement(e.getDeltaMovement().multiply(1.1, 0, 1.1)); Boss.shove(e, new Vec3(0, .92, 0)); w.playSound(null, blockPosition(), SoundEvents.SLIME_JUMP, getSoundSource(), 1, 1.2f);
        }
    }
    @Override public boolean canBeCollidedWith(Entity other) { return !(other instanceof Boss); }
    @Override public boolean hurtServer(ServerLevel w, DamageSource source, float amount) { if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) discard(); return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushedByFluid(net.neoforged.neoforge.fluids.FluidType type) { return false; }
    @Override protected void doPush(Entity other) { }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public String modelNamespace() { return "eternia"; }
    @Override public String modelName() { return "boss/jellypad"; }
    @Override public String texturePath() { return "textures/entity/boss/jellypad.png"; }
    @Override public String glowPath() { return "textures/entity/boss/jellypad_glow.png"; }
    @Override public void animate(Animator.Layer body, float ticks) { body.play("idle", ticks); }
}
