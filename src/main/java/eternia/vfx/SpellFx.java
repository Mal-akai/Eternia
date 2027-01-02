package eternia.vfx;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * A rendered spell effect (anime-style cast visuals, Noxys 20 Dec): a short-lived, untouchable entity the client draws
 * as solid glowing geometry (magic circles, energy spheres, shockwave rings, pillars, beams, flashes) instead of
 * particles. Never saved; removes itself when its life ends.
 */
public class SpellFx extends Entity {
    public static final int CIRCLE = 0, SPHERE = 1, RING = 2, PILLAR = 3, BEAM = 4, FLASH = 5, DOME = 6, SKY = 7, MIRROR = 8, WHITE_SKY = 9, WHITE_MIRROR = 10, WHITE_RING = 11, THE_ONE = 12, QUANTUM_CHARGE = 13, QUANTUM_RAIN = 14, QUANTUM_AURA = 15, QUANTUM_AFTERGLOW = 16;
    /** Quantum Rain ultimate pieces (Claude). */
    public static final int RAIN_SPARKLE = 90, RAIN_LANCE = 91;
    // Distinct, bounded power geometry: direction and dimensions are actual cast data.
    public static final int DART=17, LANCE=18, ARC=19, JET=20, STONE=21, EMBER=22, FAN=23, SLASH_FAN=24, SCAN_FAN=25,
        WAVE=26, FRACTURE=27, FROST=28, FLAME=29, CLOUD=30, VORTEX=31, MEND=32, BIND=33, SCAN=34, WARD=35,
        RUSH=36, DISPEL=37, METEOR=38, AURA=39, FADE=40, SHATTER=41, STRIKE=42, FIELD=43, MARK=44, IMBUE=45, RESONATE=46, STORM=47;
    /** A half-dragon's breath: style is a BreathStyle ordinal. Drawn by eternia.dragonkind.BreathView, like the dragons' own. */
    public static final int BREATH = 48;
    /** Whirlwinds and sky sights, drawn by {@link SkyFx}. For a rainbow, length is how many degrees its centre lies below the horizon. */
    public static final int TORNADO = 49, RAINBOW = 50, AURORA = 51, STARS = 52;
    /** The whole show of a Neutrino Bomb, from its middle: {@code size} is its circle, {@code length} how many blocks a tick its wall runs, {@code style} how many ticks it draws light in first ({@link NeutrinoFx}). */
    public static final int FRONT = 53;
    /** A shooting star on its way to this spot, and what happens when it gets there; drawn by {@link StarfallFx}. Its yaw is the way it flies. */
    public static final int FALLING_STAR = 54, STAR_IMPACT = 55;
    /** A pool of lava lying over the real ground, {@code size} blocks out from its middle; drawn by {@link LavaFx}. */
    public static final int MOLTEN = 56;
    /** A marked place on the ground, {@code size} blocks out: where a blow will land or what a power covers. One that lasts up to 6 seconds fills up until its time is over. No sigils: those belong to spells. */
    public static final int ZONE = 57;
    /** A marked way on the ground, {@code length} long and {@code size} to each side, with arrow heads running along it. */
    public static final int PATH = 58;
    /** A real cord, {@code size} thick: silk, string, a bandage, a tongue. Lit by the world, it does not glow. */
    public static final int CORD = 59;
    /** What marks a present: a soft warm light at its foot, paper scraps drifting round it, small stars. */
    public static final int GIFT = 60;
    /** Paper scraps and curled ribbons thrown up that flutter down; {@code length} is how many scraps. */
    public static final int PARTY = 61;
    /** Client: the lie of the land under molten ground. */
    float[] ground;
    /** Client: the camera has shaken for it. */
    boolean felt;
    /** Where a shooting star is, seen from its landing place, this many ticks before it lands. */
    public static Vec3 starPath(float yaw, float left) {
        double a = Math.toRadians(yaw);
        return new Vec3(Math.sin(a) * left * .95, left * .85, -Math.cos(a) * left * .95);
    }

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, "eternia");
    public static final DeferredHolder<EntityType<?>, EntityType<SpellFx>> TYPE = ENTITIES.register("spell_fx", () ->
        EntityType.Builder.<SpellFx>of(SpellFx::new, MobCategory.MISC).sized(0.2f, 0.2f).noSave().fireImmune().clientTrackingRange(10).updateInterval(20)
            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("eternia", "spell_fx"))));

    static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(SpellFx.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(SpellFx.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(SpellFx.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(SpellFx.class, EntityDataSerializers.FLOAT);
    /** The element (Vfx.Theme ordinal) whose signature the effect draws, e.g. its barrier; -1 = none. */
    static final EntityDataAccessor<Integer> STYLE = SynchedEntityData.defineId(SpellFx.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(SpellFx.class, EntityDataSerializers.FLOAT);

    public SpellFx(EntityType<? extends SpellFx> type, Level level) { super(type, level); noPhysics = true; setNoGravity(true); }

    public static void register(IEventBus bus) { ENTITIES.register(bus); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(KIND, 0); b.define(COLOR, 0xffffffff); b.define(LIFE, 20); b.define(SIZE, 1f); b.define(LENGTH, 0f); b.define(STYLE, -1); }

    public int kind() { return entityData.get(KIND); }
    public int color() { return entityData.get(COLOR); }
    public int life() { return entityData.get(LIFE); }
    public float size() { return entityData.get(SIZE); }
    public float length() { return entityData.get(LENGTH); }
    public int style() { return entityData.get(STYLE); }

    /**
     * Spawns one effect. {@code dir} (may be null) aims beams; {@code length} is the beam length. The element decides what it
     * is made of (a beam of light, running water, rushing air, lightning) and what it leaves where it hits, so name the one
     * that fits the thing it comes from. docs/EFFECT_RULES.md says which.
     */
    public static SpellFx spawn(ServerLevel level, Vec3 at, int kind, int rgb, float size, int life, Vec3 dir, float length, eternia.power.Vfx.Theme element) {
        return spawn(level, at, kind, rgb, size, life, dir, length, element.ordinal());
    }
    /** {@code style} is an element's ordinal; for the set pieces it can be something else, or -1. */
    public static SpellFx spawn(ServerLevel level, Vec3 at, int kind, int rgb, float size, int life, Vec3 dir, float length, int style) {
        var fx = new SpellFx(TYPE.get(), level);
        fx.setPos(at.x, at.y, at.z);
        fx.entityData.set(KIND, kind);
        fx.entityData.set(COLOR, 0xff000000 | rgb);
        fx.entityData.set(SIZE, size);
        fx.entityData.set(LIFE, life);
        fx.entityData.set(LENGTH, length);
        fx.entityData.set(STYLE, style);
        if (dir != null && dir.lengthSqr() > 1e-6) {
            Vec3 d = dir.normalize();
            fx.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
            fx.setXRot((float) Math.toDegrees(-Math.asin(d.y)));
        }
        level.addFreshEntity(fx);
        return fx;
    }

    @Override public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount > life() + 2) discard();
    }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override public boolean isPickable() { return false; }
    /** Effects are tiny entities but draw huge shapes (skies, giants, pillars): draw them from far away too. */
    @Override public boolean shouldRenderAtSqrDistance(double distanceSqr) { return distanceSqr < 256 * 256; }
    @Override public boolean isPushable() { return false; }
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) { }
    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) { }
}
