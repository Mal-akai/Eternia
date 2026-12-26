package eternia.mythical;

import eternia.combat.Anatomy;
import eternia.model.Animated;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * A mythical beast: a one-of-a-kind creature with an absurd amount of magical energy (GOD/Noxys, 26 Dec 2026).
 * Everything the beasts share lives here: the energy they carry (0 to 100, which is also how brightly they shine), two
 * boss bars, separate hit boxes for the parts that stick out of the main one, and the promise that a world only ever
 * has one of each ({@link Ledger}).
 */
public abstract class MythicalBeast extends Monster implements Animated {
    private static final EntityDataAccessor<Float> ENERGY = SynchedEntityData.defineId(MythicalBeast.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(MythicalBeast.class, EntityDataSerializers.INT);

    protected final ServerBossEvent life = bar(BossEvent.BossBarColor.YELLOW), store = bar(BossEvent.BossBarColor.PURPLE);
    private final Part[] parts;

    protected MythicalBeast(EntityType<? extends MythicalBeast> type, Level level) {
        super(type, level);
        parts = parts();   // each part takes the next entity id, which setId repeats on the client
        life.setName(getDisplayName());
        setPersistenceRequired();
    }

    private static ServerBossEvent bar(BossEvent.BossBarColor colour) {
        return new ServerBossEvent(UUID.randomUUID(), Component.empty(), colour, BossEvent.BossBarOverlay.PROGRESS);
    }

    /** The name it goes by in the ledger, models and commands. */
    public abstract String beast();
    /** The health it is meant to have. Minecraft stops at 1,024, so damage is scaled down to match. */
    public abstract double trueHealth();
    /** Parts that stick out of the main hit box. Called once, while the beast is being built. */
    protected abstract Part[] parts();
    /** Damage that got through to a part, already scaled for that part; {@code raw} is what the attacker dealt. */
    protected abstract float struck(ServerLevel w, Anatomy.Zone zone, float raw);
    /** How long the current move lasts, in ticks, by its number. 0 is no move. */
    protected abstract int length(int move);

    // ---- energy and moves -------------------------------------------------------------------------------------
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(ENERGY, 0f); b.define(MOVE, 0); }
    public float energy() { return entityData.get(ENERGY); }
    public void setEnergy(float value) { entityData.set(ENERGY, Mth.clamp(value, 0f, 100f)); }
    public int move() { return entityData.get(MOVE); }
    /** Ticks since the current move began (server). */
    protected int moveTicks;
    protected void begin(int move) { entityData.set(MOVE, move); moveTicks = 0; }

