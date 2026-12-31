package eternia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SnowyBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Turning land into other land, one column at a time, for the machines and rites of {@link eternia.land.Lands}. Unlike
 * {@link GenesisBrush}, which is an operator's tool with an undo, this is meant for players: it goes slowly, works
 * without anyone watching, takes plants and wild trees along, and never touches a build, a lake or a dungeon.
 */
public final class Shaping {
    private Shaping() {}
    public enum Kind { MEADOW, FOREST, DESERT, MARSH, SNOWFIELD, HILL, LAKE, LEVEL, HEAL;
        String biome() { return switch (this) { case MEADOW -> "minecraft:meadow"; case FOREST -> "minecraft:forest"; case DESERT -> "minecraft:desert"; case MARSH -> "minecraft:swamp"; case SNOWFIELD -> "minecraft:snowy_plains"; default -> null; }; }
        public boolean moves() { return this == HILL || this == LAKE || this == LEVEL; }
    }
    /** How far the ground rises or sinks in the middle. */
    public static int depth(Kind k, int radius) { return k == Kind.HILL ? 4 + radius / 3 : k == Kind.LAKE ? 3 + radius / 8 : 0; }
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** Columns in the order they are done: from the middle outwards. Packed as (dx + 64) << 8 | (dz + 64). */
    private static final java.util.Map<Integer, int[]> ORDER = new java.util.concurrent.ConcurrentHashMap<>();
    public static int[] order(int radius) {
        return ORDER.computeIfAbsent(radius, r -> {
            var all = new java.util.ArrayList<int[]>();
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) if (x * x + z * z <= r * r) all.add(new int[] {x * x + z * z, x + 64 << 8 | z + 64});
            all.sort(java.util.Comparator.<int[]>comparingInt(a -> a[0]).thenComparingInt(a -> a[1]));
            return all.stream().mapToInt(a -> a[1]).toArray();
        });
    }
    public static int dx(int packed) { return (packed >> 8) - 64; }
    public static int dz(int packed) { return (packed & 255) - 64; }

    public static int ground(ServerLevel l, int x, int z) { return Upheaval.ground(l, x, z); }
    /** The height a lake fills to: the lowest bank all the way round. */
    public static int bank(ServerLevel l, BlockPos c, int radius) {
        int low = Integer.MAX_VALUE;
        for (int packed : order(radius)) {
            int x = dx(packed), z = dz(packed);
            if (x * x + z * z < (radius - 2) * (radius - 2)) continue;
            int y = Loaded.at(l, c.offset(x, 0, z)) ? ground(l, c.getX() + x, c.getZ() + z) : Integer.MIN_VALUE;
            if (y != Integer.MIN_VALUE) low = Math.min(low, y);
        }
        return low == Integer.MAX_VALUE ? c.getY() : low;
    }

    public static final int AWAY = -2, BUILT = -1, SAME = 0, DONE = 1;
    /**
     * One column of the circle around {@code c}. {@code level} is where the ground (or water) ends up in the middle.
     * Returns {@link #AWAY} when that place is not loaded, {@link #BUILT} when something of somebody's stands there.
     */
    public static int column(ServerLevel l, BlockPos c, int radius, Kind k, int level, int packed) {
        int dx = dx(packed), dz = dz(packed), x = c.getX() + dx, z = c.getZ() + dz;
        if (!Loaded.area(l, new BlockPos(x - 8, 0, z - 8), new BlockPos(x + 8, 0, z + 8))) return AWAY;
        if (!k.moves() && Math.sqrt(dx * dx + dz * dz) > radius * edge(c, dx, dz)) return SAME;
        int y = Upheaval.ground(l, x, z);
        if (y == Integer.MIN_VALUE || y > l.getMaxY() - 40) return BUILT;
        var p = new BlockPos(x, y, z);
        if (near(l, p, c, -1, 4) || p.above().equals(c) && kept(l.getBlockState(c))) return BUILT;   // and what the machine stands on stays
        if (k.biome() != null && (x & 3) == 0 && (z & 3) == 0) biome(l, p, k.biome());
        if (!l.getFluidState(p.above()).isEmpty()) return SAME;   // lakes and rivers stay
        double far = Math.sqrt(dx * dx + dz * dz) / radius, slope = .5 + .5 * Math.cos(Math.PI * Math.min(1, far));
        if (k.moves()) return move(l, p, c, k, level, k == Kind.LEVEL ? Math.min(1, (1 - far) * 5) : slope, depth(k, radius));
        return k == Kind.HEAL ? heal(l, p) : cover(l, p, k);
    }

    /** Nature draws no circles: how far the new land reaches in this direction, 0.76 to 1 of the radius. */
    private static double edge(BlockPos c, int dx, int dz) {
        double a = Math.atan2(dz, dx), s = Math.floorMod(c.getX() * 31 + c.getZ() * 17, 628) / 100d;
        return .88 + .06 * Math.sin(3 * a + s) + .04 * Math.sin(7 * a + 2 * s) + .02 * Math.sin(13 * a + 3 * s);
    }

    /** Machines, rite stones and everything else solid that Eternia adds, apart from ores, plants and what lies in the ground by itself. */
    private static final java.util.Map<Block, Boolean> OURS = new java.util.concurrent.ConcurrentHashMap<>();
    private static boolean kept(BlockState s) {
        if (s.isAir()) return false;
        return Upheaval.made(s) || s.is(Blocks.NETHER_PORTAL) || OURS.computeIfAbsent(s.getBlock(), b -> {
            var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b); var plain = b.defaultBlockState();
            return id.getNamespace().equals("eternia") && !id.getPath().endsWith("_ore") && !plain.canBeReplaced() && !(b instanceof LeavesBlock) && !plain.is(BlockTags.LOGS) && !plain.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
        });
    }
    /** Whether something built is within 3 blocks, over this range of heights. The machine in the middle does not count, or nothing around it would change. */
    private static boolean near(ServerLevel l, BlockPos p, BlockPos c, int low, int high) {
        for (var q : BlockPos.betweenClosed(p.offset(-3, low, -3), p.offset(3, high, 3))) if (!q.equals(c) && kept(l.getBlockState(q))) return true;
        return false;
    }
    private static void biome(ServerLevel l, BlockPos p, String id) {
        if (GenesisBrush.biomeAt(l, p).equals(id)) return;
        int low = Math.max(l.getMinY(), p.getY() - 8), high = Math.min(l.getMaxY() - 1, p.getY() + 40); var server = l.getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(l).withSuppressedOutput(),
            "fillbiome " + p.getX() + " " + low + " " + p.getZ() + " " + (p.getX() + 3) + " " + high + " " + (p.getZ() + 3) + " " + id);
    }

    // ---- what grows ----

    /** Anything soft that grows or lies on the ground, Eternia's own plants too. Builds are kept by {@link #near} before this is asked. */
    private static boolean plant(BlockState s) { return !s.isAir() && s.getFluidState().isEmpty() && !s.hasBlockEntity() && (s.canBeReplaced() || s.is(Blocks.CACTUS) || s.is(Blocks.SNOW) || s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()); }
    private static boolean leaf(BlockState s) { return s.getBlock() instanceof LeavesBlock && !s.getValue(LeavesBlock.PERSISTENT); }
    /** Whether a log belongs to a wild tree: there are leaves close by that nobody put there. */
    private static boolean wild(ServerLevel l, BlockPos log) { for (var q : BlockPos.betweenClosed(log.offset(-3, 0, -3), log.offset(3, 9, 3))) if (leaf(l.getBlockState(q))) return true; return false; }
    /** Takes everything that grows on this ground. Returns false when a trunk stays because it may be a build. */
    private static boolean clear(ServerLevel l, BlockPos p, boolean trees) {
        int top = l.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ()); boolean known = false;
        var q = new BlockPos.MutableBlockPos();
        for (int y = p.getY() + 1; y <= Math.max(top, p.getY() + 2); y++) {
            var s = l.getBlockState(q.set(p.getX(), y, p.getZ()));
            if (s.isAir()) continue;
            boolean log = s.is(BlockTags.LOGS);
            if (log && !(known |= wild(l, q.immutable()))) return false;
            if (log && !trees) return false;
            if (log || leaf(s) && trees || plant(s) || s.is(Blocks.VINE)) l.setBlock(q, Blocks.AIR.defaultBlockState(), QUIET);
        }
        return true;
    }
    private static void put(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, s, QUIET); }
    private static void put(ServerLevel l, BlockPos p, Block b) { put(l, p, b.defaultBlockState()); }
    /** An even scatter without two trees side by side: one place in each square of the grid. */
    private static boolean pick(BlockPos p, int grid) {
        int gx = Math.floorDiv(p.getX(), grid), gz = Math.floorDiv(p.getZ(), grid), h = (gx * 73856093 ^ gz * 19349663) >>> 4;
        return Math.floorMod(p.getX(), grid) == 1 + h % (grid - 2) && Math.floorMod(p.getZ(), grid) == 1 + (h >> 8) % (grid - 2);
    }
    private static void tree(ServerLevel l, BlockPos at, ResourceKey<Feature> kind) {
        l.registryAccess().lookupOrThrow(Registries.FEATURE).get(kind).ifPresent(f -> f.value().place(l, l.getChunkSource().getGenerator(), l.getRandom(), at));
    }

    private static int cover(ServerLevel l, BlockPos p, Kind k) {
        var r = l.getRandom(); var up = p.above(); var old = l.getBlockState(p);
        boolean trees = k == Kind.DESERT, free = clear(l, p, trees);
        switch (k) {
            case DESERT -> {
                put(l, p.below(3), Blocks.SANDSTONE); put(l, p.below(2), Blocks.SANDSTONE); put(l, p.below(), Blocks.SAND); put(l, p, Blocks.SAND);
                if (free && pick(p, 9)) { for (int i = 0, n = 1 + r.nextInt(3); i < n; i++) if (l.isEmptyBlock(up.above(i))) put(l, up.above(i), Blocks.CACTUS); }
                else if (free && r.nextInt(40) == 0) put(l, up, Blocks.DEAD_BUSH);
            }
            case SNOWFIELD -> {
                put(l, p, Blocks.GRASS_BLOCK.defaultBlockState().setValue(SnowyBlock.SNOWY, true));
                if (free && pick(p, 11)) tree(l, up, TreeFeatures.SPRUCE);
                if (l.isEmptyBlock(up)) put(l, up, Blocks.SNOW);
            }
            case MARSH -> {
                boolean mud = Math.floorMod(p.getX() * 7 + p.getZ() * 3 + (p.getX() ^ p.getZ()), 5) < 2; put(l, p, mud ? Blocks.MUD : Blocks.GRASS_BLOCK);
                if (free && pick(p, 10)) tree(l, up, TreeFeatures.SWAMP_OAK);
                else if (free && l.isEmptyBlock(up) && Math.floorMod(p.getX(), 4) == 0 && Math.floorMod(p.getZ(), 4) == 0 && Flora.fits(l, up, Flora.Kind.RAINREED)) put(l, up, Flora.state(Flora.Kind.RAINREED, 2));
                else if (free && !mud && l.isEmptyBlock(up) && r.nextInt(5) == 0) put(l, up, r.nextInt(6) == 0 ? Blocks.BLUE_ORCHID : Blocks.SHORT_GRASS);
            }
            default -> {
                boolean woods = k == Kind.FOREST;
                if (!old.is(Blocks.GRASS_BLOCK) || old.getValue(SnowyBlock.SNOWY)) put(l, p, Blocks.GRASS_BLOCK);
                if (soil(l.getBlockState(p.below()))) put(l, p.below(), Blocks.DIRT);
                if (free && woods && pick(p, 6)) tree(l, up, r.nextInt(4) == 0 ? TreeFeatures.BIRCH : r.nextInt(8) == 0 ? TreeFeatures.FANCY_OAK : TreeFeatures.OAK);
                else if (free && l.isEmptyBlock(up)) grass(l, up, woods ? 7 : 3, woods ? 60 : 18);
            }
        }
        if (r.nextInt(6) == 0) l.sendParticles(k == Kind.SNOWFIELD ? ParticleTypes.SNOWFLAKE : k == Kind.DESERT ? ParticleTypes.WAX_ON : ParticleTypes.HAPPY_VILLAGER, p.getX() + .5, p.getY() + 1.5, p.getZ() + .5, 3, .4, .4, .4, .02);
        return DONE;
    }
    private static boolean soil(BlockState s) { return s.is(Blocks.SAND) || s.is(Blocks.SANDSTONE) || s.is(Blocks.RED_SAND) || s.is(Blocks.GRAVEL) || s.is(Blocks.MUD); }
    private static final Block[] FLOWERS = {Blocks.POPPY, Blocks.DANDELION, Blocks.CORNFLOWER, Blocks.OXEYE_DAISY, Blocks.AZURE_BLUET, Blocks.ALLIUM};
    private static void grass(ServerLevel l, BlockPos up, int grass, int flower) {
        var r = l.getRandom();
        if (r.nextInt(flower) == 0) put(l, up, FLOWERS[Math.floorMod((up.getX() >> 3) * 31 + (up.getZ() >> 3) * 17 + r.nextInt(2), FLOWERS.length)]); else if (r.nextInt(grass) == 0) put(l, up, Blocks.SHORT_GRASS);
    }

    // ---- hills, lakes and level ground ----

    private static int move(ServerLevel l, BlockPos p, BlockPos c, Kind k, int level, double share, int depth) {
        int y = p.getY(), to = k == Kind.HILL ? y + (int) Math.round(depth * share) : (int) Math.round(y + ((k == Kind.LAKE ? level - depth : level) - y) * share);
        to = Math.max(Math.clamp(to, y - 24, y + 24), Math.min(y, l.getMinY() + 6));
        if (to == y && !(k == Kind.LAKE && y < level)) return SAME;
        if (near(l, p, c, Math.min(-1, to - y - 2), Math.max(3, to - y + 2))) return BUILT;
        if (!clear(l, p, true)) return BUILT;
        var top = l.getBlockState(p); if (top.is(Blocks.SNOW) || !top.isSolidRender()) top = Blocks.DIRT.defaultBlockState();
        boolean grassy = top.is(Blocks.GRASS_BLOCK) || top.is(Blocks.DIRT); var under = grassy ? Blocks.DIRT.defaultBlockState() : top;
        if (to > y) {
            if (grassy) put(l, p, Blocks.DIRT);
            for (int i = y + 1; i < to; i++) put(l, p.atY(i), under);
        } else for (int i = y; i > to; i--) put(l, p.atY(i), Blocks.AIR);
        boolean wet = k == Kind.LAKE && to < level;
        put(l, p.atY(to), wet ? (Math.floorMod(p.getX() * 5 + p.getZ() * 3, 7) < 3 ? Blocks.SAND : Blocks.CLAY).defaultBlockState() : grassy ? Blocks.GRASS_BLOCK.defaultBlockState() : top);
        if (!l.getBlockState(p.atY(to - 1)).isSolidRender()) put(l, p.atY(to - 1), wet ? Blocks.CLAY : Blocks.STONE);   // no cave opens under it
        if (wet) for (int i = to + 1; i <= level; i++) l.setBlock(p.atY(i), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        if (l.getRandom().nextInt(5) == 0) l.sendParticles(wet ? ParticleTypes.SPLASH : ParticleTypes.CAMPFIRE_COSY_SMOKE, p.getX() + .5, Math.max(to, wet ? level : to) + 1.2, p.getZ() + .5, 3, .4, .2, .4, .01);
        return DONE;
    }

    // ---- healing ----

    /** Where bare rock belongs: mountains, hills and stony shores. Anywhere else something tore the grass off. */
    private static boolean rocky(ServerLevel l, BlockPos p) { var b = l.getBiome(p); return b.is(net.minecraft.tags.BiomeTags.IS_MOUNTAIN) || b.is(net.minecraft.tags.BiomeTags.IS_HILL) || b.is(net.minecraft.world.level.biome.Biomes.STONY_SHORE) || b.is(net.minecraft.tags.BiomeTags.IS_BEACH) || b.is(net.minecraft.tags.BiomeTags.IS_BADLANDS); }
    private static int heal(ServerLevel l, BlockPos p) {
        var s = l.getBlockState(p); var up = p.above();
        if (l.getBlockState(up).is(BlockTags.FIRE)) put(l, up, Blocks.AIR);
        boolean burnt = s.is(Blocks.BASALT) || s.is(Blocks.BLACKSTONE) || s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.OBSIDIAN) || s.is(Blocks.NETHERRACK) || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.DIRT) || (s.is(Blocks.TUFF) || s.is(Blocks.GRAVEL) || s.is(BlockTags.BASE_STONE_OVERWORLD)) && !rocky(l, p);
        if (!burnt) return SAME;
        clear(l, p, false); put(l, p, Blocks.GRASS_BLOCK); if (!l.getBlockState(p.below()).is(Blocks.DIRT)) put(l, p.below(), Blocks.DIRT);
        if (l.isEmptyBlock(up)) grass(l, up, 3, 14);
        if (l.getRandom().nextInt(4) == 0) l.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX() + .5, p.getY() + 1.4, p.getZ() + .5, 4, .4, .3, .4, 0);
        return DONE;
    }
}
