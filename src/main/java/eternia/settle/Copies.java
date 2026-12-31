package eternia.settle;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** A player's own building as a drawing that the builders can repeat. Only what the City Store can pay for is copied. */
final class Copies {
    private Copies() {}
    static final int SIDE = 16, MOST = 6;

    /** Reads what stands between two corners. {@code front} is the side that shall face the street. */
    static CompoundTag draw(ServerLevel l, BlockPos a, BlockPos b, Direction front) {
        var low = BlockPos.min(a, b); var high = BlockPos.max(a, b);
        var back = switch (front) { case WEST -> Rotation.COUNTERCLOCKWISE_90; case NORTH -> Rotation.CLOCKWISE_180; case EAST -> Rotation.CLOCKWISE_90; default -> Rotation.NONE; };
        var cells = new LinkedHashMap<BlockPos, BlockState>(); BlockPos min = null, max = null;
        for (var p : BlockPos.betweenClosed(low, high)) {
            var q = p.subtract(low).rotate(back); min = min == null ? q : BlockPos.min(min, q); max = max == null ? q : BlockPos.max(max, q);
            var s = l.getBlockState(p); if (s.is(Settle.STORE.get()) || s.is(Settle.BANNER.get())) s = Blocks.AIR.defaultBlockState(); if (s.hasProperty(BlockStateProperties.WATERLOGGED)) s = s.setValue(BlockStateProperties.WATERLOGGED, false);
            if (!s.isAir() && Stuff.of(s) == null && !Ground.natural(s)) s = Blocks.AIR.defaultBlockState();
            if (Ground.natural(s) && Stuff.of(s) == null) { if (p.getY() == low.getY()) continue; s = Blocks.AIR.defaultBlockState(); }
            cells.put(q, s.rotate(back));
        }
        var palette = new HashMap<BlockState, Integer>(); var states = new ListTag(); var out = new CompoundTag(); var at = new long[cells.size()]; var what = new int[cells.size()]; int i = 0;
        var shift = new BlockPos(-(min.getX() + max.getX()) / 2, 0, -max.getZ());   // the middle of the front, on the ground
        for (var e : cells.entrySet()) {
            int n = palette.computeIfAbsent(e.getValue(), s -> { states.add(NbtUtils.writeBlockState(s)); return states.size() - 1; });
            at[i] = e.getKey().offset(shift).asLong(); what[i++] = n;
        }
        out.put("states", states); out.putLongArray("at", at); out.putIntArray("what", what);
        return out;
    }
    static Plans.Plan read(String id, CompoundTag t) {
        var states = t.getListOrEmpty("states").stream().map(x -> NbtUtils.readBlockState(net.minecraft.core.registries.BuiltInRegistries.BLOCK, (CompoundTag) x)).toList();
        long[] at = t.getLongArray("at").orElse(new long[0]); int[] what = t.getIntArray("what").orElse(new int[0]);
        Map<BlockPos, BlockState> cells = new HashMap<>(); BlockPos work = new BlockPos(0, 1, 0);
        for (int i = 0; i < at.length; i++) cells.put(BlockPos.of(at[i]), states.get(what[i]));
        // People stand somewhere free inside, as close to the middle as they can.
        double best = 1e9;
        for (var e : cells.entrySet()) { var p = e.getKey(); if (p.getY() < 1 || p.getY() > 2 || !e.getValue().isAir() || !cells.getOrDefault(p.above(), Blocks.STONE.defaultBlockState()).isAir() || cells.getOrDefault(p.below(), Blocks.AIR.defaultBlockState()).isAir()) continue; double d = Math.abs(p.getX()) + Math.abs(p.getZ() + 4); if (d < best) { best = d; work = p; } }
        return Plans.finish(id, cells, work);
    }
}