    @Override protected void customServerAiStep(ServerLevel w) {
        super.customServerAiStep(w);
        if (move() != 0 && ++moveTicks > length(move())) begin(0);
        life.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0, 1));
        store.setProgress(energy() / 100f);
        think(w);
    }
    /** One server tick of the beast's own behaviour. */
    protected abstract void think(ServerLevel w);

    // ---- drawing ----------------------------------------------------------------------------------------------
    @Override public String modelNamespace() { return "eternia"; }
    @Override public String modelName() { return "mythical/" + beast(); }
    @Override public String texturePath() { return "textures/entity/mythical/" + beast() + ".png"; }
    @Override public String glowPath() { return "textures/entity/mythical/" + beast() + "_glow_" + glowLevel(energy()) + ".png"; }
    static int glowLevel(float energy) { return energy < 15 ? 0 : energy < 45 ? 1 : energy < 80 ? 2 : 3; }
    @Override public boolean ownDeath() { return true; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 192 * 192; }

    // ---- body parts -------------------------------------------------------------------------------------------
    /** One extra hit box, held at a point of the model (blocks, before turning). */
    public static final class Part extends PartEntity<MythicalBeast> {
        final Anatomy.Zone zone; private final EntityDimensions size; double x, y, z;
        Part(MythicalBeast beast, Anatomy.Zone zone, float width, float height, double y, double z) {
            super(beast);
            this.zone = zone; this.y = y; this.z = z; size = EntityDimensions.scalable(width, height); refreshDimensions();
        }
        void follow() {
            Vec3 at = Anatomy.toWorld(getParent(), 1f, x, y, z);
            xo = xOld = getX(); yo = yOld = getY(); zo = zOld = getZ();
            setPos(at);
        }
        @Override protected void defineSynchedData(SynchedEntityData.Builder b) { }
        @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) { }
        @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) { }
        @Override public boolean isPickable() { return true; }
        @Override public boolean is(Entity other) { return this == other || getParent() == other; }
        @Override public EntityDimensions getDimensions(Pose pose) { return size; }
        @Override public boolean shouldBeSaved() { return false; }
        @Override public boolean hurtServer(ServerLevel w, DamageSource source, float amount) {
            return !isInvulnerableToBase(source) && getParent().hurtPart(w, zone, source, amount);
        }
    }
    @Override public boolean isMultipartEntity() { return true; }
    @Override public PartEntity<?>[] getParts() { return parts; }
    @Override public void setId(int id) {
        super.setId(id);
        if (parts != null) for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
    }
    @Override public void recreateFromPacket(ClientboundAddEntityPacket packet) { super.recreateFromPacket(packet); setId(packet.getId()); }
    @Override public void aiStep() { super.aiStep(); for (Part p : parts) p.follow(); }

    @Override public boolean hurtServer(ServerLevel w, DamageSource source, float amount) {
        return hurtPart(w, Anatomy.zoneOf(this, modelNamespace(), modelName(), 1f, source), source, amount);
    }
    public boolean hurtPart(ServerLevel w, Anatomy.Zone zone, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(w, source, amount);
        if (source.getEntity() == this || untouchable() || isDeadOrDying()) return false;
        float scale = (float) (getMaxHealth() / trueHealth()), before = getHealth();
        boolean hit = super.hurtServer(w, source, Anatomy.BEAST.of(zone) * amount * scale);
        // Judge a blow by what it did after every other rule, turned back into the attacker's numbers.
        if (hit) { float more = struck(w, zone, Math.max(0, before - getHealth()) / scale) * scale; if (more > 0 && isAlive()) setHealth(Math.max(.01f, getHealth() - more)); }
        return hit;
    }
    /** True while nothing should be able to hurt it, such as when it is still arriving. */
    protected boolean untouchable() { return false; }

    // ---- being a boss, and the only one -------------------------------------------------------------------------
    @Override public void startSeenByPlayer(ServerPlayer p) { super.startSeenByPlayer(p); life.addPlayer(p); store.addPlayer(p); }
    @Override public void stopSeenByPlayer(ServerPlayer p) { super.stopSeenByPlayer(p); life.removePlayer(p); store.removePlayer(p); }
    @Override public void onAddedToLevel() {
        super.onAddedToLevel();
        if (level() instanceof ServerLevel w) Ledger.of(w).awake(beast(), getUUID(), blockPosition());
    }
    @Override public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel w && !isRemoved()) {
            if (reason == RemovalReason.KILLED) Ledger.of(w).asleep(beast(), getUUID(), isDeadOrDying() ? w.getGameTime() + Mythical.REST : 0);
            else if (reason == RemovalReason.DISCARDED) Ledger.of(w).asleep(beast(), getUUID(), 0);
        }
        super.remove(reason);
    }
    @Override protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) { @Override public void clientTick() { yBodyRot = getYRot(); yHeadRot = getYRot(); } };
    }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity other) { }
    @Override public boolean causeFallDamage(double distance, float factor, DamageSource source) { return false; }
    @Override public boolean canUsePortal(boolean passenger) { return false; }
    @Override public boolean fireImmune() { return true; }

    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) { super.addAdditionalSaveData(out); out.putFloat("Energy", energy()); }
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) { super.readAdditionalSaveData(in); setEnergy(in.getFloatOr("Energy", 0f)); }

    /** Sends a push that was just given: players move themselves, so they have to be told. */
    static void shove(LivingEntity e) {
        e.needsSync = true;
        if (e instanceof ServerPlayer p) p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
    }
    static boolean fair(LivingEntity t) { return t != null && t.isAlive() && !(t instanceof Player p && (p.isCreative() || p.isSpectator())); }
}
