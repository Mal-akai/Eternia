package eternia.creature;

import eternia.model.Animated;
import eternia.model.Animator;
import eternia.power.Element;
import eternia.power.Hit;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * One class for every living-world creature in {@link Roster}: its definition decides size, stats, movement
 * (walk, fly, swim), temperament and attacks. Attacks are the shared building blocks from issue #16: melee, push,
 * dash (pounce, charge, swoop, lunge), an elemental hit at range, a telegraphed area pulse, and status effects
 * carried on its hits. Passive species never attack; they flee.
 */
public class Beast extends PathfinderMob implements Animated {
    private static final EntityDataAccessor<Integer> SWING = SynchedEntityData.defineId(Beast.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CHARGE = SynchedEntityData.defineId(Beast.class, EntityDataSerializers.INT);

    public final Roster.Def def;
    BlockPos home;
    int fleeTicks, outOfWater, dashTicks;

    public Beast(EntityType<? extends Beast> type, Level level) {
        super(type, level);
        def = Roster.of(type);
        if (def.flies()) { moveControl = new FlyingMoveControl(this, 20, true); setNoGravity(true); }
        xpReward = 1 + def.tier() * 3;
    }

    public static AttributeSupplier.Builder attributes(Roster.Def d) {
        var b = Mob.createMobAttributes().add(Attributes.MAX_HEALTH, d.health()).add(Attributes.MOVEMENT_SPEED, d.speed())
            .add(Attributes.ATTACK_DAMAGE, d.damage()).add(Attributes.ARMOR, d.armor()).add(Attributes.FOLLOW_RANGE, d.follow())
            .add(Attributes.KNOCKBACK_RESISTANCE, Math.min(1, d.tier() >= 4 ? 0.6 + 0.1 * (d.tier() - 4) : 0.05 * d.tier()));
        if (d.flies()) b.add(Attributes.FLYING_SPEED, d.flyingSpeed());
        return b;
    }

    @Override protected PathNavigation createNavigation(Level level) {
        return Roster.of(getType()).flies() ? new FlyingPathNavigation(this, level) : super.createNavigation(level);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(SWING, 0); b.define(CHARGE, 0); }

    @Override protected void registerGoals() {
        var d = Roster.of(getType());
        if (!d.swims()) goalSelector.addGoal(0, new FloatGoal(this));
        if (d.passive() || d.has("flee_dash")) goalSelector.addGoal(1, new Flee());
        if (!d.passive()) { goalSelector.addGoal(2, new Fight()); targetSelector.addGoal(1, new Choose()); }
        goalSelector.addGoal(5, new Wander());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    // ---- state ----------------------------------------------------------------------------------------------
    @Override public void tick() {
        super.tick();
        if (def.flies()) fallDistance = 0;
        if (level() instanceof ServerLevel w) {
            if (home == null) home = blockPosition();
            if (entityData.get(SWING) > 0) entityData.set(SWING, entityData.get(SWING) - 1);
            if (dashTicks > 0) dashTicks--;
            if (fleeTicks > 0) fleeTicks--;
            if (def.swims()) {
                setNoGravity(isInWater());
                outOfWater = isInWater() ? 0 : outOfWater + 1;
                if (outOfWater > 200 && tickCount % 20 == 0) hurtServer(w, damageSources().dryOut(), 1f);
            }
            if (def.aggressive() && w.getDifficulty() == Difficulty.PEACEFUL) discard();
            if (def.glow() != null && tickCount % 23 == 0 && random.nextFloat() < 0.35f)
                w.sendParticles(def.tier() >= 4 ? ParticleTypes.END_ROD : ParticleTypes.WAX_ON, getX(), getY() + getBbHeight() * 0.6, getZ(), 1,
                    getBbWidth() * 0.3, getBbHeight() * 0.25, getBbWidth() * 0.3, 0.005);
        }
    }

    @Override public boolean canBreatheUnderwater() { return def.swims() || super.canBreatheUnderwater(); }
    @Override public boolean removeWhenFarAway(double distance) { return def.aggressive(); }

    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) {
        super.addAdditionalSaveData(out);
        if (home != null) out.putLong("EterniaHome", home.asLong());
    }
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
        super.readAdditionalSaveData(in);
        long h = in.getLongOr("EterniaHome", Long.MIN_VALUE);
        if (h != Long.MIN_VALUE) home = BlockPos.of(h);
    }

