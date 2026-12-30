package eternia.dragonkind;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Where dragons live, for the rest of the mod. */
public final class Dens {
    private Dens() {}
    /** Whether a dragon's den, finished or not, is this close: so far around its floor, below it and above it. */
    public static boolean near(ServerLevel l, BlockPos at, int wide, int below, int above) {
        for (BlockPos den : Territories.of(l).claims.values()) {
            int up = at.getY() - den.getY();
            double x = den.getX() - at.getX(), z = den.getZ() - at.getZ();
            if (x * x + z * z <= (double) wide * wide && up >= -below && up <= above) return true;
        }
        return false;
    }
}
