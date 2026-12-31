package eternia.world;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.*;

/**
 * Moves whole landscapes: tears the ground open along a fault, or pushes it up into a mountain range.
 *
 * A {@link Shape} says how far every column of ground moves. The work spreads out from the middle of the fault a few
 * columns at a time, inside a time budget each tick ({@link #BUDGET_MS}, less when the server is already busy), so the
 * ground visibly moves for half a minute instead of the game freezing once. Chunks nobody has loaded are fetched in the
 * background, a few at a time.
 *
 * Builds are safe unless an operator says otherwise (/disaster builds true): ground within {@link #SAFE} blocks of
 * anything built does not move, and from there the change eases in, so a house ends up on a shelf and not on a pillar.
 */
final class Upheaval {
    private Upheaval() {}
    static final double BUDGET_MS = 9;
    /** Blocks changed each tick at most: this is also what has to be sent to every player close by. */
    static final int MOST = 9000;
    /** Ground this close to a build stays as it was; the change reaches full strength EASE blocks further out. */
    static final int SAFE = 8, EASE = 20;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final int WAITING = 4;
    private static final TicketType TICKET = new TicketType(300L, TicketType.FLAG_LOADING);
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    // ---- shapes ------------------------------------------------------------------------------------------------
    /** How far the ground of a column moves: up if positive, down if negative. */
    interface Shape {
        double move(int x, int z);
        /** The farthest a column can be from the middle and still move. */
        int reach();
        /** The most any column moves. */
        int peak();
    }

