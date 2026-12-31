package eternia.unique;

import com.mojang.datafixers.util.Pair;
import eternia.power.Element;
import eternia.power.Hit;
import eternia.power.Vfx.Theme;
import eternia.progress.Abilities;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToIntBiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Lights Out: darkness that is already there is spread, worn and walked through. Strength follows the real darkness
 * around the caster, so a dark patch they spread hides them but never makes them stronger. No block is ever changed:
 * covered lamps and hidden doors are only shown differently.
 */
final class Shade {
    private Shade() {}
    static final String ID = "power_lights_out";
    /** Light this strong ends hiding, and dazzles after Lights Out. */
    static final int LIT = 8, BRIGHT = 12;
    static final double RADIUS = 6;

    private record Patch(ServerPlayer by, ServerLevel level, BlockPos at, long until, List<BlockPos> lamps) {}
    private static final List<Patch> PATCHES = new ArrayList<>();
    /** Who can't be seen, until when, and why: a hidden ally, someone in a shadow, or someone behind a decoy. */
    private enum Why { ALLY, SHADOW, DECOY }
    private record Hidden(LivingEntity who, UUID by, long until, Why why, LivingEntity with) {}
    private static final Map<UUID, Hidden> HIDDEN = new HashMap<>();
    /** A creature that forgot someone. */
    private record Forgot(UUID whom, long until) {}
    private static final Map<UUID, Forgot> FORGOT = new HashMap<>();
    /** Blocks other people are shown something else in place of. */
    private record Secret(ServerPlayer by, ServerLevel level, List<BlockPos> blocks, BlockState shown, long until) {}
    private static final List<Secret> SECRETS = new ArrayList<>();
    private static final Map<UUID, Long> DAZZLED = new HashMap<>();
    /** Light at a block; the launch test puts its own here, since real light settles a few ticks late. */
    static ToIntBiFunction<ServerLevel, BlockPos> light = (l, q) -> l.getMaxLocalRawBrightness(q);

    static void skills(Map<String, Uniques.Skill> out) {
        out.put(ID + "_1", new Uniques.Skill(Theme.DARK, Shade::lightsOut));
        out.put(ID + "_2", new Uniques.Skill(Theme.DARK, Shade::whereWasI));
        out.put(ID + "_3", new Uniques.Skill(Theme.DARK, Shade::nobodySaw));
        out.put(ID + "_4", new Uniques.Skill(Theme.DARK, Shade::tagAlong, p -> leaveShadow(p)));
        out.put(ID + "_5", new Uniques.Skill(Theme.DARK, Shade::decoy));
    }

    private static boolean covered(ServerLevel l, BlockPos q) {
        for (var z : PATCHES) if (z.level == l && z.at.closerThan(q, RADIUS + 0.5)) return true;
        return false;
    }
    /** Dark enough to hide in: little light, or inside a patch of spread darkness. */
    static boolean dark(ServerLevel l, BlockPos q) { return covered(l, q) || light.applyAsInt(l, q) < LIT; }
    static boolean dark(LivingEntity e) { return dark((ServerLevel) e.level(), BlockPos.containing(e.getEyePosition())); }
    /** Solid blocks hold no light themselves, so the brightest side counts. */
    private static boolean darkBlock(ServerLevel l, BlockPos q) {
        if (covered(l, q)) return true;
        int most = light.applyAsInt(l, q);
        for (var d : Direction.values()) most = Math.max(most, light.applyAsInt(l, q.relative(d)));
        return most < LIT;
    }

    // ---- skills ----

