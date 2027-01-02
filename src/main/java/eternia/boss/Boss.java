package eternia.boss;

import eternia.model.Animated;
import eternia.model.Animator;
import eternia.power.Element;
import eternia.power.Hit;
import eternia.vfx.ImpactFrame;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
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
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import eternia.power.Vfx;

/**
 * What every boss shares (docs/BOSSES.md, "Making a boss"): it is calm until someone hits it, remembers who fights, gets
 * tougher with every friend, starts over when everybody has left, never breaks blocks, and leaves loot for each fighter.
 * A boss of its own says which {@link Move}s it has, {@link #pick}s one, and {@link #act}s it out tick by tick.
 * Its numbers, place, items and texts are in its {@link BossSpec}. PROVISIONAL BALANCE.
 */
public abstract class Boss extends Monster implements Animated {
    /** One thing it does: the name of the clip that shows it, and how many ticks it lasts. */
    public record Move(String id, int ticks) { }
    protected static final Move NONE = new Move("", 0), ARRIVE = new Move("arrive", 40), STUNNED = new Move("stunned", 80);

    /** What each further fighter adds to its health, and how many of them count. */
    public static final double COMPANY = .6; public static final int CROWD = 4;
    /** Ticks it stays angry, ticks of calm before it starts over, how far it follows, and how long it waits unbeaten. */
    static final int GRUDGE = 600, FORGET = 200, SIGHT = 40, BESIDE = 12; static final long STAYS = 24000L;

    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(Boss.class, EntityDataSerializers.INT);
    /** For subclasses: a number every client knows, such as a phase or how many shells are left. It picks nothing by itself. */
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(Boss.class, EntityDataSerializers.INT);

    private record Later(int at, Runnable what) { }
    private record Ring(Vec3 at, int born, double speed, double reach, double times, ParticleOptions look, Set<UUID> hit) { }
    /** All that are loaded, for those who want to know what the players near them do. */
    private static final Set<Boss> LOADED = Collections.newSetFromMap(new WeakHashMap<>());
    private static Boss striking; private static DamageSource crushing;

