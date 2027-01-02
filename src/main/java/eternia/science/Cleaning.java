package eternia.science;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** What is left of bombs in the land, for whoever heals it: fallout and Mana voids. */
public final class Cleaning {
    private Cleaning() {}
    private static boolean near(BlockPos a, double x, double z, double r) { double dx = a.getX() - x, dz = a.getZ() - z; return dx * dx + dz * dz < r * r; }
    /** For the launch test: some fallout, and how much there is. */
    public static void soil(ServerLevel l, BlockPos at) { Atom.of(l).fallout(at, 30, 5, l.getGameTime()); }
    public static double dirty(ServerLevel l, BlockPos at) { return Atom.of(l).open(l, net.minecraft.world.phys.Vec3.atCenterOf(at)); }
    /** Takes away fallout and voids that began inside this circle, or up to 16 blocks from it. Returns how many. */
    public static int done(ServerLevel l, BlockPos at, int r) {
        int n = Atom.of(l).clean(z -> near(at, z.at().getX(), z.at().getZ(), r + 16)); var v = Voids.of(l); int before = v.holes.size();
        if (v.holes.removeIf(h -> near(at, h.x, h.z, r + 16))) v.setDirty();
        return n + before - v.holes.size();
    }
}
