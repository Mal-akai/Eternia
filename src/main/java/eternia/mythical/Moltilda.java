package eternia.mythical;

import eternia.combat.Anatomy;
import eternia.model.Animator;
import eternia.power.Element;
import eternia.power.Hit;
import eternia.power.Vfx;
import eternia.text.Emphasis;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Moltilda, the Slow Burn: a lava salamander for whom solid ground is only thicker water. What no other beast can do: she
 * swims through the earth, walls and hills included, with nothing showing but her sail, and comes up under someone. The
 * ground is melted for a moment and then as it was: no block is ever changed.
 *
 * Her second bar is her Heat. It rises by itself, with every foe she burns, and with any fire thrown at her. A full one
 * means The Floor Is Lava, which is exactly what it sounds like. Cold brings it down: ice, water, rain, even snowballs. At
 * nothing she sets solid, halfway through a sentence, and is a statue for eight seconds.
 *
 * PROVISIONAL BALANCE: every number here is a first draft.
 */
public final class Moltilda extends MythicalBeast {
    enum Move {
        NONE(null, 0), CHOMP("chomp", 20), SWEEP("sweep", 28), SPIT("spit", 30), SINK("sink", 18), SWIM("swim", 130), BREACH("breach", 46),
        LAVA("boil", 164), SET("set", 160), MOLT("molt", 38), ARRIVE("arrive", 60);
        final String clip; final int ticks;
        Move(String clip, int ticks) { this.clip = clip; this.ticks = ticks; }
    }
    static final int GLOW = 0xff7a1e, BRIGHT = 0xffc24a, WARN = 0xe2402b, COLD = 0xbfe8ff;
    /** The part of a blow that reaches her while she is under the ground, and of a blow of fire at any time. */
    static final float DEEP = .4f, FIREPROOF = .25f;
    /** How far the floor turns to lava, when it pours after the warning, and for how long. */
    static final double FLOOR = 24; static final int POUR = 80, POURED = 145;
    /** After setting solid she is still steaming: cold does little for this many ticks. */
    static final int TEMPER = 500;
    /** Cooling her below this stops the lava before it is poured. */
    static final float SIMMER = 50;

    private record Pool(Vec3 at, double r, int until) { }
    private record Glob(Vec3 at, int when) { }
    private final List<Pool> pools = new ArrayList<>();
    private final List<Glob> globs = new ArrayList<>();
    private final Map<UUID, Integer> chilled = new HashMap<>();
    private final Set<UUID> brushed = new HashSet<>();
    private final double[] heights;
    private Vec3 spot;
    private int wait = 40, chain, steep, stuck, molted, tempered, told;