    // ---- client visuals -------------------------------------------------------------------------------------
    /** Large creatures (tier 3 and up) take damage by body part like dragons (#18): head shots matter, the body is armoured. */
    private final eternia.combat.Anatomy.Wounds wounds = new eternia.combat.Anatomy.Wounds();
    @Override public boolean hurtServer(net.minecraft.server.level.ServerLevel w, net.minecraft.world.damagesource.DamageSource src, float amount) {
        if (def.tier() < 3) return super.hurtServer(w, src, amount);
        var zone = eternia.combat.Anatomy.zoneOf(this, modelNamespace(), modelName(), getScale(), src);
        amount *= eternia.combat.Anatomy.BEAST.of(zone);
        float before = getHealth();
        boolean hit = super.hurtServer(w, src, amount);
        float lost = Math.max(0, before - getHealth());
        if (lost > 0 && wounds.record(zone, lost, getMaxHealth(), eternia.combat.Anatomy.BEAST, tickCount)) {
            getNavigation().stop();
            w.sendParticles(ParticleTypes.CRIT, getX(), getY() + getBbHeight() * .85, getZ(), 12, .5, .3, .5, .15);
        }
        return hit;
    }
    public eternia.combat.Anatomy.Wounds wounds() { return wounds; }
    @Override public String modelNamespace() { return "eternia"; }
    @Override public String modelName() { return def.id(); }
    @Override public String texturePath() { return "textures/entity/creature/" + def.id() + ".png"; }
    /** Eyes, sap and spots that shine in the dark: only creatures whose art has such a picture. */
    private static final java.util.Map<String, Boolean> SHINES = new java.util.concurrent.ConcurrentHashMap<>();
    @Override public String glowPath() {
        String path = "textures/entity/creature/" + def.id() + "_glow.png";
        return SHINES.computeIfAbsent(path, p -> Beast.class.getResource("/assets/eternia/" + p) != null) ? path : null;
    }
    @Override public void animate(Animator.Layer body, float ageInTicks) {
        double dx = getX() - xo, dz = getZ() - zo, dy = def.flies() || def.swims() ? getY() - yo : 0;
        double speed = Math.sqrt(dx * dx + dz * dz + dy * dy);
        if (entityData.get(SWING) > 0 || entityData.get(CHARGE) > 0) { body.play("attack", ageInTicks); body.speed(1f, ageInTicks); }
        else if (speed > 0.015 || def.flies() && !onGround()) {
            body.play(def.flies() ? (speed > 0.015 ? "walk" : "idle") : "walk", ageInTicks);
            body.speed((float) Mth.clamp(speed / (0.08 * Math.max(0.6, def.width())), 0.6, 2.2), ageInTicks);
        } else { body.play("idle", ageInTicks); body.speed(1f, ageInTicks); }
    }

    // ---- movement helpers -----------------------------------------------------------------------------------
    /** Moves toward a point: pathfinding on land and in the air, direct steering in water. */
    boolean go(Vec3 to, double speed) {
        if (def.swims() && isInWater()) {
            Vec3 dir = to.subtract(position());
            if (dir.lengthSqr() < 0.5) return true;
            dir = dir.normalize();
            setDeltaMovement(getDeltaMovement().scale(0.85).add(dir.scale(0.045 * speed * def.speed() / 0.9)));
            float yaw = (float) (Mth.atan2(dir.z, dir.x) * (180 / Math.PI)) - 90f;
            setYRot(yaw); yBodyRot = yaw; yHeadRot = yaw;
            return true;
        }
        return getNavigation().moveTo(to.x, to.y, to.z, speed);
    }

