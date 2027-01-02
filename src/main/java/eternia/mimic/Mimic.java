package eternia.mimic;

import eternia.model.Animated;
import eternia.model.Animator;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.PotDecorations;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A mimic with its cover blown. It bursts out of its box, fights with its own trick, and once it has lost its prey it
 * finds a good spot, next to real containers if it can, and becomes a block again.
 */
public class Mimic extends PathfinderMob implements Animated {
    /** What the body is doing. FOLDED is a mimic that could not become a block (no room, or mobs may not change blocks) and sits still in its shape. */
    public enum Act { FREE, UNFOLD, FOLD, FOLDED, BITE, TRICK }

    static final int UNFOLD = 18, FOLD = 18, CALM = 100;
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(Mimic.class, EntityDataSerializers.INT);

    public final Kind kind;
    /** What it is carrying: the loot of the chest it posed as, and whatever it swallowed. All of it comes back when it dies. */
    final List<ItemStack> belly = new ArrayList<>();
    PotDecorations pattern = PotDecorations.EMPTY;
    /** The player whose hand is in the box, bitten as it opens. */
    Player grabbed;
    private int actTicks, calm, fleeing, trickCd = 30, biteCd;
    private boolean fled;
    private int crowded;

    public Mimic(EntityType<? extends Mimic> type, Level level, Kind kind) {
        super(type, level);
        this.kind = kind;
        xpReward = 12;
    }