    /** Smooth noise from 0 to 1, the same every time for the same place and seed. */
    static double noise(double x, double z, long seed) {
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        double fx = x - ix, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx); fz = fz * fz * (3 - 2 * fz);
        double a = grain(ix, iz, seed), b = grain(ix + 1, iz, seed), c = grain(ix, iz + 1, seed), d = grain(ix + 1, iz + 1, seed);
        return (a + (b - a) * fx) * (1 - fz) + (c + (d - c) * fx) * fz;
    }
    private static double grain(int x, int z, long seed) { return (Disasters.hash(x, z, seed) >>> 11 & 0xffff) / 65535.0; }

    /** A crack: a middle, a direction, and how long, wide and deep it is. */
    private record Crack(double x, double z, double cos, double sin, double half, double wide, double deep, long seed) {
        double depth(double px, double pz, boolean sink) {
            double u = (px - x) * cos + (pz - z) * sin, end = 1 - Math.abs(u) / half;
            double reach = sink ? wide * 3 : wide;
            if (end <= 0) return 0;
            double v = -(px - x) * sin + (pz - z) * cos;
            v += (noise(u / 46, 0, seed) - .5) * Math.min(40, half * .22) + (noise(u / 9, 3, seed) - .5) * Math.min(9, wide * 1.3);
            double w = reach * Math.min(1, end * 3) * (.6 + .6 * noise(u / 22, 7, seed));
            double across = Math.abs(v) / Math.max(1, w);
            if (across >= 1) return 0;
            if (sink) return Math.floor(deep * .16 * (1 - across) * Math.min(1, end * 3));
            // Steep, ledged walls with a narrow floor.
            return deep * Math.min(1, end * 2.5) * Math.min(1, Math.pow(1 - across, .7) * 1.5) * (.85 + .3 * noise(px / 5, pz / 5, seed));
        }
    }

    /** The plates pull apart: one long rift with side cracks, and the land beside it sags toward it. */
    static final class Rift implements Shape {
        private final List<Crack> cracks = new ArrayList<>();
        final double angle; private final int reach, peak;
        Rift(BlockPos c, int magnitude, double angle, Random r) {
            double m = magnitude / 10.0, half = 380 * m * m + 6, wide = 1.5 + 19 * m * m, deep = 5 + 46 * Math.pow(m, 1.4);
            this.angle = angle; peak = (int) (deep * 1.2); reach = (int) (half + 48);
            cracks.add(new Crack(c.getX(), c.getZ(), Math.cos(angle), Math.sin(angle), half, wide, deep, r.nextLong()));
            for (int i = 0, n = magnitude / 2 + (magnitude > 6 ? magnitude - 5 : 0); i < n; i++) {
                double along = (r.nextDouble() * 1.4 - .7) * half, turn = angle + (r.nextBoolean() ? 1 : -1) * (.5 + r.nextDouble() * .7), h = half * (.12 + r.nextDouble() * .16);
                cracks.add(new Crack(c.getX() + Math.cos(angle) * along + Math.cos(turn) * h * .8, c.getZ() + Math.sin(angle) * along + Math.sin(turn) * h * .8,
                    Math.cos(turn), Math.sin(turn), h, Math.max(1.2, wide * .35), deep * .55, r.nextLong()));
            }
        }
        @Override public double move(int x, int z) {
            double d = 0;
            for (Crack k : cracks) d = Math.max(d, k.depth(x, z, false));
            return -Math.max(d, cracks.getFirst().depth(x, z, true));
        }
        @Override public int reach() { return reach; }
        @Override public int peak() { return peak; }
    }

    /** The plates smash together: a ridge of peaks, with a cone in the middle if a volcano is going to be born there. */
    static final class Range implements Shape {
        final double x, z, cos, sin, half, wide, high; final boolean cone; final long seed;
        Range(BlockPos c, int magnitude, double angle, boolean cone, Random r) {
            double m = magnitude / 10.0;
            x = c.getX(); z = c.getZ(); cos = Math.cos(angle); sin = Math.sin(angle); high = 6 + 99 * Math.pow(m, 1.7);
            half = 210 * m; wide = high * 1.05 + 10; this.cone = cone; seed = r.nextLong();
        }
        @Override public double move(int px, int pz) {
            double u = (px - x) * cos + (pz - z) * sin, v = -(px - x) * sin + (pz - z) * cos, end = Math.abs(u) / half;
            double r = Math.hypot(u, v) / (wide * 1.15), h = 0;
            if (end < 1) {
                double off = Math.abs(v + (noise(u / 50, 0, seed) - .5) * wide * .6) / (wide * (.7 + .5 * noise(u / 30, 5, seed)));
                if (off < 1) h = high * (1 - end * end) * (.55 + .45 * noise(u / 34, 9, seed)) * Math.pow(1 - off, 1.25);
            }
            if (cone && r < 1) h = Math.max(h, high * 1.1 * Math.pow(1 - r, 1.5));
            if (h <= 0) return 0;
            // Gullies and spurs, strongest half way up.
            double rough = Math.abs(noise(px / 26.0, pz / 26.0, seed) - .5) * 2, fine = noise(px / 8.0, pz / 8.0, seed + 1);
            double crag = noise(px / 3.5, pz / 3.5, seed + 2) - .5;
            return Math.max(0, h * (.7 + .34 * rough + .14 * fine) + crag * Math.min(7, h * .14));
        }
        @Override public int reach() { return (int) Math.max(half, wide * 1.2) + 8; }
        @Override public int peak() { return (int) (high * 1.25); }
    }

    /** One bowl: a crater. */
    record Bowl(int x, int z, double radius, double deep, long seed) implements Shape {
        @Override public double move(int px, int pz) {
            double d = Math.hypot(px - x, pz - z) / (radius * (.85 + .3 * noise(px / 4.0, pz / 4.0, seed)));
            return d >= 1 ? 0 : -deep * (1 - d * d);
        }
        @Override public int reach() { return (int) (radius * 1.2) + 1; }
        @Override public int peak() { return (int) deep + 1; }
    }

    // ---- jobs --------------------------------------------------------------------------------------------------
    static final class Job {
        final ServerLevel level; final BlockPos center; final Shape shape; final boolean wreck, hot; final Runnable after;
        final int steps; int step = 1;
        ArrayDeque<ChunkPos> todo = new ArrayDeque<>(), done = new ArrayDeque<>();
        /** Per chunk: how freely each column may move, 0 beside a build to 1 in the wild. */
        final Long2ObjectOpenHashMap<float[]> free = new Long2ObjectOpenHashMap<>();
        final Long2ObjectOpenHashMap<int[]> cells = new Long2ObjectOpenHashMap<>();
        final it.unimi.dsi.fastutil.longs.LongArrayList leaves = new it.unimi.dsi.fastutil.longs.LongArrayList();
        int column, waited; long changed; double spent; int ticks;
        Job(ServerLevel level, BlockPos center, Shape shape, boolean hot, Runnable after) {
            this.level = level; this.center = center; this.shape = shape; this.hot = hot; this.after = after;
            wreck = Seasons.state(level).wreckBuilds;
            // A mountain grows in steps of six blocks, so that whoever stands on it is lifted and not buried.
            steps = shape.move(center.getX(), center.getZ()) < 0 || shape instanceof Rift ? 1 : Math.max(1, shape.peak() / 6);
            int r = shape.reach() >> 4;
            var all = new ArrayList<ChunkPos>();
            int cx = center.getX() >> 4, cz = center.getZ() >> 4;
            for (int i = -r - 1; i <= r + 1; i++) for (int j = -r - 1; j <= r + 1; j++) if (touches(cx + i, cz + j)) all.add(new ChunkPos(cx + i, cz + j));
            all.sort(Comparator.comparingInt(p -> (p.x() - cx) * (p.x() - cx) + (p.z() - cz) * (p.z() - cz)));   // from the middle outward
            todo.addAll(all);
        }
        private boolean touches(int cx, int cz) {
            for (int i = 0; i < 16; i += 3) for (int j = 0; j < 16; j += 3) if (shape.move((cx << 4) + i, (cz << 4) + j) != 0) return true;
            return false;
        }
        double progress() { return (step - 1 + done.size() / (double) Math.max(1, done.size() + todo.size())) / steps; }
    }
    /** What the latest job has done, for tests. */
    static String report = "";
    static final List<Job> JOBS = new ArrayList<>();

    static Job start(ServerLevel l, BlockPos center, Shape shape, boolean hot, Runnable after) {
        Job j = new Job(l, center, shape, hot, after); JOBS.add(j); return j;
    }

    static void tick(ServerLevel l) {
        LEAVES.removeIf(j -> j.level == l && fade(j));
        if (JOBS.isEmpty()) return;
        double share = (l.getServer().getAverageTickTimeNanos() > SkillWeather.BUSY * 1e6 ? BUDGET_MS / 3 : BUDGET_MS) / JOBS.size();
        for (Job j : List.copyOf(JOBS)) if (j.level == l && !work(j, share, MOST / JOBS.size())) { JOBS.remove(j); j.ticks = 0; LEAVES.add(j); if (j.after != null) j.after.run(); }
    }

    /** Works on a job for so many milliseconds or blocks; false when the job is finished. */
    static boolean work(Job j, double ms, int most) {
        long start = System.nanoTime(), enough = j.changed + most;
        j.ticks++;
        try {
            while (true) {
                if (j.todo.isEmpty()) {
                    if (j.step >= j.steps) return false;
                    j.step++; j.todo = j.done; j.done = new ArrayDeque<>(); j.waited = 0;
                }
                ChunkPos at = ready(j);
                if (at == null) {
                    if (++j.waited < 400) return true;
                    // This land cannot be loaded (or takes far too long): leave the rest as it is.
                    j.todo.clear(); continue;
                }
                j.waited = 0;
                float[] free = j.free.get(at.pack());
                for (; j.column < 256; j.column++) {
                    if (j.changed >= enough || (j.column & 7) == 0 && System.nanoTime() - start > ms * 1e6) return true;
                    int x = at.getMinBlockX() + (j.column & 15), z = at.getMinBlockZ() + (j.column >> 4);
                    if (free[j.column] > 0) column(j, x, z, free);
                }
                j.column = 0; j.done.add(j.todo.poll());
                lift(j, at);
            }
        } finally {
            j.spent += (System.nanoTime() - start) / 1e6;
            report = String.format("step %d of %d, %d chunks, %d blocks in %.0f ms over %d ticks", j.step, j.steps, j.free.size(), j.changed, j.spent, j.ticks);
        }
    }

    /** The next chunk that is loaded with everything around it, moved to the front; asks for the ones that are not. */
    private static ChunkPos ready(Job j) {
        if (j.column > 0) return j.todo.peek();
        int asked = 0;
        for (ChunkPos p : j.todo) {
            boolean known = j.free.containsKey(p.pack()), here = true;
            int r = known ? 1 : 2;
            search: for (int i = -r; i <= r; i++) for (int k = -r; k <= r; k++) if (j.level.getChunkSource().getChunkNow(p.x() + i, p.z() + k) == null) { here = false; break search; }
            if (here) {
                if (p != j.todo.peek()) { j.todo.remove(p); j.todo.addFirst(p); }
                if (!known) j.free.put(p.pack(), freedom(j, p));
                // Keeps it from unloading between two steps of a growing mountain.
                if (j.steps > 1) j.level.getChunkSource().addTicketWithRadius(TICKET, p, 1);
                return p;
            }
            if (j.ticks % 20 == 1 || j.waited % 20 == 0) j.level.getChunkSource().addTicketWithRadius(TICKET, p, 2);
            if (++asked >= WAITING) return null;
        }
        return null;
    }

    // ---- builds ------------------------------------------------------------------------------------------------
    private static final Map<Block, Boolean> MADE = new IdentityHashMap<>();
    private static final String[] WORDS = {"brick", "polished_", "stripped_", "concrete", "glazed", "glass", "smooth_stone", "smooth_sandstone", "smooth_red", "smooth_quartz", "cut_", "chiseled",
        "quartz_block", "quartz_pillar", "tiles", "lantern", "torch", "_bars", "button", "lever", "pressure_plate", "redstone_", "repeater", "comparator", "_wood", "waxed_", "exposed_", "weathered_", "oxidized_", "copper_block", "scaffolding", "carpet", "cobbled_deepslate"};
    /** Something a person (or a villager) put there. Wider than the tag, because whole hills move at once. */
    static boolean made(BlockState s) {
        if (s.isAir()) return false;
        return s.is(Seasons.BUILT) || MADE.computeIfAbsent(s.getBlock(), b -> {
            if (b == Blocks.SPAWNER || b == Blocks.BEE_NEST || b == Blocks.SUSPICIOUS_SAND || b == Blocks.SUSPICIOUS_GRAVEL || b == Blocks.REDSTONE_ORE || b == Blocks.DEEPSLATE_REDSTONE_ORE) return false;
            if (s.hasBlockEntity()) return !BuiltInRegistries.BLOCK.getKey(b).getPath().contains("sculk");
            String id = BuiltInRegistries.BLOCK.getKey(b).getPath();
            for (String w : WORDS) if (id.contains(w)) return true;
            return false;
        });
    }

    /** Which 4 x 4 cells of a chunk hold a build that this shape would reach. */
    private static int[] cells(Job j, int cx, int cz) {
        return j.cells.computeIfAbsent(ChunkPos.pack(cx, cz), k -> {
            LevelChunk c = j.level.getChunkSource().getChunkNow(cx, cz);
            if (c == null) return new int[0];
            var found = new TreeSet<Integer>();
            boolean mine = false;   // props of a mineshaft are not somebody's home
            for (var s : c.getAllReferences().entrySet()) if (!s.getValue().isEmpty() && String.valueOf(j.level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getKey(s.getKey())).contains("mineshaft")) mine = true;
            int down = j.shape instanceof Range ? 8 : j.shape.peak() + 4;
            var q = new BlockPos.MutableBlockPos();
            for (int i = c.getSectionsCount() - 1; i >= 0; i--) {
                var section = c.getSection(i);
                if (section.hasOnlyAir() || !section.maybeHas(Upheaval::made)) continue;
                int base = c.getMinY() + i * 16;
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                    if (found.contains((x >> 2) + (z >> 2) * 4)) continue;
                    int top = c.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    for (int y = 0; y < 16; y++) {
                        if (base + y < top - down) continue;
                        BlockState s = section.getBlockState(x, y, z);
                        if (!made(s) || mine && base + y < top - 8 && !s.hasBlockEntity()) continue;
                        found.add((x >> 2) + (z >> 2) * 4); break;
                    }
                }
            }
            int[] out = new int[found.size()]; int n = 0;
            for (int cell : found) out[n++] = cell;
            return out;
        });
    }

    private static float[] freedom(Job j, ChunkPos p) {
        float[] f = new float[256];
        if (j.wreck) { Arrays.fill(f, 1); return f; }
        var near = new ArrayList<int[]>();
        for (int i = -2; i <= 2; i++) for (int k = -2; k <= 2; k++) for (int cell : cells(j, p.x() + i, p.z() + k)) near.add(new int[]{i * 16 + cell % 4 * 4, k * 16 + cell / 4 * 4});
        for (int c = 0; c < 256; c++) {
            int best = Integer.MAX_VALUE, x = c & 15, z = c >> 4;
            for (int[] n : near) {
                int dx = Math.max(0, Math.max(n[0] - x, x - n[0] - 3)), dz = Math.max(0, Math.max(n[1] - z, z - n[1] - 3));
                best = Math.min(best, dx * dx + dz * dz);
            }
            double t = best == Integer.MAX_VALUE ? 1 : Math.max(0, Math.min(1, (Math.sqrt(best) - SAFE) / EASE));
            f[c] = (float) (t * t * (3 - 2 * t));
        }
        return f;
    }

    /** True if nothing built is within r blocks (always true when builds may be wrecked). */
    static boolean wild(ServerLevel l, BlockPos c, int r) {
        if(eternia.city.Capital.intersects(l,c,r))return false;
        if (Seasons.state(l).wreckBuilds) return true;
        for (int i = c.getX() - r >> 4; i <= c.getX() + r >> 4; i++) for (int k = c.getZ() - r >> 4; k <= c.getZ() + r >> 4; k++) {
            LevelChunk ch = l.getChunkSource().getChunkNow(i, k);
            if (ch == null) return false;
            for (int s = Math.max(0, ch.getSectionIndex(c.getY() - r)); s <= Math.min(ch.getSectionsCount() - 1, ch.getSectionIndex(c.getY() + r)); s++) {
                var section = ch.getSection(s);
                if (section.hasOnlyAir() || !section.maybeHas(Upheaval::made)) continue;
                int base = ch.getMinY() + s * 16;
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 16; y++)
                    if (Math.abs(i * 16 + x - c.getX()) <= r && Math.abs(k * 16 + z - c.getZ()) <= r && Math.abs(base + y - c.getY()) <= r && made(section.getBlockState(x, y, z))) return false;
            }
        }
        return true;
    }

    // ---- one column --------------------------------------------------------------------------------------------
    private static final BlockPos.MutableBlockPos AT = new BlockPos.MutableBlockPos();
    private static BlockState get(Job j, int x, int y, int z) { return j.level.getBlockState(AT.set(x, y, z)); }
    private static void set(Job j, int x, int y, int z, BlockState s) {
        BlockState was = j.level.getBlockState(AT.set(x, y, z));
        if (was == s || was.is(Blocks.BEDROCK)||eternia.city.Capital.zone(j.level,AT)) return;
        if (was.hasBlockEntity()) j.level.destroyBlock(AT.immutable(), true);   // a chest spills what it holds
        // Neighbours of a felled trunk are told, so that leaves left behind wither like any others.
        j.level.setBlock(AT, s, was.is(net.minecraft.tags.BlockTags.LOGS) ? FLAGS & ~Block.UPDATE_KNOWN_SHAPE : FLAGS);
        j.changed++;
    }

    /** The top block of the real ground, below any tree, snow, water or house. */
    static int ground(ServerLevel l, int x, int z) {
        int top = l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
        for (int y = top, low = Math.max(l.getMinY() + 1, top - 64); y > low; y--) {
            BlockState s = l.getBlockState(AT.set(x, y, z));
            if (Disasters.terrain(s) && !s.is(Blocks.SNOW)) return y;
        }
        return Integer.MIN_VALUE;
    }

    private static int total(Job j, int x, int z, float free) { return (int) Math.round(j.shape.move(x, z) * free); }

    private static void column(Job j, int x, int z, float[] free) {
        float f = free[(x & 15) + (z & 15) * 16];
        int all = total(j, x, z, f);
        int d = all * j.step / j.steps - all * (j.step - 1) / j.steps;
        if (d == 0) return;
        int g = ground(j.level, x, z);
        if (g == Integer.MIN_VALUE) return;
        // How steep the new land is here, the shelf around a build included.
        double steep = Math.max(Math.abs(at(j, x + 2, z, x, z, free) - at(j, x - 2, z, x, z, free)), Math.abs(at(j, x, z + 2, x, z, free) - at(j, x, z - 2, x, z, free))) / 4;
        if (d > 0) raise(j, x, z, g, d, all, steep); else drop(j, x, z, g, -d, steep);
    }

    /** What moves at a neighbour of a column; how free it is comes from the same chunk, or from the column itself at the border. */
    private static double at(Job j, int x, int z, int cx, int cz, float[] free) {
        boolean same = x >> 4 == cx >> 4 && z >> 4 == cz >> 4;
        return j.shape.move(x, z) * free[same ? (x & 15) + (z & 15) * 16 : (cx & 15) + (cz & 15) * 16];
    }

    /** Folded layers of rock, the way they show in a real mountain. */
    private static BlockState rock(BlockState like, int x, int y, int z) {
        double fold = y + x * .35 + z * .2 + noise(x / 30.0, z / 30.0, 11) * 26;
        int band = Math.floorMod((int) (fold / 4), 9);
        if (like.is(Blocks.SAND) || like.is(Blocks.SANDSTONE)) return (band == 2 ? Blocks.CALCITE : band == 6 ? Blocks.STONE : Blocks.SANDSTONE).defaultBlockState();
        if (like.is(Blocks.RED_SAND) || like.is(net.minecraft.tags.BlockTags.TERRACOTTA)) return (band < 3 ? Blocks.RED_SANDSTONE : band < 5 ? Blocks.DYED_TERRACOTTA.orange() : band == 5 ? Blocks.DYED_TERRACOTTA.white() : Blocks.TERRACOTTA).defaultBlockState();
        return (switch (band) { case 1 -> Blocks.ANDESITE; case 4 -> Blocks.TUFF; case 7 -> Blocks.DIORITE; default -> Blocks.STONE; }).defaultBlockState();
    }

    private static int above(Job j, int x, int z, int g) { return Math.min(j.level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, g + 60); }
    private static boolean carries(Job j, int x, int z, int g, double steep) {
        if (steep <= .4) return true;
        if (j.wreck) for (int y = g + 1, top = above(j, x, z, g); y <= top; y++) if (made(get(j, x, y, z))) return true;
        return false;
    }

    /** Leaves look for their trunk again: those that lost it on a broken slope wither instead of hanging in the air. */
    private static void wither(Job j, int x, int y, int z, BlockState s) {
        if (!s.is(net.minecraft.tags.BlockTags.LEAVES)) return;
        BlockPos p = new BlockPos(x, y, z); j.level.scheduleTick(p, s.getBlock(), 20); j.leaves.add(p.asLong());
    }

    private static void raise(Job j, int x, int z, int g, int d, int all, double steep) {
        d = Math.min(d, j.level.getMaxY() - 12 - g);
        if (d <= 0) return;
        BlockState top = get(j, x, g, z), under = get(j, x, g - 1, z);
        if (!Disasters.terrain(under)) under = rock(top, x, g, z);
        int high = above(j, x, z, g);
        if (carries(j, x, z, g, steep)) for (int y = high; y > g; y--) {   // trees (and wrecked houses) ride up with the ground
            BlockState s = get(j, x, y, z);
            if (s.getFluidState().isEmpty() && !s.is(net.minecraft.tags.BlockTags.ICE)) { set(j, x, y + d, z, s); if (j.step == j.steps) wither(j, x, y + d, z, s); }
        } else for (int y = g + d + 1; y <= high; y++) if (get(j, x, y, z).getFluidState().isEmpty()) set(j, x, y, z, AIR);
        BlockState rock = null;
        for (int y = g - 2; y <= g + d - 3; y++) set(j, x, y, z, rock = rock(top, x, y, z));
        // The skin: what was there on gentle ground, bare rock and scree on steep ground, snow on the heights.
        if (j.step == j.steps && all > 5) {
            int now = g + d; double n = noise(x / 6.0, z / 6.0, 5);
            boolean white = now > 135 + n * 22 && steep < 1.6, bare = steep > .95 + n * .5 || all > 45 + n * 30;
            if (bare || white) { under = rock(top, x, now - 1, z); top = bare && !white ? n > .78 ? Blocks.GRAVEL.defaultBlockState() : rock(top, x, now, z) : top; }
            if (white) top = Blocks.SNOW_BLOCK.defaultBlockState();
        }
        for (int y = Math.max(g + d - 2, g - 1); y < g + d; y++) set(j, x, y, z, under);
        set(j, x, g + d, z, top);
    }

    private static void drop(Job j, int x, int z, int g, int d, double steep) {
        d = Math.min(d, g - j.level.getMinY() - 6);
        if (d <= 0) return;
        int high = above(j, x, z, g);
        int water = 0;
        for (int y = g + 1; y <= high && water < 5; y++) if (!get(j, x, y, z).getFluidState().isEmpty()) water++;
        BlockState top = get(j, x, g, z);
        boolean gentle = d < 9 && steep < .75;
        if (gentle && water == 0) {   // the land sags in one piece
            for (int y = g - 1; y <= high; y++) { BlockState s = get(j, x, y, z); set(j, x, y - d, z, s); wither(j, x, y - d, z, s); }
            for (int y = high - d + 1; y <= high; y++) set(j, x, y, z, AIR);
            return;
        }
        // Deep water fills the hole; a river or pond drains into it.
        BlockState fill = water >= 4 ? Blocks.WATER.defaultBlockState() : AIR;
        for (int y = high; y > g; y--) if (fill == AIR || get(j, x, y, z).getFluidState().isEmpty() && !get(j, x, y, z).isAir()) set(j, x, y, z, y <= g + water ? fill : AIR);
        for (int y = g; y > g - d; y--) set(j, x, y, z, fill);
        int floor = g - d;
        BlockState bed = get(j, x, floor, z);
        if (bed.isAir() || !bed.getFluidState().isEmpty()) { /* opened into a cave */ }
        else if (j.hot && d > j.shape.peak() * .55 && fill == AIR) {
            double n = noise(x / 5.0, z / 5.0, 21);
            set(j, x, floor, z, (n > .62 && d > j.shape.peak() * .66 ? Blocks.LAVA : n > .3 ? Blocks.MAGMA_BLOCK : Blocks.BASALT).defaultBlockState());
        }
        else if (gentle) set(j, x, floor, z, top);
        // Water and lava standing beside the hole start to pour in.
        for (Direction s : Direction.Plane.HORIZONTAL) for (int y = floor + 1; y <= g + Math.min(water, 4); y++) {
            BlockPos n = new BlockPos(x + s.getStepX(), y, z + s.getStepZ());
            if (!Loaded.at(j.level, n)) break;
            var fluid = j.level.getFluidState(n);
            if (!fluid.isEmpty() && fill == AIR) j.level.scheduleTick(n, fluid.getType(), fluid.getType().getTickDelay(j.level));
        }
    }

    /** Whoever the rising ground swallowed is put on top of it. */
    private static void lift(Job j, ChunkPos p) {
        if (j.steps == 1) return;
        var box = new AABB(p.getMinBlockX(), j.level.getMinY(), p.getMinBlockZ(), p.getMaxBlockX() + 1, j.level.getMaxY(), p.getMaxBlockZ() + 1);
        for (Entity e : j.level.getEntitiesOfClass(Entity.class, box, e -> !e.noPhysics && !e.isPassenger() && !e.isSpectator() && !(e instanceof net.minecraft.world.entity.Display))) {
            int top = ground(j.level, e.getBlockX(), e.getBlockZ()) + 1;
            if (top <= e.getY() + .01 || top - e.getY() > 14 || j.level.noCollision(e, e.getBoundingBox().deflate(1e-3))) continue;
            e.teleportTo(e.getX(), top + .1, e.getZ()); e.resetFallDistance();
        }
    }

    /** Jobs that are done but whose broken trees still have to lose their leaves. */
    private static final List<Job> LEAVES = new ArrayList<>();
    /** Once the leaves know how far their trunk is, the lost ones go at once: Minecraft alone would take minutes. True when done. */
    private static boolean fade(Job j) {
        if (++j.ticks < 80) return false;
        for (int i = 0; i < 1500 && !j.leaves.isEmpty(); i++) {
            BlockPos p = BlockPos.of(j.leaves.removeLong(j.leaves.size() - 1));
            if (!Loaded.at(j.level, p)) continue;
            BlockState s = j.level.getBlockState(p);
            if (s.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock && s.getValue(net.minecraft.world.level.block.LeavesBlock.DISTANCE) == 7 && !s.getValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT)) j.level.setBlock(p, AIR, FLAGS);
        }
        return j.leaves.isEmpty();
    }

    static void clear() { JOBS.clear(); LEAVES.clear(); }
}