    public Moltilda(EntityType<? extends Moltilda> type, Level level) {
        super(type, level); xpReward = 2000;
        heights = java.util.Arrays.stream(getParts()).mapToDouble(p -> ((Part) p).y).toArray();
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 1024).add(Attributes.ATTACK_DAMAGE, ATTACK).add(Attributes.KNOCKBACK_RESISTANCE, 1)
            .add(Attributes.MOVEMENT_SPEED, .3).add(Attributes.FOLLOW_RANGE, 72).add(Attributes.STEP_HEIGHT, 2.1);
    }
    @Override public String beast() { return "moltilda"; }
    @Override public double trueHealth() { return HEALTH; }
    @Override protected Element element() { return Element.FIRE; }
    @Override protected int length(int move) { return Move.values()[move].ticks; }
    @Override Enum<?>[] moves() { return Move.values(); }
    @Override void breakOpen(ServerLevel w) { set(w); }
    Move now() { return Move.values()[Mth.clamp(move(), 0, Move.values().length - 1)]; }
    void begin(Move m) { begin(m.ordinal()); }
    int molted() { return molted; }

    /** Heights and distances match the model (tools/generate_mythical_fire.py), 16 pixels to a block. */
    @Override protected Part[] parts() {
        return new Part[]{new Part(this, Anatomy.Zone.HEAD, 3f, 1.9f, 1, -4.3), new Part(this, Anatomy.Zone.CRYSTAL, 2.4f, 1.7f, 2.6, -.75), new Part(this, Anatomy.Zone.TAIL, 2f, 1.9f, .8, 3.6),
            new Part(this, Anatomy.Zone.TAIL, 1.8f, 1.8f, .7, 5.6), new Part(this, Anatomy.Zone.TAIL, 1.8f, 1.9f, .6, 7.6)};
    }
    /** Under the ground she is as low as she looks. */
    @Override public EntityDimensions getDefaultDimensions(Pose pose) { return pose == Pose.SWIMMING ? EntityDimensions.scalable(4.4f, 1.3f).withEyeHeight(1f) : super.getDefaultDimensions(pose); }
    @Override public void aiStep() {
        double sunk = now() == Move.SWIM ? 2.6 : 0; var row = getParts();
        for (int i = 0; i < row.length; i++) ((Part) row[i]).y = heights[i] - sunk;
        super.aiStep();
    }
    Vec3 kiln() { return Anatomy.toWorld(this, 1f, 0, now() == Move.SWIM ? .8 : 3.5, -.75); }
    private Vec3 mouth() { return Anatomy.toWorld(this, 1f, 0, 2.2, -5.6); }

    // ---- looks ------------------------------------------------------------------------------------------------
    @Override public String texturePath() { return "textures/entity/mythical/moltilda" + (now() == Move.SET && deathTime == 0 ? "_set" : "") + ".png"; }
    @Override public String glowPath() { return now() == Move.SET ? "textures/entity/mythical/moltilda_glow_0.png" : super.glowPath(); }
    @Override public void animate(Animator.Layer body, float ticks) {
        body.speed(1f, ticks);
        if (deathTime > 0) { body.play("death", ticks); return; }
        if (now() != Move.NONE) { body.play(now().clip, ticks); return; }
        double dx = getX() - xo, dz = getZ() - zo, speed = Math.sqrt(dx * dx + dz * dz);
        if (speed > .3) body.play("dash", ticks);
        else if (speed > .02) { body.play("walk", ticks); body.speed((float) Mth.clamp(speed / .16, .5, 1.7), ticks); }
        else body.play("idle", ticks);
    }
    @Override public void tick() {
        super.tick();
        if (!level().isClientSide() || now() == Move.SET && random.nextInt(4) != 0) return;
        Move m = now();
        if (m == Move.SWIM || m == Move.SINK) {
            var under = level().getBlockState(BlockPos.containing(getX(), getY() - .5, getZ()));
            for (int i = 0; i < 4; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = 1.4 + random.nextDouble() * 1.4, x = getX() + Math.cos(a) * r, z = getZ() + Math.sin(a) * r;
                if (!under.isAir()) level().addParticle(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, under), x, getY() + .1, z, 0, .15, 0);
                if (i == 0) level().addParticle(ParticleTypes.LAVA, x, getY() + .1, z, 0, 0, 0);
            }
        } else if (m == Move.SET) level().addParticle(ParticleTypes.CLOUD, getRandomX(1), getY() + 2 + random.nextDouble() * 2, getRandomZ(1), 0, .04, 0);
        else if (random.nextInt(3) == 0) { Vec3 at = kiln(); level().addParticle(random.nextInt(4) == 0 ? ParticleTypes.LAVA : ParticleTypes.LARGE_SMOKE, at.x + random.nextDouble() - .5, at.y + .2, at.z + random.nextDouble() - .5, 0, .05, 0); }
    }

    // ---- behaviour --------------------------------------------------------------------------------------------
    @Override protected boolean untouchable() { return now() == Move.ARRIVE || now() == Move.MOLT || now() == Move.BREACH && moveTicks < 18; }

    @Override protected void think(ServerLevel w) {
        if (tickCount % 10 == 0) choose(w, ParticleTypes.LAVA);
        if (isRemoved()) return;
        if (tempered > 0) tempered--;
        bars(w); warmth(w); smoulder(w);
        LivingEntity t = getTarget();
        if (molted < 3 && now() != Move.SET && now() != Move.MOLT && now() != Move.ARRIVE && now() != Move.SWIM && now() != Move.BREACH && getHealth() <= getMaxHealth() * (3 - molted) / 4f) { molted++; chain = 3; begin(Move.MOLT); }
        if (now() == Move.NONE) walk(w, t);
        else { if (now() != Move.SWIM && now() != Move.BREACH) halt(); act(w, t); }
        setYHeadRot(getYRot());
    }
    /** Under the ground nothing holds her up and nothing stops her; anywhere else she is a very heavy animal. */
    @Override protected void begin(int move) {
        Move from = now(); super.begin(move); Move to = now(); boolean under = to == Move.SWIM;
        if (level().isClientSide()) return;
        noPhysics = under; setNoGravity(under || to == Move.BREACH); setPose(under ? Pose.SWIMMING : Pose.STANDING);
        if (from == Move.SWIM && !under) setPos(getX(), surface(position()), getZ());
    }

    private void bars(ServerLevel w) {
        Move m = now(); life.setName(getDisplayName());
        store.setColor(m == Move.SET ? BossEvent.BossBarColor.GREEN : m == Move.LAVA ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW);
        store.setName(Component.literal(m == Move.SET ? "Set solid" : m == Move.LAVA && moveTicks <= POURED ? moveTicks < POUR ? "THE FLOOR IS LAVA: get on top of something!" : "THE FLOOR IS LAVA!" : (tempered > 0 ? "Still steaming, Heat " : "Heat ") + (int) energy() + "%"));
    }
    /** What the world does to her Heat. */
    private void warmth(ServerLevel w) {
        if (tickCount % 10 != 0 || now() == Move.SET || now() == Move.ARRIVE) return;
        if (isInLava()) setEnergy(energy() + 3);
        else if (isInWater()) chill(w, 5);
        else if (isInWaterOrRain()) chill(w, 1);
        if (tickCount % 20 == 0 && getTarget() != null && now() != Move.LAVA) setEnergy(energy() + (molted >= 2 ? 1.5f : 1f));
    }
    private void warm(int foes) { setEnergy(energy() + 5 * Math.max(0, foes)); }
    private int fighters(ServerLevel w) { return (int) Mth.clamp(w.players().stream().filter(p -> fair(p) && p.distanceToSqr(this) < 48 * 48).count(), 1, 8); }
    /** Cold. More fighters bring more of it, so each brings a little less. Below nothing she sets. */
    void chill(ServerLevel w, float much) {
        if (now() == Move.SET || now() == Move.ARRIVE || now() == Move.MOLT) return;
        setEnergy(energy() - much / (1 + .3f * (fighters(w) - 1)) * (tempered > 0 ? .3f : 1));
        Vec3 at = kiln(); w.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 6 + (int) much, 1.2, .5, 1.2, .04);
        if (much >= 3) sound(SoundEvents.FIRE_EXTINGUISH, 2, .7f);
        if (energy() <= 0 && tempered <= 0) set(w);
        else if (now() == Move.LAVA && moveTicks < POUR && energy() < SIMMER) { begin(Move.NONE); wait = 30; sound(SoundEvents.FIRE_EXTINGUISH, 6, .5f); tell(w, "{+Cooled down!} The floor stays a floor."); }
    }
    private void tell(ServerLevel w, String line) { for (ServerPlayer p : w.players()) if (p.distanceToSqr(this) < SIGHT * SIGHT) p.sendSystemMessage(Emphasis.CHAT.of(line), true); }

    private void walk(ServerLevel w, LivingEntity t) {
        if (t == null) { chain = 0; roam(w); return; }
        double dist = Math.sqrt(distanceToSqr(t.getX(), getY(), t.getZ())), up = t.getY() - surface(t.position()); boolean aloft = up > 5;
        float off = face(t.position(), 5f);
        if (energy() >= 100) { begin(Move.LAVA); return; }
        steep = Math.abs(t.getY() - getY()) > 4 && !aloft ? steep + 1 : 0;
        if (chain > 0 && !aloft || steep > 50 || stuck > 24 || dist > 30) { steep = stuck = 0; begin(Move.SINK); return; }
        if (--wait <= 0) {
            int roll = random.nextInt(100); wait = molted >= 2 ? 14 : 24;
            if (aloft) begin(Move.SPIT);
            else if (dist < 7.5) begin(off > 60 ? Move.SWEEP : roll < 45 ? Move.CHOMP : roll < 70 ? Move.SWEEP : roll < 85 ? Move.SPIT : Move.SINK);
            else begin(roll < 45 ? Move.SPIT : Move.SINK);
            return;
        }
        if (dist > 5.5 && off < 50) {
            double speed = dist > 14 ? .4 : .24; Vec3 look = look();
            setDeltaMovement(look.x * speed, isInWater() ? .14 : getDeltaMovement().y, look.z * speed);
            stuck = horizontalCollision ? stuck + 1 : Math.max(0, stuck - 1);
        } else halt();
    }
    private Vec3 look() { return Vec3.directionFromRotation(0, getYRot()); }

    /** What happens at each moment of the current move. The clips say when the blow should land. */
    private void act(ServerLevel w, LivingEntity t) {
        int k = moveTicks; Vec3 look = look();
        switch (now()) {
            case CHOMP -> { if (k < 7 && t != null) face(t.position(), 7); if (k == 10) { sound(SoundEvents.RAVAGER_ATTACK, 3, .6f); warm(strike(w, 14, 1.2f, .9, .3, e -> e.getBoundingBox().distanceToSqr(position().add(look.scale(6)).add(0, 1, 0)) <= 9)); } }
            case SWEEP -> { if (k == 13) { sound(SoundEvents.ENDER_DRAGON_FLAP, 4, .6f); quakeDust(w, 7); SpellFx.spawn(w, position().add(0, .3, 0), SpellFx.RING, GLOW, 9, 12, null, 0); warm(strike(w, 9.5, 1f, 2, .4, e -> e.getY() < getY() + 3)); } }
            case SPIT -> { if (k < 11 && t != null) face(t.position(), 7); if (k == 13) spit(w, t); }
            case SINK -> {
                if (k == 6) { sound(SoundEvents.BUCKET_EMPTY_LAVA, 5, .6f); quakeDust(w, 5); melt(w, position(), 3.4, 50); }
                if (k >= Move.SINK.ticks) { brushed.clear(); begin(Move.SWIM); }
            }
            case SWIM -> swim(w, t, k);
            case BREACH -> breach(w, t, k);
            case LAVA -> pour(w, k);
            case MOLT -> { if (k == 19) shed(w); }
            case SET -> { if (k >= Move.SET.ticks - 1) thaw(w); }
            case ARRIVE -> {
                if (k == 3) melt(w, position(), 4, 60);
                if (k % 6 == 0 && k < 34) { quakeDust(w, 5); sound(SoundEvents.LAVA_POP, 5, .6f); }
                if (k == 34) { hitAround(w, position(), 5, .5f, 1.4); SpellFx.spawn(w, position(), SpellFx.RING, GLOW, 16, 22, null, 0); }
                if (k == 40) { sound(SoundEvents.RAVAGER_ROAR, 6, .5f); shake(w, 48, 2, GLOW); announce(w, "MOLTILDA", ChatFormatting.GOLD, "The Slow Burn", ChatFormatting.RED); }
            }
            default -> { }
        }
    }
    private int strike(ServerLevel w, double range, float times, double knock, double up, java.util.function.Predicate<LivingEntity> who) {
        int n = 0;
        for (LivingEntity e : foes(w, range)) if (who.test(e) && e.hurtServer(w, damageSources().mobAttack(this), (float) ATTACK * times)) { fling(e, position(), knock, up); n++; }
        return n;
    }

    // ---- the ground is only thick water ------------------------------------------------------------------------
    /** Where the ground ends above or below a point, whatever is in the way. */
    private double surface(Vec3 at) {
        var p = BlockPos.containing(at.x, at.y + .3, at.z).mutable();
        for (int i = 0; i < 40 && solid(p); i++) p.move(0, 1, 0);
        for (int i = 0; i < 40 && !solid(p.below()); i++) p.move(0, -1, 0);
        var top = level().getBlockState(p.below()).getCollisionShape(level(), p.below());
        return top.isEmpty() ? at.y : p.getY() - 1 + top.max(net.minecraft.core.Direction.Axis.Y);
    }
    private boolean solid(BlockPos p) { return !level().getBlockState(p).getCollisionShape(level(), p).isEmpty(); }

    private void swim(ServerLevel w, LivingEntity t, int k) {
        fallDistance = 0;
        Vec3 to = t == null ? look().scale(6) : t.position().subtract(position()).multiply(1, 0, 1); double far = to.length();
        if (t == null || k >= Move.SWIM.ticks - 2 || k > 16 && far < 2.6) { begin(Move.BREACH); return; }
        Vec3 now = getDeltaMovement().multiply(1, 0, 1), go = now.lengthSqr() < .01 ? look() : now.normalize();
        double turn = Mth.atan2(to.z, to.x) - Mth.atan2(go.z, go.x); turn = Mth.clamp(Math.atan2(Math.sin(turn), Math.cos(turn)), -.13, .13);   // she turns like a boat: step aside late
        go = go.yRot((float) -turn).scale(molted >= 2 ? .74 : .62);
        if (!eternia.world.Loaded.at(w, BlockPos.containing(position().add(go.scale(4))))) { begin(Move.BREACH); return; }
        setDeltaMovement(go.x, Mth.clamp(surface(position()) - getY(), -.6, .6), go.z); setYRot((float) Math.toDegrees(Mth.atan2(go.z, go.x)) - 90);
        if (k % 5 == 0) melt(w, position(), 1.7, 60);
        if (k % 8 == 0) sound(SoundEvents.LAVA_AMBIENT, 3, .7f);
        for (LivingEntity e : foes(w, 4)) if (e.getBoundingBox().intersects(getBoundingBox().inflate(.2)) && brushed.add(e.getUUID()) && e.hurtServer(w, damageSources().mobAttack(this), (float) ATTACK * .7f)) { fling(e, position(), 1, .5); warm(1); }
    }
    private void breach(ServerLevel w, LivingEntity t, int k) {
        fallDistance = 0; setDeltaMovement(Vec3.ZERO);
        if (k <= 1) {
            Vec3 at = t == null ? position() : t.position().add(t.getDeltaMovement().multiply(6, 0, 6)); spot = new Vec3(at.x, surface(at), at.z); setPos(spot);
            SpellFx.spawn(w, spot.add(0, .1, 0), SpellFx.CIRCLE, WARN, 5, 18, null, 0); sound(SoundEvents.WARDEN_DIG, 5, .8f);
        }
        if (k < 18 && k % 3 == 0) w.sendParticles(ParticleTypes.LAVA, getX(), getY() + .2, getZ(), 12, 2, .1, 2, 0);
        if (k == 18) {
            sound(SoundEvents.GENERIC_EXPLODE.value(), 5, .7f); sound(SoundEvents.RAVAGER_ROAR, 4, .7f); quakeDust(w, 7);
            SpellFx.spawn(w, position(), SpellFx.PILLAR, GLOW, 3, 18, null, 12); warm(strike(w, 5, 1.4f, .7, 1.1, e -> e.getY() < getY() + 8));
        }
        if (k == 34) {
            setNoGravity(false); sound(SoundEvents.GENERIC_EXPLODE.value(), 4, .5f); quakeDust(w, 8); SpellFx.spawn(w, position(), SpellFx.RING, GLOW, 8, 14, null, 0); melt(w, position(), 4, 70);
            warm(strike(w, 5.5, .6f, 1.3, .35, e -> e.getY() < getY() + 3)); if (chain > 0) chain--; wait = chain > 0 ? 6 : Math.max(wait, 26);
        }
    }

    // ---- fire --------------------------------------------------------------------------------------------------
    /** A pool of melted ground. It is only a look and a burn: the blocks under it are never touched. */
    private void melt(ServerLevel w, Vec3 at, double r, int ticks) {
        if (pools.size() >= 48) pools.removeFirst();
        pools.add(new Pool(at, r, tickCount + ticks)); SpellFx.spawn(w, at.add(0, .12, 0), SpellFx.MOLTEN, GLOW, (float) r, ticks, null, 0);
    }
    private void smoulder(ServerLevel w) {
        for (var it = globs.iterator(); it.hasNext(); ) { var g = it.next(); if (tickCount >= g.when) { it.remove(); splat(w, g.at); } }
        pools.removeIf(p -> tickCount >= p.until);
        if (pools.isEmpty()) return;
        if (tickCount % 4 == 0) for (Pool p : pools) { double a = random.nextDouble() * Math.PI * 2, r = random.nextDouble() * p.r; w.sendParticles(random.nextInt(3) == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, p.at.x + Math.cos(a) * r, p.at.y + .15, p.at.z + Math.sin(a) * r, 1, .1, .05, .1, .01); }
        if (tickCount % 10 == 0) for (LivingEntity e : foes(w, 60)) for (Pool p : pools) if (Math.abs(e.getY() - p.at.y) < 1.2 && e.position().subtract(p.at).horizontalDistance() < p.r) { burn(w, e, .2f); break; }
    }
    /** Lumps of lava, one for every foe in sight and three to keep them honest. In the air they burst where the foe was. */
    private void spit(ServerLevel w, LivingEntity t) {
        sound(SoundEvents.GHAST_SHOOT, 4, .5f); sound(SoundEvents.BUCKET_EMPTY_LAVA, 4, .8f); Vec3 from = mouth(); List<Vec3> at = new ArrayList<>();
        for (LivingEntity e : foes(w, 34)) if (at.size() < 6) { Vec3 to = e.position().add(e.getDeltaMovement().multiply(10, 0, 10)); double low = surface(to); at.add(e.getY() - low > 2.5 ? to.add(0, e.getBbHeight() / 2, 0) : new Vec3(to.x, low, to.z)); }
        Vec3 round = t == null ? position().add(look().scale(10)) : t.position();
        for (int i = 0; i < 3; i++) { double a = random.nextDouble() * Math.PI * 2; Vec3 q = round.add(Math.cos(a) * 5, 0, Math.sin(a) * 5); at.add(new Vec3(q.x, surface(q), q.z)); }
        int i = 0;
        for (Vec3 to : at) { int fuse = 20 + i++ * 3; globs.add(new Glob(to, tickCount + fuse)); SpellFx.spawn(w, from, SpellFx.DART, BRIGHT, 1.2f, fuse, to.subtract(from), (float) to.distanceTo(from)); SpellFx.spawn(w, to.add(0, .1, 0), SpellFx.CIRCLE, WARN, 2.6f, fuse, null, 0); }
    }
    private void splat(ServerLevel w, Vec3 at) {
        SpellFx.spawn(w, at, SpellFx.FLAME, GLOW, 2.4f, 14, null, 0); w.sendParticles(ParticleTypes.LAVA, at.x, at.y + .4, at.z, 10, .8, .4, .8, 0);
        w.playSound(null, at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, getSoundSource(), 1.5f, .7f); int n = 0;
        for (LivingEntity e : foes(w, 60)) if (e.getBoundingBox().distanceToSqr(at) < 2.4 * 2.4 && burn(w, e, .8f)) n++;
        warm(n); if (Math.abs(surface(at) - at.y) < .6) melt(w, at, 2.2, 90);
    }

    // ---- the floor is lava -------------------------------------------------------------------------------------
    /** Whether someone is off the floor: in the air, riding something that is, or on top of a thing at least a block higher than the ground around it. */
    static boolean high(ServerLevel w, LivingEntity e) {
        Vec3 at = (e.isPassenger() ? e.getRootVehicle() : e).position();
        if (drop(w, at) >= .9) return true;
        int low = 0; for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; if (drop(w, at.add(Math.cos(a) * 1.8, 0, Math.sin(a) * 1.8)) >= .9) low++; }
        return low >= 5;
    }
    private static double drop(ServerLevel w, Vec3 at) { return at.y - w.clip(new ClipContext(at.add(0, .6, 0), at.subtract(0, 3, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())).getLocation().y; }

    private void pour(ServerLevel w, int k) {
        if (k == 1) {
            sound(SoundEvents.WARDEN_SONIC_CHARGE, 5, .6f); SpellFx.spawn(w, position().add(0, .1, 0), SpellFx.CIRCLE, WARN, (float) FLOOR, POUR, null, 0);
            tell(w, "**The floor is about to be lava!** {+Get on top of a block}, or **cool her below " + (int) SIMMER + "%**.");
        }
        if (k < POUR) { if (k % 20 == 0) { sound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 6, .5f + k * .008f); SpellFx.spawn(w, kiln(), SpellFx.SPHERE, GLOW, 1.4f + k * .02f, 18, null, 0, Vfx.Theme.FIRE.ordinal()); } return; }
        if (k == POUR) {
            sound(SoundEvents.RAVAGER_ROAR, 8, .4f); sound(SoundEvents.BUCKET_EMPTY_LAVA, 8, .5f); shake(w, 48, 1, GLOW);
            SpellFx.spawn(w, position().add(0, .12, 0), SpellFx.MOLTEN, GLOW, (float) FLOOR, POURED - POUR, null, 0); SpellFx.spawn(w, position(), SpellFx.RING, BRIGHT, (float) FLOOR, 20, null, 0);
        }
        if (k > POURED) { setEnergy(Math.min(energy(), 30)); wait = 30; return; }
        if (k % 2 == 0) for (int i = 0; i < 9; i++) { double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * FLOOR; Vec3 at = position().add(Math.cos(a) * r, 0, Math.sin(a) * r); w.sendParticles(i % 3 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, at.x, surface(at) + .1, at.z, 2, .4, .05, .4, .02); }
        if ((k - POUR) % 10 == 0) for (LivingEntity e : foes(w, FLOOR)) if (!high(w, e)) burn(w, e, .4f);
        setEnergy(100 - 70f * (k - POUR) / (POURED - POUR));
    }

    // ---- crust ------------------------------------------------------------------------------------------------
    /** A quarter gone: the old crust comes off, in everybody's direction. */
    private void shed(ServerLevel w) {
        sound(SoundEvents.GENERIC_EXPLODE.value(), 7, .6f); sound(SoundEvents.RAVAGER_ROAR, 5, .8f); shake(w, 40, 2, GLOW); quakeDust(w, 8); setEnergy(energy() + 15);
        SpellFx.spawn(w, position(), SpellFx.RING, GLOW, 12, 18, null, 0);
        for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4 + random.nextDouble() * .4, r = 5 + random.nextDouble() * 6; Vec3 q = position().add(Math.cos(a) * r, 0, Math.sin(a) * r), to = new Vec3(q.x, surface(q), q.z), from = kiln(); globs.add(new Glob(to, tickCount + 16)); SpellFx.spawn(w, from, SpellFx.STONE, 0x394654, 1.6f, 16, to.subtract(from), (float) to.distanceTo(from)); SpellFx.spawn(w, to.add(0, .1, 0), SpellFx.CIRCLE, WARN, 2.6f, 16, null, 0); }
        strike(w, 6, .9f, 1.8, .6, e -> true);
    }
    /** Out of Heat: she sets where she stands. */
    void set(ServerLevel w) {
        globs.clear(); pools.clear(); setEnergy(0); begin(Move.SET); setDeltaMovement(0, -.2, 0);
        setHealth(Math.max(1, getHealth() - getMaxHealth() * .05f)); tell(w, "**Moltilda has set solid.** {+Hit her now!}");
        sound(SoundEvents.FIRE_EXTINGUISH, 8, .5f); sound(SoundEvents.DEEPSLATE_PLACE, 8, .5f); shake(w, 40, 2, COLD); w.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 2, getZ(), 120, 2.4, 1.2, 2.4, .08);
        spawnAtLocation(w, new ItemStack(Mythical.HOT_TAKE.get(), 1 + random.nextInt(3)));
    }
    private void thaw(ServerLevel w) {
        tempered = TEMPER; setEnergy(40); wait = 20; sound(SoundEvents.DEEPSLATE_BREAK, 8, .5f); sound(SoundEvents.RAVAGER_ROAR, 4, .8f); quakeDust(w, 6);
        SpellFx.spawn(w, position(), SpellFx.RING, GLOW, 8, 14, null, 0); strike(w, 5.5, .5f, 1.6, .5, e -> true);
    }

    // ---- being hit --------------------------------------------------------------------------------------------
    /** Water would tickle her to death otherwise; what it really does is in {@link #warmth} and {@link #hurtPart}. */
    @Override public boolean isSensitiveToWater() { return true; }
    @Override public boolean hurtPart(ServerLevel w, Anatomy.Zone zone, DamageSource source, float amount) {
        if (source.is(DamageTypes.DROWN) || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CACTUS) || source.is(DamageTypes.SWEET_BERRY_BUSH)) return false;
        Element of = Hit.read(source).element(); var by = source.getDirectEntity(); boolean thrown = by instanceof Snowball || by instanceof AbstractThrownPotion && amount <= 1;
        if (thrown || of == Element.ICE || of == Element.WATER || source.is(DamageTypeTags.IS_FREEZING)) {
            UUID who = source.getEntity() == null ? getUUID() : source.getEntity().getUUID();
            if (source.getEntity() != this && !untouchable() && chilled.getOrDefault(who, 0) <= tickCount) { chilled.put(who, tickCount + (thrown ? 3 : 8)); if (source.getEntity() != null) angry = GRUDGE; chill(w, by instanceof Snowball ? 4 : thrown ? 12 : Mth.clamp(4 + amount / 12, 4, 14)); }
            if (thrown) return true;
        }
        boolean fire = of == Element.FIRE || source.is(DamageTypeTags.IS_FIRE);
        if (fire && source.getEntity() != this && now() != Move.SET && !untouchable()) {
            if (source.getEntity() != null) setEnergy(energy() + 2);
            if (source.getEntity() instanceof ServerPlayer p && tickCount > told) { told = tickCount + 160; p.sendSystemMessage(Emphasis.CHAT.of("{-Fire only feeds her.} Try something **cold**."), true); }
        }
        return super.hurtPart(w, zone, source, amount * (fire && now() != Move.SET ? FIREPROOF : 1) * (now() == Move.SWIM ? DEEP : 1));
    }
    @Override protected float struck(ServerLevel w, Anatomy.Zone zone, float raw) {
        if (now() == Move.SET) return raw * 2;                                             // on top of the blow itself: triple
        if (zone != Anatomy.Zone.CRYSTAL || raw <= 0) return 0;
        Vec3 at = kiln(); w.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 4, .4, .2, .4, 0); setEnergy(Math.max(1, energy() - .5f));
        return raw * .6f;                                                                  // the kiln on her back is a weak spot: 1.6 times
    }

    @Override protected void tickDeath() {
        if (deathTime == 0) { noPhysics = false; setNoGravity(false); setPose(Pose.STANDING); pools.clear(); globs.clear(); }
        deathTime++;
        if (!(level() instanceof ServerLevel w)) return;
        if (deathTime == 1) { sound(SoundEvents.RAVAGER_DEATH, 6, .5f); SpellFx.spawn(w, position().add(0, .12, 0), SpellFx.MOLTEN, GLOW, 5, 126, null, 0); }
        if (deathTime % 10 == 0) { w.sendParticles(ParticleTypes.LAVA, getX(), getY() + .3, getZ(), 14, 2.4, .2, 2.4, 0); sound(SoundEvents.LAVA_POP, 4, .6f); }
        if (deathTime >= 130 && !isRemoved()) { sound(SoundEvents.FIRE_EXTINGUISH, 5, .5f); w.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + .5, getZ(), 80, 2, .4, 2, .05); remove(RemovalReason.KILLED); }
    }
    @Override protected SoundEvent getAmbientSound() { return now() == Move.SET ? null : SoundEvents.LAVA_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return now() == Move.SET ? SoundEvents.DEEPSLATE_HIT : SoundEvents.RAVAGER_HURT; }
    @Override public float getVoicePitch() { return .6f; }
    @Override protected float getSoundVolume() { return 2.5f; }

    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) { super.addAdditionalSaveData(out); out.putInt("Molted", molted); out.putInt("Tempered", tempered); }
    /** Saved under the ground, she is standing on it when the land loads again. */
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) { super.readAdditionalSaveData(in); molted = Mth.clamp(in.getIntOr("Molted", 0), 0, 3); tempered = in.getIntOr("Tempered", 0); setNoGravity(false); setPose(Pose.STANDING); }
}
