package eternia.boss;

import eternia.model.Animated;
import eternia.model.Animator;
import eternia.power.Element;
import eternia.power.Hit;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import eternia.power.Vfx;

/**
 * The staff of the bosses: small guards that roam where a boss lives and say on their name tag whom they work for. There are
 * eight {@link Kind}s, one for each sort of place, and each teaches one thing that fights with bosses ask for: get behind it,
 * look away, jump, step aside, keep moving. They leave a little of what their boss leaves, and now and then a letter that is
 * already addressed to it ({@link Letter}). Their strength follows from the level of the boss. PROVISIONAL BALANCE.
 */
public final class Henchman extends Monster implements Animated {
    public enum Kind {
        BOUNCER(1.1f, 2f, 40, 0xffc24a), PAPARAZZO(.8f, 1.9f, 46, 0xfff4c0), ROADIE(1.1f, 2f, 54, 0xb48cff), LIFEGUARD(.9f, 1.8f, 40, 0xff5a4a),
        ICE_BREAKER(.9f, 1.6f, 64, 0x9ae6ff), UNDERSTUDY(.8f, 1.4f, 70, 0xe8c8a0), PIT_BOSS(.8f, 1.7f, 60, 0xff7a2c), STAGE_HAND(1f, 1.5f, 48, 0xd0a0ff);
        final float wide, high; final int trick, color; public final String id = name().toLowerCase(Locale.ROOT);
        /** How big it is, how many ticks its trick lasts (its clip is as long), and the colour of its marks on the floor. */
        Kind(float wide, float high, int trick, int color) { this.wide = wide; this.high = high; this.trick = trick; this.color = color; }
    }
    static final Map<Kind, DeferredHolder<EntityType<?>, EntityType<Henchman>>> TYPES = new EnumMap<>(Kind.class);
    static void register() {
        for (Kind k : Kind.values()) TYPES.put(k, Bosses.ENTITIES.registerEntityType("hench_" + k.id, (EntityType<Henchman> t, Level l) -> new Henchman(t, l, k), MobCategory.MONSTER, b -> { b.sized(k.wide, k.high).eyeHeight(k.high * .8f).clientTrackingRange(8).updateInterval(2); return k == Kind.PIT_BOSS ? b.fireImmune() : b; }));
    }
    static AttributeSupplier attributes() { return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, health(1)).add(Attributes.ATTACK_DAMAGE, attack(1)).add(Attributes.MOVEMENT_SPEED, .27).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, .4).add(Attributes.STEP_HEIGHT, 1.1).build(); }
    /** A share of what its boss has. */
    static double health(int level) { return Math.round(Ladder.health(level) / 13); }
    static double attack(int level) { return Ladder.attack(level) * .5; }

    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(Henchman.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> BOSS = SynchedEntityData.defineId(Henchman.class, EntityDataSerializers.STRING);
    static final int NONE = 0, STRIKE = 1, TRICK = 2, DOWN = 3; private static final int SWING = 22, DAZED = 50;
    private final Kind kind; private int k, lasts, wait = 20, ready = 50, angry, rolled, bows; private boolean hit; private Vec3 heading = Vec3.ZERO, spot = Vec3.ZERO;
    private record Later(int at, Runnable what) { }
    private final List<Later> later = new ArrayList<>(); private final Set<UUID> met = new HashSet<>();

    private Henchman(EntityType<Henchman> type, Level level, Kind kind) { super(type, level); this.kind = kind; }
    public Kind kind() { return kind; }
    BossSpec boss() { return BossSpec.ALL.get(entityData.get(BOSS)); }
    int level0() { var b = boss(); return b == null ? 1 : b.level(); }
    /** From now on it works for this boss and is as strong as such a job asks for. */
    void hire(BossSpec b) {
        entityData.set(BOSS, b.id); int n = Ladder.even() ? 1 : b.level(); xpReward = 5 + n / 4;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(health(n)); getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(attack(n)); setHealth(getMaxHealth());
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(MOVE, 0); b.define(BOSS, ""); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, .6) { @Override public boolean canUse() { return idle() && super.canUse(); } @Override public boolean canContinueToUse() { return idle() && super.canContinueToUse(); } });
    }
    private boolean idle() { return getTarget() == null && now() == NONE; }
    int now() { return entityData.get(MOVE) & 7; }
    /** What the dice show, 1 to 6, while a Pit Boss throws them. */
    private int dice() { return entityData.get(MOVE) >> 3; }
    /** For the launch test: what the dice will show, no second trick yet, and it may play dead again. */
    void roll(int n) { rolled = kind == Kind.PIT_BOSS ? n : 0; }
    void rest() { ready = wait = 100; }
    void again() { bows = 0; }
    void begin(int move, int ticks) { if (move != NONE) getNavigation().stop(); entityData.set(MOVE, move | (move == TRICK ? rolled << 3 : 0)); k = 0; lasts = ticks; hit = false; met.clear(); }

    // ---- looks ------------------------------------------------------------------------------------------------
    @Override public String modelNamespace() { return "eternia"; }
    @Override public String modelName() { return "boss/hench_" + kind.id; }
    @Override public String texturePath() { return "textures/entity/boss/hench_" + kind.id + ".png"; }
    @Override public String glowPath() { return "textures/entity/boss/hench_" + kind.id + "_glow.png"; }
    @Override public boolean ownDeath() { return true; }
    @Override public void animate(Animator.Layer body, float ticks) {
        body.speed(1, ticks); if (deathTime > 0) { body.play("death", ticks); return; }
        int m = now(); if (m != NONE) { body.play(m == STRIKE ? "strike" : m == DOWN ? "down" : dice() > 0 ? "roll" + dice() : "trick", ticks); return; }
        double dx = getX() - xo, dz = getZ() - zo, speed = Math.sqrt(dx * dx + dz * dz); body.play(speed > .02 ? "walk" : "idle", ticks); if (speed > .02) body.speed((float) Mth.clamp(speed / .13, .5, 2), ticks);
    }
    @Override public Component getDisplayName() { var b = boss(); return b == null ? super.getDisplayName() : Ladder.named(b.level(), super.getDisplayName().copy().append(Component.literal(", works for " + b.name))); }
    @Override public boolean shouldShowName() { return super.shouldShowName() || isAlive() && !isInvisible() && boss() != null; }

    // ---- being hurt -------------------------------------------------------------------------------------------
    @Override public boolean hurtServer(ServerLevel w, DamageSource source, float amount) {
        if (source.getEntity() instanceof Boss || source.getEntity() instanceof Henchman) return false;
        if (source.getEntity() instanceof LivingEntity by && Boss.fair(by)) { angry = 300; if (getTarget() == null) setTarget(by); }
        if (source.getEntity() instanceof ServerPlayer p && !Ladder.even()) amount *= (float) Ladder.reach(level0(), Ladder.strength(p));
        if (now() == DOWN) amount *= 1.5f; else if (kind == Kind.UNDERSTUDY && now() == TRICK) amount *= 2;
        // Arms folded: nothing gets past a Bouncer from the front unless he is busy throwing somebody out.
        if (kind == Kind.BOUNCER && now() != DOWN && !(now() == TRICK && k > 16) && source.getSourcePosition() != null && source.getSourcePosition().subtract(position()).multiply(1, 0, 1).normalize().dot(look()) > .35) {
            amount *= .2f; playSound(SoundEvents.SHIELD_BLOCK.value(), 1, .8f); w.sendParticles(ParticleTypes.CRIT, getX() + look().x * .7, getY() + 1.3, getZ() + look().z * .7, 6, .2, .2, .2, .1);
        }
        return super.hurtServer(w, source, amount);
    }
    @Override protected void dropFromLootTable(ServerLevel w, DamageSource source, boolean byPlayer) {
        var b = boss(); if (b == null || !byPlayer) return;
        var parts = b.items.stream().map(i -> new ItemStack(i.get())).filter(Spoils::material).toList();
        if (!parts.isEmpty()) spawnAtLocation(w, parts.get(random.nextInt(parts.size())).copyWithCount(1 + random.nextInt(2)));
        if (random.nextInt(LETTERS) == 0) { var l = new ItemStack(Bosses.LETTER.get()); l.set(DataComponents.CUSTOM_NAME, Component.literal(b.name)); spawnAtLocation(w, l); }
    }
    @Override protected void tickDeath() { if (++deathTime >= 30 && level() instanceof ServerLevel w && !isRemoved()) { w.sendParticles(ParticleTypes.POOF, getX(), getY() + .4, getZ(), 14, .4, .3, .4, .03); remove(RemovalReason.KILLED); } }
    @Override public boolean shouldBeSaved() { return false; }

    // ---- behaviour --------------------------------------------------------------------------------------------
    @Override protected void customServerAiStep(ServerLevel w) {
        super.customServerAiStep(w); if (angry > 0) angry--; if (ready > 0) ready--;
        for (Later l : List.copyOf(later)) if (l.at <= tickCount && later.remove(l)) l.what.run();
        if (tickCount % 10 == 0) choose(w);
        LivingEntity t = getTarget(); setAggressive(t != null);
        if (now() != NONE) {
            if (++k > lasts) { int was = now(); rolled = 0; begin(NONE, 0); wait = 14 + random.nextInt(10); if (was == TRICK) ready = 110 + random.nextInt(50); }
            else if (now() == STRIKE) strike(w, t); else if (now() == TRICK) trick(w, t); else if (k % 8 == 0) w.sendParticles(ParticleTypes.CRIT, getX(), getY() + kind.high + .2, getZ(), 3, .3, .1, .3, .02);
            return;
        }
        if (kind == Kind.UNDERSTUDY && bows == 0 && getHealth() < getMaxHealth() * .5f) { bows++; begin(TRICK, kind.trick); return; }
        if (t == null) return;
        double dist = t.position().subtract(position()).horizontalDistance(); getLookControl().setLookAt(t, 30, 30);
        if (--wait <= 0 && hasLineOfSight(t)) {
            if (ready <= 0 && kind != Kind.UNDERSTUDY && dist < 10 && Math.abs(t.getY() - getY()) < 4) { rolled = kind == Kind.PIT_BOSS ? 1 + random.nextInt(6) : 0; begin(TRICK, kind.trick); return; }
            if (dist < 2.2 + kind.wide * .5 && Math.abs(t.getY() - getY()) < 2) { begin(STRIKE, SWING); return; }
        }
        if (dist > 1.5 + kind.wide * .5) { if (tickCount % 5 == 0) getNavigation().moveTo(t, 1.15); } else { getNavigation().stop(); face(t.position(), 20); }
    }
    private void choose(ServerLevel w) {
        LivingEntity t = getTarget(); if (t != null && (!Boss.fair(t) || t.distanceToSqr(this) > 24 * 24)) { setTarget(null); t = null; }
        if (t != null) return; ServerPlayer best = null; double near = angry > 0 ? 24 * 24 : 12 * 12;
        for (ServerPlayer p : w.players()) if (Boss.fair(p) && p.distanceToSqr(this) < near && hasLineOfSight(p)) { near = p.distanceToSqr(this); best = p; }
        if (best != null) { setTarget(best); wait = 10; }
    }
    private void strike(ServerLevel w, LivingEntity t) {
        if (k < 9 && t != null) face(t.position(), 14);
        if (k == 11) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, .8f, .8f); for (LivingEntity e : foes(w, 3.4)) { Vec3 to = e.position().subtract(position()).multiply(1, 0, 1); if (to.length() < 2.6 + kind.wide * .5 && (to.length() < .5 || to.normalize().dot(look()) > .4)) hurt(w, e, 1, kind == Kind.STAGE_HAND ? .9 : .35); } }
    }

    // ---- one trick each ---------------------------------------------------------------------------------------
    private void trick(ServerLevel w, LivingEntity t) {
        switch (kind) {
            case BOUNCER -> {                       // throws somebody out: a short charge along a line. Nobody there, and he falls over his own feet
                if (k < 14 && t != null) { face(t.position(), 16); heading = look(); }
                if (k == 8) { playSound(SoundEvents.RAVAGER_ROAR, .7f, 1.5f); } if (k == 14) line(w, heading, 8, 6);
                if (k > 20 && k <= 32) { if (!hit) setDeltaMovement(heading.x * .62, getDeltaMovement().y, heading.z * .62); for (LivingEntity e : foes(w, 2)) if (getBoundingBox().inflate(.5, .2, .5).intersects(e.getBoundingBox()) && met.add(e.getUUID())) { hurt(w, e, 1.3, 1.5); hit = true; } }
                if (k == 33 && !hit) fall();
            }
            case PAPARAZZO -> {                     // whoever looks into the lens when it flashes sees nothing for a while. Look away, and the film is wasted
                if (t != null) face(t.position(), 20); if (k < 30 && k % 5 == 0) playSound(SoundEvents.NOTE_BLOCK_HAT.value(), 1, .8f + k * .035f); if (k == 4) SpellFx.spawn(w, lens(), SpellFx.FLASH, kind.color, .5f, 24, null, 0, Vfx.Theme.LIGHT);
                if (k == 30) {
                    SpellFx.spawn(w, lens(), SpellFx.FLASH, 0xffffff, 3.2f, 8, null, 0, Vfx.Theme.LIGHT); playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 1.4f, 1.6f);
                    for (LivingEntity e : foes(w, 12)) if (hasLineOfSight(e) && (!(e instanceof Player) || e.getLookAngle().dot(lens().subtract(e.getEyePosition()).normalize()) > .45)) { hit = true; harm(w, e, 1, Element.LIGHT); e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50)); }
                }
                if (k == 34 && !hit) fall();
            }
            case ROADIE -> {                        // two rings of noise along the floor. Jump
                if (k == 20 || k == 36) { playSound(SoundEvents.NOTE_BLOCK_BASS.value(), 2, k == 20 ? .6f : .8f); playSound(SoundEvents.LIGHTNING_BOLT_IMPACT, .5f, 1.6f); Vec3 at = position(); met.clear(); for (int i = 1; i <= 16; i++) { double r = 1 + i * .55; later(i, () -> wave(w, at, r)); } }
            }
            case LIFEGUARD -> {                     // throws a ring buoy along a line and reels in whoever it catches
                if (k < 12 && t != null) { face(t.position(), 16); heading = look(); } if (k == 4) playSound(SoundEvents.NOTE_BLOCK_FLUTE.value(), 2, 1.8f); if (k == 12) line(w, heading, 11, 10);
                if (k >= 22 && k < 30) { double d = (k - 21) * 1.4; Vec3 q = position().add(heading.scale(d)).add(0, .9, 0); w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.WOOL.red().defaultBlockState()), q.x, q.y, q.z, 8, .3, .1, .3, 0); w.sendParticles(ParticleTypes.SPLASH, q.x, q.y, q.z, 8, .3, .1, .3, 0);
                    for (LivingEntity e : foes(w, 13)) if (e.getBoundingBox().inflate(.5, .6, .5).contains(q) && met.add(e.getUUID())) { hit = true; if (hurt(w, e, .8, 0)) pull(e); } }
            }
            case ICE_BREAKER -> {                   // three cracks in the floor, each where you stand. Keep moving
                if (k == 6 || k == 20 || k == 34) { LivingEntity e = t != null ? t : getLastHurtByMob(); if (e != null) { face(e.position(), 40); playSound(SoundEvents.COPPER_HIT, 1, .7f); crack(w, new Vec3(e.getX(), Place.floor(w, e.position(), 2, 6), e.getZ()), 2.1, 20, 1.1, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), e2 -> e2.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1))); } }
            }
            case UNDERSTUDY -> {                    // dies, beautifully, and isn't dead at all. Hit it while it lies there
                if (k == 1) playSound(SoundEvents.VILLAGER_NO, 1.2f, 1.5f); if (k == 12) w.sendParticles(ParticleTypes.POOF, getX(), getY() + .3, getZ(), 8, .3, .1, .3, .02);
                if (k == 56) { playSound(SoundEvents.VILLAGER_CELEBRATE, 1.2f, 1.5f); setHealth(Math.min(getMaxHealth(), getHealth() + getMaxHealth() * .4f)); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1, getZ(), 12, .4, .5, .4, 0); }
            }
            case PIT_BOSS -> {                      // as many fires as the dice show. On a one, his own feet
                if (k == 4) playSound(SoundEvents.BONE_BLOCK_PLACE, 1.2f, 1.5f); int n = dice();
                if (k == 26) { playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 1.4f, .6f + n * .2f); if (n == 1) { fall(); playSound(SoundEvents.VILLAGER_NO, 1, .6f); return; }
                    for (int i = 0; i < n; i++) { Vec3 at = (i == 0 && t != null ? t.position() : (t != null ? t : this).position().add((random.nextDouble() - .5) * 8, 0, (random.nextDouble() - .5) * 8)); crack(w, new Vec3(at.x, Place.floor(w, at, 2, 6), at.z), 1.7, 20 + i * 2, 1, ParticleTypes.FLAME, e -> e.igniteForSeconds(2)); } }
            }
            case STAGE_HAND -> {                    // jumps up, follows you from above, and claps down
                if (k < 24 && t != null) { spot = new Vec3(t.getX(), Place.floor(w, t.position(), 2, 8), t.getZ()); if (k % 8 == 1) mark(w, spot, 2.2, 9); } if (k == 24) { heading = position(); mark(w, spot, 2.4, 12); playSound(SoundEvents.PHANTOM_FLAP, 1, .6f); }
                if (k == 6) playSound(SoundEvents.ENDERMAN_TELEPORT, .8f, 1.6f);
                if (k > 24 && k <= 36) { double u = (k - 24) / 12.0; Vec3 q = heading.lerp(spot, u).add(0, Math.sin(u * Math.PI) * 3, 0); if (w.noCollision(this, getBoundingBox().move(q.subtract(position())).deflate(.1).move(0, .2, 0))) { setPos(q.x, q.y, q.z); needsSync = true; } setDeltaMovement(Vec3.ZERO); resetFallDistance(); }
                if (k == 36) { playSound(SoundEvents.MACE_SMASH_GROUND, 1, 1.2f); dust(w, position(), 24, 1.2); for (LivingEntity e : foes(w, 3.5)) if (e.position().subtract(position()).horizontalDistance() < 2.4 && Math.abs(e.getY() - getY()) < 2) hurt(w, e, 1.5, .7); }
            }
        }
    }
    /** Its trick missed, and it pays for that. */
    private void fall() { rolled = 0; begin(DOWN, DAZED); playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, .6f); ready = 100; }
    private void later(int ticks, Runnable what) { later.add(new Later(tickCount + ticks, what)); }
    private void wave(ServerLevel w, Vec3 at, double r) {
        int n = (int) (r * 7); for (int i = 0; i < n; i++) { double a = (double) i / n * Math.PI * 2; w.sendParticles(i % 3 == 0 ? ParticleTypes.NOTE : ParticleTypes.ELECTRIC_SPARK, at.x + Math.cos(a) * r, at.y + .2, at.z + Math.sin(a) * r, 1, 0, .05, 0, 0); }
        for (LivingEntity e : foes(w, r + 3)) if (Math.abs(e.position().subtract(at).horizontalDistance() - r) < .6 && Math.abs(e.getY() - at.y - .2) < .5 && met.add(e.getUUID())) hurt(w, e, 1, .5);
    }
    private void crack(ServerLevel w, Vec3 at, double r, int lead, double times, ParticleOptions look, Consumer<LivingEntity> also) {
        mark(w, at, r, lead); later(lead, () -> { w.sendParticles(look, at.x, at.y + .3, at.z, 30, r * .4, .3, r * .4, .06); w.playSound(null, at.x, at.y, at.z, kind == Kind.PIT_BOSS ? SoundEvents.FIRECHARGE_USE : SoundEvents.GLASS_BREAK, getSoundSource(), 1, .8f);
            for (LivingEntity e : foes(w, at.distanceTo(position()) + r)) if (e.getBoundingBox().distanceToSqr(at) < r * r && harm(w, e, times, kind == Kind.PIT_BOSS ? Element.FIRE : Element.ICE)) also.accept(e); });
    }

    // ---- small tools ------------------------------------------------------------------------------------------
    private Vec3 look() { return Vec3.directionFromRotation(0, getYRot()); }
    private Vec3 lens() { return position().add(look().scale(.5)).add(0, kind.high * .85, 0); }
    private void face(Vec3 at, float most) { float want = (float) Math.toDegrees(Mth.atan2(at.z - getZ(), at.x - getX())) - 90; setYRot(getYRot() + Mth.clamp(Mth.wrapDegrees(want - getYRot()), -most, most)); setYBodyRot(getYRot()); setYHeadRot(getYRot()); }
    private List<LivingEntity> foes(ServerLevel w, double range) { return w.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range), e -> e != this && Boss.fair(e) && (e instanceof Player || e == getTarget())); }
    private boolean hurt(ServerLevel w, LivingEntity e, double times, double push) {
        if (!e.hurtServer(w, damageSources().mobAttack(this), (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * times))) return false;
        if (push > 0) { Vec3 away = e.position().subtract(position()).multiply(1, 0, 1); shove(e, (away.lengthSqr() < .01 ? look() : away.normalize()).scale(push).add(0, .25, 0)); } return true;
    }
    private boolean harm(ServerLevel w, LivingEntity e, double times, Element element) { var s = damageSources().indirectMagic(this, this); Hit.of(s).element(element); return e.hurtServer(w, s, (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * times)); }
    private void pull(LivingEntity e) { Vec3 to = position().subtract(e.position()); shove(e, to.multiply(1, 0, 1).scale(.2).add(0, .3, 0)); }
    private static void shove(LivingEntity e, Vec3 by) { e.push(by.x, by.y, by.z); e.needsSync = true; if (e instanceof ServerPlayer p) p.connection.send(new ClientboundSetEntityMotionPacket(p)); }
    private void mark(ServerLevel w, Vec3 at, double r, int lead) { SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.ZONE, kind.color, (float) r, lead, null, 0, Vfx.Theme.PHYSICAL); }
    private void line(ServerLevel w, Vec3 dir, double length, int lead) { SpellFx.spawn(w, position().add(0, .3, 0), SpellFx.PATH, kind.color, .25f, lead, dir, (float) length, Vfx.Theme.PHYSICAL); }
    private static void dust(ServerLevel w, Vec3 at, int n, double r) { var under = w.getBlockState(BlockPos.containing(at.x, at.y - .5, at.z)); if (!under.isAir()) w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), at.x, at.y + .2, at.z, n, r, .2, r, .1); }

    // ---- where they roam --------------------------------------------------------------------------------------
    /** One letter in so many; ticks between two looks round a player and between two meetings; how far below and above the player's level their bosses may be. */
    static final int LETTERS = 5, LOOK = 160, BELOW = 15, ABOVE = 5; static final long AGAIN = 6000;
    private static final String NEXT = "eternia_hench_next";

    static void roam(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel w) || w.getGameTime() < Bosses.YOUNG || w.getDifficulty() == Difficulty.PEACEFUL) return;
        for (ServerPlayer p : List.copyOf(w.players())) {
            if (Math.floorMod(w.getGameTime() + p.getUUID().hashCode(), LOOK) != 0 || !p.isAlive() || p.isSpectator() || p.isCreative() || !w.getGameRules().get(GameRules.SPAWN_MONSTERS)) continue;
            if (w.getGameTime() < p.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG).getLongOr(NEXT, 0)) continue;
            for (int i = 0; i < 3; i++) { var b = employer(w, p, w.getRandom()); if (b != null && !appear(w, p, b).isEmpty()) break; }
        }
    }
    /** A boss of this world about as strong as the player, and more often the one the Guild wants. */
    static BossSpec employer(ServerLevel w, ServerPlayer p, RandomSource r) {
        var hunt = BossSpec.ALL.get(eternia.hunt.Bounties.wanted(p)); if (hunt != null && hunt.dimension == w.dimension() && r.nextInt(3) == 0) return hunt;
        int mine = Ladder.strength(p); var fit = BossSpec.ALL.values().stream().filter(b -> b.place != null && b.dimension == w.dimension() && b.level() >= mine - BELOW && b.level() <= mine + ABOVE).toList();
        return fit.isEmpty() ? null : fit.get(r.nextInt(fit.size()));
    }
    private static final Place SHORE = Place.land(x -> x.is(BiomeTags.IS_BEACH) || x.is(BiomeTags.IS_RIVER) || x.is(BiomeTags.IS_OCEAN) || x.is(Tags.Biomes.IS_BEACH));
    /** Where the boss itself could turn up now, one or two of its people stand. Those who swim have them on the shore. */
    static List<Henchman> appear(ServerLevel w, ServerPlayer p, BossSpec b) {
        BlockPos at = (b.swims ? SHORE : b.place).find(b, w, p, w.getRandom()); if (at == null || !w.isPositionEntityTicking(at) || !w.getFluidState(at).isEmpty() || !w.getEntitiesOfClass(Henchman.class, new AABB(at).inflate(64)).isEmpty()) return List.of();
        var out = new ArrayList<Henchman>(); int n = w.getRandom().nextInt(3) == 0 ? 2 : 1; Kind kind = fitting(w, at, b);
        for (int i = 0; i < n; i++) { var h = arrive(w, Vec3.atBottomCenterOf(at).add(i * 1.2, 0, 0), kind, b); if (h != null) out.add(h); }
        if (!out.isEmpty()) for (ServerPlayer q : w.players()) if (q == p || q.distanceToSqr(p) < 64 * 64) { var kept = q.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG); kept.putLong(NEXT, w.getGameTime() + AGAIN); q.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept); }
        return out;
    }
    static Henchman arrive(ServerLevel w, Vec3 at, Kind kind, BossSpec b) {
        Henchman h = TYPES.get(kind).get().create(w, EntitySpawnReason.EVENT); if (h == null) return null; float yaw = w.getRandom().nextInt(360);
        h.hire(b); h.snapTo(at.x, at.y, at.z, yaw, 0); h.setYBodyRot(yaw); h.setYHeadRot(yaw); return w.addFreshEntity(h) ? h : null;
    }
    /** Which of them works in such a place. */
    static Kind fitting(ServerLevel w, BlockPos at, BossSpec b) {
        if (w.dimension() == Level.NETHER) return Kind.PIT_BOSS; if (w.dimension() == Level.END) return Kind.STAGE_HAND;
        if (w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) > at.getY() + 4) return Kind.UNDERSTUDY;
        var biome = eternia.world.Loaded.biome(w, at); if (biome.is(Tags.Biomes.IS_SNOWY) || biome.is(Tags.Biomes.IS_ICY)) return Kind.ICE_BREAKER;
        if (b.swims || biome.is(BiomeTags.IS_BEACH) || biome.is(BiomeTags.IS_RIVER)) return Kind.LIFEGUARD;
        if (w.isThundering() || biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(BiomeTags.IS_HILL)) return Kind.ROADIE;
        return b.level() % 4 == 0 ? Kind.PAPARAZZO : Kind.BOUNCER;   // bosses of ruins and cities have the multiples of four
    }
}
