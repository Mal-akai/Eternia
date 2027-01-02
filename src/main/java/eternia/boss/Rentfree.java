package eternia.boss;

import eternia.combat.Anatomy;
import eternia.model.Animated;
import eternia.model.Animator;
import eternia.power.Element;
import eternia.power.Hit;
import eternia.vfx.ImpactFrame;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import eternia.power.Vfx;

/**
 * Rentfree, the House Hunter: the first boss (tier 8 of docs/lore/BEASTS.md, "beasts infused with significant amounts of
 * magikas"). A hermit crab that wears buildings, which no other beast does. While it is housed every blow lands on the
 * house; when that breaks it is soft, and runs for the nearest empty one. Each home gives it another attack.
 *
 * Meant for a player with iron gear and few points, alone. Harmless until someone hits it or its spare homes. It never
 * breaks blocks. PROVISIONAL BALANCE: every number here is a first draft.
 */
public final class Rentfree extends Monster implements Animated {
    public static final double HEALTH = 200, ATTACK = 6;
    /** What a home takes, how much more a homeless crab is hurt, what each further player adds, and how many of them count. */
    static final double WALLS = 80, SOFT = 1.5, COMPANY = .6; static final int CROWD = 4;
    /** Ticks it stays angry, ticks of calm before it starts over, how far it follows, and how long it lives unbeaten. */
    static final int GRUDGE = 600, FORGET = 200, SIGHT = 40; static final long STAYS = 3 * 24000L;

    enum Move {
        NONE(null, 0), PINCH("pinch", 24), SLAM("slam", 32), FLING("slam", 32), POINT("point", 18), SCUTTLE("scuttle", 24), TUCK(null, 90), EVICTED("evicted", 60), MOVEIN("movein", 30), ARRIVE("arrive", 40);
        final String clip; final int ticks;
        Move(String clip, int ticks) { this.clip = clip; this.ticks = ticks; }
    }
    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(Rentfree.class, EntityDataSerializers.INT), HOME = SynchedEntityData.defineId(Rentfree.class, EntityDataSerializers.INT);

    private record Drop(Vec3 at, int when, boolean fire) { }
    private record Wave(Vec3 at, int born, Set<UUID> hit) { }
    private final ServerBossEvent life = new ServerBossEvent(UUID.randomUUID(), Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS),
        walls = new ServerBossEvent(UUID.randomUUID(), Component.empty(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
    private final List<Drop> drops = new ArrayList<>();
    private final List<Wave> waves = new ArrayList<>();
    private final Set<UUID> run = new HashSet<>(), fighters = new HashSet<>();
    private Vec3 heading = Vec3.ZERO, goal, den;
    private Vacancy wanted;
    private float solid = (float) WALLS;
    private double crowd = 1;
    private int moveTicks, wait = 20, angry, calm, far, hunt, graze, since; private long born = -1;
    private boolean absolute;

    public Rentfree(EntityType<? extends Rentfree> type, Level level) { super(type, level); xpReward = Ladder.xp(Ladder.RENTFREE); setPersistenceRequired(); life.setName(getDisplayName()); }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, HEALTH).add(Attributes.ATTACK_DAMAGE, ATTACK).add(Attributes.KNOCKBACK_RESISTANCE, 1)
            .add(Attributes.MOVEMENT_SPEED, .3).add(Attributes.FOLLOW_RANGE, SIGHT).add(Attributes.STEP_HEIGHT, 1.6);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(MOVE, 0); b.define(HOME, 0); }
    @Override public boolean shouldShowName() { return super.shouldShowName() || !isAggressive() && now() != Move.ARRIVE && isAlive() && !isInvisible(); }
    @Override public Component getDisplayName() { return Ladder.named(Ladder.RENTFREE, super.getDisplayName()); }
    @Override public void die(DamageSource source) { boolean was = dead; super.die(source); if (!was && dead && level() instanceof ServerLevel w) Ladder.pay(w, this, "rentfree", "Rentfree", Ladder.RENTFREE, fighters, source); }
    Move now() { return Move.values()[Mth.clamp(entityData.get(MOVE), 0, Move.values().length - 1)]; }
    void begin(Move m) { entityData.set(MOVE, m.ordinal()); moveTicks = 0; }
    Home home() { return Home.of(entityData.get(HOME)); }
    void home(Home h) { entityData.set(HOME, h.ordinal()); solid = strength(); }
    private float strength() { return (float) (WALLS * crowd); }
    float solid() { return solid; }

