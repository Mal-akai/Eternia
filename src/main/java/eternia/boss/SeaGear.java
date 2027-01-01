package eternia.boss;

import eternia.artisans.PlayerPoints;
import eternia.power.Element;
import eternia.power.Hit;
import eternia.progress.Might;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** What the things left by the bosses of water and ice do. The same against players and monsters. */
@EventBusSubscriber(modid = "eternia")
public final class SeaGear {
    private SeaGear() {}

    // ---- things that take a while ------------------------------------------------------------------------------
    private static final class Task { final ServerPlayer by; final IntPredicate each; int k; Task(ServerPlayer by, IntPredicate each) { this.by = by; this.each = each; } }
    private static final List<Task> TASKS = new ArrayList<>();
    /** Runs every tick, counting from 1, for as long as it says true and its player is alive and in the same world. */
    private static void go(ServerPlayer p, IntPredicate each) { ServerLevel w = p.level(); TASKS.add(new Task(p, k -> p.isAlive() && !p.hasDisconnected() && p.level() == w && each.test(k))); }
    @SubscribeEvent static void tick(ServerTickEvent.Post e) { pass(); }
    static void pass() { for (Task t : List.copyOf(TASKS)) if (!t.each.test(++t.k)) TASKS.remove(t); }
    @SubscribeEvent static void stopped(ServerStoppedEvent e) { TASKS.clear(); UNDER.clear(); PLATES.clear(); HOOKS.clear(); }

