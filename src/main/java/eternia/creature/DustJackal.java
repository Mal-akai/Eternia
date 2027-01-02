package eternia.creature;

import eternia.text.Voice;
import eternia.death.Zones;
import eternia.model.Animator;
import eternia.power.Element;
import eternia.power.Hit;
import eternia.soulbind.Soulbound;
import eternia.vfx.SpellFx;
import eternia.world.Twister;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/**
 * The thief everybody hates (GOD/Noxys, 30 Dec 2026). A pack howls once as a warning, then hides in the dust until only
 * the eyes show, comes from behind, snatches something out of the bag and runs, laughing. Rules: docs/DUST_JACKALS.md.
 *
 * What it took is never lost: whoever kills it gets the item, and if it leaves the world any other way the item goes
 * back to its owner. PROVISIONAL BALANCE: every number here is a first draft.
 */
public final class DustJackal extends Beast {
    static final int NONE = 0, HOWL = 1, LAUGH = 2;
    static final int HOWL_TICKS = 60, LAUGH_TICKS = 40;
    /** Ticks before the same player is howled at again, before the pack robs them again, between two dodges, and between two bites of the whole pack. */
    static final int QUIET = 1800, MERCY = 200, DODGE = 100, TURNS = 20;
    /** How much of a stack fits in its mouth, how long a false jackal lasts, and how many run with the real one. */
    static final int MOUTHFUL = 16, FAKE_TICKS = 200, FAKES = 2;
    static final float DODGES = .5f, WHIRL_DAMAGE = 3;
    private static final int SAND = 0xe0b872;

