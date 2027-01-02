package eternia.settle;

import java.util.Arrays;
import java.util.PriorityQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Trodden ways from every door to the banner. They cost nothing, go round buildings, and join a way that is already there. */
final class Paths {
    private Paths() {}
    private static final int REACH = 64, WIDE = REACH * 2 + 1;

    /** Treads the way for a building that was just finished. */
    static void tread(ServerLevel l, Settlement s, Settlement.Site x) {
        var door = x.world(new BlockPos(0, 0, 1)); int bx = s.banner.getX(), bz = s.banner.getZ();
        if (Math.abs(door.getX() - bx) >= REACH || Math.abs(door.getZ() - bz) >= REACH) return;
        if (!eternia.world.Loaded.area(l, new BlockPos(Math.min(bx, door.getX()) - 16, 0, Math.min(bz, door.getZ()) - 16), new BlockPos(Math.max(bx, door.getX()) + 16, 0, Math.max(bz, door.getZ()) + 16))) return;
        var shut = new boolean[WIDE * WIDE];
        for (var o : s.sites) { var p = s.plan(o); var a = o.world(p.low()); var b = o.world(p.high());
            for (int i = Math.min(a.getX(), b.getX()); i <= Math.max(a.getX(), b.getX()); i++) for (int j = Math.min(a.getZ(), b.getZ()); j <= Math.max(a.getZ(), b.getZ()); j++) { int k = key(i - bx, j - bz); if (k >= 0) shut[k] = true; } }
        int from = key(door.getX() - bx, door.getZ() - bz), to = key(0, 0);
        var cost = new int[WIDE * WIDE]; var back = new int[WIDE * WIDE]; Arrays.fill(cost, Integer.MAX_VALUE); Arrays.fill(back, -1); shut[from] = false; shut[to] = false;
        var next = new PriorityQueue<int[]>((a, b) -> Integer.compare(a[0], b[0])); cost[from] = 0; next.add(new int[] {0, from});
        int west = Math.min(bx, door.getX()) - 14 - bx, east = Math.max(bx, door.getX()) + 14 - bx, north = Math.min(bz, door.getZ()) - 14 - bz, south = Math.max(bz, door.getZ()) + 14 - bz;
        while (!next.isEmpty()) {
            var n = next.poll(); int k = n[1]; if (k == to) break; if (n[0] > cost[k]) continue;
            int i = k % WIDE - REACH, j = k / WIDE - REACH, y = Ground.top(l, bx + i, bz + j);
            for (int d = 0; d < 4; d++) {
                int a = i + (d == 0 ? 1 : d == 1 ? -1 : 0), b = j + (d == 2 ? 1 : d == 3 ? -1 : 0), m = a < west || a > east || b < north || b > south ? -1 : key(a, b);
                if (m < 0 || shut[m]) continue;
                int up = Math.abs(Ground.top(l, bx + a, bz + b) - y); if (up > 1 && m != to) continue;
                var there = new BlockPos(bx + a, Ground.top(l, bx + a, bz + b), bz + b);
                int c = n[0] + (l.getBlockState(there).is(Blocks.DIRT_PATH) ? 2 : 5 + (there.hashCode() & 3)) + up * 6;
                if (c < cost[m]) { cost[m] = c; back[m] = k; next.add(new int[] {c, m}); }
            }
        }
        if (back[to] < 0) return;
        var r = l.getRandom();
        for (int k = back[to]; k >= 0; k = back[k]) {
            int i = k % WIDE - REACH, j = k / WIDE - REACH;
            step(l, bx + i, bz + j);
            for (int d = 0; d < 4; d++) if (r.nextInt(5) < 2) { int m = key(i + (d == 0 ? 1 : d == 1 ? -1 : 0), j + (d == 2 ? 1 : d == 3 ? -1 : 0)); if (m >= 0 && !shut[m]) step(l, bx + m % WIDE - REACH, bz + m / WIDE - REACH); }
        }
    }
    private static int key(int i, int j) { return Math.abs(i) > REACH || Math.abs(j) > REACH ? -1 : (j + REACH) * WIDE + i + REACH; }
    private static void step(ServerLevel l, int x, int z) {
        var p = new BlockPos(x, Ground.top(l, x, z), z); var s = l.getBlockState(p);
        if (s.is(Blocks.SNOW)) { p = p.below(); s = l.getBlockState(p); }
        BlockState to = s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.PODZOL) || s.is(Blocks.MYCELIUM) || s.is(Blocks.DIRT) ? Blocks.DIRT_PATH.defaultBlockState()
            : s.is(Blocks.SAND) ? Blocks.SANDSTONE.defaultBlockState() : s.is(Blocks.RED_SAND) ? Blocks.RED_SANDSTONE.defaultBlockState() : null;
        var over = l.getBlockState(p.above());
        if (to == null || !over.isAir() && (!over.canBeReplaced() || !over.getFluidState().isEmpty())) return;
        if (!over.isAir()) l.setBlock(p.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        l.setBlock(p, to, Block.UPDATE_ALL);
    }
}
