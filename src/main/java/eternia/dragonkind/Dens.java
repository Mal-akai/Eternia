package eternia.dragonkind;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Where dragons live, for the rest of the mod. */
public final class Dens {
    private Dens() {}
    /** Whether a dragon's den, finished or not, is this close. */
    public static boolean near(ServerLevel l, BlockPos at, int wide, int high) {
        for (BlockPos den : Territories.of(l).claims.values()) {
            double x = den.getX() - at.getX(), z = den.getZ() - at.getZ();
            if (x * x + z * z <= (double) wide * wide && Math.abs(den.getY() - at.getY()) <= high) return true;
        }
        return false;
    }
}
