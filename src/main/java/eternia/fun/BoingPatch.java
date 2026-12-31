package eternia.fun;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.level.ChunkEvent;

/**
 * A stair of giant bouncing mushrooms with a chest on the highest one and a Gobbler at the foot. It stands on open,
 * fairly flat land in about 1 of 110 new chunks (if the spot is good), always inside one chunk, so it never reaches into land not made yet.
 */
final class BoingPatch {
    private BoingPatch() {}
    static final int ONE_IN = 110;
    private static final ArrayDeque<long[]> FRESH = new ArrayDeque<>();

    /** Where each cap stands from the middle of its chunk, how high, how wide (half) and its colour. */
    private record Shroom(int x, int z, int up, int half, String color) {}
    private static final List<Shroom> SHROOMS = List.of(
        new Shroom(-5, 4, 0, 1, "red"), new Shroom(-5, -1, 4, 1, "blue"), new Shroom(-1, -5, 8, 1, "violet"), new Shroom(4, -2, 12, 2, "sun"), new Shroom(4, 5, 0, 1, "violet"));

    static void newChunk(ChunkEvent.Load e) {
        if (!e.isNewChunk() || !(e.getLevel() instanceof ServerLevel l) || l.dimension() != Level.OVERWORLD) return;
        var c = e.getChunk().getPos();
        if (new Random(l.getSeed() ^ c.x() * 341873128712L ^ c.z() * 132897987541L ^ 0xB0146L).nextInt(ONE_IN) != 0) return;
        synchronized (FRESH) { FRESH.add(new long[]{c.x(), c.z()}); }
    }

    static void tick(ServerLevel l) {
        long[] c; synchronized (FRESH) { c = FRESH.poll(); }
        if (c == null) return;
        int x = (int) (c[0] << 4) + 8, z = (int) (c[1] << 4) + 8;
        // It reaches into the chunks next door. Until they are made it waits, instead of making the server wait.
        if (!eternia.world.Loaded.area(l, new BlockPos(x - 16, 0, z - 16), new BlockPos(x + 16, 0, z + 16))) {
            synchronized (FRESH) { if (FRESH.size() < 512) FRESH.add(c); }
            return;
        }
        var middle = new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
        if (good(l, middle)) build(l, middle, c[0] * 31 + c[1]);
    }

    /** Natural, dry, open ground within three blocks of level, and nothing built there. */
    static boolean good(ServerLevel l, BlockPos middle) {
        for (int x = -7; x <= 7; x += 2) for (int z = -7; z <= 7; z += 2) {
            int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING, middle.getX() + x, middle.getZ() + z);
            var ground = l.getBlockState(new BlockPos(middle.getX() + x, y - 1, middle.getZ() + z));
            if (Math.abs(y - middle.getY()) > 3 || !ground.is(BlockTags.SUBSTRATE_OVERWORLD) && !ground.is(BlockTags.SAND) && !ground.is(Blocks.SNOW)) return false;
        }
        return true;
    }

    static boolean build(ServerLevel l, BlockPos middle, long seed) {
        if (middle.getY() + 18 > l.getMaxY()) return false;
        // The low caps lie on their own ground, one jump up. The rest measure from one height, so every bounce reaches the next.
        int base = middle.getY();
        for (var s : SHROOMS) {
            int x = middle.getX() + s.x, z = middle.getZ() + s.z, top = s.up == 0 ? l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) : base + s.up;
            for (int y = Math.min(l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), top); y < top; y++) set(l, new BlockPos(x, y, z), Fun.STEM.get());
            for (int dx = -s.half; dx <= s.half; dx++) for (int dz = -s.half; dz <= s.half; dz++)
                if (s.half < 2 || Math.abs(dx) + Math.abs(dz) < 4) set(l, new BlockPos(x + dx, top, z + dz), Fun.CAPS.get(s.color).get());
            if (s.half == 2) {
                var at = new BlockPos(x, top + 1, z);
                l.setBlock(at, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST), 2);
                if (l.getBlockEntity(at) instanceof RandomizableContainerBlockEntity chest) chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, Fun.id("fun/boing")), seed);
            }
        }
        int gx = middle.getX() - 2, gz = middle.getZ() + 6;
        var foot = new BlockPos(gx, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz), gz);
        l.setBlock(foot, Fun.GOBBLER.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), 2);
        return true;
    }

    private static void set(ServerLevel l, BlockPos at, Block b) { if (l.getBlockState(at).canBeReplaced() || l.getBlockState(at).is(BlockTags.LEAVES)) l.setBlock(at, b.defaultBlockState(), 2); }
}
