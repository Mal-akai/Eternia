package eternia.mythical;

import eternia.combat.Anatomy;
import eternia.model.Animated;
import eternia.power.Element;
import eternia.power.Hit;
import eternia.vfx.ImpactFrame;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.network.PacketDistributor;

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
        // Each part takes the next entity id, which setId repeats on the client. Creatures loading in the background take
        // ids too: when one got in between, start over with a new row, or blows would land on the wrong part.
        Part[] row = parts();
        while (!level.isClientSide() && !inStep(row)) { super.setId(level.getNextEntityId()); row = parts(); }
        parts = row;
        life.setName(getDisplayName());
        setPersistenceRequired();
    }

    private boolean inStep(Part[] row) {
        for (int i = 0; i < row.length; i++) if (row[i].getId() != getId() + i + 1) return false;
        return true;
    }

    private static ServerBossEvent bar(BossEvent.BossBarColor colour) {
        return new ServerBossEvent(UUID.randomUUID(), Component.empty(), colour, BossEvent.BossBarOverlay.PROGRESS);
    }

    /** The name it goes by in the ledger, models and commands. */
    public abstract String beast();
    /** Whether this very beast still lives somewhere, its land loaded or not. */
    public static boolean lives(ServerLevel any, String beast, UUID who) { return Ledger.of(any).holds(beast, who); }
    /** The health it is meant to have. Minecraft stops at 1,024, so damage is scaled down to match. */
    public abstract double trueHealth();
    /** Every beast of this tier is even (docs/lore/BEASTS.md): one step above a Titan dragon, below the divine beasts that need ten players. */
    public static final double HEALTH = 40_000, ATTACK = 60;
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
        if (forgotten) { discard(); return; }
        if (tickCount % 200 == 0 && Ledger.of(w).holds(beast(), getUUID())) Ledger.of(w).awake(beast(), getUUID(), blockPosition(), w.getGameTime());
        life.setVisible(getTarget() != null || move() != 0); store.setVisible(life.isVisible());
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
        // Only /kill and the void below the world are absolute. Neutrinos and black holes do their written damage and no more.
        if (source.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && getY() < w.getMinY()) return super.hurtServer(w, source, amount);
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(w, source, (float) (amount * getMaxHealth() / trueHealth()));
        if (source.getEntity() == this || untouchable() || isDeadOrDying()) return false;
        float scale = (float) (getMaxHealth() / trueHealth()), before = getHealth();
        boolean hit = super.hurtServer(w, source, Anatomy.BEAST.of(zone) * amount * scale);
        // Judge a blow by what it did after every other rule, turned back into the attacker's numbers.
        if (hit && source.getEntity() != null) angry = GRUDGE;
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
        if (!(level() instanceof ServerLevel w)) return;
        var book = Ledger.of(w);
        if ((saved || book.where(beast()) != null) && !book.holds(beast(), getUUID())) forgotten = true;
        else book.awake(beast(), getUUID(), blockPosition(), w.getGameTime());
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
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) { super.readAdditionalSaveData(in); saved = true; getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(ATTACK); setEnergy(in.getFloatOr("Energy", 0f)); }

    /** What its energy blows count as. */
    protected abstract Element element();
    /** Beasts on the ladder (docs/lore/BEASTS.md) never fight another kind. */
    static boolean ranked(LivingEntity e) { return e instanceof MythicalBeast || e instanceof eternia.creature.Beast b && b.def.tier() >= 5; }
    /** The names of its moves, for the operator command. */
    abstract Enum<?>[] moves();
    /** Breaks it open, as if its crystal had been beaten in. */
    abstract void breakOpen(ServerLevel w);

    // ---- tools for its fight ----------------------------------------------------------------------------------
    private boolean saved, forgotten;
    /** A calm beast minds its own business until someone comes this close or hurts it. Then it hunts to SIGHT, and stays angry for GRUDGE ticks. */
    static final int NOTICE = 20, SIGHT = 72, GRUDGE = 1200;
    int angry; private int alone, graze; private Vec3 goal;
    /** Wandering about while calm. */
    protected void roam(ServerLevel w) {
        if (--graze <= 0) {
            graze = 200 + random.nextInt(400); double a = random.nextDouble() * Math.PI * 2, r = 10 + random.nextDouble() * 18;
            goal = position().add(Math.cos(a) * r, 0, Math.sin(a) * r);
        }
        if (goal != null && goal.subtract(position()).horizontalDistance() > 3 && !horizontalCollision) {
            float off = face(goal, 2); Vec3 look = Vec3.directionFromRotation(0, getYRot()), step = position().add(look.scale(7));
            if (off > 40) { halt(); return; }
            var ground = net.minecraft.core.BlockPos.containing(step.x, floor(w, step) - 1, step.z);
            if (Math.abs(ground.getY() + 1 - getY()) < 3.5 && w.getFluidState(ground).isEmpty()) { setDeltaMovement(look.x * .13, getDeltaMovement().y, look.z * .13); return; }
        }
        goal = null; halt();
    }
    /** Turns toward a point by at most {@code most} degrees and returns how far off it still is. */
    protected float face(Vec3 at, float most) {
        float want = (float) Math.toDegrees(Mth.atan2(at.z - getZ(), at.x - getX())) - 90f, off = Mth.wrapDegrees(want - getYRot());
        setYRot(getYRot() + Mth.clamp(off, -most, most));
        return Math.abs(Mth.wrapDegrees(want - getYRot()));
    }
    protected void halt() { setDeltaMovement(getDeltaMovement().multiply(.4, 1, .4)); }

    /** Distance from the middle of a box to a line, less half the box. */
    static double gap(AABB box, Vec3 a, Vec3 b) {
        Vec3 c = box.getCenter(), ab = b.subtract(a); double s = ab.lengthSqr() < 1e-6 ? 0 : Mth.clamp(c.subtract(a).dot(ab) / ab.lengthSqr(), 0, 1);
        return Math.max(0, c.distanceTo(a.add(ab.scale(s))) - (box.getXsize() + box.getYsize()) / 4);
    }

    protected static double floor(ServerLevel w, Vec3 at) { return w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z)); }
    /** The first solid ground under a point, so Deposits grow on floors and not on roofs. */
    protected Vec3 ground(ServerLevel w, Vec3 at) {
        return w.clip(new ClipContext(at.add(0, .6, 0), at.subtract(0, 24, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
    }

    protected List<LivingEntity> foes(ServerLevel w, double range) {
        return w.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range), e -> fair(e) && e != this && !(e instanceof Deposit) && !ranked(e) && e.distanceTo(this) <= range + getBbWidth() / 2);
    }
    protected void hitAround(ServerLevel w, Vec3 at, double r, float times, double knock) {
        for (LivingEntity e : foes(w, 24)) if (e.getBoundingBox().distanceToSqr(at) <= r * r
            && e.hurtServer(w, damageSources().mobAttack(this), (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * times))) fling(e, position(), knock, .35);
    }
    protected int fighters(ServerLevel w) { return (int) Mth.clamp(w.players().stream().filter(p -> fair(p) && p.distanceToSqr(this) < 48 * 48).count(), 1, 8); }
    protected void tell(ServerLevel w, String line) { for (ServerPlayer p : w.players()) if (p.distanceToSqr(this) < SIGHT * SIGHT) p.sendSystemMessage(eternia.text.Emphasis.CHAT.of(line), true); }
    protected int strike(ServerLevel w, double range, float times, double knock, double up, java.util.function.Predicate<LivingEntity> who) {
        int n = 0;
        for (LivingEntity e : foes(w, range)) if (who.test(e) && e.hurtServer(w, damageSources().mobAttack(this), (float) ATTACK * times)) { fling(e, position(), knock, up); n++; }
        return n;
    }
    /** Where the ground ends above or below a point, whatever is in the way. */
    protected double surface(Vec3 at) {
        var p = net.minecraft.core.BlockPos.containing(at.x, at.y + .3, at.z).mutable();
        for (int i = 0; i < 40 && solid(p); i++) p.move(0, 1, 0);
        for (int i = 0; i < 40 && !solid(p.below()); i++) p.move(0, -1, 0);
        var top = level().getBlockState(p.below()).getCollisionShape(level(), p.below());
        return top.isEmpty() ? at.y : p.getY() - 1 + top.max(net.minecraft.core.Direction.Axis.Y);
    }
    protected boolean solid(net.minecraft.core.BlockPos p) { return !level().getBlockState(p).getCollisionShape(level(), p).isEmpty(); }
    /** Energy damage of the beast's own element. */
    protected boolean burn(ServerLevel w, LivingEntity e, float times) {
        var source = damageSources().indirectMagic(this, this); Hit.of(source).element(element());
        return e.hurtServer(w, source, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * times);
    }
    protected static void fling(LivingEntity e, Vec3 from, double strength, double up) {
        Vec3 away = e.position().subtract(from).multiply(1, 0, 1); away = away.lengthSqr() < .01 ? new Vec3(1, 0, 0) : away.normalize();
        e.push(away.x * strength, up, away.z * strength); shove(e);
    }
    protected void quakeDust(ServerLevel w, double r) {
        var under = w.getBlockState(blockPosition().below());
        if (!under.isAir()) w.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, under), getX(), getY() + .3, getZ(), 90, r * .5, .3, r * .5, .3);
    }
    protected void sound(SoundEvent s, float volume, float pitch) { playSound(s, volume, pitch); }
    protected void shake(ServerLevel w, double range, int strength, int rgb) {
        for (ServerPlayer p : w.players()) if (p.distanceToSqr(this) < range * range) PacketDistributor.sendToPlayer(p, new ImpactFrame(strength, rgb));
    }
    /** Whether a calm beast takes note of a player who is this close. */
    protected boolean notices(Player p) { return true; }
    protected void choose(ServerLevel w, ParticleOptions dust) {
        LivingEntity best = null; double reach = angry > 0 ? SIGHT : NOTICE, near = reach * reach; boolean company = false; angry -= 10;
        for (Player p : w.players()) if (fair(p)) { double d = p.distanceToSqr(this); company |= d < SIGHT * SIGHT; if (d < near && (angry > 0 || notices(p))) { near = d; best = p; } }
        if (best == null && fair(getLastHurtByMob()) && distanceToSqr(getLastHurtByMob()) < SIGHT * SIGHT) best = getLastHurtByMob();
        if (best != null) angry = GRUDGE;
        setTarget(best);
        alone = best != null || company ? 0 : alone + 10;
        if (alone >= 6000) {   // five minutes with nobody about: it goes back to where it came from
            w.sendParticles(dust, getX(), getY() + 3, getZ(), 120, 3, 3, 3, 4);
            discard();
        }
    }

    protected void announce(ServerLevel w, String name, ChatFormatting colour, String title, ChatFormatting under) {
        for (ServerPlayer p : w.players()) if (p.distanceToSqr(this) < 96 * 96) {
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.literal(title).withStyle(under)));
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal(name).withStyle(colour)));
        }
    }

    /** Sends a push that was just given: players move themselves, so they have to be told. */
    static void shove(LivingEntity e) {
        e.needsSync = true;
        if (e instanceof ServerPlayer p) p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
    }
    static boolean fair(LivingEntity t) { return t != null && t.isAlive() && !(t instanceof Player p && (p.isCreative() || p.isSpectator())); }
}
