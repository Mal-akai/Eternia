package eternia.creature;

import eternia.model.Animator;
import java.util.List;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Look sample of the dragon build system: the build decides size and shape, the element decides colours, skin and
 * the features it evolved for the place it lives.
 * It only wanders: no spawning, drops, combat or build stats until the designs are approved.
 *
 * /summon eternia:build_dragon ~ ~ ~ {Build:"reaver",Element:"ice"} picks one; anything left out is random.
 * Art comes from tools/generate_dragon_builds.py.
 */
public class BuildDragon extends GrayboxDragon {
    /** size: how large it stands. width, height: its hitbox in blocks at that size. */
    enum Build {
        TANK(1.6f, 3.6f, 3.4f), BLITZER(1.3f, 1.8f, 2.8f), REAVER(1.5f, 2.6f, 3.4f), POWERHOUSE(2.3f, 5.0f, 5.6f);
        final float size, width, height;
        Build(float size, float width, float height) { this.size = size; this.width = width; this.height = height; }
        String key() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
    static final List<String> ELEMENTS = List.of("fire", "ice", "light", "darkness", "air", "earth", "lightning", "water", "thunder", "acid", "psychic", "poison");

    private static final EntityDataAccessor<Integer> BUILD = SynchedEntityData.defineId(BuildDragon.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ELEMENT = SynchedEntityData.defineId(BuildDragon.class, EntityDataSerializers.INT);
    /** Individuals of one build differ a little in size. */
    private static final EntityDataAccessor<Float> GROWTH = SynchedEntityData.defineId(BuildDragon.class, EntityDataSerializers.FLOAT);

    public BuildDragon(EntityType<? extends BuildDragon> type, Level level) {
        super(type, level);
        if (!level.isClientSide()) {
            entityData.set(BUILD, random.nextInt(Build.values().length));
            entityData.set(ELEMENT, random.nextInt(ELEMENTS.size()));
            entityData.set(GROWTH, 0.9f + random.nextFloat() * 0.2f);
            refreshDimensions();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(BUILD, 0); data.define(ELEMENT, 0); data.define(GROWTH, 1f);
    }

    Build build() { return Build.values()[Mth.clamp(entityData.get(BUILD), 0, Build.values().length - 1)]; }
    String element() { return ELEMENTS.get(Mth.clamp(entityData.get(ELEMENT), 0, ELEMENTS.size() - 1)); }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putString("Build", build().key()); out.putString("Element", element()); out.putFloat("Growth", entityData.get(GROWTH));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        String wanted = in.getStringOr("Build", build().key());
        for (Build b : Build.values()) if (b.key().equals(wanted)) entityData.set(BUILD, b.ordinal());
        int element = ELEMENTS.indexOf(in.getStringOr("Element", element()));
        if (element >= 0) entityData.set(ELEMENT, element);
        entityData.set(GROWTH, Mth.clamp(in.getFloatOr("Growth", entityData.get(GROWTH)), 0.5f, 1.5f));
        refreshDimensions();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (BUILD.equals(key) || GROWTH.equals(key)) refreshDimensions();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return EntityDimensions.scalable(build().width, build().height).scale(entityData.get(GROWTH));
    }

    private String look() { return build().key() + "_" + element(); }
    /** A summoned sample stays until it is removed. */
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public String modelName() { return "dragon_build/" + look(); }
    @Override public String animationName() { return "graybox_dragon"; }
    @Override public String texturePath() { return "textures/entity/dragon_build/" + look() + ".png"; }
    @Override public String glowPath() { return "textures/entity/dragon_build/" + look() + "_glow.png"; }
    @Override public float modelScale() { return build().size * entityData.get(GROWTH); }

    @Override
    public void animate(Animator.Layer body, float ageInTicks) {
        if (isNoGravity() && hurtTime == 0) { body.play("animation.dragon.fly", ageInTicks); body.speed(1.3f / modelScale(), ageInTicks); }
        else super.animate(body, ageInTicks);
    }
}
