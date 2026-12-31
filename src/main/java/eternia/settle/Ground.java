package eternia.settle;

import eternia.world.Loaded;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Whether a building fits somewhere. The same on both sides, so that the outline a player sees is honest. */
final class Ground {
    private Ground() {}
    /** The most that the ground may rise or fall under a building. */
    static final int SLOPE = 4;

    /** What nobody built: a builder may clear it away. */
    static boolean natural(BlockState s) {
        if (s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty()) return true;
        if (s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || s.is(BlockTags.DIRT) || s.is(BlockTags.SUBSTRATE_OVERWORLD) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.SNOW) || s.is(BlockTags.ICE)) return true;
        String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
        return s.is(Blocks.GRAVEL) || id.equals("sandstone") || id.equals("red_sandstone") || id.equals("terracotta") || id.equals("calcite") || s.is(Blocks.CLAY) || s.is(Blocks.DIRT_PATH) || s.is(Blocks.MOSS_BLOCK) || id.contains("mushroom") || id.endsWith("_ore") || s.is(Blocks.BEE_NEST) || s.is(Blocks.CACTUS) || s.is(Blocks.PUMPKIN) || s.is(Blocks.MELON) || s.is(Blocks.SUGAR_CANE) || s.is(Blocks.BAMBOO) || id.contains("vine") || s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty() && s.getFluidState().isEmpty() && (id.contains("bush") || id.contains("sapling") || id.contains("grass") || id.contains("fern") || id.contains("petals") || id.contains("litter") || s.getBlock() instanceof net.minecraft.world.level.block.VegetationBlock);
    }
    private static boolean open(BlockGetter l, BlockPos p) { var s = l.getBlockState(p); return s.getFluidState().isEmpty() && (s.isAir() || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.getCollisionShape(l, p).isEmpty()); }

    /** The ground a click means: below plants and snow. */
    static BlockPos under(Level l, BlockPos p) { var q = p; for (int i = 0; i < 6 && open(l, q); i++) q = q.below(); return q; }

    /** Why this building can't stand here, or null if it can. */
    static String refuse(Level l, Plans.Plan plan, BlockPos at, int turn) {
        var t = Settlement.turn(turn);
        BlockPos a = at.offset(plan.low().rotate(t)), b = at.offset(plan.high().rotate(t));
        if (!Loaded.area(l, a.offset(-1, 0, -1), b.offset(1, 0, 1)) || l.isOutsideBuildHeight(a) || l.isOutsideBuildHeight(b)) return "Too far away.";
        for (var c : plan.cells()) {
            var p = at.offset(c.at().rotate(t));
            var s = l.getBlockState(p);
            if (!s.getFluidState().isEmpty()) return "{-Water is in the way.} It needs **dry ground**.";
            if (!natural(s) || l.getBlockEntity(p) != null) return "**" + s.getBlock().getName().getString() + "** is in the way.";
            if (c.at().getY() != 0) continue;
            int down = 0, up = 0;
            while (down <= SLOPE && open(l, p.below(down))) down++;
            while (up <= SLOPE && !open(l, p.above(up + 1))) up++;
            if (down > SLOPE || up > SLOPE) return "{-The ground is too steep.}";
            if (!l.getFluidState(p.below(down)).isEmpty()) return "{-Water is in the way.} It needs **dry ground**.";
        }
        return null;
    }
    /** The clockwise turns that make a front face this way. */
    static int turn(Direction front) { return switch (front) { case WEST -> 1; case NORTH -> 2; case EAST -> 3; default -> 0; }; }

    static int top(Level l, int x, int z) { return l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1; }
}
