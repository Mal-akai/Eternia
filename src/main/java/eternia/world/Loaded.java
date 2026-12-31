package eternia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Asks whether a place is really there. On a server {@code Level.isLoaded}, {@code hasChunk} and {@code hasChunkAt} already
 * say yes when a chunk is only wanted. Reading a block there then stops the whole server until the land is made, which
 * froze everyone for seconds when somebody flew or teleported into new land. Anything that looks around players by itself asks here.
 */
public final class Loaded {
    private Loaded() {}
    public static boolean at(Level l, BlockPos p) { return !l.isOutsideBuildHeight(p) && chunk(l, p.getX() >> 4, p.getZ() >> 4); }
    /** The same whatever the height, like {@code hasChunkAt}. */
    public static boolean column(Level l, BlockPos p) { return chunk(l, p.getX() >> 4, p.getZ() >> 4); }
    public static boolean chunk(Level l, int x, int z) { return l instanceof ServerLevel s ? s.getChunkSource().getChunkNow(x, z) != null : l.hasChunk(x, z); }
    /** The biome without waiting for the land: worked out from the world's own map where it is not made yet. */
    public static net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome(ServerLevel l, BlockPos p) {
        return area(l, p.offset(-4, 0, -4), p.offset(4, 0, 4)) ? l.getBiome(p) : l.getUncachedNoiseBiome(p.getX() >> 2, p.getY() >> 2, p.getZ() >> 2);
    }
    public static boolean area(Level l, BlockPos a, BlockPos b) {
        for (int x = Math.min(a.getX(), b.getX()) >> 4; x <= Math.max(a.getX(), b.getX()) >> 4; x++)
            for (int z = Math.min(a.getZ(), b.getZ()) >> 4; z <= Math.max(a.getZ(), b.getZ()) >> 4; z++) if (!chunk(l, x, z)) return false;
        return true;
    }
}