    // ---- who and how hard --------------------------------------------------------------------------------------
    /** Somebody this player may hurt with it, and means to: monsters, whoever they fight, and players only where players can be hurt. */
    private static boolean foe(ServerPlayer p, LivingEntity e) {
        if (e == p || !Boss.fair(e) || e instanceof JellyPad || e == p.getVehicle() || p.isAlliedTo(e) || e instanceof TamableAnimal t && t.isOwnedBy(p)) return false;
        if (e instanceof Player o) return p.canHarmPlayer(o) && (o == p.getLastHurtByMob() || o == p.getLastHurtMob());
        return e instanceof Enemy || e == p.getLastHurtMob() || e == p.getLastHurtByMob();
    }
    private static List<LivingEntity> foes(ServerPlayer p, Vec3 at, double r) { return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r), e -> foe(p, e) && e.getBoundingBox().distanceToSqr(at) < r * r); }
    private static boolean hurt(ServerPlayer p, LivingEntity e, double amount, Element element) {
        var s = p.level().damageSources().indirectMagic(p, p); Hit.of(s).element(element); return e.hurtServer(p.level(), s, Might.later(p, e, (float) amount));
    }
    private static Vec3 middle(Entity e) { return e.position().add(0, e.getBbHeight() * .5, 0); }
    private static boolean open(ServerPlayer p, Vec3 a, Vec3 b) { return p.level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == net.minecraft.world.phys.HitResult.Type.MISS; }
    private static void sound(ServerPlayer p, Vec3 at, SoundEvent s, float volume, float pitch) { p.level().playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, volume, pitch); }
    private static void arc(ServerLevel w, Vec3 a, Vec3 b) { SpellFx.spawn(w, a, SpellFx.ARC, 0x3cc8ff, .45f, 8, b.subtract(a).normalize(), (float) a.distanceTo(b)); w.sendParticles(ParticleTypes.ELECTRIC_SPARK, b.x, b.y, b.z, 14, .3, .4, .3, .2); }
    private static ParticleOptions bits(net.minecraft.world.level.block.Block b) { return new BlockParticleOption(ParticleTypes.BLOCK, b.defaultBlockState()); }
    private static void say(ServerPlayer p, String text) { p.sendOverlayMessage(eternia.text.Emphasis.CHAT.of(text)); }
    /** Where the player looks, on something solid, at most so far away. */
    private static Vec3 spot(ServerPlayer p, double far, boolean water) {
        Vec3 eye = p.getEyePosition(); var hit = p.level().clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(far)), ClipContext.Block.COLLIDER, water ? ClipContext.Fluid.ANY : ClipContext.Fluid.NONE, p)); Vec3 at = hit.getLocation();
        return new Vec3(at.x, hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? Place.floor(p.level(), at, 2, 16) : at.y, at.z);
    }

    /** The same, but under the feet of the foe you look at, if there is one. */
    private static Vec3 aim(ServerPlayer p, double far) {
        Vec3 eye = p.getEyePosition(), to = eye.add(p.getLookAngle().scale(far));
        return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().expandTowards(to.subtract(eye)).inflate(1), e -> foe(p, e) && e.getBoundingBox().inflate(.3).clip(eye, to).isPresent() && open(p, eye, middle(e))).stream()
            .min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).map(Entity::position).orElseGet(() -> spot(p, far, true));
    }

    // ---- Gulpepper ---------------------------------------------------------------------------------------------
    static final int GULP = 30; static final double MAW = 9, SPIT = 9, EACH = 4; static final int SWALLOW = 4;
    /** Breathes in for a second and a half, swallows whatever is shot at you, then blows it all back out. */
    static boolean spitTake(ServerPlayer p, ServerLevel w, ItemStack s) {
        int[] ate = {0}; sound(p, p.position(), SoundEvents.RAVAGER_ROAR, .7f, 1.8f);
        go(p, k -> {
            Vec3 eye = p.getEyePosition().add(0, -.2, 0), look = p.getLookAngle(), mouth = eye.add(look.scale(.7));
            if (k < GULP) {
                for (int i = 0; i < 3; i++) { Vec3 q = mouth.add(look.scale(1 + w.getRandom().nextDouble() * 7)).add((w.getRandom().nextDouble() - .5) * 3, (w.getRandom().nextDouble() - .5) * 2, (w.getRandom().nextDouble() - .5) * 3), to = mouth.subtract(q).normalize(); w.sendParticles(ParticleTypes.POOF, q.x, q.y, q.z, 0, to.x, to.y, to.z, .45); }
                if (k % 8 == 1) sound(p, eye, SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, 1, 1.1f);
                for (Entity e : w.getEntities(p, p.getBoundingBox().inflate(MAW))) {
                    Vec3 to = mouth.subtract(middle(e)); double d = to.length(); if (d > MAW || d > 1.5 && to.scale(-1 / d).dot(look) < .6) continue;
                    if (e instanceof Projectile shot && !(e instanceof FishingHook) && shot.getOwner() != p && !(shot.getOwner() instanceof Player o && !p.canHarmPlayer(o))) { if (d < 4) { e.discard(); ate[0]++; sound(p, eye, SoundEvents.GENERIC_EAT.value(), 1, 1.2f); } }
                    else if (e instanceof LivingEntity l && foe(p, l) && !(l instanceof Boss) && d > 1.6) Boss.shove(l, to.scale(.09 * (1 - l.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE)) / d));
                    else if (e instanceof ItemEntity) { e.push(to.x / d * .15, to.y / d * .15 + .03, to.z / d * .15); e.needsSync = true; }
                }
                return true;
            }
            double amount = SPIT + EACH * Math.min(SWALLOW, ate[0]);
            sound(p, eye, SoundEvents.PLAYER_BURP, 1.6f, .6f); sound(p, eye, SoundEvents.GENERIC_SPLASH, 1, .8f);
            for (int i = 1; i < 8; i++) { Vec3 q = mouth.add(look.scale(i)); w.sendParticles(ParticleTypes.SPLASH, q.x, q.y, q.z, 14, .12 * i, .1 * i, .12 * i, .2); w.sendParticles(ParticleTypes.BUBBLE_POP, q.x, q.y, q.z, 6, .12 * i, .1 * i, .12 * i, .05); }
            for (LivingEntity e : foes(p, eye, 8)) { Vec3 to = middle(e).subtract(eye); if (to.length() > 1.6 && to.normalize().dot(look) < .65 || !open(p, eye, middle(e))) continue; if (hurt(p, e, amount, Element.WATER)) Boss.shove(e, look.multiply(1.1, .3, 1.1).add(0, .25, 0)); }
            return false;
        });
        return true;
    }
    /** It bites much sooner than on any other rod. */
    static final class WhiskerRod extends FishingRodItem {
        static final int SOONER = 200, LUCK = 1;
        WhiskerRod(Properties p) { super(p); }
        @Override public InteractionResult use(Level level, Player p, InteractionHand hand) {
            if (p.fishing != null) return super.use(level, p, hand);
            ItemStack s = p.getItemInHand(hand); level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.NEUTRAL, .5f, .4f);
            if (level instanceof ServerLevel w) Projectile.spawnProjectile(new FishingHook(p, level, LUCK + EnchantmentHelper.getFishingLuckBonus(w, s, p), SOONER + (int) (EnchantmentHelper.getFishingTimeReduction(w, s, p) * 20)), w, s);
            p.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this)); return InteractionResult.SUCCESS;
        }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<net.minecraft.network.chat.Component> out, net.minecraft.world.item.TooltipFlag flag) {
            BossItem.tell(out, "It knows where the fish are. It used to eat them.", List.of("Fish bite 10 seconds sooner", "A little more luck while fishing"));
        }
    }

    // ---- Voltaire ----------------------------------------------------------------------------------------------
    static final double WIRE = 11, FIRST = 14, NEXT = 7; static final int JUMPS = 4;
    /** Lightning to the foe you look at, which then jumps on. Each jump is a fifth weaker. */
    static boolean liveWire(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity at = foes(p, eye, FIRST).stream().filter(e -> { Vec3 to = middle(e).subtract(eye); return to.normalize().dot(look) > .9 && open(p, eye, middle(e)); }).max(Comparator.comparingDouble(e -> middle(e).subtract(eye).normalize().dot(look) - e.distanceTo(p) / 200)).orElse(null);
        if (at == null) { say(p, "Look at a foe within **14 blocks**."); return false; }
        Set<LivingEntity> been = new HashSet<>(); Vec3 from = eye.add(look.scale(.6)).add(0, -.3, 0); double amount = WIRE;
        for (int i = 0; i < JUMPS && at != null; i++) {
            been.add(at); Vec3 to = middle(at); arc(w, from, to); hurt(p, at, amount, Element.LIGHTNING); amount *= .8; from = to; Vec3 here = to;
            at = foes(p, here, NEXT).stream().filter(e -> !been.contains(e) && open(p, here, middle(e))).min(Comparator.comparingDouble(e -> middle(e).distanceToSqr(here))).orElse(null);
        }
        sound(p, eye, SoundEvents.LIGHTNING_BOLT_IMPACT, 1, 1.7f); return true;
    }
    static boolean jellyPad(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 at = spot(p, 5, true); if (!w.noCollision(new AABB(at.x - .9, at.y + .1, at.z - .9, at.x + .9, at.y + .6, at.z + .9))) { say(p, "There is **no room** for it there."); return false; }
        return JellyPad.put(w, at.add(0, .02, 0), 600) != null;
    }
    static final double BOTTLE = 13, SPLASH = 2.6;
    static boolean bottledBolt(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 at = aim(p, 24); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.CIRCLE, 0x3cc8ff, (float) SPLASH, 10, null, 0); sound(p, p.position(), SoundEvents.BOTTLE_EMPTY, 1, .8f);
        go(p, k -> {
            if (k < 10) return true;
            SpellFx.spawn(w, at.add(0, 14, 0), SpellFx.ARC, 0x3cc8ff, .7f, 8, new Vec3(0, -1, 0), 14); sound(p, at, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.4f, 1.2f); w.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + .4, at.z, 40, 1, .5, 1, .3);
            for (LivingEntity e : foes(p, at, SPLASH)) hurt(p, e, BOTTLE, Element.LIGHTNING); return false;
        });
        return true;
    }

    // ---- Southpaw ----------------------------------------------------------------------------------------------
    private record Hook(UUID foe, int count, int at) { }
    private static final Map<UUID, Hook> HOOKS = new HashMap<>();
    static final double HOOK = 16, BANG = .6;
    /** Every third patient strike on the same foe bangs a second time, as a mantis shrimp's punch does. */
    static void leftHook(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        Hook h = HOOKS.get(p.getUUID()); int n = !full ? 0 : h == null || !h.foe.equals(foe.getUUID()) || p.tickCount - h.at > 100 ? 1 : h.count + 1;
        if (n >= 3) {
            n = 0; Vec3 at = middle(foe); w.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2, .2, .2, .2, 0); w.sendParticles(ParticleTypes.BUBBLE_POP, at.x, at.y, at.z, 20, .4, .4, .4, .2); sound(p, at, SoundEvents.GENERIC_EXPLODE.value(), .7f, 1.7f);
            go(p, k -> { if (k < 2) return true; if (foe.isAlive()) { foe.damageCooldownTime = 0; hurt(p, foe, HOOK * BANG, Element.WATER); Boss.shove(foe, p.getLookAngle().multiply(.8, 0, .8).add(0, .3, 0)); } return false; });
        } else if (n == 2) sound(p, p.position(), SoundEvents.NOTE_BLOCK_BELL.value(), .8f, 1.6f);
        HOOKS.put(p.getUUID(), new Hook(foe.getUUID(), n, p.tickCount));
    }
    /** Quick hands: every strike you waited for gives some Stamina back. */
    static void knuckles(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full) PlayerPoints.restoreStamina(p, Math.max(1, Math.round(PlayerPoints.staminaMax(p) * .02f))); }
    static boolean smellingSalts(ServerPlayer p, ServerLevel w, ItemStack s) {
        for (var bad : List.of(MobEffects.SLOWNESS, MobEffects.WEAKNESS, MobEffects.MINING_FATIGUE, MobEffects.NAUSEA, MobEffects.BLINDNESS, MobEffects.DARKNESS)) p.removeEffect(bad);
        PlayerPoints.restoreStamina(p, Math.round(PlayerPoints.staminaMax(p) * .35f)); sound(p, p.position(), SoundEvents.PLAYER_BREATH, 1.4f, 1.3f); w.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getEyeY() - .2, p.getZ(), 8, .2, .1, .2, .02); return true;
    }

    // ---- Brrtha ------------------------------------------------------------------------------------------------
    private record Plates(int left, int until) { }
    private static final Map<UUID, Plates> PLATES = new HashMap<>();
    static final int COLD = 1200; static final float STOPS = .6f;
    /** Three plates of ice. Each stops most of one blow and chills whoever struck it. */
    static boolean coldShoulder(ServerPlayer p, ServerLevel w, ItemStack s) {
        PLATES.put(p.getUUID(), new Plates(3, p.tickCount + COLD)); sound(p, p.position(), SoundEvents.GLASS_PLACE, 1.4f, .6f); sound(p, p.position(), SoundEvents.POWDER_SNOW_PLACE, 1.4f, .7f);
        ParticleOptions ice = bits(Blocks.BLUE_ICE);
        go(p, k -> {
            Plates v = PLATES.get(p.getUUID()); if (v == null || v.left <= 0 || p.tickCount > v.until || p.tickCount < v.until - COLD) { PLATES.remove(p.getUUID()); return false; }
            if (k % 2 == 0) for (int i = 0; i < v.left; i++) { double a = k * .12 + i * Math.PI * 2 / 3; w.sendParticles(k % 4 == 0 ? ParticleTypes.SNOWFLAKE : ice, p.getX() + Math.cos(a) * .95, p.getY() + 1.1, p.getZ() + Math.sin(a) * .95, 2, .05, .2, .05, 0); }
            return true;
        });
        return true;
    }
    static final double GLOBE = 6; static final int SNOWS = 200;
    /** Shakes a small blizzard out over the place you look at. */
    static boolean snowGlobe(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 at = aim(p, 20); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.CIRCLE, 0xbfe8ff, (float) GLOBE, SNOWS, null, 0); sound(p, at, SoundEvents.PLAYER_HURT_FREEZE, 1.5f, .6f);
        go(p, k -> {
            var r = w.getRandom();
            for (int i = 0; i < 6; i++) { double a = r.nextDouble() * Math.PI * 2, d = Math.sqrt(r.nextDouble()) * GLOBE; w.sendParticles(ParticleTypes.SNOWFLAKE, at.x + Math.cos(a) * d, at.y + .5 + r.nextDouble() * 4, at.z + Math.sin(a) * d, 0, -Math.sin(a), -.4, Math.cos(a), .35); }
            if (k % 20 == 0) for (LivingEntity e : foes(p, at, GLOBE)) { e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1)); e.setTicksFrozen(Math.min(e.getTicksRequiredToFreeze() - 2, e.getTicksFrozen() + 40)); hurt(p, e, 2, Element.ICE); }
            return k < SNOWS;
        });
        return true;
    }

    // ---- Finn --------------------------------------------------------------------------------------------------
    private static final Set<UUID> UNDER = new HashSet<>();
    static final int SWIM = 24; static final double BREACH = 15;
    /** Under the ground for a moment, where nothing reaches you, and out again under somebody's feet. */
    static boolean thinIce(ServerPlayer p, ServerLevel w, ItemStack s) {
        if (!p.onGround() && !p.isInWater()) { say(p, "You need **ground** under your feet."); return false; }
        UNDER.add(p.getUUID()); p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, SWIM, 0, false, false)); p.addEffect(new MobEffectInstance(MobEffects.SPEED, SWIM, 5, false, false));
        sound(p, p.position(), SoundEvents.POWDER_SNOW_BREAK, 1.5f, .6f); w.sendParticles(bits(Blocks.PACKED_ICE), p.getX(), p.getY() + .2, p.getZ(), 50, .4, .3, .4, .1);
        TASKS.add(new Task(p, n -> {
            boolean here = p.isAlive() && !p.hasDisconnected() && p.level() == w;
            if (here && n < SWIM) { var under = w.getBlockState(BlockPos.containing(p.getX(), p.getY() - .4, p.getZ())); w.sendParticles(under.isAir() ? ParticleTypes.SNOWFLAKE : new BlockParticleOption(ParticleTypes.BLOCK, under), p.getX(), p.getY() + .2, p.getZ(), 8, .3, .1, .3, .05); w.sendParticles(bits(Blocks.BLUE_ICE), p.getX(), p.getY() + .5, p.getZ(), 3, .1, .3, .1, 0); return true; }
            UNDER.remove(p.getUUID()); if (!here) return false;
            Vec3 at = p.position(); sound(p, at, SoundEvents.GLASS_BREAK, 1.5f, .6f); sound(p, at, SoundEvents.GENERIC_EXPLODE.value(), .6f, 1.5f); w.sendParticles(bits(Blocks.PACKED_ICE), at.x, at.y + .4, at.z, 90, 1.2, .5, 1.2, .2); SpellFx.spawn(w, at.add(0, .2, 0), SpellFx.RING, 0xbfe8ff, 3.2f, 10, null, 0);
            for (LivingEntity e : foes(p, at, 3.2)) if (hurt(p, e, BREACH, Element.ICE)) { Vec3 away = e.position().subtract(at).multiply(1, 0, 1); Boss.shove(e, (away.lengthSqr() < .01 ? Vec3.ZERO : away.normalize().scale(.35)).add(0, .6, 0)); }
            Boss.shove(p, new Vec3(0, .45, 0)); return false;
        }));
        return true;
    }
    static boolean under(Entity e) { return UNDER.contains(e.getUUID()); }
    static final float DEEPER = .3f;
    static void iceBreaker(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full) { foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 0)); w.sendParticles(bits(Blocks.PACKED_ICE), foe.getX(), foe.getY(.6), foe.getZ(), 12, .3, .3, .3, .1); } }

    /** Whether Brrtha's Scarf keeps this player warm. */
    public static boolean scarfed(Player p) { return p.getInventory().contains(x -> x.is(SeaBosses.SCARF.get())); }

    // ---- what they do to blows, and what is worn or carried ----------------------------------------------------
    @SubscribeEvent static void blow(LivingIncomingDamageEvent e) {
        if (e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        LivingEntity hurt = e.getEntity(); Entity by = e.getSource().getEntity();
        if (UNDER.contains(hurt.getUUID())) { e.setCanceled(true); return; }
        if (e.getSource().is(DamageTypeTags.IS_FREEZING) && hurt instanceof ServerPlayer p && scarfed(p)) { e.setCanceled(true); return; }
        if (by instanceof ServerPlayer p && e.getSource().getDirectEntity() == p && p.getMainHandItem().is(SeaBosses.ICE_BREAKER.get()) && hurt.hasEffect(MobEffects.SLOWNESS)) e.setAmount(e.getAmount() * (1 + DEEPER));
        Plates v = PLATES.get(hurt.getUUID());
        if (v != null && v.left > 0 && by instanceof LivingEntity who && who != hurt && hurt instanceof ServerPlayer p && e.getAmount() > 1 && p.tickCount <= v.until && hurt.damageCooldownTime <= 10) {
            PLATES.put(p.getUUID(), new Plates(v.left - 1, v.until)); e.setAmount(e.getAmount() * (1 - STOPS)); who.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2));
            sound(p, p.position(), SoundEvents.GLASS_BREAK, 1.3f, .7f); p.level().sendParticles(bits(Blocks.BLUE_ICE), p.getX(), p.getY(.6), p.getZ(), 30, .5, .4, .5, .15);
        }
    }
    @SubscribeEvent static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.isSpectator()) return;
        if (p.getTicksFrozen() > 0 && scarfed(p)) p.setTicksFrozen(0);
        if (!p.getItemBySlot(EquipmentSlot.FEET).is(SeaBosses.SKATES.get())) return;
        ServerLevel w = p.level(); BlockPos on = BlockPos.containing(p.getX(), p.getY() - .2, p.getZ());
        if (!p.isShiftKeyDown() && !p.isInWater() && p.getDeltaMovement().y <= .1) for (BlockPos q : BlockPos.betweenClosed(on.offset(-2, 0, -2), on.offset(2, 0, 2))) {
            if (q.getY() == on.getY() && w.getFluidState(q).is(FluidTags.WATER) && w.getFluidState(q).isSource() && w.getBlockState(q).is(Blocks.WATER) && w.getBlockState(q.above()).isAir() && w.isUnobstructed(Blocks.FROSTED_ICE.defaultBlockState(), q, net.minecraft.world.phys.shapes.CollisionContext.empty())) {
                w.setBlockAndUpdate(q, Blocks.FROSTED_ICE.defaultBlockState()); w.scheduleTick(q.immutable(), Blocks.FROSTED_ICE, 60 + w.getRandom().nextInt(60));
            }
        }
        if (p.onGround() && w.getBlockState(on).is(BlockTags.ICE)) { p.addEffect(new MobEffectInstance(MobEffects.SPEED, 15, 2, false, false)); if (p.isSprinting() && p.tickCount % 3 == 0) w.sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + .1, p.getZ(), 2, .15, .02, .15, .01); }
    }
}
