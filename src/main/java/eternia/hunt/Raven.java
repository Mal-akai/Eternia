package eternia.hunt;

import eternia.model.Animated;
import eternia.model.Animator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The bird itself: sits on its owner's shoulder, flies off with a scroll, or flies in with a parcel. It only shows what
 * {@link Ravens} knows, so losing it loses nothing. On purpose not a LivingEntity: no skill, monster or blow can aim at it.
 */
public final class Raven extends Entity implements Animated {
    static final int PERCH = 0, GO = 1, COME = 2, STATION = 3;
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(Raven.class, EntityDataSerializers.INT), MODE = SynchedEntityData.defineId(Raven.class, EntityDataSerializers.INT);
    /** Ticks since the mode last changed. */
    int age;
    private Vec3 heading = Vec3.ZERO;

    public Raven(EntityType<? extends Raven> type, Level level) { super(type, level); noPhysics = true; setNoGravity(true); }

    static Raven spawn(ServerPlayer p, int mode) {
        var l = (ServerLevel) p.level();
        var r = new Raven(Ravens.RAVEN.get(), l);
        r.entityData.set(OWNER, p.getId());
        r.entityData.set(MODE, mode);
        Vec3 at = perch(p, 1);
        // Out of the sky in front of its owner, where they can see it coming.
        if (mode == COME) { double turn = Math.toRadians(p.getYRot()); at = at.add(-Math.sin(turn) * 20, 11, Math.cos(turn) * 20); }
        r.snapTo(at.x, at.y, at.z, p.yBodyRot, 0);
        l.addFreshEntity(r);
        return r;
    }

    /** A decorative Guild bird, independent of all player quest and delivery data. */
    public static void station(ServerLevel l,double x,double y,double z) {
        var room=new net.minecraft.world.phys.AABB(x-1,y-1,z-1,x+1,y+1,z+1);
        if(!l.getEntitiesOfClass(Raven.class,room,r->r.mode()==STATION).isEmpty())return;
        var r=new Raven(Ravens.RAVEN.get(),l);
        r.entityData.set(MODE,STATION);
        r.snapTo(x,y,z,180,0);
        l.addFreshEntity(r);
    }
    int mode() { return entityData.get(MODE); }
    Player owner() { return level().getEntity(entityData.get(OWNER)) instanceof Player p ? p : null; }

    void leave() {
        if (!(owner() instanceof ServerPlayer p)) return;
        entityData.set(MODE, GO);
        age = 0;
        double turn = Math.toRadians(p.getYRot() + 20);
        heading = new Vec3(-Math.sin(turn), 0, Math.cos(turn));
        caw(1f);
        ((ServerLevel) level()).sendParticles(ParticleTypes.WITCH, getX(), getY() + .3, getZ(), 12, .2, .2, .2, 0);
    }

    void caw(float pitch) { level().playSound(null, getX(), getY(), getZ(), SoundEvents.PARROT_AMBIENT, SoundSource.PLAYERS, 1f, .62f * pitch); }

    /** Where it sits at this moment of the frame: the right shoulder, or beside someone who swims, crawls or glides. */
    static Vec3 perch(Player p, float partial) {
        Vec3 at = p.getPosition(partial);
        double turn = Math.toRadians(Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot)), size = p.getScale();
        boolean flat = beside(p);
        double side = flat ? 1.1 : .42, up = flat ? .7 : p.isCrouching() ? 1.12 : p.isPassenger() ? 1.38 : 1.4;
        return at.add(-Math.cos(turn) * side * size, up * size, -Math.sin(turn) * side * size);
    }
    static boolean beside(Player p) { return p.isFallFlying() || p.isVisuallySwimming() || p.isSleeping(); }

    @Override public void tick() {
        super.tick();
        age++;
        if(mode()==STATION)return;
        var p = owner();
        if (level() instanceof ServerLevel l) {
            if (!(p instanceof ServerPlayer sp) || p.isRemoved() || p.level() != l) { discard(); return; }
            serverTick(l, sp);
        } else if (mode() == PERCH && p != null) {
            interpolationHandler.cancel();
            sit(p);
        } else if (interpolationHandler.hasActiveInterpolation()) interpolationHandler.interpolate();
    }

    private void sit(Player p) { setPos(perch(p, 1)); setYRot(p.yBodyRot); setXRot(0); }

    private void serverTick(ServerLevel l, ServerPlayer p) {
        if (mode() == PERCH) { sit(p); return; }
        if (age % 2 == 0) l.sendParticles(ParticleTypes.ENCHANT, getX(), getY() + .3, getZ(), 2, .15, .15, .15, .1);
        if (age % 9 == 0) l.playSound(null, getX(), getY(), getZ(), SoundEvents.PARROT_FLY, SoundSource.PLAYERS, .8f, .7f);
        if (mode() == GO) {
            face(heading.scale(.2 + age * .012).add(0, .2, 0));
            if (age >= 55) { l.sendParticles(ParticleTypes.WITCH, getX(), getY(), getZ(), 25, .3, .3, .3, 0); discard(); }
            return;
        }
        Vec3 to = perch(p, 1).subtract(position());
        double far = to.length(), speed = Math.max(Mth.clamp(far * .09, .28, .7), p.getKnownMovement().length() + .3);
        // Far too slow for this owner, or a teleport in between: it is magic, it is simply there.
        if (far <= speed || age > 140 || far > 64) {
            sit(p);
            entityData.set(MODE, PERCH);
            age = 0;
            Ravens.landed(p, this);
        } else face(to.scale(speed / far));
    }

    private void face(Vec3 step) {
        setPos(position().add(step));
        if (step.horizontalDistanceSqr() > 1e-5) setYRot((float) Math.toDegrees(Math.atan2(-step.x, step.z)));
    }

    @Override protected InterpolationHandler createInterpolationHandler() { return LinearInterpolationHandler.create(this, 3); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(OWNER, 0); b.define(MODE, PERCH); }
    @Override protected void readAdditionalSaveData(ValueInput in) {}
    @Override protected void addAdditionalSaveData(ValueOutput out) {}
    @Override public boolean hurtServer(ServerLevel l, DamageSource src, float amount) {
        if (src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) discard();
        return false;
    }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean ignoreExplosion(net.minecraft.world.level.Explosion e) { return true; }

    @Override public String modelNamespace() { return "eternia"; }
    @Override public String modelName() { return "raven"; }
    @Override public String texturePath() { return "textures/entity/raven/raven.png"; }
    @Override public String glowPath() { return "textures/entity/raven/raven_glow.png"; }
    @Override public float modelScale() { return .72f; }
    @Override public void animate(Animator.Layer body, float ticks) {
        var p = owner();
        body.play(mode() == COME ? "fly_parcel" : mode() == GO ? "fly_scroll" : p != null && beside(p) && !p.isSleeping() ? "fly_free" : "perch", ticks);
    }
}