    private final ServerBossEvent life = new ServerBossEvent(UUID.randomUUID(), Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS),
        gauge = new ServerBossEvent(UUID.randomUUID(), Component.empty(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
    private final List<Later> later = new ArrayList<>();
    private final List<Ring> rings = new ArrayList<>();
    private final Set<UUID> fighters = new HashSet<>();
    /** When each fighter was last seen alive near it. Whoever falls is missed for {@link #GONE} ticks before the fight gets easier, and still gets paid. */
    private final java.util.Map<UUID, Long> seen = new java.util.HashMap<>(); static final long GONE = 600;
    private final BossSpec spec; private final boolean even;
    private double crowd = 1, leash;
    private int moveTicks, moveLasts, angry, calm, graze, lost; private long born = -1;
    private boolean kept;
    /** Where it lives, and where it is walking while nobody fights it. */
    protected Vec3 den, goal;
    /** Where it last had something under its feet, and how far it may fall from there before it comes back. */
    private Vec3 stood; static final int FALLS = 12;
    /** Ticks until it picks its next move. */
    protected int wait = 20;
    /** How much more a blow does while it is stunned. */
    protected double soft = 1.5;

    protected Boss(EntityType<? extends Boss> type, Level level) { super(type, level); spec = BossSpec.of(type); even = Ladder.even(); xpReward = Ladder.xp(rank()); setPersistenceRequired(); if (even) { gather(1); getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(Ladder.ATTACK); setHealth(getMaxHealth()); } life.setName(title()); life.setVisible(false); gauge.setVisible(false); }

    // ---- what each boss says for itself -----------------------------------------------------------------------
    /** Its moves, always the same list in the same order. Each needs a clip of that name. */
    protected abstract List<Move> moves();
    /** The next move, or null to come closer first. {@code dist} is along the floor, {@code up} how much higher the target stands. */
    protected abstract Move pick(ServerLevel w, LivingEntity t, double dist, double up);
    /** One tick of a move; {@code k} counts from 1. The target may be null. */
    protected abstract void act(ServerLevel w, Move m, int k, LivingEntity t);

    /** A blow is about to land. Returns what it does: the same, more, less, or 0 for nothing at all. */
    protected float struck(ServerLevel w, DamageSource source, float amount) { return amount; }
    /** One of its own hits was met: "guard", "parry", "dodge", or "smashed" and "broken" when the guard gave way. */
    protected void answered(ServerPlayer p, String how) { }
    /** A player within 24 blocks pulled off a move of the combat system: guard, parry, riposte, dodge, heavy, plunge... Only while it is angry. */
    protected void watched(ServerPlayer p, String move) { }
    /** One of its props is about to take a blow. True when this boss deals with that itself, so the prop keeps whole. */
    protected boolean touched(ServerLevel w, Prop prop, LivingEntity by) { return false; }
    /** One of its props was smashed. */
    protected void smashed(ServerLevel w, Prop prop, LivingEntity by) { }
    /** A move has just ended by itself. Begin another here to chain them. */
    protected void ended(ServerLevel w, Move m) { }
    /** Every tick while it is alive, moves or not. */
    protected void always(ServerLevel w) { }
    /** It starts over, because everybody left. */
    protected void restart(ServerLevel w) { }
    /** The fight has just begun. */
    protected void begun(ServerLevel w, LivingEntity by) { }
    /** Blocks a tick while it fights, and while it strolls. */
    protected double pace() { return .2; }
    protected double stroll() { return .08; }
    /** How near it wants to be to its target, and how far it strolls from home. */
    protected double near() { return getBbWidth() * .5 + 1.6; }
    protected double range() { return 9; }
    /** Ticks of rest between two moves, and how many degrees it turns in a tick. */
    protected int rest() { return 18; }
    protected float turn() { return 9; }
    /** Whether it swims up when it is in water, as anything does that lives on land. */
    protected boolean buoyant() { return true; }
    /** What the life bar says. */
    protected Component title() { return getType().getDescription(); }

    // ---- state ------------------------------------------------------------------------------------------------
    public final BossSpec spec() { return spec; }
    /** Its step on the {@link Ladder}. */
    public final int rank() { return even ? 1 : spec.level(); }
    /** Its health against one player. */
    final double alone() { return Ladder.health(rank()); }
    /** While nobody fights it, its name and level stand over its head, so everyone can see what they would pick a fight with. */
    @Override public boolean shouldShowName() { return super.shouldShowName() || !isAggressive() && now() != ARRIVE && isAlive() && !isInvisible(); }
    @Override public Component getDisplayName() { return Ladder.named(rank(), super.getDisplayName()); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(MOVE, 0); b.define(STATE, 0); }
    /** A boss whose size hangs on its state gets its new size on both sides. */
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) { super.onSyncedDataUpdated(key); if (STATE.equals(key)) refreshDimensions(); }
    private Move move(int i) { return switch (i) { case 0 -> NONE; case 1 -> ARRIVE; case 2 -> STUNNED; default -> i - 3 < moves().size() ? moves().get(i - 3) : NONE; }; }
    public final Move now() { return move(entityData.get(MOVE)); }
    public final boolean stunned() { return now() == STUNNED; }
    /** How many ticks into its move it is. */
    protected final int ticksIn() { return moveTicks; }
    public void begin(Move m) { begin(m, m.ticks); }
    /** The same move, but shorter or longer. */
    public void begin(Move m, int ticks) {
        int i = m == NONE ? 0 : m == ARRIVE ? 1 : m == STUNNED ? 2 : 3 + moves().indexOf(m);
        if (m != NONE && m != ARRIVE && m != STUNNED && i < 3) throw new IllegalArgumentException(spec.id + " has no move " + m.id);
        entityData.set(MOVE, i); moveTicks = 0; moveLasts = ticks;
    }
    /** Knocks it down: it stops whatever it does, and blows do {@link #soft} times as much. The bar says so. */
    public void stun(int ticks) {
        if (isDeadOrDying() || !(level() instanceof ServerLevel w)) return;
        calm(); begin(STUNNED, ticks); shake(w, 2, 0xffe0c0); SpellFx.spawn(w, position().add(0, getBbHeight() * .6, 0), SpellFx.FLASH, 0xffe9a8, getBbWidth(), 10, null, 0, Vfx.Theme.LIGHT);
    }
    protected final int state() { return entityData.get(STATE); }
    protected final void state(int v) { entityData.set(STATE, v); }
    /** 1 when it is unhurt, 0 when it is dead. */
    protected final float share() { return getHealth() / getMaxHealth(); }
    /** A second bar under its life. Null hides it. */
    protected final void gauge(String text, double share, BossEvent.BossBarColor color) {
        gauge.setVisible(text != null && life.isVisible()); if (text == null) return;
        gauge.setName(Component.literal(text)); gauge.setProgress((float) Mth.clamp(share, 0, 1)); gauge.setColor(color);
    }
    /** Waits here for good: it never leaves by itself, and gives up whoever goes further than this from its home. */
    public void hold(Vec3 home, double leash) { den = home; this.leash = leash; kept = true; }
    /** Players who have hit it in this fight. */
    protected final List<ServerPlayer> fighters(ServerLevel w) { var out = new ArrayList<ServerPlayer>(); for (ServerPlayer p : w.players()) if (fighters.contains(p.getUUID()) && p.isAlive()) out.add(p); return out; }

    // ---- looks ------------------------------------------------------------------------------------------------
    @Override public String modelNamespace() { return "eternia"; }
    @Override public String modelName() { return "boss/" + spec.id; }
    @Override public String texturePath() { return "textures/entity/boss/" + spec.id + ".png"; }
    @Override public String glowPath() { return spec.glows ? "textures/entity/boss/" + spec.id + "_glow.png" : null; }
    @Override public boolean ownDeath() { return true; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 128 * 128; }
    /** The clip for right now: death, the move, or walk and idle. */
    @Override public void animate(Animator.Layer body, float ticks) {
        body.speed(1, ticks);
        if (deathTime > 0) { body.play("death", ticks); return; }
        Move m = now();
        if (m != NONE) { body.play(m.id, ticks); return; }
        double dx = getX() - xo, dz = getZ() - zo, speed = Math.sqrt(dx * dx + dz * dz);
        body.play(speed > .02 ? "walk" : "idle", ticks);
        if (speed > .02) body.speed((float) Mth.clamp(speed / .16, .5, 2), ticks);
    }

    // ---- being hurt -------------------------------------------------------------------------------------------
    @Override public boolean hurtServer(ServerLevel w, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(w, source, amount);
        if (now() == ARRIVE || isDeadOrDying() || source.getEntity() == this || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CACTUS) || source.is(DamageTypes.SWEET_BERRY_BUSH) || source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypeTags.IS_FALL)) return false;
        if (source.getEntity() instanceof LivingEntity by) provoke(by);
        if (!even && source.getEntity() instanceof ServerPlayer p) amount *= (float) Ladder.reach(rank(), Ladder.strength(p));
        float does = struck(w, source, amount); if (does <= 0) return false;
        double most = even ? Double.MAX_VALUE : getMaxHealth() * Ladder.BLOW; return super.hurtServer(w, source, (float) (Math.min(does, most) * (stunned() ? soft : 1)));
    }
    /** Whether a boss may hit this one. */
    public static boolean fair(LivingEntity t) { return t != null && t.isAlive() && !(t instanceof Prop) && Home.fair(t); }
    /** Someone hit it, or something of its own. */
    public void provoke(LivingEntity by) {
        if (by == this || by instanceof Boss || !fair(by) || !(level() instanceof ServerLevel w)) return;
        boolean first = angry <= 0 && getTarget() == null;
        angry = GRUDGE; setLastHurtByMob(by); if (getTarget() == null) setTarget(by);
        if (by instanceof net.minecraft.world.entity.OwnableEntity pet && pet.getOwner() instanceof ServerPlayer p && p.level() == w && p.distanceToSqr(this) < SIGHT * SIGHT) joins(p);
        if (by instanceof ServerPlayer p) joins(p);
        if (!first) return;
        for (ServerPlayer p : w.players()) if (p.distanceToSqr(this) < SIGHT * SIGHT) {
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("Level " + rank() + ": " + spec.epithet).withStyle(ChatFormatting.GOLD)));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(spec.name.toUpperCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.RED)));
        }
        begun(w, by);
    }
    private void joins(ServerPlayer p) { fighters.add(p.getUUID()); seen.put(p.getUUID(), p.level().getGameTime()); if (here(p.level()) > people()) gather(here(p.level())); }
    /** How many fighters are here, or left so short a time ago that they may still come back. */
    private int here(ServerLevel w) { int n = 0; for (UUID u : fighters) if (w.getGameTime() - seen.getOrDefault(u, 0L) < GONE) n++; return n; }
    /** Fighters who are gone for good no longer make it tougher for those who stay. */
    private void count(ServerLevel w) {
        for (ServerPlayer p : w.players()) if (fighters.contains(p.getUUID()) && p.isAlive() && p.distanceToSqr(this) < Ladder.PAID * Ladder.PAID) seen.put(p.getUUID(), w.getGameTime());
        int n = Math.min(CROWD, here(w)); if (n > 0 && n < people()) gather(n);
    }
    /** Whether one player fights it alone. */
    protected final boolean duel() { return people() < 2; }
    /** Their names, for a bar that everybody reads: in a group "you" could be anyone. */
    protected final String names(ServerLevel w, java.util.Collection<UUID> who) {
        var out = new java.util.ArrayList<String>(); for (UUID u : who) if (w.getPlayerByUUID(u) instanceof Player p) out.add(p.getScoreboardName());
        return out.size() > 3 ? out.get(0) + ", " + out.get(1) + " and " + (out.size() - 2) + " more" : String.join(", ", out);
    }
    private int people() { return (int) Math.round((crowd - 1) / COMPANY) + 1; }
    /** More players, a tougher boss, also when a friend joins late. How hurt it is stays the same. */
    void gather(int players) {
        float share = share(); crowd = 1 + COMPANY * (Mth.clamp(players, 1, CROWD) - 1);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(alone() * crowd); setHealth(getMaxHealth() * share);
    }
    /** How many times as tough as a boss of level 1 against one player it is. Whatever a shell or a lock takes as a plain number has to be multiplied by this. */
    protected final double crowd() { return crowd * alone() / Ladder.HEALTH; }

    // ---- behaviour --------------------------------------------------------------------------------------------
    @Override protected void customServerAiStep(ServerLevel w) {
        super.customServerAiStep(w);
        LOADED.add(this);
        if (born < 0) born = w.getGameTime();
        if (!kept && w.getGameTime() - born > STAYS && getTarget() == null) { discard(); return; }
        if (den == null) den = position();
        setAirSupply(getMaxAirSupply());
        if (now() != NONE && ++moveTicks > moveLasts) { Move was = now(); begin(NONE); wait = (int) Math.round(rest() * Ladder.pause(rank())); ended(w, was); }
        if (tickCount % 10 == 0) choose(w);
        if (onGround() || isInLiquid()) stood = position(); else if (falling(w)) back(w);
        pending(w); always(w);
        boolean on = getTarget() != null || stunned(); setAggressive(on); life.setVisible(on); if (!on) gauge.setVisible(false);
        life.setProgress(Mth.clamp(share(), 0, 1)); life.setName(stunned() ? Component.literal("Stunned! Hit it now!") : Ladder.named(rank(), title()));
        LivingEntity t = getTarget();
        if (now() == ARRIVE) { halt(); arriving(w, moveTicks); }
        else if (stunned()) { halt(); if (tickCount % 6 == 0) w.sendParticles(ParticleTypes.CRIT, getX(), getY() + getBbHeight() + .3, getZ(), 4, .5, .1, .5, .02); }
        else if (now() != NONE) act(w, now(), moveTicks, t);
        else if (t == null) roam(w);
        else fight(w, t);
        if (buoyant() && isInWater() && getDeltaMovement().y < .1) setDeltaMovement(getDeltaMovement().add(0, .03, 0));
        setYHeadRot(getYRot());
    }
    /** How it turns up: out of the ground, unless a boss has another way. */
    protected void arriving(ServerLevel w, int k) { if (k < 24) { dust(w, position(), 12, getBbWidth() * .6); if (k % 4 == 0) playSound(w.getBlockState(BlockPos.containing(getX(), getY() - .5, getZ())).getSoundType().getBreakSound(), 2, .5f); } }
    private void choose(ServerLevel w) {
        angry = Math.max(0, angry - 10); LivingEntity best = null; double near = SIGHT * SIGHT; if (!fighters.isEmpty()) count(w);
        if (angry > 0) {
            for (ServerPlayer p : w.players()) if (fighters.contains(p.getUUID()) && wanted(p) && p.distanceToSqr(this) < near) { near = p.distanceToSqr(this); best = p; }
            // Whoever only looks on is left alone, unless nobody who fights is here and they stand right beside it.
            if (best == null) { near = BESIDE * BESIDE; for (ServerPlayer p : w.players()) if (wanted(p) && p.distanceToSqr(this) < near) { near = p.distanceToSqr(this); best = p; } }
            if (best == null && wanted(getLastHurtByMob()) && getLastHurtByMob().distanceToSqr(this) < SIGHT * SIGHT) best = getLastHurtByMob();
            if (best != null && best.distanceToSqr(this) < 24 * 24) angry = GRUDGE;
        }
        setTarget(best); calm = best == null ? calm + 10 : 0;
        if (calm == FORGET || calm > FORGET && calm % FORGET == 0 && share() < 1) settle(w);
    }
    private boolean wanted(LivingEntity e) { return fair(e) && (leash <= 0 || den == null || e.position().distanceToSqr(den) < leash * leash); }
    /** Left alone, it mends itself, so a lost fight starts over. */
    public void settle(ServerLevel w) { Rush.calmed(this); angry = 0; fighters.clear(); seen.clear(); calm(); gather(1); setHealth(getMaxHealth()); clear(w); restart(w); }
    /** Forgets everything it has under way. */
    protected final void calm() { later.clear(); rings.clear(); }
    private void clear(ServerLevel w) { for (Prop p : props(w)) p.discard(); }

    private void roam(ServerLevel w) {
        if (range() <= 0) { if (den.subtract(position()).horizontalDistance() > 1.5) step(w, den, stroll()); else halt(); return; }
        if (--graze <= 0) { graze = 120 + random.nextInt(240); double a = random.nextDouble() * Math.PI * 2, r = random.nextDouble() * range(); goal = den.add(Math.cos(a) * r, 0, Math.sin(a) * r); }
        if (goal == null || goal.subtract(position()).horizontalDistance() < 1.5 || horizontalCollision || !safe(w) || !step(w, goal, stroll())) { goal = null; halt(); }
    }
    /** Nobody is chasing it, so it does not walk off a cliff or into a lake. */
    protected boolean safe(ServerLevel w) {
        Vec3 q = position().add(Vec3.directionFromRotation(0, getYRot()).scale(getBbWidth() * .5 + 1.2)); double y = floor(w, q);
        return Math.abs(y - getY()) < 2.2 && w.getFluidState(BlockPos.containing(q.x, y - .5, q.z)).isEmpty() && w.getFluidState(BlockPos.containing(q.x, y + .2, q.z)).isEmpty();
    }
    /** One step toward a point. Override it for bosses that swim or fly. False when it will not go there. */
    protected boolean step(ServerLevel w, Vec3 to, double speed) {
        float off = face(to, turn()); Vec3 look = look();
        if (off > 50) { halt(); return true; }
        setDeltaMovement(look.x * speed, getDeltaMovement().y, look.z * speed);
        if (horizontalCollision && onGround() && getTarget() != null) setDeltaMovement(getDeltaMovement().add(0, .5, 0));
        return true;
    }
    /** Between two moves, with a target. */
    protected void fight(ServerLevel w, LivingEntity t) {
        double dist = t.position().subtract(position()).horizontalDistance(), up = t.getY() - getY(); float off = face(t.position(), turn());
        lost = dist > near() + 2 || Math.abs(up) > 4 ? lost + 1 : 0;
        if (lost > 140) { lost = 0; if (catchUp(w, t)) return; }
        if (--wait <= 0 && off < 40) { Move m = pick(w, t, dist, up); if (m != null) { lost = Math.min(lost, 100); begin(m); return; } wait = 3; }
        if (dist > near()) step(w, t.position(), pace()); else halt();
    }
    /** It can't get there on foot (trees, walls, a pillar): it digs itself in and comes up beside its target. */
    protected boolean catchUp(ServerLevel w, LivingEntity t) {
        for (int i = 0; i < 24; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = getBbWidth() * .5 + 2 + random.nextDouble() * 4; Vec3 q = t.position().add(Math.cos(a) * r, 0, Math.sin(a) * r); q = new Vec3(q.x, floor(w, q), q.z);
            if (Math.abs(q.y - t.getY()) > 6 || leash > 0 && q.distanceToSqr(den) > leash * leash || !w.noCollision(this, getBoundingBox().move(q.subtract(position())).deflate(.1, 0, .1).move(0, .05, 0))) continue;
            dust(w, position(), 60, getBbWidth() * .6); teleportTo(q.x, q.y, q.z); begin(ARRIVE, 24); return true;
        }
        return false;
    }

    /** It charged or was thrown over an edge, and there is nothing below for a long way: a ravine, or the End. */
    private boolean falling(ServerLevel w) { return stood != null && !isNoGravity() && now() != ARRIVE && getDeltaMovement().y < 0 && getY() < stood.y - FALLS && Double.isNaN(Place.search(w, position(), 0, FALLS)); }
    private void back(ServerLevel w) { setDeltaMovement(Vec3.ZERO); resetFallDistance(); teleportTo(stood.x, stood.y, stood.z); begin(ARRIVE, 24); }

    private void pending(ServerLevel w) {
        for (var it = List.copyOf(later).iterator(); it.hasNext(); ) { Later l = it.next(); if (l.at <= tickCount && later.remove(l)) l.what.run(); }
        rings.removeIf(v -> radius(v) > v.reach);
        for (Ring v : List.copyOf(rings)) {
            double r = radius(v); int n = (int) Mth.clamp(r * 7, 14, 60);
            for (int i = 0; i < n; i++) { double a = (double) i / n * Math.PI * 2 + r; w.sendParticles(v.look, v.at.x + Math.cos(a) * r, v.at.y + .25, v.at.z + Math.sin(a) * r, 1, 0, .05, 0, 0); }
            for (LivingEntity e : foes(w, v.reach + 3)) if (Math.abs(e.position().subtract(v.at).horizontalDistance() - r) < .7 && e.getY() - v.at.y < .6 && e.getY() - v.at.y > -2 && v.hit.add(e.getUUID())) hit(w, e, v.times, .6);
        }
    }
    private double radius(Ring v) { return 1.5 + (tickCount - v.born) * v.speed; }

    // ---- tools for moves --------------------------------------------------------------------------------------
    /** Does something in so many ticks. A stun, a reset or its death calls it off. */
    protected final void later(int ticks, Runnable what) { later.add(new Later(tickCount + ticks, what)); }
    protected final Vec3 look() { return Vec3.directionFromRotation(0, getYRot()); }
    /** A point this far in front of it, on its own level. */
    protected final Vec3 ahead(double d) { return position().add(look().scale(d)); }
    /** Everyone it may hit: all players near it, and whatever else it fights. */
    protected final List<LivingEntity> foes(ServerLevel w, double range) { return w.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range), e -> e != this && fair(e) && (e instanceof Player || e == getTarget() || e == getLastHurtByMob())); }
    /** A blow with its body: can be guarded, parried and dodged. {@code times} its attack; {@code push} in blocks a tick. */
    protected final boolean hit(ServerLevel w, LivingEntity e, double times, double push) { return land(w, e, damageSources().mobAttack(this), times, push); }
    /** A blow that breaks a guard, as a player's heavy strike does. Only a parry or a dodge stops it, so announce it well. */
    protected final boolean crush(ServerLevel w, LivingEntity e, double times, double push) { var s = damageSources().mobAttack(this); crushing = s; try { return land(w, e, s, times, push); } finally { crushing = null; } }
    /** Harm without a blow (fire, spores, lightning): can be dodged, not guarded. */
    protected final boolean harm(ServerLevel w, LivingEntity e, double times, Element element) { var s = damageSources().indirectMagic(this, this); Hit.of(s).element(element); return land(w, e, s, times, 0); }
    private boolean land(ServerLevel w, LivingEntity e, DamageSource s, double times, double push) {
        Boss before = striking; striking = this; boolean hit;
        try { hit = e.hurtServer(w, s, (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * times)); } finally { striking = before; }
        if (hit && push != 0) { Vec3 away = e.position().subtract(position()).multiply(1, 0, 1); shove(e, (away.lengthSqr() < .01 ? look() : away.normalize()).scale(push).add(0, .25, 0)); }
        return hit;
    }
    /** Throws somebody, players included. */
    protected static void shove(LivingEntity e, Vec3 by) { e.push(by.x, by.y, by.z); e.needsSync = true; if (e instanceof ServerPlayer p) p.connection.send(new ClientboundSetEntityMotionPacket(p)); }
    /** Hits everyone within {@code r} of a point. Returns how many blows landed. */
    protected final int strike(ServerLevel w, Vec3 at, double r, double times, double push) { int n = 0; for (LivingEntity e : foes(w, at.distanceTo(position()) + r)) if (e.getBoundingBox().distanceToSqr(at) < r * r && hit(w, e, times, push)) n++; return n; }
    /** Hits everyone in front of it, {@code degrees} to either side. */
    protected final int sweep(ServerLevel w, double reach, double degrees, double times, double push) {
        int n = 0; Vec3 look = look();
        for (LivingEntity e : foes(w, reach)) { Vec3 to = e.position().subtract(position()).multiply(1, 0, 1); double d = to.length() - e.getBbWidth() * .5; if (d < reach && Math.abs(e.getY() - getY()) < getBbHeight() && (d < .6 || to.normalize().dot(look) > Math.cos(Math.toRadians(degrees))) && hit(w, e, times, push)) n++; }
        return n;
    }
    /** Hits everyone its body touches who is not in {@code already}: for charges and rolls. */
    protected final int ram(ServerLevel w, Set<UUID> already, double times, double push) { int n = 0; for (LivingEntity e : foes(w, 3)) if (getBoundingBox().inflate(.6, .2, .6).intersects(e.getBoundingBox()) && already.add(e.getUUID()) && hit(w, e, times, push)) n++; return n; }
    /** Everyone within {@code width} of a line on the floor. */
    protected final List<LivingEntity> along(ServerLevel w, Vec3 from, Vec3 dir, double length, double width) {
        Vec3 d = dir.multiply(1, 0, 1).normalize(); var out = new ArrayList<LivingEntity>();
        for (LivingEntity e : foes(w, length + 4)) { Vec3 to = e.position().subtract(from); double a = to.dot(d); if (a > -.5 && a < length && Math.abs(to.y) < 3.5 && to.subtract(d.scale(a)).horizontalDistance() < width + e.getBbWidth() * .5) out.add(e); }
        return out;
    }
    /** A circle on the floor: something lands there in {@code lead} ticks. */
    protected final void mark(ServerLevel w, Vec3 at, double r, int lead) { SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.ZONE, spec.color, (float) r, lead, null, 0, Vfx.Theme.PHYSICAL); }
    /** A line on the floor, the same way. */
    protected final void line(ServerLevel w, Vec3 from, Vec3 dir, double length, int lead) { SpellFx.spawn(w, from.add(0, .3, 0), SpellFx.PATH, spec.color, .3f, lead, dir, (float) length, Vfx.Theme.PHYSICAL); }
    /** Something falls into a marked circle and hits whoever still stands there; {@code onto} also runs there. */
    protected final void lob(ServerLevel w, Vec3 at, double r, int lead, double times, ParticleOptions look, java.util.function.Consumer<Vec3> onto) {
        mark(w, at, r, lead);
        for (int i = 1; i < Math.min(14, lead); i++) { int left = i; later(lead - i, () -> w.sendParticles(look, at.x, at.y + left * .8, at.z, 3, .15, .15, .15, .01)); }
        later(lead, () -> { w.sendParticles(look, at.x, at.y + .3, at.z, 16, r * .4, .2, r * .4, .05); dust(w, at, 20, r * .5); strike(w, at, r, times, .3); if (onto != null) onto.accept(at); });
    }
    /** A ring that runs outward along the floor. Jump over it. */
    protected final void ring(Vec3 at, double speed, double reach, double times, ParticleOptions look) { rings.add(new Ring(at, tickCount, speed, reach, times, look, new HashSet<>())); }
    protected final Vec3 scatter(double r) { return new Vec3((random.nextDouble() - .5) * 2 * r, 0, (random.nextDouble() - .5) * 2 * r); }
    /** Bits of the ground it stands on. */
    protected final void dust(ServerLevel w, Vec3 at, int n, double r) { var under = w.getBlockState(BlockPos.containing(at.x, at.y - .5, at.z)); if (!under.isAir()) w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), at.x, at.y + .2, at.z, n, r, .2, r, .1); }
    protected final void shake(ServerLevel w, int strength, int rgb) { for (ServerPlayer p : w.players()) if (p.distanceToSqr(this) < 20 * 20) PacketDistributor.sendToPlayer(p, new ImpactFrame(strength, rgb)); }
    /** Turns toward a point, at most so many degrees. Returns how far off it still is. */
    protected final float face(Vec3 at, float most) {
        float want = (float) Math.toDegrees(Mth.atan2(at.z - getZ(), at.x - getX())) - 90f; setYRot(getYRot() + Mth.clamp(Mth.wrapDegrees(want - getYRot()), -most, most));
        return Math.abs(Mth.wrapDegrees(want - getYRot()));
    }
    protected final void halt() { setDeltaMovement(getDeltaMovement().multiply(.4, isNoGravity() ? .4 : 1, .4)); }
    /** Carries it straight ahead for one tick, for charges. */
    protected final void rush(Vec3 heading, double speed) { setDeltaMovement(heading.x * speed, getDeltaMovement().y, heading.z * speed); }
    /** Where a leap toward a point ends: at most so far away, on the floor, and with room for it; where it stands when there is none. */
    protected final Vec3 landing(ServerLevel w, Vec3 from, Vec3 to, double most) {
        Vec3 d = to.subtract(from); if (d.horizontalDistance() > most) to = from.add(d.normalize().scale(most)); to = new Vec3(to.x, floor(w, to.add(0, 1, 0)), to.z);
        return w.noCollision(this, getBoundingBox().move(to.subtract(position())).deflate(.3, 0, .3).move(0, .7, 0)) ? to : from;
    }
    /** One tick of a leap: {@code u} runs from 0 to 1, {@code high} is the top of the curve. */
    protected final void leap(Vec3 from, Vec3 to, double u, double high) { Vec3 q = from.lerp(to, u).add(0, Math.sin(u * Math.PI) * high, 0); setDeltaMovement(Vec3.ZERO); setPos(q.x, q.y, q.z); resetFallDistance(); needsSync = true; }
    /** The floor under a point, looked for near its own height, so caves and the Nether work too. */
    protected double floor(ServerLevel w, Vec3 at) { return Place.floor(w, at, 4, 12); }
    /** Whether there is a drop under a point that a charge should stop at, a bottomless one too. */
    protected final boolean cliff(ServerLevel w, Vec3 at) { double y = Place.search(w, new Vec3(at.x, getY(), at.z), 4, 12); return Double.isNaN(y) || y < getY() - 2.5; }

    /** Sets a prop of this boss down ({@link BossSpec#prop}). It is gone when the boss is beaten or starts over. */
    protected final Prop prop(ServerLevel w, BossSpec.PropType type, Vec3 at) {
        Prop p = type.type().get().create(w, net.minecraft.world.entity.EntitySpawnReason.EVENT); if (p == null) return null;
        float yaw = random.nextInt(360); p.own(this); p.snapTo(at.x, at.y, at.z, yaw, 0); p.setYBodyRot(yaw); p.setYHeadRot(yaw); w.addFreshEntity(p); return p;
    }
    public final List<Prop> props(ServerLevel w) { return w.getEntitiesOfClass(Prop.class, new AABB(blockPosition()).inflate(64), p -> p.isAlive() && p.owner() == this); }

    // ---- what the combat system tells it ----------------------------------------------------------------------
    /** Whether this blow of a boss goes through guards. Asked by eternia.combat.Guard. */
    public static boolean crushing(DamageSource s) { return s != null && s == crushing; }
    static void listen() {
        eternia.combat.Guard.listen((p, move) -> {
            if (striking != null && Set.of("guard", "parry", "dodge", "smashed", "broken").contains(move)) striking.answered(p, move);
            for (Boss b : List.copyOf(LOADED)) if (b.isAlive() && b.angry > 0 && b.level() == p.level() && b.distanceToSqr(p) < 24 * 24) b.watched(p, move);
        });
    }

    // ---- the end ----------------------------------------------------------------------------------------------
    @Override public void die(DamageSource source) { boolean was = dead; super.die(source); if (!was && dead && level() instanceof ServerLevel w) Ladder.pay(w, this, spec.id, spec.name, rank(), fighters, source); }
    /** Its loot table once for everybody who fought, up to as many as made it tougher. */
    @Override protected void dropFromLootTable(ServerLevel w, DamageSource source, boolean byPlayer) { for (int i = 0; i < Mth.clamp(Ladder.earned(w, this, fighters).size(), 1, CROWD); i++) super.dropFromLootTable(w, source, byPlayer); }
    @Override protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel w)) return;
        if (deathTime == 1) { calm(); clear(w); life.setVisible(false); gauge.setVisible(false); }
        if (deathTime >= 60 && !isRemoved()) { dust(w, position(), 80, 1.5); w.sendParticles(ParticleTypes.POOF, getX(), getY() + 1, getZ(), 40, 1, .6, 1, .05); remove(RemovalReason.KILLED); }
    }
    @Override protected BodyRotationControl createBodyControl() { return new BodyRotationControl(this) { @Override public void clientTick() { yBodyRot = getYRot(); yHeadRot = getYRot(); } }; }
    @Override public void startSeenByPlayer(ServerPlayer p) { super.startSeenByPlayer(p); life.addPlayer(p); gauge.addPlayer(p); }
    @Override public void stopSeenByPlayer(ServerPlayer p) { super.stopSeenByPlayer(p); life.removePlayer(p); gauge.removePlayer(p); }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isPushedByFluid(net.neoforged.neoforge.fluids.FluidType type) { return false; }
    @Override protected void doPush(Entity other) { }
    @Override public boolean causeFallDamage(double distance, float factor, DamageSource source) { return false; }
    @Override public boolean canUsePortal(boolean passenger) { return false; }

    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) {
        super.addAdditionalSaveData(out); out.putDouble("Crowd", crowd); out.putLong("Born", born); out.putDouble("Leash", leash); out.putBoolean("Kept", kept);
        if (den != null) { out.putDouble("DenX", den.x); out.putDouble("DenY", den.y); out.putDouble("DenZ", den.z); }
    }
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
        super.readAdditionalSaveData(in); crowd = in.getDoubleOr("Crowd", 1); born = in.getLongOr("Born", -1); leash = in.getDoubleOr("Leash", 0); kept = in.getBooleanOr("Kept", false);
        double x = in.getDoubleOr("DenX", Double.NaN); if (!Double.isNaN(x)) den = new Vec3(x, in.getDoubleOr("DenY", 0), in.getDoubleOr("DenZ", 0));
    }
}