    // ---- looks ------------------------------------------------------------------------------------------------
    @Override public String modelNamespace() { return "eternia"; }
    @Override public String modelName() { return "boss/rentfree"; }
    @Override public String texturePath() { return "textures/entity/boss/rentfree.png"; }
    @Override public String glowPath() { return "textures/entity/boss/rentfree_glow.png"; }
    @Override public boolean ownDeath() { return true; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 128 * 128; }
    @Override public void animate(Animator.Layer body, float ticks) {
        body.speed(1, ticks);
        if (deathTime > 0) { body.play("death", ticks); return; }
        Move m = now();
        if (m == Move.TUCK && home() != Home.NONE) { body.play("tuck_" + home().id, ticks); return; }
        if (m != Move.NONE && m.clip != null) { body.play(m.clip, ticks); return; }
        double dx = getX() - xo, dz = getZ() - zo, speed = Math.sqrt(dx * dx + dz * dz);
        body.play(speed > .02 ? "walk" : "idle", ticks);
        if (speed > .02) body.speed((float) Mth.clamp(speed / .16, .5, 2), ticks);
    }
    /** Over the body: which house is on its back. */
    @Override public void animateHead(Animator.Layer head, float ticks) { head.play("wear_" + home().id, ticks); }
    @Override public void tick() {
        super.tick();
        if (level().isClientSide() && home() == Home.COTTAGE && deathTime == 0 && random.nextInt(4) == 0) {
            Vec3 c = chimney(); level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y, c.z, 0, .05, 0);
        }
    }
    private Vec3 chimney() { return Anatomy.toWorld(this, 1, -.78, now() == Move.TUCK ? 3.9 : 5.2, .8); }
    private Vec3 spout() { return Anatomy.toWorld(this, 1, 0, 2.5, -2.3); }

    // ---- being hurt -------------------------------------------------------------------------------------------
    @Override public boolean hurtServer(ServerLevel w, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) { absolute = true; try { return super.hurtServer(w, source, amount); } finally { absolute = false; } }
        if (now() == Move.ARRIVE || isDeadOrDying() || source.is(DamageTypes.IN_WALL) || source.is(DamageTypeTags.IS_DROWNING) || source.getEntity() == this) return false;
        if (source.getEntity() instanceof LivingEntity by) provoke(by);
        boolean housed = home() != Home.NONE, hit = super.hurtServer(w, source, housed ? amount : (float) (amount * SOFT));
        if (hit && housed) {
            w.playSound(null, blockPosition(), home() == Home.BELL ? SoundEvents.BELL_BLOCK : home() == Home.TEAPOT ? SoundEvents.DECORATED_POT_HIT : SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, getSoundSource(), 1, 1.1f - .5f * solid / strength());
            if (solid <= 0) evict(w);
        }
        return hit;
    }
    /** While it is housed, whatever would have cost it health is taken out of the house, and no blow goes through the wall. */
    @Override public void setHealth(float value) {
        if (!absolute && level() instanceof ServerLevel && entityData != null && home() != Home.NONE && value < getHealth()) solid -= getHealth() - value;
        else super.setHealth(value);
    }
    /** The house comes down. */
    void evict(ServerLevel w) {
        if (home() == Home.NONE) return;
        Vacancy.debris(w, this, home(), 120); home(Home.NONE); drops.clear(); waves.clear(); hunt = 0; begin(Move.EVICTED);
        shake(w, 2, 0xffd2b0); SpellFx.spawn(w, position().add(0, 1.5, 0), SpellFx.FLASH, 0xffd2b0, 3, 10, null, 0, Vfx.Theme.EARTH); playSound(SoundEvents.TURTLE_EGG_BREAK, 2, .5f);
    }
    /** Someone hit it, or its property. */
    void provoke(LivingEntity by) {
        if (by == this || !Home.fair(by)) return;
        if (angry <= 0 && getTarget() == null && level() instanceof ServerLevel w) {
            for (ServerPlayer p : w.players()) if (p.distanceToSqr(this) < SIGHT * SIGHT) {
                p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.literal("Level " + Ladder.RENTFREE + ": The House Hunter").withStyle(ChatFormatting.GOLD)));
                p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal("RENTFREE").withStyle(ChatFormatting.RED)));
            }
        }
        angry = GRUDGE; if (getTarget() == null) setTarget(by);
        if (by instanceof ServerPlayer && fighters.add(by.getUUID()) && fighters.size() > people()) gather(fighters.size());
    }
    /** How many players it is as tough as now. */
    private int people() { return (int) Math.round((crowd - 1) / COMPANY) + 1; }
    /** More players, a tougher crab: 60% more for each one after the first, also when a friend joins late. How hurt it is stays the same. */
    void gather(int players) {
        double was = crowd; crowd = 1 + COMPANY * (Mth.clamp(players, 1, CROWD) - 1);
        float share = getHealth() / getMaxHealth(); getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH * crowd);
        absolute = true; try { setHealth(getMaxHealth() * share); } finally { absolute = false; }
        solid *= (float) (crowd / was);
    }

    // ---- behaviour --------------------------------------------------------------------------------------------
    @Override protected void customServerAiStep(ServerLevel w) {
        super.customServerAiStep(w);
        if (born < 0) born = w.getGameTime();
        if (w.getGameTime() - born > STAYS && getTarget() == null) { discard(); return; }
        if (den == null) den = position();
        setAirSupply(getMaxAirSupply());
        if (solid <= 0) evict(w);                  // something took its walls down without a blow
        if (now() != Move.NONE && ++moveTicks > now().ticks) { if (now() == Move.POINT) dash(); else begin(Move.NONE); }
        if (tickCount % 10 == 0) choose(w);
        weather(w); bars();
        LivingEntity t = getTarget();
        if (now() != Move.NONE) { if (now() != Move.SCUTTLE) halt(); act(w, t); }
        else if (t == null) roam(w);
        else fight(w, t);
        if (isInWater() && getDeltaMovement().y < .1) setDeltaMovement(getDeltaMovement().add(0, .03, 0));
        setYHeadRot(getYRot());
    }
    private void bars() {
        boolean on = getTarget() != null || now() == Move.EVICTED; setAggressive(on); life.setVisible(on); walls.setVisible(on && home() != Home.NONE);
        life.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0, 1)); walls.setProgress(Mth.clamp(solid / strength(), 0, 1));
        life.setName(home() != Home.NONE ? Ladder.named(Ladder.RENTFREE, getType().getDescription()) : Component.literal(now() == Move.EVICTED ? "Homeless! Hit it now!" : wanted != null ? "Smash the house it runs for!" : "Rentfree, homeless"));
        walls.setName(Component.literal("Its " + home().title.toLowerCase(java.util.Locale.ROOT) + ": break it"));
    }
    private void choose(ServerLevel w) {
        angry = Math.max(0, angry - 10); LivingEntity best = null; double near = SIGHT * SIGHT;
        if (angry > 0) {
            for (ServerPlayer p : w.players()) if (Home.fair(p) && p.distanceToSqr(this) < near) { near = p.distanceToSqr(this); best = p; }
            if (best == null && Home.fair(getLastHurtByMob()) && getLastHurtByMob().distanceToSqr(this) < SIGHT * SIGHT) best = getLastHurtByMob();
            if (best != null) angry = Math.max(angry, best.distanceToSqr(this) < 24 * 24 ? GRUDGE : angry);
        }
        setTarget(best);
        calm = best == null ? calm + 10 : 0;
        if (calm == FORGET && (getHealth() < getMaxHealth() || solid < strength() || spares(w).size() < 2)) settle(w);
    }
    /** Left alone, it mends itself and finds new homes, so a lost fight starts over. */
    void settle(ServerLevel w) {
        angry = 0; fighters.clear(); gather(1); absolute = true; try { setHealth(getMaxHealth()); } finally { absolute = false; }
        if (home() == Home.NONE) { var v = spares(w); if (v.isEmpty()) home(Home.COTTAGE); else { home(v.getFirst().home()); v.getFirst().shatter(w); } }
        solid = strength(); furnish(w);
    }
    List<Vacancy> spares(ServerLevel w) { return w.getEntitiesOfClass(Vacancy.class, getBoundingBox().inflate(40, 12, 40), v -> v.isAlive() && !v.worn()); }
    /** Sets out one empty home of each kind that is missing. */
    void furnish(ServerLevel w) {
        var missing = EnumSet.of(Home.COTTAGE, Home.BELL, Home.TEAPOT); missing.remove(home()); var there = spares(w); there.forEach(v -> missing.remove(v.home()));
        var taken = new ArrayList<Vec3>(); there.forEach(v -> taken.add(v.position()));
        for (Home h : missing) {
            Vec3 at = null;
            for (int i = 0; i < 40 && at == null; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = i < 25 ? 9 + random.nextDouble() * 6 : 4 + random.nextDouble() * 6;
                Vec3 q = new Vec3(getX() + Math.cos(a) * r, 0, getZ() + Math.sin(a) * r); q = new Vec3(q.x, floor(w, q), q.z);
                if (Math.abs(q.y - getY()) < 3 && w.getFluidState(BlockPos.containing(q).below()).isEmpty() && w.getFluidState(BlockPos.containing(q)).isEmpty()) { Vec3 f = q; if (taken.stream().allMatch(o -> o.distanceTo(f) > 6)) at = q; }
            }
            if (at == null) at = position();
            Vacancy v = Bosses.VACANCY.get().create(w, EntitySpawnReason.EVENT); if (v == null) continue;
            float yaw = random.nextInt(360); v.home(h); v.snapTo(at.x, at.y, at.z, yaw, 0); v.setYBodyRot(yaw); v.setYHeadRot(yaw); taken.add(at);
            w.addFreshEntity(v); dust(w, at, 30, 1.2);
        }
    }

    private void roam(ServerLevel w) {
        if (--graze <= 0) { graze = 120 + random.nextInt(240); double a = random.nextDouble() * Math.PI * 2, r = random.nextDouble() * 9; goal = den.add(Math.cos(a) * r, 0, Math.sin(a) * r); }
        if (goal == null || goal.subtract(position()).horizontalDistance() < 1.5 || horizontalCollision || !walk(w, goal, .09)) { goal = null; halt(); }
    }
    /** One step toward a point. False when there is a drop or deep water in the way. */
    private boolean walk(ServerLevel w, Vec3 to, double speed) {
        float off = face(to, 9); Vec3 look = Vec3.directionFromRotation(0, getYRot());
        if (getTarget() == null) { Vec3 step = position().add(look.scale(2.5)); if (Math.abs(floor(w, step) - getY()) > 2.2 || !w.getFluidState(BlockPos.containing(step.x, floor(w, step) - 1, step.z)).isEmpty()) return false; }
        if (off > 50) halt(); else setDeltaMovement(look.x * speed, getDeltaMovement().y, look.z * speed);
        return true;
    }

    private void fight(ServerLevel w, LivingEntity t) {
        if (home() == Home.NONE && hunt < 200) {
            var free = spares(w); wanted = free.stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
            if (wanted != null) {
                hunt++;
                if (wanted.position().subtract(position()).horizontalDistance() < 2.6) { begin(Move.MOVEIN); return; }
                walk(w, wanted.position(), .3); if (horizontalCollision && onGround()) setDeltaMovement(getDeltaMovement().add(0, .42, 0));
                return;
            }
        }
        wanted = null;
        double dist = t.position().subtract(position()).horizontalDistance(), up = t.getY() - getY(); float off = face(t.position(), 8);
        far = dist > 5 || up > 3 ? far + 1 : 0;
        if (--wait <= 0 && off < 40) {
            wait = home() == Home.NONE ? 16 : 20; int roll = random.nextInt(100); since++;
            if (home() != Home.NONE && since >= 3 && dist < 12) { since = 0; begin(Move.TUCK); return; }        // every third move belongs to the house
            if (up > 3 || dist > 16 || far > 100) { far = 0; begin(Move.FLING); return; }
            if (dist < 4.2) { begin(roll < 60 ? Move.PINCH : Move.SLAM); return; }
            if (dist > 5) { begin(roll < 60 ? Move.POINT : Move.FLING); return; }
            wait = 4;
        }
        if (dist > 3) { walk(w, t.position(), .17); if (horizontalCollision && onGround()) setDeltaMovement(getDeltaMovement().add(0, .42, 0)); } else halt();
    }

    private void act(ServerLevel w, LivingEntity t) {
        int k = moveTicks; Vec3 look = Vec3.directionFromRotation(0, getYRot());
        switch (now()) {
            case PINCH -> {
                if (k < 8 && t != null) face(t.position(), 9);
                if (k == 12) { playSound(SoundEvents.EVOKER_FANGS_ATTACK, 1.4f, .7f); strike(w, position().add(look.scale(2.8)).add(0, 1, 0), 2.1, 1, .7); }
            }
            case SLAM -> {
                if (k < 5 && t != null) face(t.position(), 12);
                if (k == 6) mark(w, position().add(look.scale(3)), 2.8, 13);
                if (k == 18) { Vec3 at = position().add(look.scale(3)); strike(w, at, 2.8, 1.3, .5); dust(w, at, 70, 1.6); playSound(SoundEvents.GENERIC_EXPLODE.value(), .8f, 1.3f); shake(w, 1, 0xffe0c0); }
            }
            case FLING -> {
                if (t != null) face(t.position(), 9);
                if (k == 18) { playSound(SoundEvents.SAND_BREAK, 2, .6f); if (t != null) for (int i = 0; i < 3; i++) lob(w, t.position().add(i == 0 ? Vec3.ZERO : scatter(3.5)), 22 + i * 5, false); }
            }
            case POINT -> {
                if (k < 8 && t != null) face(t.position(), 14);
                if (k == 8) { heading = Vec3.directionFromRotation(0, getYRot()); SpellFx.spawn(w, position().add(0, .3, 0), SpellFx.PATH, 0xff7a3d, .3f, 12, heading, 15, Vfx.Theme.PHYSICAL); playSound(SoundEvents.TURTLE_LAY_EGG, 2, .5f); }
            }
            case SCUTTLE -> {
                setDeltaMovement(heading.x * .75, getDeltaMovement().y, heading.z * .75); dust(w, position(), 4, .8);
                for (LivingEntity e : foes(w, 3)) if (getBoundingBox().inflate(.7, .2, .7).intersects(e.getBoundingBox()) && run.add(e.getUUID())) hit(w, e, 1.2, 1.1);
                if (horizontalCollision) {          // straight into something solid: that rattles the furniture
                    playSound(SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, 1.5f, .6f); shake(w, 1, 0xffe0c0);
                    if (home() != Home.NONE) solid -= 16;
                    begin(Move.NONE); wait = 40;
                }
            }
            case TUCK -> tucked(w, t, k);
            case MOVEIN -> {
                if (wanted == null || !wanted.isAlive()) { begin(Move.NONE); return; }
                if (k == 14) { home(wanted.home()); wanted.discard(); wanted = null; begin(Move.NONE); wait = 16; since = 2; playSound(SoundEvents.ARMOR_EQUIP_TURTLE.value(), 3, .5f); dust(w, position(), 50, 1.5); }
            }
            case ARRIVE -> { if (k < 22) { dust(w, position(), 12, 1.6); if (k % 4 == 0) playSound(SoundEvents.SAND_BREAK, 2, .5f); } }
            default -> { }
        }
    }
    private void dash() {
        run.clear(); begin(Move.SCUTTLE); playSound(SoundEvents.SPIDER_STEP, 3, .5f);
        setYRot(getYRot() + 90); setYBodyRot(getYRot());     // crabs go sideways
    }
    /** Shut in, and each home has its own way of saying so. It stands still, so this is also the time to hit it. */
    private void tucked(ServerLevel w, LivingEntity t, int k) {
        switch (home()) {
            case COTTAGE -> {
                if (k >= 18 && k <= 72 && k % 9 == 0) {
                    Vec3 c = chimney(); w.sendParticles(ParticleTypes.LAVA, c.x, c.y, c.z, 6, .2, .1, .2, 0); playSound(SoundEvents.FIRECHARGE_USE, 1, .8f);
                    var f = foes(w, 16); if (!f.isEmpty()) lob(w, f.get(random.nextInt(f.size())).position().add(k % 18 == 0 ? Vec3.ZERO : scatter(3)), 24, true);
                }
            }
            case BELL -> { if (k == 26 || k == 46 || k == 66) { waves.add(new Wave(position(), tickCount, new HashSet<>())); playSound(SoundEvents.BELL_BLOCK, 4, .5f); shake(w, 1, 0xefc673); } }
            case TEAPOT -> {
                if (k < 28 && t != null) face(t.position(), 9);
                if (k == 10) playSound(SoundEvents.LAVA_EXTINGUISH, 1.5f, 1.8f);
                Vec3 look = Vec3.directionFromRotation(0, getYRot()), from = spout();
                if (k == 14) SpellFx.spawn(w, position().add(look.scale(2)).add(0, .2, 0), SpellFx.PATH, 0x86aaee, .3f, 16, look, 9, Vfx.Theme.PHYSICAL);
                if (k >= 30 && k < 74) {
                    if (t != null) face(t.position(), .7f);
                    for (int i = 0; i < 7; i++) { double d = 1 + random.nextDouble() * 9; Vec3 q = from.add(look.scale(d)); w.sendParticles(i < 4 ? ParticleTypes.FALLING_WATER : ParticleTypes.CLOUD, q.x, Mth.lerp(d / 10, from.y, getY() + .4), q.z, 2, .3, .2, .3, .02); }
                    if (k % 4 == 0) playSound(SoundEvents.LAVA_EXTINGUISH, .7f, 1.3f);
                    if (k % 10 == 0) for (LivingEntity e : foes(w, 13)) { Vec3 to = e.position().subtract(position()); double along = to.dot(look); if (along > 1 && along < 11 && Math.abs(to.y) < 3 && to.subtract(look.scale(along)).horizontalDistance() < 1.3) scald(w, e, .4); }
                }
            }
            default -> begin(Move.NONE);
        }
    }

    /** What is still in the air or running along the floor. */
    private void weather(ServerLevel w) {
        for (var it = drops.iterator(); it.hasNext(); ) {
            Drop d = it.next(); double left = d.when - tickCount;
            if (left > 0) { if (left < 14) w.sendParticles(d.fire ? ParticleTypes.FLAME : ParticleTypes.POOF, d.at.x, d.at.y + left * .8, d.at.z, 3, .15, .15, .15, .01); continue; }
            it.remove(); w.sendParticles(d.fire ? ParticleTypes.LAVA : ParticleTypes.POOF, d.at.x, d.at.y + .2, d.at.z, 14, .7, .2, .7, .05); dust(w, d.at, 20, .8);
            w.playSound(null, BlockPos.containing(d.at), d.fire ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.SAND_BREAK, getSoundSource(), 1.2f, .8f);
            for (LivingEntity e : foes(w, 40)) if (e.getBoundingBox().distanceToSqr(d.at) < 1.8 * 1.8) { if (d.fire) { scald(w, e, .8); e.igniteForSeconds(2); } else hit(w, e, .7, .3); }
        }
        waves.removeIf(v -> tickCount - v.born > 24);
        for (Wave v : waves) {                      // the sound of a bell, along the floor: jump over it
            double r = 1.5 + (tickCount - v.born) * .45;
            for (int i = 0; i < 26; i++) { double a = i / 26.0 * Math.PI * 2 + r; w.sendParticles(ParticleTypes.WAX_ON, v.at.x + Math.cos(a) * r, v.at.y + .25, v.at.z + Math.sin(a) * r, 1, 0, .05, 0, 0); }
            for (LivingEntity e : foes(w, 16)) if (Math.abs(e.position().subtract(v.at).horizontalDistance() - r) < .7 && e.getY() - v.at.y < .6 && e.getY() - v.at.y > -2 && v.hit.add(e.getUUID())) hit(w, e, .8, .6);
        }
    }

    // ---- tools ------------------------------------------------------------------------------------------------
    private List<LivingEntity> foes(ServerLevel w, double range) { return w.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range), e -> e != this && Home.fair(e) && (e instanceof net.minecraft.world.entity.player.Player || e == getTarget() || e == getLastHurtByMob())); }
    private void strike(ServerLevel w, Vec3 at, double r, double times, double push) { for (LivingEntity e : foes(w, 8)) if (e.getBoundingBox().distanceToSqr(at) < r * r) hit(w, e, times, push); }
    private void hit(ServerLevel w, LivingEntity e, double times, double push) {
        if (!e.hurtServer(w, damageSources().mobAttack(this), (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * times))) return;
        Vec3 away = e.position().subtract(position()).multiply(1, 0, 1); away = away.lengthSqr() < .01 ? new Vec3(1, 0, 0) : away.normalize(); e.push(away.x * push, .25, away.z * push); e.needsSync = true;
        if (e instanceof ServerPlayer p) p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
    }
    private void scald(ServerLevel w, LivingEntity e, double times) { var s = damageSources().indirectMagic(this, this); Hit.of(s).element(Element.FIRE); e.hurtServer(w, s, (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * times)); }
    private void lob(ServerLevel w, Vec3 at, int lead, boolean fire) { drops.add(new Drop(at, tickCount + lead, fire)); mark(w, at, 1.8, lead); }
    private void mark(ServerLevel w, Vec3 at, double r, int lead) { SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.ZONE, 0xff7a3d, (float) r, lead, null, 0, Vfx.Theme.PHYSICAL); }
    private Vec3 scatter(double r) { return new Vec3((random.nextDouble() - .5) * 2 * r, 0, (random.nextDouble() - .5) * 2 * r); }
    private void dust(ServerLevel w, Vec3 at, int n, double r) { var under = w.getBlockState(BlockPos.containing(at.x, at.y - .5, at.z)); if (!under.isAir()) w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), at.x, at.y + .2, at.z, n, r, .2, r, .1); }
    private void shake(ServerLevel w, int strength, int rgb) { for (ServerPlayer p : w.players()) if (p.distanceToSqr(this) < 20 * 20) PacketDistributor.sendToPlayer(p, new ImpactFrame(strength, rgb)); }
    private float face(Vec3 at, float most) {
        float want = (float) Math.toDegrees(Mth.atan2(at.z - getZ(), at.x - getX())) - 90f; setYRot(getYRot() + Mth.clamp(Mth.wrapDegrees(want - getYRot()), -most, most));
        return Math.abs(Mth.wrapDegrees(want - getYRot()));
    }
    private void halt() { setDeltaMovement(getDeltaMovement().multiply(.4, 1, .4)); }
    static double floor(ServerLevel w, Vec3 at) { return w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z)); }

    /** A home for everyone who fought, up to as many as made it tougher. */
    @Override protected void dropCustomDeathLoot(ServerLevel w, DamageSource source, boolean byPlayer) {
        super.dropCustomDeathLoot(w, source, byPlayer);
        for (int i = 1; i < Math.min(people(), CROWD); i++) spawnAtLocation(w, Bosses.MOBILE_HOME.get());
    }
    @Override protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel w)) return;
        if (deathTime == 1) { drops.clear(); waves.clear(); for (Vacancy v : spares(w)) v.shatter(w); }
        if (deathTime >= 60 && !isRemoved()) { dust(w, position(), 80, 1.5); w.sendParticles(ParticleTypes.POOF, getX(), getY() + 1, getZ(), 40, 1, .6, 1, .05); remove(RemovalReason.KILLED); }
    }
    @Override protected BodyRotationControl createBodyControl() { return new BodyRotationControl(this) { @Override public void clientTick() { yBodyRot = getYRot(); yHeadRot = getYRot(); } }; }
    @Override public void startSeenByPlayer(ServerPlayer p) { super.startSeenByPlayer(p); life.addPlayer(p); walls.addPlayer(p); }
    @Override public void stopSeenByPlayer(ServerPlayer p) { super.stopSeenByPlayer(p); life.removePlayer(p); walls.removePlayer(p); }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isPushedByFluid(net.neoforged.neoforge.fluids.FluidType type) { return false; }
    @Override protected void doPush(Entity other) { }
    @Override public boolean causeFallDamage(double distance, float factor, DamageSource source) { return false; }
    @Override public boolean canUsePortal(boolean passenger) { return false; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.TURTLE_AMBIENT_LAND; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.TURTLE_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.TURTLE_DEATH; }
    @Override public float getVoicePitch() { return .5f; }

    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) {
        super.addAdditionalSaveData(out); out.putInt("Home", home().ordinal()); out.putFloat("Walls", solid); out.putDouble("Crowd", crowd); out.putLong("Born", born);
    }
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
        super.readAdditionalSaveData(in); crowd = in.getDoubleOr("Crowd", 1); home(Home.of(in.getIntOr("Home", 1))); solid = in.getFloatOr("Walls", (float) WALLS); born = in.getLongOr("Born", -1);
    }
}
