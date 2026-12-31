package eternia.mimic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.PotDecorations;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Mimics in hiding. A hidden mimic is the real vanilla block with a mark in its block entity, so it shows the player's
 * own textures, name and hitbox and survives saving. Touching, hitting, shooting or blowing up a marked block
 * swaps it for the creature. Loot chests and pots that nobody has opened yet are mimics one time in {@link #LOOT_ODDS}.
 *
 * It is not all unfair: hidden mimics twitch now and then, and sneaking while you stare at a box rolls a d20.
 */
public final class Disguise {
    private Disguise() {}

    static final String MARK = "eternia_mimic";
    /** One unopened loot chest or pot in this many is a mimic. */
    static final int LOOT_ODDS = 20;
    /** Average minutes of play between wild mimics settling somewhere near a player. */
    static final int WILD_MINUTES = 20;
    /** A wild mimic nobody finds moves on after this long. */
    static final int WILD_STAY = 48000;
    static final int SPOT_DC = 15;

    private record Later(GlobalPos at, long when) {}
    private static final List<Later> LIDS = new ArrayList<>();
    private static final Map<UUID, Stare> STARES = new HashMap<>();
    private static final class Stare { BlockPos at; int ticks; }
    /** Hidden Earworms near players, refreshed every second. */
    private static final Map<net.minecraft.resources.ResourceKey<Level>, List<BlockPos>> SINGERS = new HashMap<>();

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(Disguise::touched);
        bus.addListener(Disguise::hit);
        bus.addListener(Disguise::shot);
        bus.addListener(Disguise::blast);
        bus.addListener(Disguise::tick);
        bus.addListener(Disguise::commands);
        bus.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> STARES.remove(e.getEntity().getUUID()));
        bus.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> { LIDS.clear(); STARES.clear(); SINGERS.clear(); });
    }

    // ---- is it one? -----------------------------------------------------------------------------------------------------
    /** The mimic hiding at a block, or null for an honest one. */
    public static Kind at(ServerLevel w, BlockPos pos) {
        BlockState s = w.getBlockState(pos);
        Kind k = Kind.of(s);
        if (k == null || !(w.getBlockEntity(pos) instanceof BlockEntity be)) return null;
        return marked(be) || Kind.single(s) && hungryLoot(w, be) ? k : null;
    }

    static boolean marked(BlockEntity be) { return be.getPersistentData().contains(MARK); }

    /** Unopened loot in the open world. Which ones are mimics is fixed by the world seed, so looking never changes it. */
    private static boolean hungryLoot(ServerLevel w, BlockEntity be) {
        if (!(be instanceof RandomizableContainer c) || c.getLootTable() == null) return false;
        if (!w.dimension().equals(Level.OVERWORLD) && !w.dimension().equals(Level.NETHER) && !w.dimension().equals(Level.END)) return false;
        if (c.getLootTable().identifier().getPath().equals("chests/spawn_bonus_chest")) return false;
        return chosen(w.getSeed(), be.getBlockPos());
    }

    static boolean chosen(long seed, BlockPos pos) { return Math.floorMod(mix(seed ^ pos.asLong() * 0x9E3779B97F4A7C15L), LOOT_ODDS) == 0; }

    private static long mix(long h) {
        h = (h ^ (h >>> 33)) * 0xff51afd7ed558ccdL; h = (h ^ (h >>> 33)) * 0xc4ceb9fe1a85ec53L; return h ^ (h >>> 33);
    }

    private static boolean awake(Level l) { return l instanceof ServerLevel && l.getDifficulty() != Difficulty.PEACEFUL; }

    // ---- into the block and out again -----------------------------------------------------------------------------------
    static boolean fits(ServerLevel w, BlockPos p) {
        BlockState here = w.getBlockState(p);
        return w.isInWorldBounds(p) && here.canBeReplaced() && here.getFluidState().isEmpty() && w.getBlockState(p.below()).isFaceSturdy(w, p.below(), Direction.UP);
    }

    /** Everything that has to survive a change of shape or place. */
    record Contents(List<ItemStack> belly, PotDecorations pattern, CompoundTag mark) {}

    /** Puts a mimic's block down. What it carries goes in the real container, so a hopper can rob it. */
    static void plant(ServerLevel w, BlockPos pos, Kind k, Direction facing, Contents c) {
        w.setBlock(pos, k.state(facing), 3);
        BlockEntity be = w.getBlockEntity(pos);
        if (be == null) return;
        var rest = new ArrayList<ItemStack>(c.belly());
        if (k == Kind.LOCKJAW && be instanceof Container box) {
            for (int i = 0; i < box.getContainerSize() && !rest.isEmpty(); i++) box.setItem(i, rest.removeFirst());
        } else if (be instanceof DecoratedPotBlockEntity pot) {
            if (!c.pattern().equals(PotDecorations.EMPTY)) pot.applyComponentsFromItemStack(DecoratedPotBlockEntity.createDecoratedPotInstance(c.pattern()));
            if (!rest.isEmpty()) pot.setTheItem(rest.removeFirst());
        }
        CompoundTag mark = c.mark().copy();
        mark.remove("belly");
        if (!rest.isEmpty()) ItemStack.CODEC.listOf().encodeStart(w.registryAccess().createSerializationContext(NbtOps.INSTANCE), rest).ifSuccess(t -> mark.put("belly", t));
        be.getPersistentData().put(MARK, mark);
        be.setChanged();
        if (k == Kind.CRACKPOT) w.sendBlockUpdated(pos, be.getBlockState(), be.getBlockState(), 3);
    }

    /** Empties a mimic's block and removes it without dropping anything. */
    static Contents take(ServerLevel w, BlockPos pos, Player by) {
        BlockEntity be = w.getBlockEntity(pos);
        var belly = new ArrayList<ItemStack>();
        PotDecorations pattern = PotDecorations.EMPTY;
        CompoundTag mark = new CompoundTag();
        if (be != null) {
            mark = be.getPersistentData().getCompoundOrEmpty(MARK).copy();
            if (mark.contains("belly")) ItemStack.CODEC.listOf().parse(w.registryAccess().createSerializationContext(NbtOps.INSTANCE), mark.get("belly")).ifSuccess(belly::addAll);
            if (be instanceof RandomizableContainer r) r.unpackLootTable(by);
            if (be instanceof Container box) for (int i = 0; i < box.getContainerSize(); i++) { var s = box.removeItemNoUpdate(i); if (!s.isEmpty()) belly.add(s); }
            if (be instanceof DecoratedPotBlockEntity pot) pattern = pot.getDecorations();
        }
        w.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        return new Contents(belly, pattern, mark);
    }

    /** A mimic that has finished folding up becomes its block. */
    static void enter(ServerLevel w, Mimic m) {
        var mark = new CompoundTag();
        mark.putFloat("health", m.getHealth());
        mark.putLong("since", w.getGameTime());
        if (m.hasCustomName()) mark.putString("name", m.getCustomName().getString());
        var c = new Contents(List.copyOf(m.belly), m.pattern, mark);
        m.belly.clear(); m.pattern = PotDecorations.EMPTY;
        plant(w, m.blockPosition(), m.kind, Direction.fromYRot(m.getYRot()), c);
        m.discard();
    }

    /** The reveal: the block is gone and the creature is there instead, still shaped like the box. */
    public static Mimic reveal(ServerLevel w, BlockPos pos, Player by, boolean grab) {
        Kind k = at(w, pos);
        if (k == null) return null;
        Mimic m = Mimics.TYPES.get(k).get().create(w, EntitySpawnReason.TRIGGERED);
        if (m == null) return null;
        Direction facing = k.facing(w.getBlockState(pos));
        var c = take(w, pos, by);
        m.belly.addAll(c.belly()); m.pattern = c.pattern();
        if (c.mark().contains("health")) // it heals while it hides: a heart every 20 seconds
            m.setHealth(Math.min(m.getMaxHealth(), c.mark().getFloatOr("health", 1) + (w.getGameTime() - c.mark().getLongOr("since", 0)) / 200f));
        if (c.mark().contains("name")) m.setCustomName(Component.literal(c.mark().getStringOr("name", "")));
        m.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, facing.toYRot(), 0);
        m.yBodyRot = m.yHeadRot = m.yBodyRotO = m.yHeadRotO = facing.toYRot();
        m.burst(by, grab);
        w.addFreshEntity(m);
        return m;
    }

    // ---- ways to find out -------------------------------------------------------------------------------------------------
    private static void touched(PlayerInteractEvent.RightClickBlock e) {
        if (!awake(e.getLevel()) || e.getEntity().isSpectator() || at((ServerLevel) e.getLevel(), e.getPos()) == null) return;
        e.setCanceled(true); e.setCancellationResult(InteractionResult.SUCCESS);
        reveal((ServerLevel) e.getLevel(), e.getPos(), e.getEntity(), true);
    }

    private static void hit(PlayerInteractEvent.LeftClickBlock e) {
        // In creative a left click simply removes the block, mimic and all.
        if (e.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START || !awake(e.getLevel()) || e.getEntity().isCreative()
            || e.getEntity().isSpectator() || at((ServerLevel) e.getLevel(), e.getPos()) == null) return;
        e.setCanceled(true);
        reveal((ServerLevel) e.getLevel(), e.getPos(), e.getEntity(), false);
    }

    private static void shot(ProjectileImpactEvent e) {
        var l = e.getProjectile().level();
        if (!awake(l) || !(e.getRayTraceResult() instanceof BlockHitResult b) || b.getType() == HitResult.Type.MISS || at((ServerLevel) l, b.getBlockPos()) == null) return;
        e.setCanceled(true);
        var m = reveal((ServerLevel) l, b.getBlockPos(), e.getProjectile().getOwner() instanceof Player p ? p : null, false);
        if (m != null) m.hurtServer((ServerLevel) l, l.damageSources().thrown(e.getProjectile(), e.getProjectile().getOwner()), 4);
        e.getProjectile().discard();
    }

    private static void blast(ExplosionEvent.Detonate e) {
        if (!awake(e.getLevel())) return;
        var w = (ServerLevel) e.getLevel();
        e.getAffectedBlocks().removeIf(p -> Kind.of(w.getBlockState(p)) != null && at(w, p) != null && reveal(w, p, null, false) != null);
    }

    // ---- hidden life --------------------------------------------------------------------------------------------------------
    private static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel w)) return;
        long now = w.getGameTime();
        LIDS.removeIf(l -> {
            if (!l.at().dimension().equals(w.dimension()) || now < l.when()) return false;
            var p = l.at().pos();
            if (eternia.world.Loaded.at(w, p) && w.getBlockState(p).is(Blocks.CHEST)) w.blockEvent(p, Blocks.CHEST, 1, 0);
            return true;
        });
        if (!awake(w)) return;
        if (now % 5 == 0) { sing(w, now); for (var p : w.players()) stare(w, p); }
        if (now % 20 == 0) hiddenLife(w, now);
        if (now % 1200 == 0 && w.getGameRules().get(GameRules.SPAWN_MOBS) && (w.dimension().equals(Level.OVERWORLD) || w.dimension().equals(Level.NETHER)))
            for (var p : List.copyOf(w.players())) if (Mimic.fair(p) && w.getRandom().nextInt(WILD_MINUTES) == 0) wild(w, p, null);
    }

    /** Every block that could be a mimic within so many chunks of the players. */
    private static Set<BlockPos> hidden(ServerLevel w, List<ServerPlayer> players, int chunks) {
        var out = new LinkedHashSet<BlockPos>();
        var seen = new java.util.HashSet<Long>();
        for (var p : players) for (int x = -chunks; x <= chunks; x++) for (int z = -chunks; z <= chunks; z++) {
            int cx = p.chunkPosition().x() + x, cz = p.chunkPosition().z() + z;
            if (!seen.add((long) cx << 32 | cz & 0xffffffffL)) continue;
            var chunk = w.getChunkSource().getChunkNow(cx, cz);
            if (chunk == null) continue;
            for (var be : chunk.getBlockEntities().values()) if (at(w, be.getBlockPos()) != null) out.add(be.getBlockPos().immutable());
        }
        return out;
    }

    private static void hiddenLife(ServerLevel w, long now) {
        var players = w.players().stream().filter(p -> !p.isSpectator()).toList();
        var singers = new ArrayList<BlockPos>();
        SINGERS.put(w.dimension(), singers);
        if (players.isEmpty()) return;
        var random = w.getRandom();
        for (BlockPos pos : hidden(w, players, 2)) {
            Kind k = at(w, pos);
            BlockEntity be = w.getBlockEntity(pos);
            if (k == null || be == null) continue;
            if (k == Kind.EARWORM) singers.add(pos);
            else if (random.nextInt(25) == 0 && w.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 16, false) != null) twitch(w, pos, k, now);
            if (!marked(be)) continue;
            var mark = be.getPersistentData().getCompoundOrEmpty(MARK);
            boolean unseen = players.stream().noneMatch(p -> sees(p, pos));
            if (unseen && mark.getBooleanOr("wild", false) && now - mark.getLongOr("since", now) > WILD_STAY
                && w.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 24, false) == null) {
                take(w, pos, null);
                singers.remove(pos);
            } else if (unseen && random.nextInt(15) == 0) creep(w, pos, k, players);
        }
    }

    /** The give-away: a lid that lifts a crack, or a pot that rocks. */
    static void twitch(ServerLevel w, BlockPos pos, Kind k, long now) {
        if (k == Kind.LOCKJAW) { w.blockEvent(pos, Blocks.CHEST, 1, 1); LIDS.add(new Later(GlobalPos.of(w.dimension(), pos), now + 4)); }
        else if (w.getBlockEntity(pos) instanceof DecoratedPotBlockEntity pot) pot.wobble(DecoratedPotBlockEntity.WobbleStyle.NEGATIVE);
    }

    /** Two seconds of tune, six of silence. */
    private static void sing(ServerLevel w, long now) {
        int beat = (int) (now % 160) / 5;
        if (beat >= Tune.NOTES.length || Tune.NOTES[beat] < 0) return;
        for (BlockPos p : SINGERS.getOrDefault(w.dimension(), List.of())) {
            if (!eternia.world.Loaded.at(w, p) || at(w, p) != Kind.EARWORM) continue;
            w.playSound(null, p, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.RECORDS, 1.6f, Tune.pitch(beat));
            w.sendParticles(ParticleTypes.NOTE, p.getX() + .5, p.getY() + 1.2, p.getZ() + .5, 0, beat / 8.0, 0, 0, 1);
        }
    }

    /** Roughly on this player's screen, and not behind a wall. */
    static boolean sees(Player p, BlockPos pos) {
        Vec3 to = Vec3.atCenterOf(pos).subtract(p.getEyePosition());
        if (to.lengthSqr() > 64 * 64) return false;
        if (to.lengthSqr() > 4 && to.normalize().dot(p.getViewVector(1)) < .2) return false;
        var ray = p.level().clip(new net.minecraft.world.level.ClipContext(p.getEyePosition(), Vec3.atCenterOf(pos), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        return ray.getType() == HitResult.Type.MISS || ray.getBlockPos().distManhattan(pos) <= 1;
    }

    /** While nobody looks, it moves a little closer. It never comes nearer than six blocks by itself. */
    static BlockPos creep(ServerLevel w, BlockPos pos, Kind k, List<ServerPlayer> players) {
        var c = Vec3.atCenterOf(pos);
        ServerPlayer prey = null;
        for (var p : players) if (Mimic.fair(p) && (prey == null || p.distanceToSqr(c) < prey.distanceToSqr(c))) prey = p;
        if (prey == null || prey.distanceToSqr(c) > 32 * 32 || !net.neoforged.neoforge.event.EventHooks.canEntityGrief(w, null)) return null;
        double far = Math.sqrt(prey.distanceToSqr(c));
        for (int i = 0; i < 12; i++) {
            BlockPos to = pos.offset(w.getRandom().nextInt(7) - 3, w.getRandom().nextInt(3) - 1, w.getRandom().nextInt(7) - 3);
            double d = Math.sqrt(prey.distanceToSqr(Vec3.atCenterOf(to)));
            if (d > far - 1 || d < 6 || !eternia.world.Loaded.at(w, to) || !fits(w, to) || players.stream().anyMatch(p -> sees(p, to))) continue;
            plant(w, to, k, Direction.getApproximateNearest(prey.getX() - to.getX(), 0, prey.getZ() - to.getZ()), take(w, pos, null));
            return to;
        }
        return null;
    }

    /** Where a mimic goes to hide: beside real containers if there are any, otherwise against a wall. */
    static BlockPos hidingPlace(ServerLevel w, BlockPos from, RandomSource random) {
        BlockPos best = null; double score = -1;
        for (BlockPos p : BlockPos.betweenClosed(from.offset(-10, -3, -10), from.offset(10, 3, 10))) {
            if (!eternia.world.Loaded.at(w, p) || !fits(w, p)) continue;
            int boxes = 0, walls = 0;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                var side = p.relative(d);
                if (w.getBlockEntity(side) instanceof Container) boxes++;
                else if (w.getBlockState(side).isCollisionShapeFullBlock(w, side)) walls++;
            }
            double s = Math.min(boxes, 2) * 6 + Math.min(walls, 2) * 2 + random.nextDouble() * 3 - Math.sqrt(p.distSqr(from)) * .25;
            if (s > score) { score = s; best = p.immutable(); }
        }
        return best;
    }

    /** One wild mimic, 20 to 40 blocks from a player and out of sight, unless one is already about. */
    static BlockPos wild(ServerLevel w, ServerPlayer near, Kind only) {
        var players = List.copyOf(w.players());
        if (only == null && hidden(w, List.of(near), 5).stream().anyMatch(p -> marked(w.getBlockEntity(p)))) return null;
        var random = w.getRandom();
        for (int i = 0; i < 30; i++) {
            double a = random.nextDouble() * Math.PI * 2; int far = 20 + random.nextInt(21);
            BlockPos p = near.blockPosition().offset((int) (Math.cos(a) * far), 10, (int) (Math.sin(a) * far));
            if (!eternia.world.Loaded.at(w, p)) continue;
            for (int y = 0; y < 26 && !fits(w, p); y++) p = p.below();
            BlockPos at = p;
            if (!fits(w, at) || players.stream().anyMatch(q -> sees(q, at))) continue;
            boolean open = w.canSeeSky(at);
            int n = random.nextInt(100);
            Kind k = only != null ? only : open ? (n < 35 ? Kind.LOCKJAW : n < 55 ? Kind.CRACKPOT : Kind.EARWORM) : (n < 55 ? Kind.LOCKJAW : n < 85 ? Kind.CRACKPOT : Kind.EARWORM);
            var mark = new CompoundTag();
            mark.putBoolean("wild", true); mark.putLong("since", w.getGameTime());
            plant(w, at, k, Direction.Plane.HORIZONTAL.getRandomDirection(random), new Contents(List.of(), PotDecorations.EMPTY, mark));
            return at;
        }
        return null;
    }

    // ---- the Perception check -------------------------------------------------------------------------------------------------
    /** Sneak and stare at a chest, pot or jukebox for a second and a half: a d20 against DC 15, one roll a day for each box. */
    private static void stare(ServerLevel w, ServerPlayer p) {
        var s = STARES.computeIfAbsent(p.getUUID(), id -> new Stare());
        if (!p.isShiftKeyDown() || p.isSpectator() || !(p.pick(6, 1, false) instanceof BlockHitResult b) || b.getType() == HitResult.Type.MISS
            || Kind.of(w.getBlockState(b.getBlockPos())) == null) { s.at = null; s.ticks = 0; return; }
        if (!b.getBlockPos().equals(s.at)) { s.at = b.getBlockPos().immutable(); s.ticks = 0; }
        s.ticks += 5;
        if (s.ticks == 30) p.sendOverlayMessage(look(w, p, s.at, roll(w, p.getUUID(), s.at)));
    }

    static int roll(ServerLevel w, UUID who, BlockPos pos) {
        return 1 + (int) Math.floorMod(mix(who.getLeastSignificantBits() ^ pos.asLong() * 0x9E3779B97F4A7C15L ^ w.getGameTime() / 24000), 20);
    }

    /** What the roll tells you. A low roll reads the same on an honest box and on a mimic, so only a high one can be trusted. */
    static Component look(ServerLevel w, Player p, BlockPos pos, int roll) {
        String box = Kind.of(w.getBlockState(pos)).box;
        var die = "Perception " + roll + ": ";
        if (roll < SPOT_DC) return Component.literal(die + "it looks like a " + box + ".").withStyle(ChatFormatting.GRAY);
        return at(w, pos) == null ? Component.literal(die + "an honest " + box + ".").withStyle(ChatFormatting.GREEN)
            : Component.literal(die + "that " + box + " is breathing.").withStyle(ChatFormatting.RED);
    }

    // ---- for trying things out ------------------------------------------------------------------------------------------------------
    private static void commands(RegisterCommandsEvent e) {
        var root = Commands.literal("mimic").requires(src -> src.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER));
        for (Kind k : Kind.values()) {
            root.then(Commands.literal("hide").then(Commands.literal(k.id()).executes(c -> {
                var p = c.getSource().getPlayerOrException(); var w = p.level();
                BlockPos at = p.blockPosition().relative(p.getDirection(), 3);
                for (int y = 0; y < 4 && !fits(w, at); y++) at = at.below(y % 2 == 0 ? y + 1 : -y - 1);
                if (!fits(w, at)) { c.getSource().sendFailure(Component.literal("No room for it three blocks ahead of you.")); return 0; }
                var mark = new CompoundTag(); mark.putLong("since", w.getGameTime());
                plant(w, at, k, p.getDirection().getOpposite(), new Contents(List.of(), PotDecorations.EMPTY, mark));
                c.getSource().sendSuccess(() -> Component.literal("One " + k.box + ". Definitely just a " + k.box + "."), false);
                return 1;
            })));
            root.then(Commands.literal("wild").then(Commands.literal(k.id()).executes(c -> {
                var at = wild(c.getSource().getLevel(), c.getSource().getPlayerOrException(), k);
                c.getSource().sendSuccess(() -> Component.literal(at == null ? "Found no hiding place out of your sight." : "One is hiding within 40 blocks of you."), false);
                return at == null ? 0 : 1;
            })));
        }
        root.then(Commands.literal("find").executes(c -> {
            var w = c.getSource().getLevel(); var p = c.getSource().getPlayerOrException();
            var all = hidden(w, List.of(p), 5);
            c.getSource().sendSuccess(() -> Component.literal(all.isEmpty() ? "No mimics hiding near you." : "Hiding near you: " + String.join(", ", all.stream()
                .map(b -> at(w, b).id() + " at " + b.toShortString()).toList())), false);
            return all.size();
        }));
        e.getDispatcher().register(root);
    }
}