    static final SoundEvent HOWLS = sound("howl"), LAUGHS = sound("laugh");
    private static SoundEvent sound(String id) { return SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("eternia", "dust_jackal." + id)); }

    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(DustJackal.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> VEIL = SynchedEntityData.defineId(DustJackal.class, EntityDataSerializers.BOOLEAN);
    /** What shows in its mouth. A false jackal shows it too; only {@link #loot} is real. */
    private static final EntityDataAccessor<ItemStack> MOUTH = SynchedEntityData.defineId(DustJackal.class, EntityDataSerializers.ITEM_STACK);

    /** When each player was last howled at, robbed and bitten, by any jackal. */
    private static final Map<ServerPlayer, Long> HOWLED = new WeakHashMap<>(), ROBBED = new WeakHashMap<>(), BITTEN = new WeakHashMap<>();

    private ItemStack loot = ItemStack.EMPTY;
    private UUID victim;
    boolean fake;
    private int actTicks, dodgeCd, seen, whirl = -1;
    private Vec3 whirlFrom; private float whirlYaw; private final Set<UUID> whirled = new HashSet<>();

    public DustJackal(EntityType<? extends Beast> type, Level level) { super(type, level); xpReward = 12; }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(ACT, NONE); b.define(VEIL, false); b.define(MOUTH, ItemStack.EMPTY); }
    @Override protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new Heist());
        goalSelector.addGoal(1, new Getaway());
    }

    int act() { return entityData.get(ACT); }
    boolean carrying() { return !loot.isEmpty(); }
    ItemStack loot() { return loot; }
    private void veil(boolean on) { if (entityData.get(VEIL) != on) { entityData.set(VEIL, on); if (level() instanceof ServerLevel w) dust(w, position(), 14); } }

    // ---- looks and voice --------------------------------------------------------------------------------------
    boolean veiled() { return entityData.get(VEIL); }
    /** Client only: ticks the cloud has been gathering, so that it swells up and blows away. */
    private int cloud, cloudBefore;
    private static final int GATHER = 8;
    private static final float[] EYE = {3, 17, -13.4f};
    @Override public float veil(float partial) { return net.minecraft.util.Mth.lerp(partial, cloudBefore, cloud) / GATHER; }
    @Override public float[] eye() { return EYE; }
    @Override public ItemStack held() { return entityData.get(MOUTH); }
    @Override public void animate(Animator.Layer body, float ticks) {
        if (act() == NONE) { super.animate(body, ticks); return; }
        body.play(act() == HOWL ? "howl" : "laugh", ticks); body.speed(1, ticks);
    }
    @Override public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        cloudBefore = cloud; cloud = Math.clamp(cloud + (veiled() && isAlive() ? 1 : -1), 0, GATHER);
        // The only signs of a hidden one are a low cloud of dust, its eyes and the sand it leaves behind.
        if (veiled() && random.nextInt(3) == 0) level().addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()), getRandomX(.6), getY() + .3, getRandomZ(.6), 0, 0, 0);
    }
    @Override protected SoundEvent getAmbientSound() { return veiled() || random.nextInt(3) != 0 ? null : SoundEvents.FOX_SNIFF; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.FOX_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.FOX_DEATH; }
    @Override public float getVoicePitch() { return .75f + random.nextFloat() * .15f; }

    private static void dust(ServerLevel w, Vec3 at, int count) {
        w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), at.x, at.y + .5, at.z, count, .4, .35, .4, .1);
        w.sendParticles(ParticleTypes.POOF, at.x, at.y + .4, at.z, count / 3, .4, .2, .4, .02);
    }

    private void begin(int act, int ticks) { entityData.set(ACT, act); actTicks = ticks; getNavigation().stop(); }
    void howl() {
        veil(false); begin(HOWL, HOWL_TICKS);
        playSound(HOWLS, 4, .95f + random.nextFloat() * .1f);
    }
    void laugh() {
        veil(false); begin(LAUGH, LAUGH_TICKS);
        playSound(LAUGHS, 1.6f, .92f + random.nextFloat() * .16f);
    }
    /** Somebody died: every jackal near the body stops to enjoy it. */
    private void gloat(ServerLevel w) {
        for (DustJackal j : w.getEntitiesOfClass(DustJackal.class, getBoundingBox().inflate(24), x -> x.isAlive() && x.act() == NONE)) { j.laugh(); j.actTicks = 90; }
    }

    // ---- being hit --------------------------------------------------------------------------------------------
    @Override public boolean hurtServer(ServerLevel w, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(w, source, amount);
        if (fake) { if (source.getEntity() == null) return false; vanish(w); return true; }
        // While it howls or laughs it is too busy to dodge: that is the moment to hit it.
        if (act() == NONE && dodgeCd <= 0 && source.getEntity() instanceof LivingEntity by && by != this && isAlive() && random.nextFloat() < DODGES && mirageStep(w, by)) return false;
        boolean hit = super.hurtServer(w, source, amount);
        if (hit) { seen = 60; veil(false); }
        return hit;
    }
    /** Leaves a puff of sand where the blow lands and stands behind the attacker. */
    boolean mirageStep(ServerLevel w, LivingEntity by) {
        Vec3 look = flat(by.getLookAngle()), from = position();
        for (int i = 0; i < 8; i++) {
            double a = (random.nextDouble() - .5) * 1.6; Vec3 back = look.yRot((float) a).scale(-(2.5 + random.nextDouble() * 2));
            for (int dy : new int[]{0, 1, -1, 2, -2}) {
                Vec3 to = by.position().add(back.x, 0, back.z); to = new Vec3(to.x, Math.floor(by.getY()) + dy, to.z);
                BlockPos floor = BlockPos.containing(to).below();
                if (!w.getBlockState(floor).isFaceSturdy(w, floor, net.minecraft.core.Direction.UP) || !w.noCollision(this, getBoundingBox().move(to.subtract(from))) || w.containsAnyLiquid(getBoundingBox().move(to.subtract(from)))) continue;
                dodgeCd = DODGE;
                SpellFx.spawn(w, from.add(0, .1, 0), SpellFx.RING, SAND, 2.4f, 12, null, 0, Vfx.Theme.EARTH);
                dust(w, from, 36);
                teleportTo(to.x, to.y, to.z); getNavigation().stop();
                dust(w, to, 20); SpellFx.spawn(w, to.add(0, .7, 0), SpellFx.FLASH, SAND, .7f, 6, null, 0, Vfx.Theme.EARTH);
                w.playSound(null, blockPosition(), SoundEvents.BREEZE_JUMP, SoundSource.HOSTILE, .9f, 1.5f);
                return true;
            }
        }
        return false;
    }
    private void vanish(ServerLevel w) { dust(w, position(), 30); playSound(SoundEvents.SAND_BREAK, 1, .8f); if (random.nextInt(2) == 0) playSound(LAUGHS, .8f, 1.25f); discard(); }

    // ---- stealing ---------------------------------------------------------------------------------------------
    /** Never what they hold, wear or are bound to, and never a full bag or box, which would be a whole inventory in one bite. */
    private static boolean tempting(ItemStack s) {
        if (s.isEmpty() || Soulbound.is(s)) return false;
        var box = s.get(DataComponents.CONTAINER); var bag = s.get(DataComponents.BUNDLE_CONTENTS);
        return (box == null || box.nonEmptyItemCopyStream().findAny().isEmpty()) && (bag == null || bag.isEmpty());
    }
    /** Shiny things first: it likes gear, magic and treasure four times as much as anything else, and blocks least. */
    private static int taste(ItemStack s) {
        if (s.getMaxStackSize() == 1 || s.hasFoil() || s.getRarity() != net.minecraft.world.item.Rarity.COMMON) return 8;
        return s.getItem() instanceof net.minecraft.world.item.BlockItem ? 1 : 3;
    }
    /** Takes something out of the player's bag. False if there was nothing to take, or the pack has just robbed them. */
    boolean rob(ServerPlayer p) {
        if (fake || carrying() || !(level() instanceof ServerLevel w)) return false;
        long now = w.getGameTime(); Long last = ROBBED.get(p);
        if (last != null && now >= last && now - last < MERCY || Zones.at(w, p.position()) == Zones.Zone.SAFE) return false;
        var inv = p.getInventory(); List<Integer> slots = new ArrayList<>(); int sum = 0;
        for (int i = 0; i < inv.getNonEquipmentItems().size(); i++) if (i != inv.getSelectedSlot() && tempting(inv.getItem(i))) { slots.add(i); sum += taste(inv.getItem(i)); }
        if (slots.isEmpty()) return false;
        int pick = random.nextInt(sum), slot = slots.getLast();
        for (int i : slots) if ((pick -= taste(inv.getItem(i))) < 0) { slot = i; break; }
        loot = inv.removeItem(slot, MOUTHFUL); if (loot.isEmpty()) return false;
        victim = p.getUUID(); ROBBED.put(p, now); entityData.set(MOUTH, loot.copy()); inv.setChanged();
        String what = (loot.getCount() > 1 ? loot.getCount() + " " : "") + loot.getHoverName().getString();
        Voice.DANGER.say("Thief!", "A dust jackal ran off with your **" + what + "**. {+Kill it to get it back.} The real thief **drips gold sparks**.").to(p);
        SpellFx.spawn(w, p.position().add(0, 1, 0), SpellFx.FLASH, 0xffd34d, .9f, 8, null, 0, Vfx.Theme.LIGHT);
        playSound(SoundEvents.ITEM_PICKUP, 1, .6f); playSound(LAUGHS, 1.6f, 1.05f);
        setTarget(null); veil(false); split(w, p);
        return true;
    }
    /** Two false jackals run off with the same thing in their mouths. */
    private void split(ServerLevel w, ServerPlayer p) {
        dust(w, position(), 40); SpellFx.spawn(w, position().add(0, .1, 0), SpellFx.RING, SAND, 3.5f, 14, null, 0, Vfx.Theme.EARTH);
        for (int i = 0; i < FAKES; i++) {
            if (!(getType().create(w, EntitySpawnReason.MOB_SUMMONED) instanceof DustJackal j)) continue;
            j.fake = true; j.xpReward = 0; j.entityData.set(MOUTH, loot.copy());
            j.snapTo(getX(), getY(), getZ(), getYRot() + (i == 0 ? 120 : -120), 0);
            if (w.addFreshEntity(j)) { Vec3 v = flat(position().subtract(p.position())).yRot(i == 0 ? 1.2f : -1.2f).scale(.7); j.setDeltaMovement(v.x, .3, v.z); }
        }
        Vec3 v = flat(position().subtract(p.position())).scale(.7); setDeltaMovement(v.x, .3, v.z); needsSync = true;
    }
    private void spit(ServerLevel w) {
        if (!carrying()) return;
        ItemStack s = loot; loot = ItemStack.EMPTY; victim = null; entityData.set(MOUTH, ItemStack.EMPTY);
        ItemEntity e = spawnAtLocation(w, s);
        if (e != null) { e.setUnlimitedLifetime(); e.setGlowingTag(true); }
    }
    @Override protected void dropAllDeathLoot(ServerLevel w, DamageSource source) { super.dropAllDeathLoot(w, source); spit(w); }
    /** Gone without a death (peaceful mode, a collapsing dungeon, a command): the owner gets it back at once. */
    @Override public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && carrying() && level() instanceof ServerLevel w) {
            var p = victim == null ? null : w.getServer().getPlayerList().getPlayer(victim);
            if (p == null || !p.isAlive()) spit(w);
            else {
                ItemStack s = loot; loot = ItemStack.EMPTY;
                Voice.COIN.say("Yours again", "The jackal is gone. You have your {+" + s.getHoverName().getString() + "} back.").icon(s).from("Recovered").to(p);
                if (!p.getInventory().add(s) && !s.isEmpty()) p.spawnAtLocation(w, s);
            }
        }
        super.remove(reason);
    }
    @Override public boolean removeWhenFarAway(double distance) { return !carrying() && super.removeWhenFarAway(distance); }
    @Override public boolean requiresCustomPersistence() { return carrying() || super.requiresCustomPersistence(); }
    @Override public boolean shouldBeSaved() { return !fake && super.shouldBeSaved(); }
    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) {
        super.addAdditionalSaveData(out);
        if (carrying()) out.store("Loot", ItemStack.CODEC, loot);
        if (victim != null) out.putString("Victim", victim.toString());
    }
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
        super.readAdditionalSaveData(in);
        loot = in.read("Loot", ItemStack.CODEC).orElse(ItemStack.EMPTY); entityData.set(MOUTH, loot.copy());
        String v = in.getStringOr("Victim", ""); victim = v.isEmpty() ? null : UUID.fromString(v);
    }

    /** For the launch test: as if the last howl and the last theft were long over. */
    static void calm(ServerPlayer p, long now) { HOWLED.put(p, now - HOWL_TICKS); ROBBED.remove(p); BITTEN.remove(p); }
    boolean whirling() { return whirl >= 0; }
    void whirlOnly(ServerLevel w) { whirl(w); }

    // ---- behaviour --------------------------------------------------------------------------------------------
    /** A thief with its prize, and a mirage, only ever run. */
    @Override public void setTarget(LivingEntity t) { super.setTarget(t != null && (fake || carrying()) ? null : t); }
    @Override protected void customServerAiStep(ServerLevel w) {
        super.customServerAiStep(w);
        if (dodgeCd > 0) dodgeCd--;
        if (seen > 0) seen--;
        if (fake && tickCount > FAKE_TICKS) { vanish(w); return; }
        if (act() != NONE) {
            getNavigation().stop();
            if (act() == HOWL && actTicks % 14 == 0) SpellFx.spawn(w, getEyePosition().add(0, .5, 0), SpellFx.RING, 0xff9a3c, 7, 24, null, 0, Vfx.Theme.SOUND);
            if (--actTicks <= 0) entityData.set(ACT, NONE);
            else if (act() == LAUGH && actTicks == 45) playSound(LAUGHS, 1.4f, 1.1f);
        }
        if (whirl >= 0) whirl(w);
        if (carrying() && tickCount % 4 == 0) w.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + .9, getZ(), 2, .3, .3, .3, 0);
        // Hidden only while it hunts: nothing left to stalk, nothing left to hide.
        if (veiled() && (getTarget() == null || carrying())) veil(false);
    }

    /** A small sand whirlwind that rolls the way it was sent. Slow to form, so it can be walked around. */
    void sendWhirl(ServerLevel w, Vec3 toward) {
        Vec3 d = flat(toward.subtract(position()));
        // It rises three blocks short of its target. Whirlwinds roll in a curve, so it is sent off a little to one side to arrive.
        whirl = 0; whirlFrom = new Vec3(toward.x - d.x * 3, getY(), toward.z - d.z * 3); whirled.clear();
        double yaw = Math.atan2(-d.x, d.z) + Math.toRadians(35);
        whirlYaw = SpellFx.spawn(w, whirlFrom, SpellFx.TORNADO, SAND, .3f, 110, new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), 0, -1).getYRot();
        w.playSound(null, blockPosition(), SoundEvents.BREEZE_WHIRL, SoundSource.HOSTILE, 1.2f, 1.2f); swing();
    }
    private void whirl(ServerLevel w) {
        if (++whirl > 85) { whirl = -1; return; }
        if (whirl < 20) return;
        Vec3 c = whirlFrom.add(Twister.path(whirl, whirlYaw));
        for (LivingEntity t : w.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(c.add(0, 1.5, 0), 3.2, 4, 3.2), x -> !(x instanceof DustJackal) && fair(x))) {
            if (!whirled.add(t.getUUID())) continue;
            var src = damageSources().indirectMagic(this, this); Hit.of(src).element(Element.WIND);
            if (!t.hurtServer(w, src, WHIRL_DAMAGE)) continue;
            t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0), this);
            t.push(0, .55, 0); t.needsSync = true;
            if (t instanceof ServerPlayer p) eternia.progress.Abilities.launch(p);
        }
    }

    private static Vec3 flat(Vec3 v) { v = v.multiply(1, 0, 1); return v.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : v.normalize(); }
    /** 1 when the player looks straight at it, -1 when it is right behind them. */
    private double watched(LivingEntity p) { return flat(p.getLookAngle()).dot(flat(position().subtract(p.position()))); }
    private static long since(Map<ServerPlayer, Long> when, ServerPlayer p, long now) { Long at = when.get(p); return at == null || at > now ? Long.MAX_VALUE : now - at; }

    /** Howl, hide, creep round behind, pounce, grab. */
    final class Heist extends Goal {
        private ServerPlayer prey;
        private int stalk, crouch, pounceCd, biteCd, whirlCd, side;
        Heist() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { if (fake || carrying() || !(getTarget() instanceof ServerPlayer p) || !fair(p)) return false; prey = p; return true; }
        @Override public boolean canContinueToUse() { return !carrying() && fair(prey) && getTarget() == prey && prey.level() == level() && distanceTo(prey) < def.follow() * 1.6; }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void start() {
            if (getTarget() != prey) DustJackal.this.setTarget(prey);   // the ordinary fight it takes over from has just let go of it
            stalk = 0; crouch = 0; pounceCd = 20; whirlCd = 100 + random.nextInt(120); side = random.nextBoolean() ? 1 : -1;
            if (since(HOWLED, prey, level().getGameTime()) < QUIET || act() != NONE) return;
            HOWLED.put(prey, level().getGameTime()); howl();
            Voice.DANGER.say("A howl, far too close", "{-The dust jackals are coming for your things.} **Watch your back.**").to(prey);
            for (DustJackal j : level().getEntitiesOfClass(DustJackal.class, getBoundingBox().inflate(32), x -> x != DustJackal.this && x.getTarget() == null)) j.setTarget(prey);
        }
        @Override public void stop() {
            if (prey != null && !prey.isAlive() && level() instanceof ServerLevel w && prey.level() == w && distanceTo(prey) < 32) gloat(w);
            if (!carrying() && !fair(prey)) DustJackal.super.setTarget(null);
            getNavigation().stop(); veil(false); prey = null;
        }
        @Override public void tick() {
            if (!(level() instanceof ServerLevel w)) return;
            getLookControl().setLookAt(prey, 40, 40);
            if (pounceCd > 0) pounceCd--;
            if (biteCd > 0) biteCd--;
            if (whirlCd > 0) whirlCd--;
            if (act() != NONE) return;
            double dist = distanceTo(prey), look = watched(prey), reach = getBbWidth() / 2 + prey.getBbWidth() / 2 + 1;
            // The pack waits for the howl to end, and then takes turns: three at once would be death, not mischief.
            boolean warned = since(HOWLED, prey, w.getGameTime()) < HOWL_TICKS, turn = since(BITTEN, prey, w.getGameTime()) >= TURNS;
            if (look > .94 && dist < 9 && prey.hasLineOfSight(DustJackal.this)) seen = Math.max(seen, 40);
            veil(seen == 0 && dist > 2.5 && crouch == 0 && dashTicks == 0);
            stalk++;
            if (crouch > 0) { getNavigation().stop(); if (--crouch == 0) pounce(); return; }
            if (dashTicks > 0) { if (dist <= reach && turn) strike(w, look, true); return; }
            if (!warned && turn && dist <= reach && biteCd == 0) { strike(w, look, false); return; }
            if (!warned && whirlCd == 0 && dist > 4 && dist < 13 && hasLineOfSight(prey)) { whirlCd = 200 + random.nextInt(120); veil(false); seen = 20; sendWhirl(w, prey.position()); return; }
            if (!warned && pounceCd == 0 && dist > 2 && dist < 7 && onGround() && hasLineOfSight(prey) && (look < .25 || stalk > 120)) {
                crouch = 9; dust(w, position(), 10); playSound(SoundEvents.FOX_AGGRO, .8f, .8f); return;
            }
            if (tickCount % 5 != 0) return;
            Vec3 ahead = flat(prey.getLookAngle()), across = new Vec3(-ahead.z * side, 0, ahead.x * side);
            double far = warned ? 13 : 4.5;
            // Round the side first, then in from behind; when watched for too long, straight in.
            Vec3 to = stalk > 120 && !warned ? prey.position() : prey.position().add(look > .1 ? across.scale(far + 1.5) : ahead.scale(-far).add(across.scale(1.5)));
            if (!getNavigation().moveTo(to.x, to.y, to.z, 1.3)) { side = -side; getNavigation().moveTo(prey, 1.2); }
        }
        private void pounce() {
            Vec3 d = prey.position().add(prey.getDeltaMovement().multiply(4, 0, 4)).subtract(position()); Vec3 v = flat(d).scale(Math.clamp(d.horizontalDistance() * .2, .55, 1.15));
            setDeltaMovement(v.x, .36, v.z); needsSync = true; dashTicks = 14; pounceCd = 45 + random.nextInt(30); stalk = 0; swing();
        }
        private void strike(ServerLevel w, double look, boolean pounced) {
            // A raised shield or a timed block stops the bite, and the theft with it.
            BITTEN.put(prey, w.getGameTime()); boolean hit = melee(w, prey); dashTicks = 0; biteCd = 40; seen = Math.max(seen, 25);
            if (hit && prey.isAlive() && (pounced || look < 0)) rob(prey);
        }
    }

    /** Runs with the prize, but cannot resist stopping to laugh. */
    final class Getaway extends Goal {
        private ServerPlayer from; private int run;
        Getaway() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        private ServerPlayer chaser(double range) { return level().getNearestPlayer(getX(), getY(), getZ(), range, x -> x instanceof ServerPlayer p && fair(p)) instanceof ServerPlayer p ? p : null; }
        @Override public boolean canUse() { return (fake || carrying()) && (from = chaser(20)) != null; }
        @Override public boolean canContinueToUse() { return (fake || carrying()) && fair(from) && from.level() == level() && distanceTo(from) < 40; }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void start() { run = 0; }
        @Override public void stop() {
            if (from != null && !from.isAlive() && level() instanceof ServerLevel w && distanceTo(from) < 32) gloat(w);
            getNavigation().stop(); from = null;
        }
        @Override public void tick() {
            if (act() != NONE) { getLookControl().setLookAt(from, 40, 40); lookAt(from, 30, 30); return; }
            if (++run > 70 && distanceTo(from) > 8 && onGround()) { run = 0; laugh(); return; }
            if (getNavigation().isDone() || run % 20 == 0) {
                Vec3 to = DefaultRandomPos.getPosAway(DustJackal.this, 16, 7, from.position());
                if (to == null) to = DefaultRandomPos.getPos(DustJackal.this, 12, 7);
                if (to != null) getNavigation().moveTo(to.x, to.y, to.z, 1.35);
            }
        }
    }
}