    private static boolean lightsOut(ServerPlayer p, double power) {
        var l = p.level();
        Vec3 eye = p.getEyePosition();
        var hit = l.clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(16)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        var at = hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos().relative(hit.getDirection()) : p.blockPosition();
        boolean any = false;
        for (var q : BlockPos.betweenClosed(at.offset(-8, -4, -8), at.offset(8, 4, 8))) if (!l.getBlockState(q).canOcclude() && light.applyAsInt(l, q) < LIT) { any = true; break; }
        if (!any) return Uniques.refuse(p, "There is no darkness near there to spread");
        var lamps = new ArrayList<BlockPos>();
        int r = (int) RADIUS;
        for (var q : BlockPos.betweenClosed(at.offset(-r, -r, -r), at.offset(r, r, r)))
            if (at.closerThan(q, RADIUS) && l.getBlockState(q).getLightEmission(l, q) > 0 && l.getFluidState(q).isEmpty()) lamps.add(q.immutable());
        PATCHES.removeIf(z -> { if (z.by == p) uncover(z); return z.by == p; });
        PATCHES.add(new Patch(p, l, at.immutable(), Uniques.now(l) + Uniques.ticks(12, power), lamps));
        for (var q : lamps) show(l, q, out(l.getBlockState(q)), null);
        for (var e : l.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at).inflate(RADIUS), e -> Abilities.foes(p, 40).contains(e)))
            if (e instanceof Mob m && m.distanceToSqr(p) > 16) Uniques.forget(m); else if (e instanceof ServerPlayer) Uniques.effect(e, MobEffects.DARKNESS, 100, 0);
        return true;
    }
    /** What a lamp looks like with its light covered. */
    static BlockState out(BlockState s) {
        if (s.hasProperty(BlockStateProperties.LIT)) return s.setValue(BlockStateProperties.LIT, false);
        if (s.is(Blocks.TORCH) || s.is(Blocks.SOUL_TORCH)) return Blocks.REDSTONE_TORCH.defaultBlockState().setValue(BlockStateProperties.LIT, false);
        if (s.is(Blocks.WALL_TORCH) || s.is(Blocks.SOUL_WALL_TORCH)) return Blocks.REDSTONE_WALL_TORCH.defaultBlockState().setValue(BlockStateProperties.LIT, false)
            .setValue(BlockStateProperties.HORIZONTAL_FACING, s.getValue(BlockStateProperties.HORIZONTAL_FACING));
        return s.canOcclude() ? Blocks.DEEPSLATE_TILES.defaultBlockState() : Blocks.AIR.defaultBlockState();
    }
    private static void show(ServerLevel l, BlockPos q, BlockState as, ServerPlayer except) {
        for (var o : l.players()) if (o != except && o.blockPosition().closerThan(q, 96)) o.connection.send(new ClientboundBlockUpdatePacket(q, as));
    }
    private static void uncover(Patch z) { for (var q : z.lamps) if (eternia.world.Loaded.at(z.level, q)) show(z.level, q, z.level.getBlockState(q), null); }

    private static boolean whereWasI(ServerPlayer p, double power) {
        var t = Abilities.target(p, 20);
        if (t == null) return false;
        if (!dark(t)) return Uniques.refuse(p, t.getName().getString() + " is standing in the light");
        int time = Uniques.ticks(8, power);
        if (t instanceof Mob m) { FORGOT.put(m.getUUID(), new Forgot(p.getUUID(), Uniques.now(p.level()) + time)); Uniques.forget(m); }
        else Uniques.effect(t, MobEffects.BLINDNESS, time / 2, 0);
        return true;
    }

    private static boolean nobodySaw(ServerPlayer p, double power) {
        var l = p.level();
        var ally = Abilities.aimed(p, 12);
        if (ally != null && (ally instanceof ServerPlayer o && !o.isSpectator() || ally instanceof TamableAnimal a && a.isOwnedBy(p))) {
            if (!dark(ally)) return Uniques.refuse(p, "Too much light falls on " + ally.getName().getString());
            hide(ally, p, Uniques.ticks(60, power), Why.ALLY, null);
            return true;
        }
        Vec3 eye = p.getEyePosition();
        var hit = l.clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(6)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        var q = hit.getBlockPos(); var s = l.getBlockState(q);
        boolean way = s.is(BlockTags.DOORS) || s.is(BlockTags.TRAPDOORS) || s.is(BlockTags.FENCE_GATES);
        if (hit.getType() != HitResult.Type.BLOCK || !way && !(l.getBlockEntity(q) instanceof net.minecraft.world.Container)) return Uniques.refuse(p, "Look at an ally, a chest or a door");
        if (!darkBlock(l, q)) return Uniques.refuse(p, "Too much light falls on it");
        var blocks = new ArrayList<BlockPos>(List.of(q.immutable()));
        if (s.getBlock() instanceof DoorBlock) blocks.add(s.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? q.above() : q.below());
        SECRETS.removeIf(x -> { if (x.by == p) reveal(x); return x.by == p; });
        var secret = new Secret(p, l, blocks, way ? wall(l, q) : Blocks.AIR.defaultBlockState(), Uniques.now(l) + Uniques.ticks(300, power));
        SECRETS.add(secret);
        for (var b : blocks) show(l, b, secret.shown, p);
        Uniques.say(p, "Hidden from everyone but you until light reaches it");
        return true;
    }
    /** A hidden doorway looks like the wall it is in. */
    private static BlockState wall(ServerLevel l, BlockPos q) {
        var seen = new HashMap<Block, Integer>();
        for (var b : BlockPos.betweenClosed(q.offset(-1, 0, -1), q.offset(1, 1, 1))) { var s = l.getBlockState(b); if (s.canOcclude() && !s.hasBlockEntity()) seen.merge(s.getBlock(), 1, Integer::sum); }
        return seen.entrySet().stream().max(Map.Entry.comparingByValue()).map(x -> x.getKey().defaultBlockState()).orElse(Blocks.AIR.defaultBlockState());
    }
    private static void reveal(Secret x) { for (var q : x.blocks) if (eternia.world.Loaded.at(x.level, q)) show(x.level, q, x.level.getBlockState(q), null); }

    private static boolean tagAlong(ServerPlayer p, double power) {
        var t = Abilities.aimed(p, 8);
        if (t == null) return false;
        if (t instanceof ServerPlayer || Doubles.is(t)) return Uniques.refuse(p, "Only a creature's shadow has room for you");
        if (!dark(p) || !dark(t)) return Uniques.refuse(p, "There is too much light to slip into a shadow");
        if (!p.startRiding(t, true, true)) return Uniques.refuse(p, "Its shadow won't take you");
        hide(p, p, Uniques.ticks(30, power), Why.SHADOW, t);
        return true;
    }
    private static boolean leaveShadow(ServerPlayer p) {
        var h = HIDDEN.get(p.getUUID());
        if (h == null || h.why != Why.SHADOW) return false;
        show(p);
        return true;
    }

    private static boolean decoy(ServerPlayer p, double power) {
        if (!dark(p)) return Uniques.refuse(p, "You cast no loose shadow in this light");
        show(p);
        int time = Uniques.ticks(8, power);
        var d = Doubles.make(p, p.position(), 20, 20, () -> show(p));
        hide(p, p, time, Why.DECOY, d);
        for (var m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(16), m -> m.getTarget() == p || m instanceof net.minecraft.world.entity.monster.Enemy && m.hasLineOfSight(d))) Uniques.hunt(m, d);
        return true;
    }

    // ---- hiding ----

    static boolean hidden(LivingEntity e) { return HIDDEN.containsKey(e.getUUID()); }
    private static void hide(LivingEntity who, ServerPlayer by, int ticks, Why why, LivingEntity with) {
        show(who);
        HIDDEN.put(who.getUUID(), new Hidden(who, by.getUUID(), Uniques.now(who.level()) + ticks, why, with));
        cloak(who);
        for (var m : who.level().getEntitiesOfClass(Mob.class, who.getBoundingBox().inflate(32), m -> m.getTarget() == who)) Uniques.forget(m);
    }
    /** Invisible, armour included. */
    private static void cloak(LivingEntity who) {
        Uniques.effect(who, MobEffects.INVISIBILITY, 60, 0);
        var none = Arrays.stream(EquipmentSlot.values()).map(s -> Pair.of(s, ItemStack.EMPTY)).toList();
        ((ServerLevel) who.level()).getChunkSource().sendToTrackingPlayers(who, new ClientboundSetEquipmentPacket(who.getId(), none));
    }
    /** Back in plain sight. */
    static void show(LivingEntity who) {
        var h = HIDDEN.remove(who.getUUID());
        if (h == null) return;
        who.removeEffect(MobEffects.INVISIBILITY);
        var worn = Arrays.stream(EquipmentSlot.values()).map(s -> Pair.of(s, who.getItemBySlot(s).copy())).toList();
        if (who.level() instanceof ServerLevel l) l.getChunkSource().sendToTrackingPlayers(who, new ClientboundSetEquipmentPacket(who.getId(), worn));
        if (h.why == Why.SHADOW && who.getVehicle() == h.with) who.stopRiding();
        if (h.why == Why.DECOY && Doubles.is(h.with)) Doubles.remove(h.with);
    }

    static boolean unseen(LivingEntity by, LivingEntity who) {
        if (hidden(who)) return true;
        var f = FORGOT.get(by.getUUID());
        return f != null && f.whom.equals(who.getUUID()) && f.until > Uniques.now(by.level());
    }

    static void tick(MinecraftServer server) {
        PATCHES.removeIf(z -> {
            if (z.level.getGameTime() % 10 == 0) z.level.sendParticles(ParticleTypes.SQUID_INK, z.at.getX() + 0.5, z.at.getY() + 1, z.at.getZ() + 0.5, 12, RADIUS / 2, 1.5, RADIUS / 2, 0.01);
            if (Uniques.now(z.level) < z.until) return false;
            uncover(z);
            DAZZLED.put(z.by.getUUID(), Uniques.now(z.level) + 200);
            return true;
        });
        SECRETS.removeIf(x -> {
            boolean over = Uniques.now(x.level) >= x.until || eternia.world.Loaded.at(x.level, x.blocks.get(0)) && (x.level.getBlockState(x.blocks.get(0)).isAir() || !darkBlock(x.level, x.blocks.get(0)));
            if (over) { reveal(x); Uniques.say(x.by, "What you hid can be seen again"); }
            else if (x.level.getGameTime() % 40 == 0) for (var q : x.blocks) show(x.level, q, x.shown, x.by);
            return over;
        });
        for (var h : List.copyOf(HIDDEN.values())) {
            boolean over = !h.who.isAlive() || h.who.isRemoved() || Uniques.now(h.who.level()) >= h.until || !dark(h.who)
                || h.why == Why.SHADOW && (h.who.getVehicle() != h.with || !h.with.isAlive()) || h.why == Why.DECOY && !Doubles.is(h.with);
            if (over) show(h.who); else if (h.who.tickCount % 20 == 0) cloak(h.who);
        }
        FORGOT.values().removeIf(f -> f.until <= Uniques.now(server.overworld()));
    }

    static void tick(ServerPlayer p) {
        if (p.tickCount % 20 != 0) return;
        Long until = DAZZLED.get(p.getUUID());
        if (until != null) {
            if (until <= Uniques.now(p.level())) DAZZLED.remove(p.getUUID()); else dazzle(p);
        }
        if (Uniques.holds(p, ID) && dark(p)) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false, false));
    }
    /** After a patch lifts, your eyes are still open for the dark. */
    static boolean dazzle(ServerPlayer p) {
        if (dark(p) || light.applyAsInt(p.level(), BlockPos.containing(p.getEyePosition())) < BRIGHT) return false;
        Uniques.effect(p, MobEffects.BLINDNESS, 30, 0);
        if (p.getHealth() > 2) p.hurtServer(p.level(), p.damageSources().magic(), 1);
        return true;
    }

    // ---- events ----

    static void visibility(LivingEvent.LivingVisibilityEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && Uniques.holds(p, ID) && dark(p)) e.modifyVisibility(0.6);
    }
    /** Light burns away hiding, and hurts someone made for the dark half again as much. Striking gives you away. */
    static void incoming(LivingIncomingDamageEvent e) {
        var victim = e.getEntity();
        if (Hit.read(e.getSource()).element() == Element.LIGHT) {
            show(victim);
            if (victim instanceof ServerPlayer p && Uniques.holds(p, ID)) e.setAmount(e.getAmount() * 1.5f);
        }
        if (e.getSource().getEntity() instanceof LivingEntity a && a != victim) show(a);
    }
    private static boolean secret(ServerLevel l, BlockPos q, net.minecraft.world.entity.player.Player who) {
        for (var x : SECRETS) if (x.level == l && x.by != who && x.blocks.contains(q)) return true;
        return false;
    }
    /** Nobody opens a chest or door they can't see. Digging where it is still finds it. */
    static void use(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getLevel() instanceof ServerLevel l) || !secret(l, e.getPos(), e.getEntity())) return;
        e.setCanceled(true);
    }
    static void hit(PlayerInteractEvent.LeftClickBlock e) {
        if (!(e.getLevel() instanceof ServerLevel l)) return;
        SECRETS.removeIf(x -> { boolean found = x.level == l && x.by != e.getEntity() && x.blocks.contains(e.getPos()); if (found) reveal(x); return found; });
    }

    /** Launch test only. */
    static int secrets() { return SECRETS.size(); }

    static void leave(ServerPlayer p) {
        show(p);
        for (var h : List.copyOf(HIDDEN.values())) if (h.by.equals(p.getUUID())) show(h.who);
        PATCHES.removeIf(z -> { if (z.by == p) uncover(z); return z.by == p; });
        SECRETS.removeIf(x -> { if (x.by == p) reveal(x); return x.by == p; });
        DAZZLED.remove(p.getUUID());
    }
}