    Vec3 randomSpot(int range, boolean awayFrom, Vec3 threat) {
        for (int i = 0; i < 10; i++) {
            double x = getX() + (random.nextDouble() * 2 - 1) * range, z = getZ() + (random.nextDouble() * 2 - 1) * range;
            if (awayFrom && threat != null) {
                Vec3 away = position().subtract(threat).multiply(1, 0, 1);
                if (away.lengthSqr() < 0.01) away = new Vec3(random.nextDouble() - 0.5, 0, random.nextDouble() - 0.5);
                away = away.normalize().scale(range);
                x = getX() + away.x + (random.nextDouble() - 0.5) * 4; z = getZ() + away.z + (random.nextDouble() - 0.5) * 4;
            }
            double y;
            if (def.flies()) {
                int ground = level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) x, (int) z);
                y = Math.max(ground + 2 + random.nextInt(def.tier() >= 4 ? 9 : 5), getY() - 4);
                if (level().dimensionType().hasCeiling()) y = getY() + random.nextInt(5) - 2;
            } else if (def.swims()) {
                y = getY() + random.nextInt(5) - 2;
                BlockPos p = BlockPos.containing(x, y, z);
                if (!level().getFluidState(p).is(net.minecraft.tags.FluidTags.WATER)) continue;
            } else y = getY() + random.nextInt(5) - 2;
            return new Vec3(x, y, z);
        }
        return null;
    }

    // ---- attacks --------------------------------------------------------------------------------------------
    void swing() { entityData.set(SWING, 12); }

    boolean melee(ServerLevel w, LivingEntity t) {
        swing();
        float dmg = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * (dashTicks > 0 ? 1.35f : 1f);
        boolean hit = t.hurtServer(w, damageSources().mobAttack(this), dmg);
        if (hit) {
            if (def.has("push") || dashTicks > 0) t.knockback(0.4 + 0.15 * def.tier(), getX() - t.getX(), getZ() - t.getZ(), damageSources().mobAttack(this), 0f);
            carry(t);
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.6f, 0.6f + 0.6f / def.width());
        }
        return hit;
    }

    /** Status effects carried on this species' hits. */
    void carry(LivingEntity t) {
        int secs = 2 + def.tier();
        if (def.has("slow")) t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, secs * 20, def.tier() >= 4 ? 1 : 0));
        if (def.has("poison")) t.addEffect(new MobEffectInstance(MobEffects.POISON, secs * 20, 0));
        if (def.has("weakness")) t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, secs * 20, 0));
        if (def.has("blindness")) t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40 + def.tier() * 10, 0));
        if (def.has("burn")) t.setRemainingFireTicks(Math.max(t.getRemainingFireTicks(), 60));
    }

    public static Element elementOf(String id) { return element(id); }

    static Element element(String id) {
        return switch (id) {
            case "fire" -> Element.FIRE; case "water" -> Element.WATER; case "ice" -> Element.ICE; case "wind" -> Element.WIND;
            case "earth" -> Element.EARTH; case "lightning" -> Element.LIGHTNING; case "light" -> Element.LIGHT;
            case "darkness" -> Element.DARKNESS; default -> Element.NONE;
        };
    }

    static ParticleOptions particle(Element e) {
        return switch (e) {
            case FIRE -> ParticleTypes.FLAME; case WATER -> ParticleTypes.SPLASH; case ICE -> ParticleTypes.SNOWFLAKE;
            case WIND -> ParticleTypes.CLOUD; case EARTH -> ParticleTypes.ASH; case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
            case LIGHT -> ParticleTypes.END_ROD; case DARKNESS -> ParticleTypes.SOUL; default -> ParticleTypes.CRIT;
        };
    }

    /** An element's own after-effect on a target. */
    void elementEffect(LivingEntity t, Element e) {
        switch (e) {
            case FIRE -> t.setRemainingFireTicks(Math.max(t.getRemainingFireTicks(), 80));
            case ICE -> t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
            case EARTH -> t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 0));
            case DARKNESS -> t.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0));
            case LIGHT -> t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
            case WIND -> t.push(0, 0.35, 0);
            case WATER -> t.knockback(0.5, getX() - t.getX(), getZ() - t.getZ(), damageSources().mobAttack(this), 0f);
            default -> { }
        }
    }

    /** Ranged elemental hit along a visible line. */
    void bolt(ServerLevel w, LivingEntity t, Element e) {
        swing();
        Vec3 from = getEyePosition(), to = t.getEyePosition().subtract(0, 0.3, 0), step = to.subtract(from);
        int n = (int) Math.max(4, step.length() * 2);
        for (int i = 0; i <= n; i++) {
            Vec3 p = from.add(step.scale(i / (double) n));
            w.sendParticles(particle(e), p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.01);
        }
        var src = damageSources().indirectMagic(this, this);
        Hit.of(src).element(e);
        if (t.hurtServer(w, src, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.85f)) { elementEffect(t, e); carry(t); }
        playSound(e == Element.LIGHTNING ? SoundEvents.LIGHTNING_BOLT_THUNDER : e == Element.FIRE ? SoundEvents.FIRECHARGE_USE
            : SoundEvents.AMETHYST_BLOCK_CHIME, e == Element.LIGHTNING ? 0.5f : 0.9f, 1.2f);
    }

    double pulseRadius() { return 2.5 + def.tier() * 0.7 + def.width() * 0.4; }

    /** Telegraph (a ring that closes in) then a pulse around the creature. */
    String pulseReport = "";
    void pulseTick(ServerLevel w, int left, Element e) {
        double r = pulseRadius();
        if (left > 0) {
            double rr = r * (left / 30.0) + 0.6;
            for (int i = 0; i < 12; i++) {
                double a = (tickCount * 0.2) + i * Math.PI * 2 / 12;
                w.sendParticles(particle(e), getX() + Math.cos(a) * rr, getY() + 0.2, getZ() + Math.sin(a) * rr, 1, 0, 0.05, 0, 0);
            }
            return;
        }
        swing();
        for (int i = 0; i < 40; i++) {
            double a = i * Math.PI * 2 / 40;
            w.sendParticles(particle(e), getX() + Math.cos(a) * r, getY() + 0.3, getZ() + Math.sin(a) * r, 2, 0.1, 0.2, 0.1, 0.02);
        }
        w.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.5, getZ(), 1, 0, 0, 0, 0);
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 0.7f, 1.4f);
        var found = w.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r, 1.5, r), x -> x != this && x.isAlive()
                && !(x instanceof Beast b && b.def == def));
        int hits = 0;
        for (LivingEntity t : found) {
            if (t.distanceTo(this) > r + t.getBbWidth()) continue;
            if (t instanceof Player p && (p.isCreative() || p.isSpectator())) continue;
            var src = damageSources().indirectMagic(this, this);
            Hit.of(src).element(e);
            if (t.hurtServer(w, src, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.2f)) {
                hits++;
                if (def.has("push")) t.knockback(0.6 + 0.12 * def.tier(), getX() - t.getX(), getZ() - t.getZ(), src, 0f);
                elementEffect(t, e); carry(t);
            }
        }
        pulseReport = "found " + found.size() + ", hurt " + hits + ", radius " + String.format(java.util.Locale.ROOT, "%.1f", r);
    }

    // ---- goals ----------------------------------------------------------------------------------------------
    static boolean fair(LivingEntity t) { return t != null && t.isAlive() && !(t instanceof Player p && (p.isCreative() || p.isSpectator())); }

    /** Picks a target: on sight (hostile, pack, ambusher at close range), in revenge, or a trespasser (guardian). */
    final class Choose extends Goal {
        Choose() { setFlags(EnumSet.of(Flag.TARGET)); }
        @Override public boolean canUse() { return tickCount % 10 == 0 && pick() != null; }
        @Override public void start() {
            LivingEntity t = pick(); setTarget(t);
            if (def.behaviour().equals("pack") && t != null)
                for (Beast mate : level().getEntitiesOfClass(Beast.class, getBoundingBox().inflate(16), b -> b.def == def && b.getTarget() == null))
                    mate.setTarget(t);
        }
        @Override public boolean canContinueToUse() { return false; }
        LivingEntity pick() {
            LivingEntity cur = getTarget();
            if (fair(cur)) return null;
            LivingEntity foe = getLastHurtByMob();
            if (fair(foe) && tickCount - getLastHurtByMobTimestamp() < 200) return foe;
            double r = def.behaviour().equals("ambusher") ? 6 : def.guardian() ? 5 : def.aggressive() ? def.follow() : 0;
            if (r <= 0) return null;
            Vec3 c = def.guardian() && home != null ? net.minecraft.world.phys.Vec3.atCenterOf(home) : position();
            Player best = null; double bd = r * r;
            for (Player p : level().getEntitiesOfClass(Player.class, new net.minecraft.world.phys.AABB(c, c).inflate(r))) {
                if (!fair(p)) continue;
                double d = p.distanceToSqr(c);
                if (d < bd && hasLineOfSight(p)) { bd = d; best = p; }
            }
            return best;
        }
    }

    /** Chases and fights its target with the species' attacks. */
    final class Fight extends Goal {
        int meleeCd, specialCd = 40, charging; Element chargeElement = Element.NONE;
        Fight() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return fair(getTarget()); }
        @Override public boolean canContinueToUse() {
            LivingEntity t = getTarget();
            if (!fair(t)) return false;
            if (t.distanceTo(Beast.this) > def.follow() * 1.5) return false;
            if (def.guardian() && home != null && t.position().distanceTo(Vec3.atCenterOf(home)) > 24) return false;
            return !(def.behaviour().equals("neutral") && tickCount - getLastHurtByMobTimestamp() > 600 && t.distanceTo(Beast.this) > 10);
        }
        @Override public void stop() { setTarget(null); getNavigation().stop(); entityData.set(CHARGE, 0); charging = 0; }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void tick() {
            LivingEntity t = getTarget();
            if (!(level() instanceof ServerLevel w) || t == null) return;
            getLookControl().setLookAt(t, 30, 30);
            double dist = distanceTo(t), reach = getBbWidth() / 2 + t.getBbWidth() / 2 + 1.1;
            if (meleeCd > 0) meleeCd--;
            if (specialCd > 0) specialCd--;
            if (charging > 0) {  // telegraphed area pulse: stand still while it builds
                getNavigation().stop(); charging--; entityData.set(CHARGE, charging);
                pulseTick(w, charging, chargeElement);
                return;
            }
            if (dist > reach * 0.8) {
                Vec3 to = def.flies() ? t.position().add(0, t.getBbHeight() * 0.6, 0) : t.position();
                if (tickCount % 5 == 0 || def.swims()) go(to, def.aggressive() ? 1.15 : 1.25);
            }
            if (dist <= reach && meleeCd == 0 && (def.has("melee") || dashTicks > 0)) { melee(w, t); meleeCd = 20; dashTicks = 0; }
            if (specialCd == 0) special(w, t, dist);
        }
        void special(ServerLevel w, LivingEntity t, double dist) {
            List<String> opts = def.attacks().stream().filter(a -> a.startsWith("hit:") || a.startsWith("area:")
                || a.equals("pounce") || a.equals("charge") || a.equals("swoop") || a.equals("lunge")).toList();
            if (opts.isEmpty()) { specialCd = 60; return; }
            String a = opts.get(random.nextInt(opts.size()));
            specialCd = 70 + random.nextInt(50) - def.tier() * 5;
            if (a.startsWith("hit:")) {
                if (dist <= 14 && hasLineOfSight(t)) bolt(w, t, element(a.substring(4))); else specialCd = 10;
            } else if (a.startsWith("area:")) {
                if (dist <= pulseRadius() + 1.5) { charging = 30; chargeElement = element(a.substring(5)); entityData.set(CHARGE, 30);
                    playSound(SoundEvents.BEACON_POWER_SELECT, 0.8f, 0.6f); }
                else specialCd = 10;
            } else if (dist > 2.5 && dist < 11) {  // dash
                Vec3 d = t.position().subtract(position());
                Vec3 v = d.normalize().scale(a.equals("charge") ? 1.0 : a.equals("lunge") ? 1.15 : 0.9);
                double up = a.equals("pounce") ? 0.42 : def.flies() ? d.normalize().y * 0.9 : 0.1;
                setDeltaMovement(v.x, up, v.z);
                needsSync = true;
                dashTicks = 14; swing();
                playSound(SoundEvents.ENDER_DRAGON_FLAP, 0.4f, 1.6f);
            } else specialCd = 10;
        }
    }

    /** Runs from danger (passive species, and escape-dashers when hurt). */
    final class Flee extends Goal {
        Vec3 threat;
        Flee() { setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() {
            LivingEntity foe = getLastHurtByMob();
            if (foe != null && tickCount - getLastHurtByMobTimestamp() < 120) { threat = foe.position(); return true; }
            if (!def.passive()) return false;
            Player p = level().getNearestPlayer(Beast.this, def.flies() ? 5 : 7);
            if (p != null && fair(p) && !p.isShiftKeyDown()) { threat = p.position(); return true; }
            return false;
        }
        @Override public void start() {
            Vec3 to = randomSpot(12, true, threat);
            if (to != null) go(to, def.has("flee_dash") ? 1.9 : 1.5);
            if (def.has("flee_dash") && onGround()) {
                Vec3 away = position().subtract(threat).multiply(1, 0, 1);
                if (away.lengthSqr() > 0.01) { away = away.normalize().scale(0.7); setDeltaMovement(away.x, 0.3, away.z); needsSync = true; }
            }
            fleeTicks = 40;
        }
        @Override public boolean canContinueToUse() { return fleeTicks > 0 && (def.swims() || !getNavigation().isDone()); }
        @Override public void tick() { if (def.swims() && threat != null) go(position().add(position().subtract(threat).normalize().scale(4)), 1.8); }
    }

    /** Idle movement: grazing walks, short flights, slow swims; guardians stay near home; ambushers mostly wait. */
    final class Wander extends Goal {
        Vec3 spot; int time;
        Wander() { setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() {
            if (getTarget() != null) return false;
            int odds = def.behaviour().equals("ambusher") ? 400 : def.flies() || def.swims() ? 40 : 90;
            if (random.nextInt(odds) != 0) return false;
            if (def.guardian() && home != null && position().distanceTo(Vec3.atCenterOf(home)) > 14) { spot = Vec3.atBottomCenterOf(home); return true; }
            spot = randomSpot(def.flies() ? 12 : 8, false, null);
            return spot != null;
        }
        @Override public void start() { time = 120; go(spot, def.flies() ? 1.0 : 0.85); }
        @Override public boolean canContinueToUse() { return --time > 0 && (def.swims() ? position().distanceTo(spot) > 1 : !getNavigation().isDone()); }
        @Override public void tick() { if (def.swims()) go(spot, 0.8); }
    }
}
