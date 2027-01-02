package eternia.boss;

import eternia.power.Element;
import eternia.power.Hit;
import eternia.progress.Might;
import eternia.vfx.SpellFx;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import eternia.power.Vfx;

/** What the things left by the bosses of the deep do. Their names, texts and waits are in {@link DeepBosses}. PROVISIONAL BALANCE. */
final class DeepGear {
    private DeepGear() {}
    private static final class Job { final int end; final Runnable what; final java.util.function.BooleanSupplier on; Job(int end, java.util.function.BooleanSupplier on, Runnable what) { this.end = end; this.on = on; this.what = what; } }
    private static final List<Job> JOBS = new ArrayList<>(); private static int clock;
    /** Runs {@code on} each tick until the time is up or it says no, then {@code what} if it never did. */
    static void during(int ticks, java.util.function.BooleanSupplier on, Runnable what) { JOBS.add(new Job(clock + ticks, on, what)); }

    static int clock() { return clock; }
    static void turn() { clock++; for (Job j : List.copyOf(JOBS)) { boolean go = j.on.getAsBoolean(); if (!go || clock >= j.end) { JOBS.remove(j); if (go) j.what.run(); } } }

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((ServerTickEvent.Post e) -> turn());
        bus.addListener(EventPriority.LOW, DeepGear::vein);
        bus.addListener(DeepGear::hurt);
        bus.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p) { remember(p); repay(p); } });
        bus.addListener((LivingDeathEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) { p.getPersistentData().remove(DEBT); PAST.remove(p); } });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> PAST.remove(e.getEntity()));
    }
    static void tell(ServerPlayer p, String what) { p.sendOverlayMessage(Component.literal(what)); }
    /** Whether this player may hurt that one: no friends, pets or bystanders in safe places. */
    private static boolean fair(ServerPlayer p, LivingEntity e) {
        return BossItem.foe(p, e) && !(e instanceof Prop);
    }
    private static boolean enemy(ServerPlayer p, LivingEntity e) { return fair(p, e) && (e instanceof net.minecraft.world.entity.monster.Enemy || e instanceof Player || e == p.getLastHurtByMob() || e == p.getLastHurtMob() || e instanceof Mob m && m.getTarget() == p); }
    static boolean extra(ServerPlayer p, ServerLevel w, LivingEntity e, double amount, Element element) {
        if (!e.isAlive()) return false; var s = w.damageSources().indirectMagic(p, p); if (element != null) Hit.of(s).element(element);
        int was = e.damageCooldownTime; e.damageCooldownTime = 0; boolean hit = e.hurtServer(w, s, Might.later(p, e, (float) amount)); if (!hit) e.damageCooldownTime = was; return hit;
    }
    static void sound(ServerLevel w, LivingEntity at, net.minecraft.sounds.SoundEvent s, float volume, float pitch) { w.playSound(null, at.blockPosition(), s, SoundSource.PLAYERS, volume, pitch); }

    // ---- Motherlode -------------------------------------------------------------------------------------------
    static final int SMELLS = 20, FINDS = 10;
    /** The Nose That Knows: a light over the nearest ores, whatever lies between. */
    static boolean sniff(ServerPlayer p, ServerLevel w, ItemStack stack) {
        var found = new ArrayList<BlockPos>(); BlockPos at = p.blockPosition();
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-SMELLS, -SMELLS, -SMELLS), at.offset(SMELLS, SMELLS, SMELLS))) if (eternia.world.Loaded.at(w, q) && w.getBlockState(q).is(Tags.Blocks.ORES)) found.add(q.immutable());
        sound(w, p, SoundEvents.FOX_SNIFF, 1.5f, .7f);
        if (found.isEmpty()) { tell(p, "Nothing but stone within " + SMELLS + " blocks."); return true; }
        found.sort(java.util.Comparator.comparingDouble(q -> q.distSqr(at)));
        var near = new ArrayList<BlockPos>(); for (BlockPos q : found) { if (near.stream().allMatch(o -> o.distSqr(q) > 9)) near.add(q); if (near.size() >= FINDS) break; }
        for (BlockPos q : near) { Glimpse g = DeepBosses.GLIMPSE.get().create(w, net.minecraft.world.entity.EntitySpawnReason.EVENT); if (g != null) { g.show(q, w.getBlockState(q)); w.addFreshEntity(g); } }
        BlockPos first = near.getFirst(); int up = first.getY() - at.getY(); tell(p, w.getBlockState(first).getBlock().getName().getString() + ", " + Math.round(Math.sqrt(first.distSqr(at))) + " blocks " + (up > 4 ? "up" : up < -4 ? "down" : "away") + ". " + near.size() + " spots found.");
        return true;
    }
    /** An ore that shines through the rock for a while. */
    public static final class Glimpse extends net.minecraft.world.entity.Display.BlockDisplay {
        Glimpse(net.minecraft.world.entity.EntityType<?> type, Level level) { super(type, level); }
        void show(BlockPos at, BlockState b) { setPos(at.getX(), at.getY(), at.getZ()); setBlockState(b); setGlowingTag(true); }
        @Override public void tick() { super.tick(); if (!level().isClientSide() && tickCount > 200) discard(); }
        @Override public boolean shouldBeSaved() { return false; }
    }
    /** Way Up: hold still for three seconds and dig straight to the surface. */
    static boolean surface(ServerPlayer p, ServerLevel w, ItemStack stack) {
        int top = w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX(), p.getBlockZ());
        if (w.dimensionType().hasCeiling() || top - p.getBlockY() < 6) { tell(p, w.dimensionType().hasCeiling() ? "There is no surface to dig to here." : "You are up already."); return false; }
        if (!w.getFluidState(new BlockPos(p.getBlockX(), top - 1, p.getBlockZ())).isEmpty()) { tell(p, "There is water above. Try a few steps away."); return false; }
        Vec3 from = p.position(); float health = p.getHealth(); tell(p, "Digging. Hold still!");
        during(60, () -> {
            boolean ok = p.isAlive() && p.level() == w && p.position().distanceToSqr(from) < 1 && p.getHealth() >= health - .01f; if (!ok) { if (p.isAlive()) tell(p, "You let go."); return false; }
            if (clock % 4 == 0) { sound(w, p, SoundEvents.ROOTED_DIRT_BREAK, 1, .7f); w.sendParticles(ParticleTypes.POOF, p.getX(), p.getY() + .2, p.getZ(), 6, .4, .1, .4, .02); } return true;
        }, () -> { int y = w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX(), p.getBlockZ()); p.stopRiding(); p.teleportTo(from.x, y, from.z); p.resetFallDistance(); sound(w, p, SoundEvents.GENERIC_EXPLODE.value(), .6f, 1.5f); w.sendParticles(ParticleTypes.POOF, from.x, y + .3, from.z, 40, .6, .3, .6, .08); });
        return true;
    }
    private static boolean digging; static final int VEIN = 8;
    /** Seam Ripper: the ore you break takes up to eight more of its vein with it. */
    private static void vein(BreakBlockEvent e) {
        if (digging || e.isCanceled() || !(e.getPlayer() instanceof ServerPlayer p) || p.isCreative() || p.isShiftKeyDown() || !Spoils.like(p.getMainHandItem(), DeepBosses.SEAM_RIPPER) || !e.getState().is(Tags.Blocks.ORES)) return;
        ServerLevel w = p.level(); var block = e.getState().getBlock(); Set<BlockPos> seen = new HashSet<>(Set.of(e.getPos())); var open = new ArrayDeque<>(List.of(e.getPos())); var vein = new ArrayList<BlockPos>();
        while (!open.isEmpty() && vein.size() < VEIN) { BlockPos at = open.poll(); for (BlockPos q : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) { BlockPos k = q.immutable(); if (vein.size() < VEIN && seen.add(k) && w.getBlockState(k).is(block)) { vein.add(k); open.add(k); } } }
        digging = true; try { for (BlockPos q : vein) if (Spoils.like(p.getMainHandItem(), DeepBosses.SEAM_RIPPER)) p.gameMode.destroyBlock(q); } finally { digging = false; }
    }

    // ---- Peekaboo ---------------------------------------------------------------------------------------------
    /** Peekaboo Hands: you see nothing, so nothing sees you. */
    static boolean hide(ServerPlayer p, ServerLevel w, ItemStack stack) {
        int ticks = 80; p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, ticks, 0, false, false)); p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ticks, 0, false, false)); sound(w, p, SoundEvents.WITCH_CELEBRATE, .8f, .8f);
        during(ticks, () -> {
            if (!p.isAlive() || p.level() != w || p.isSwinging()) { p.removeEffect(MobEffects.INVISIBILITY); p.removeEffect(MobEffects.BLINDNESS); return false; }
            if (clock % 4 == 0) for (Mob m : w.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32), m -> m.getTarget() == p && !(m instanceof Boss) && !(m instanceof Rentfree))) { m.setTarget(null); m.setLastHurtByMob(null); m.getNavigation().stop(); } return true;
        }, () -> { });
        return true;
    }
    /** Boo Horn: everything near jumps out of its skin. */
    static boolean boo(ServerPlayer p, ServerLevel w, ItemStack stack) {
        sound(w, p, SoundEvents.ENDER_DRAGON_GROWL, 1, 1.6f); SpellFx.spawn(w, p.position().add(0, .2, 0), SpellFx.RING, 0x9ffff0, 8, 12, null, 0, Vfx.Theme.SOUND);
        for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8), e -> enemy(p, e) && !(e instanceof Boss) && !(e instanceof Rentfree))) {
            Vec3 away = e.position().subtract(p.position()).multiply(1, 0, 1); Boss.shove(e, (away.lengthSqr() < .01 ? p.getLookAngle() : away.normalize()).scale(e instanceof Player ? .7 : 1.1).add(0, .35, 0));
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 2, false, true), p); if (e instanceof Mob m) { m.setTarget(null); m.getNavigation().stop(); }
        }
        return true;
    }
    /** Turn Around: more for a foe that looks the other way. */
    static void backstab(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full || Vec3.directionFromRotation(0, foe.getYHeadRot()).dot(p.position().subtract(foe.position()).multiply(1, 0, 1).normalize()) > -.2) return;
        if (extra(p, w, foe, DeepestGear.part(p, .5), null)) { w.sendParticles(ParticleTypes.SCULK_SOUL, foe.getX(), foe.getY() + 1, foe.getZ(), 6, .3, .4, .3, .03); sound(w, foe, SoundEvents.DEEPSLATE_TILES_BREAK, 1, 1.3f); }
    }

    // ---- Hothead ----------------------------------------------------------------------------------------------
    static final float BOTTLE = 30;
    static float temper(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getFloatOr("temper", 0); }
    private static void temper(ItemStack s, float v) { CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.putFloat("temper", v)); }
    private static void hurt(LivingDamageEvent.Post e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getSource().getEntity() != null && e.getSource().getEntity() != p) { var inv = p.getInventory(); for (int i = 0; i < inv.getContainerSize(); i++) { ItemStack s = inv.getItem(i); if (s.is(DeepBosses.BOTTLED_TEMPER)) { temper(s, Math.min(BOTTLE, temper(s) + e.getHealthDamage())); break; } } }
        if (e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() != p) { float owed = p.getPersistentData().getFloatOr(DEBT, 0); if (owed > 0) owe(p, owed - e.getHealthDamage() * .25f); }
    }
    /** Bottled Temper: everything you took, all at once, for everyone around you. */
    static boolean uncork(ServerPlayer p, ServerLevel w, ItemStack stack) {
        float held = temper(stack); if (held < 5) { tell(p, "It is not angry enough yet. Get hit a little."); return false; }
        temper(stack, 0); SpellFx.spawn(w, p.position().add(0, .2, 0), SpellFx.RING, 0xff8a1c, 6, 12, null, 0, Vfx.Theme.FIRE); SpellFx.spawn(w, p.position(), SpellFx.PILLAR, 0xffb040, 1.4f, 10, null, 4, Vfx.Theme.FIRE); w.sendParticles(ParticleTypes.LAVA, p.getX(), p.getY() + 1, p.getZ(), 40, 2, .5, 2, 0); sound(w, p, SoundEvents.GENERIC_EXPLODE.value(), 1.4f, .9f);
        for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(6), e -> enemy(p, e) && e.distanceToSqr(p) < 42)) if (extra(p, w, e, held, Element.FIRE)) { e.igniteForSeconds(3); Vec3 away = e.position().subtract(p.position()).multiply(1, 0, 1); if (away.lengthSqr() > .01) Boss.shove(e, away.normalize().scale(.9).add(0, .3, 0)); }
        return true;
    }
    private static final Map<UUID, int[]> BOIL = new java.util.HashMap<>(); static final int BOILS = 5;
    /** Boiling Point: the fifth full hit in a row bursts. */
    static void boil(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full) return; int[] b = BOIL.computeIfAbsent(p.getUUID(), x -> new int[2]); b[0] = clock - b[1] > 80 ? 1 : b[0] + 1; b[1] = clock;
        w.sendParticles(ParticleTypes.FLAME, foe.getX(), foe.getY() + 1, foe.getZ(), b[0] * 2, .3, .4, .3, .02); if (b[0] < BOILS) return;
        b[0] = 0; SpellFx.spawn(w, foe.position().add(0, .2, 0), SpellFx.RING, 0xff8a1c, 3, 10, null, 0, Vfx.Theme.FIRE); w.sendParticles(ParticleTypes.LAVA, foe.getX(), foe.getY() + 1, foe.getZ(), 20, .6, .4, .6, 0); sound(w, foe, SoundEvents.GENERIC_EXPLODE.value(), .8f, 1.3f);
        for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, foe.getBoundingBox().inflate(2.5), e -> e == foe || enemy(p, e))) if (extra(p, w, e, DeepestGear.part(p, 1), Element.FIRE)) e.igniteForSeconds(3);
    }

    // ---- Loan Shark -------------------------------------------------------------------------------------------
    private static final String DEBT = "eternia_loan"; static final float LOAN = 12, OWED = 14;
    private static void owe(ServerPlayer p, float v) { if (v <= 0) { p.getPersistentData().remove(DEBT); tell(p, "Paid in full."); } else p.getPersistentData().putFloat(DEBT, v); }
    static float debt(ServerPlayer p) { return p.getPersistentData().getFloatOr(DEBT, 0); }
    /** Shady Contract: health now, paid back a little at a time, or with blows. */
    static boolean sign(ServerPlayer p, ServerLevel w, ItemStack stack) {
        if (debt(p) > 0) { tell(p, "You still owe " + Math.round(debt(p) / 2) + " hearts."); return false; }
        if (p.getHealth() >= p.getMaxHealth()) { tell(p, "You are in perfect health. Nothing to lend."); return false; }
        p.heal(LOAN); p.getPersistentData().putFloat(DEBT, OWED); tell(p, "Signed. Hit things to pay it back!"); sound(w, p, SoundEvents.VILLAGER_WORK_CARTOGRAPHER, 1, .7f); w.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 1.4, p.getZ(), 8, .5, .4, .5, 0); return true;
    }
    private static void repay(ServerPlayer p) {
        if (p.tickCount % 40 != 0) return; float owed = debt(p); if (owed <= 0) return;
        float pay = Math.min(1, Math.min(owed, p.getHealth() - 1)); if (pay <= 0) return; p.setHealth(p.getHealth() - pay); owe(p, owed - pay);      // it never takes the last half heart
    }
    /** Interest Rate: half a heart for each full hit. */
    static void interest(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full && enemy(p, foe) && p.getHealth() < p.getMaxHealth()) { p.heal(1); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1.4, p.getZ(), 3, .3, .3, .3, 0); } }
    /** Debt Collector: a hook on a chain. Whoever it meets comes to you; bosses pull you to them. */
    static boolean collect(ServerPlayer p, ServerLevel w, ItemStack stack) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle(); double reach = w.clip(new ClipContext(eye, eye.add(look.scale(16)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation().distanceTo(eye); LivingEntity best = null; double near = reach;
        for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().expandTowards(look.scale(reach)).inflate(1), e -> fair(p, e))) { double d = eye.distanceTo(e.getBoundingBox().getCenter()); var hit = e.getBoundingBox().inflate(.4).clip(eye, eye.add(look.scale(reach))); if (hit.isPresent() && d < near + 2) { near = d; best = e; } }
        sound(w, p, SoundEvents.CHAIN_PLACE, 1.4f, .7f); Vec3 hand = eye.add(0, -.5, 0), end = best == null ? eye.add(look.scale(reach)) : best.getBoundingBox().getCenter(); for (double d = 1; d < end.distanceTo(hand); d += .5) { Vec3 q = hand.add(end.subtract(hand).normalize().scale(d)); w.sendParticles(ParticleTypes.WAX_ON, q.x, q.y, q.z, 1, 0, 0, 0, 0); }
        if (best == null) return true;
        Vec3 pull = p.position().subtract(best.position()); double d = pull.length(); boolean heavy = best.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE) > .8;
        if (heavy) Boss.shove(p, pull.normalize().scale(-Math.min(2, d * .2)).add(0, .3, 0)); else { extra(p, w, best, 2, null); Boss.shove(best, pull.normalize().scale(Math.min(best instanceof Player ? 1.2 : 1.9, d * .19)).add(0, .3, 0)); }
        sound(w, best, SoundEvents.CHAIN_BREAK, 1.4f, .8f); return true;
    }

    // ---- Deja Vu ----------------------------------------------------------------------------------------------
    private record Then(Vec3 at, ResourceKey<Level> where, float health, int when) { }
    private static final Map<Player, ArrayDeque<Then>> PAST = new WeakHashMap<>(); static final int BACK = 100;
    private static void remember(ServerPlayer p) {
        if (p.tickCount % 5 != 0) return; if (!p.getInventory().hasAnyMatching(s -> s.is(DeepBosses.YESTERDAYS_COLLAR))) { PAST.remove(p); return; }
        var past = PAST.computeIfAbsent(p, x -> new ArrayDeque<>()); past.add(new Then(p.position(), p.level().dimension(), p.getHealth(), p.tickCount)); while (past.size() > 1 && p.tickCount - past.peek().when > BACK) past.poll();
    }
    /** Yesterday's Collar: where you were five seconds ago, and as healthy as you were. */
    static boolean back(ServerPlayer p, ServerLevel w, ItemStack stack) {
        var past = PAST.get(p); Then t = past == null ? null : past.peek(); if (t == null || p.tickCount - t.when < 40 || t.where != w.dimension()) { tell(p, "It does not remember you yet."); return false; }
        w.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1, p.getZ(), 50, .4, .8, .4, .1); sound(w, p, SoundEvents.ENDERMAN_TELEPORT, 1, .6f);
        p.stopRiding(); p.teleportTo(t.at.x, t.at.y, t.at.z); p.setDeltaMovement(Vec3.ZERO); p.resetFallDistance(); if (t.health > p.getHealth()) p.setHealth(Math.min(p.getMaxHealth(), t.health)); past.clear();
        w.sendParticles(ParticleTypes.PORTAL, t.at.x, t.at.y + 1, t.at.z, 50, .4, .8, .4, .2); sound(w, p, DejaVu.cat().purreowSound().value(), 1, 1.2f); return true;
    }
    /** Double Take: the blow lands again a second later. */
    static void twice(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full) return; during(20, () -> p.isAlive() && foe.isAlive() && foe.level() == w, () -> { if (extra(p, w, foe, DeepestGear.part(p, .4), null)) { w.sendParticles(ParticleTypes.REVERSE_PORTAL, foe.getX(), foe.getY() + 1, foe.getZ(), 14, .3, .5, .3, .05); w.sendParticles(ParticleTypes.SWEEP_ATTACK, foe.getX(), foe.getY() + 1, foe.getZ(), 1, 0, 0, 0, 0); } });
    }
}
