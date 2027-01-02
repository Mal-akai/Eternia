package eternia.fun;

import eternia.model.Animated;
import eternia.model.Animator;
import eternia.vfx.SpellFx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A present that floats down on three balloons. Touch it, click it or hit it: it bursts into confetti and prizes. */
public final class Present extends LivingEntity implements Animated {
    static final int STAY = 20 * 180;
    boolean first;
    private int age;
    private Entity light;

    public Present(EntityType<? extends Present> type, Level level) { super(type, level); setNoGravity(true); }

    static boolean send(ServerPlayer p, boolean first) {
        var l = (ServerLevel) p.level();
        BlockPos at = Fun.ground(p, 5, 9);
        var g = at == null ? null : Fun.PRESENT.get().create(l, EntitySpawnReason.EVENT);
        if (g == null) return false;
        g.first = first;
        g.snapTo(at.getX() + .5, at.getY() + 11, at.getZ() + .5, 0, 0);
        l.addFreshEntity(g);
        g.light = SpellFx.spawn(l, Vec3.atBottomCenterOf(at), SpellFx.GIFT, 0xffd75e, 1.5f, STAY, null, 0, eternia.power.Vfx.Theme.LIGHT);
        Fun.sound(l, p.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 1.4f, 1.5f);
        Fun.cheer(p, "SPECIAL DELIVERY!", "A present for you! {+Go and pop it!}", 0x6bb4e4);
        return true;
    }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel l)) return;
        age++;
        if (age % 6 == 0) l.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 1.4, getZ(), 2, .5, .8, .5, .4);
        if (age % 20 == 10 && !onGround()) l.sendParticles(ParticleTypes.FIREWORK, getX(), getY() + .6, getZ(), 3, .3, .2, .3, .02);   // something to look up at while it floats down
        if (age % 30 == 0) playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.3f);
        if (age > 20) for (var p : l.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(.3), Fun::playing)) { open(l, p); return; }
        if (age >= STAY) { l.sendParticles(ParticleTypes.POOF, getX(), getY() + .5, getZ(), 15, .4, .4, .4, .05); discard(); }
    }

    /** Down slowly, whatever hits it; it only ever moves straight down. */
    @Override public void travel(Vec3 input) { if (!level().isClientSide()) { setDeltaMovement(0, -.09, 0); move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement()); } }

    void open(ServerLevel l, ServerPlayer p) {
        if (isRemoved()) return;
        Vec3 at = position().add(0, .8, 0);
        Fun.fountain(l, at, Fun.loot(l, p, first ? "first_present" : "present"), .4);
        Fun.confetti(l, at, 150);
        Fun.pop(l, at);
        Fun.cheer(p, "SURPRISE!", first ? "You got a {+Gobbler}! **Put it down** and feed it a **Lucky Token**." : "{+Grab your prizes!}", 0xec6e57);
        discard();
    }

    @Override public void remove(RemovalReason why) { if (light != null) light.discard(); super.remove(why); }
    @Override public boolean hurtServer(ServerLevel l, DamageSource src, float amount) {
        if (src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) { discard(); return true; }
        if (src.getEntity() instanceof ServerPlayer p && Fun.playing(p)) { open(l, p); return true; }
        return false;
    }
    @Override public InteractionResult interact(Player player, InteractionHand hand, Vec3 where) {
        if (player instanceof ServerPlayer p && Fun.playing(p)) open((ServerLevel) level(), p);
        return InteractionResult.SUCCESS;
    }
    @Override public boolean isPushable() { return false; }
    @Override public boolean causeFallDamage(double distance, float scale, DamageSource src) { return false; }
    @Override public ItemStack getItemBySlot(EquipmentSlot slot) { return ItemStack.EMPTY; }
    @Override public void setItemSlot(EquipmentSlot slot, ItemStack stack) { }
    @Override public HumanoidArm getMainArm() { return HumanoidArm.RIGHT; }

    @Override public String modelNamespace() { return "eternia"; }
    @Override public String modelName() { return "present"; }
    @Override public String texturePath() { return "textures/entity/fun/present.png"; }
    @Override public void animate(Animator.Layer body, float age) { body.play(onGround() && (int) age % 60 < 12 ? "wiggle" : "idle", age); }
}
