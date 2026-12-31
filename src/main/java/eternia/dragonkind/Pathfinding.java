package eternia.dragonkind;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.FlyNodeEvaluator;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/**
 * The game's own path search, for bodies hundreds of blocks big. For every step it looks at all the blocks the body would
 * fill, and at the 26 round each, so it judged the same block hundreds of times. These judge each block once per search
 * and find the same routes.
 */
final class Pathfinding {
    private Pathfinding() {}

    static FlyingPathNavigation air(Mob mob, Level level) {
        return new FlyingPathNavigation(mob, level) {
            @Override protected PathFinder createPathFinder(int most) { nodeEvaluator = new Air(); return new PathFinder(nodeEvaluator, most); }
        };
    }
    static GroundPathNavigation land(Mob mob, Level level) {
        return new GroundPathNavigation(mob, level) {
            @Override protected PathFinder createPathFinder(int most) { nodeEvaluator = new Land(); return new PathFinder(nodeEvaluator, most); }
        };
    }

    private static final class Air extends FlyNodeEvaluator {
        private final Long2ObjectOpenHashMap<PathType> seen = new Long2ObjectOpenHashMap<>();
        @Override public PathType getPathType(PathfindingContext in, int x, int y, int z) {
            var known = seen.get(BlockPos.asLong(x, y, z));
            if (known == null) seen.put(BlockPos.asLong(x, y, z), known = super.getPathType(in, x, y, z));
            return known;
        }
        @Override public void done() { seen.clear(); super.done(); }
    }
    private static final class Land extends WalkNodeEvaluator {
        private final Long2ObjectOpenHashMap<PathType> seen = new Long2ObjectOpenHashMap<>();
        @Override public PathType getPathType(PathfindingContext in, int x, int y, int z) {
            var known = seen.get(BlockPos.asLong(x, y, z));
            if (known == null) seen.put(BlockPos.asLong(x, y, z), known = super.getPathType(in, x, y, z));
            return known;
        }
        @Override public void done() { seen.clear(); super.done(); }
    }
}