    static AttributeSupplier.Builder attributes(Kind k) {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, k.health).add(Attributes.ATTACK_DAMAGE, k.damage).add(Attributes.ARMOR, k.armor)
            .add(Attributes.MOVEMENT_SPEED, k.speed).add(Attributes.FOLLOW_RANGE, 20).add(Attributes.KNOCKBACK_RESISTANCE, .3).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(ACT, 0); }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Busy());
        goalSelector.addGoal(2, new Flee());
        goalSelector.addGoal(3, new Fight());
        goalSelector.addGoal(4, new Settle());
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    // ---- state ------------------------------------------------------------------------------------------------------
    public Act act() { return Act.values()[entityData.get(ACT)]; }
    void act(Act a) { entityData.set(ACT, a.ordinal()); actTicks = 0; }
    /** Opening, closing or sitting still as a box: it does not move, look around or pick targets. */
    /** Looks like a box right now. */
    public boolean hides() { return boxed(); }
    boolean boxed() { var a = act(); return a == Act.UNFOLD || a == Act.FOLD || a == Act.FOLDED; }

    @Override public void tick() {
        super.tick();
        if (boxed()) { yBodyRot = yHeadRot = getYRot(); yBodyRotO = yHeadRotO = getYRot(); }
        if (!(level() instanceof ServerLevel w) || !isAlive()) return;
        actTicks++;
        if (biteCd > 0) biteCd--;
        if (trickCd > 0) trickCd--;
        if (fleeing > 0) fleeing--;
        calm = getTarget() == null || fleeing > 0 ? calm + 1 : 0;
        switch (act()) {
            case UNFOLD -> {
                if (actTicks == 6) say(kind == Kind.CRACKPOT ? SoundEvents.DECORATED_POT_SHATTER : SoundEvents.CHEST_OPEN, 1, .7f);
                if (actTicks == 9 && grabbed != null) { if (fair(grabbed) && distanceTo(grabbed) < 5) surprise(w, grabbed); grabbed = null; }
                if (actTicks >= UNFOLD) act(Act.FREE);
            }
            case FOLD -> { if (actTicks >= FOLD) hide(w); }
            case BITE, TRICK -> { if (actTicks >= (act() == Act.BITE ? 12 : 18)) act(Act.FREE); }
            case FREE -> { if (w.getDifficulty() == Difficulty.PEACEFUL && onGround()) startFolding(); }
            case FOLDED -> { }
        }
    }

    /** Turns to line up with the block grid and starts folding up. */
    void startFolding() {
        BlockPos p = blockPosition();
        getNavigation().stop(); setTarget(null); setDeltaMovement(Vec3.ZERO);
        Direction d = kind == Kind.EARWORM ? Direction.NORTH : Direction.fromYRot(getYRot());
        snapTo(p.getX() + .5, getY(), p.getZ() + .5, d.toYRot(), 0);
        act(Act.FOLD);
        say(kind == Kind.CRACKPOT ? SoundEvents.DECORATED_POT_PLACE : SoundEvents.CHEST_CLOSE, .7f, .8f);
    }

    private void hide(ServerLevel w) {
        if (!net.neoforged.neoforge.event.EventHooks.canEntityGrief(w, this)) act(Act.FOLDED);   // no block changes allowed: sit still in the shape of one
        else if (Disguise.fits(w, blockPosition())) { Disguise.enter(w, this); return; }
        else if (++crowded >= 5) act(Act.FOLDED);
        else { act(Act.UNFOLD); calm = CALM - 30; }                                              // the spot was taken: get up and look again
    }

    /** Only bodies with their cover blown pick fights; the rest wait to be touched. */
    @Override public boolean canAttack(LivingEntity t) { return !boxed() && fleeing == 0 && super.canAttack(t); }
    @Override public boolean isPushable() { return !boxed() && super.isPushable(); }
    @Override public boolean requiresCustomPersistence() { return true; }
    @Override public boolean fireImmune() { return kind == Kind.CRACKPOT || super.fireImmune(); }

    @Override protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (act() != Act.FOLDED || level().getDifficulty() == Difficulty.PEACEFUL) return super.mobInteract(p, hand);
        if (!level().isClientSide()) burst(p, true);
        return InteractionResult.SUCCESS;
    }

    /** Cover blown: opens up, and bites the hand inside if there is one. */
    void burst(Player by, boolean grab) {
        act(Act.UNFOLD); calm = 0;
        if (by != null && fair(by)) { setTarget(by); if (grab) grabbed = by; }
        say(SoundEvents.WARDEN_TENDRIL_CLICKS, 1.2f, .7f);
    }

    @Override public boolean hurtServer(ServerLevel w, DamageSource src, float amount) {
        if (act() == Act.FOLDED) burst(src.getEntity() instanceof Player p ? p : null, false);
        boolean hit = super.hurtServer(w, src, amount);
        // A Crackpot is a coward: badly hurt, it scuttles off once to become a pot somewhere else.
        if (hit && kind == Kind.CRACKPOT && !fled && isAlive() && getHealth() < getMaxHealth() * .4f) {
            fled = true; fleeing = 120; setTarget(null);
            w.sendParticles(ParticleTypes.DUST_PLUME, getX(), getY() + .8, getZ(), 25, .4, .3, .4, .05);
        }
        return hit;
    }

    // ---- what it carries ----------------------------------------------------------------------------------------------
    void spill(ServerLevel w) {
        for (var s : belly) spawnAtLocation(w, s);
        belly.clear();
        for (var side : List.of(pattern.back(), pattern.left(), pattern.right(), pattern.front())) side.ifPresent(i -> spawnAtLocation(w, i.create()));
        pattern = PotDecorations.EMPTY;
    }
    @Override public void die(DamageSource src) { super.die(src); if (dead && level() instanceof ServerLevel w) spill(w); }
    @Override public void remove(Entity.RemovalReason why) {
        if (why.shouldDestroy() && level() instanceof ServerLevel w) spill(w);
        super.remove(why);
    }

    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.store("Belly", ItemStack.CODEC.listOf(), List.copyOf(belly));
        out.store("Pattern", PotDecorations.CODEC, pattern);
        out.putBoolean("Fled", fled);
        out.putBoolean("Folded", act() == Act.FOLDED);
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        belly.clear(); in.read("Belly", ItemStack.CODEC.listOf()).ifPresent(belly::addAll);
        pattern = in.read("Pattern", PotDecorations.CODEC).orElse(PotDecorations.EMPTY);
        fled = in.getBooleanOr("Fled", false);
        if (in.getBooleanOr("Folded", false)) act(Act.FOLDED);
    }

    // ---- fighting -------------------------------------------------------------------------------------------------------
    static boolean fair(LivingEntity t) { return t != null && t.isAlive() && !(t instanceof Player p && (p.isCreative() || p.isSpectator())); }

    private void say(SoundEvent s, float volume, float pitch) { playSound(s, volume, pitch); }

    /** The moment every mimic lives for: the first bite, on somebody who thought it was furniture. */
    void surprise(ServerLevel w, Player p) {
        bite(w, p);
        if (kind == Kind.LOCKJAW) { recoil(p); swallow(p); }
    }

    /** The shell springs open and pushes a scavenged victim out of its way. */
    private void recoil(LivingEntity t) {
        Vec3 dir = t.position().subtract(position()).multiply(1, 0, 1).normalize();
        t.setDeltaMovement(dir.x * .85, .28, dir.z * .85);
        t.syncVelocity = true;
    }

    boolean bite(ServerLevel w, LivingEntity t) {
        if (act() != Act.UNFOLD) act(Act.BITE);
        biteCd = kind == Kind.CRACKPOT ? 18 : 24;
        say(kind == Kind.EARWORM ? SoundEvents.NOTE_BLOCK_BASS.value() : SoundEvents.EVOKER_FANGS_ATTACK, 1, kind == Kind.CRACKPOT ? 1.5f : .8f);
        if (!t.hurtServer(w, damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE))) return false;
        if (kind == Kind.CRACKPOT) t.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
        return true;
    }

    /** Swallows a snack from the pack: up to 16 of something stackable, never gear and never what is in the hand. */
    ItemStack swallow(Player p) {
        var inv = p.getInventory();
        var slots = new ArrayList<Integer>();
        for (int i = 0; i < 36; i++) {
            var s = inv.getItem(i);
            if (i != inv.getSelectedSlot() && !s.isEmpty() && s.getMaxStackSize() > 1 && !s.isDamageableItem()) slots.add(i);
        }
        if (slots.isEmpty()) return ItemStack.EMPTY;
        ItemStack eaten = inv.removeItem(slots.get(random.nextInt(slots.size())), 16);
        if (eaten.isEmpty()) return eaten;
        belly.add(eaten);
        say(SoundEvents.PLAYER_BURP, 1, .6f);
        if (p instanceof ServerPlayer sp) sp.sendOverlayMessage(Component.literal("The Lockjaw swallowed your " + (eaten.getCount() > 1 ? eaten.getCount() + " " : "")).append(eaten.getHoverName()).append("! Get it back."));
        return eaten;
    }

    /** Each mimic's own trick. Returns false if it makes no sense from here. */
    boolean trick(ServerLevel w, LivingEntity t) {
        double far = distanceTo(t);
        if (!hasLineOfSight(t)) return false;
        Vec3 to = t.position().subtract(position()), dir = to.normalize();
        switch (kind) {
            case LOCKJAW -> {   // spring-shell pulse: throw the target away
                if (far < 3 || far > 8) return false;
                line(w, t, false);
                if (t.hurtServer(w, damageSources().mobAttack(this), 2)) {
                    t.setDeltaMovement(dir.x * .95, .32, dir.z * .95);
                    t.syncVelocity = true;
                }
                say(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, .6f);
            }
            case CRACKPOT -> {  // a spinning leap
                if (far < 3 || far > 8 || !onGround()) return false;
                setDeltaMovement(dir.x * .85, .42, dir.z * .85); needsSync = true;
                say(SoundEvents.SPIDER_AMBIENT, 1, 1.5f);
            }
            case EARWORM -> {   // a tune you can't shake: it hurts, spins your head and draws you closer
                if (far > 12) return false;
                line(w, t, true);
                for (int i = 0; i < 3; i++) say(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 1.2f, Tune.pitch(i * 2));
                if (t.hurtServer(w, damageSources().indirectMagic(this, this), 4)) {
                    t.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 140, 0));
                    t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
                    if (far > 3) { t.setDeltaMovement(-dir.x * .7, .15, -dir.z * .7); t.syncVelocity = true; }
                }
            }
        }
        act(Act.TRICK);
        return true;
    }

    private void line(ServerLevel w, LivingEntity t, boolean notes) {
        Vec3 a = position().add(0, getBbHeight() * .7, 0), step = t.getEyePosition().subtract(0, .4, 0).subtract(a);
        int n = (int) (step.length() * (notes ? 2 : 4));
        for (int i = 1; i <= n; i++) {
            Vec3 p = a.add(step.scale(i / (double) n));
            // Count 0 makes the first offset the note's colour.
            if (notes) w.sendParticles(ParticleTypes.NOTE, p.x, p.y + Math.sin(i * .9) * .3, p.z, 0, (i % 24) / 24.0, 0, 0, 1);
            else w.sendParticles(ParticleTypes.CRIMSON_SPORE, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    /** Holds every other plan while it opens, closes or waits. */
    final class Busy extends Goal {
        Busy() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }
        @Override public boolean canUse() { return boxed(); }
        @Override public void start() { getNavigation().stop(); }
    }

    final class Flee extends Goal {
        Flee() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return fleeing > 0; }
        @Override public void tick() {
            if (!getNavigation().isDone()) return;
            LivingEntity foe = level().getNearestPlayer(Mimic.this, 24);
            Vec3 away = foe == null ? null : net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(Mimic.this, 14, 5, foe.position());
            if (away != null) getNavigation().moveTo(away.x, away.y, away.z, 1.45);
        }
    }

    final class Fight extends Goal {
        Fight() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return fair(getTarget()); }
        @Override public void stop() { getNavigation().stop(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void tick() {
            LivingEntity t = getTarget();
            if (t == null || !(level() instanceof ServerLevel w)) return;
            getLookControl().setLookAt(t, 30, 30);
            double far = distanceTo(t), reach = 1.9 + t.getBbWidth() / 2;
            // The Earworm likes some distance; the others want to be on top of you.
            if (far > (kind == Kind.EARWORM && hasLineOfSight(t) ? 5 : reach * .8)) { if (tickCount % 5 == 0) getNavigation().moveTo(t, 1.15); }
            else getNavigation().stop();
            if (act() != Act.FREE) return;
            if (far <= reach && biteCd == 0) bite(w, t);
            else if (trickCd == 0) trickCd = trick(w, t) ? 80 + random.nextInt(40) : 10;
        }
    }

    /** Nobody left to eat: walk to a good hiding place and fold up. */
    final class Settle extends Goal {
        BlockPos spot; int time;
        Settle() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return calm > CALM && act() == Act.FREE; }
        @Override public boolean canContinueToUse() { return act() == Act.FREE && fleeing == 0 && getTarget() == null; }
        private ServerLevel w() { return (ServerLevel) level(); }
        @Override public void start() {
            time = 0;
            spot = level() instanceof ServerLevel w ? Disguise.hidingPlace(w, blockPosition(), random) : null;
            if (spot != null) getNavigation().moveTo(spot.getX() + .5, spot.getY(), spot.getZ() + .5, .9);
        }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void tick() {
            if (++time < 10 || !onGround()) return;
            if (spot != null && time % 10 == 0 && !Disguise.fits(w(), spot)) { start(); return; }   // somebody else got there first
            if (spot == null || blockPosition().equals(spot) || getNavigation().isDone() || time > 200) startFolding();
        }
    }

    // ---- looks (client) -------------------------------------------------------------------------------------------------
    @Override public String modelNamespace() { return "eternia"; }
    @Override public String modelName() { return kind.id(); }
    @Override public String texturePath() { return "textures/entity/mimic/" + kind.id() + ".png"; }
    @Override public String glowPath() { return "textures/entity/mimic/" + kind.id() + "_glow.png"; }

    /** The box itself wears the game's own texture, so it matches whatever resource pack is loaded (and the Christmas chests). */
    @Override public String boneTexture(String bone) {
        String t = bone.startsWith("chest_") ? "entity/chest/" + (net.minecraft.util.SpecialDates.isExtendedChristmas() ? "christmas" : "normal") : bone.equals("pot_side") ? "entity/decorated_pot/decorated_pot_side"
            : bone.equals("pot_base") ? "entity/decorated_pot/decorated_pot_base" : bone.equals("juke_side") ? "block/jukebox_side"
            : bone.equals("juke_top") ? "block/jukebox_top" : null;
        return t == null ? null : "minecraft:textures/" + t + ".png";
    }

    @Override public void animate(Animator.Layer body, float age) {
        double dx = getX() - xo, dz = getZ() - zo, speed = Math.sqrt(dx * dx + dz * dz);
        String clip = switch (act()) {
            case UNFOLD -> "unfold"; case FOLD -> "fold"; case FOLDED -> "folded"; case BITE -> "attack"; case TRICK -> "special";
            case FREE -> speed > .015 ? "walk" : "idle";
        };
        body.play(clip, age);
        body.speed(clip.equals("walk") ? (float) Mth.clamp(speed / .12, .7, 2) : 1, age);
    }

    @Override protected SoundEvent getHurtSound(DamageSource s) { return kind == Kind.CRACKPOT ? SoundEvents.DECORATED_POT_HIT : SoundEvents.CHEST_LOCKED; }
    @Override protected SoundEvent getDeathSound() { return kind == Kind.CRACKPOT ? SoundEvents.DECORATED_POT_SHATTER : SoundEvents.CHISELED_BOOKSHELF_BREAK; }
    @Override public boolean isSilent() { return super.isSilent() || act() == Act.FOLDED; }
}
