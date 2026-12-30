package eternia.science;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** Like any magnet it has two poles: north (+, red) faces the way it was placed, south (−, white) faces back. */
final class BarMagnet extends Block {
    static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    BarMagnet(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    /** The south pole touches the block it was placed against; sneaking turns it round. */
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
        var d = c.getClickedFace();
        return defaultBlockState().setValue(FACING, c.isSecondaryUseActive() ? d.getOpposite() : d);
    }
    @Override protected void onPlace(BlockState s, Level l, BlockPos at, BlockState old, boolean moved) { l.scheduleTick(at, this, ManaField.STEP); }
    @Override protected void tick(BlockState s, ServerLevel l, BlockPos at, RandomSource r) {
        var iron = ManaField.iron(l, at, s.getValue(FACING).getOpposite(), ManaField.REACH);
        if (iron != null) ManaField.of(l).notice(iron, l.getGameTime());
        l.scheduleTick(at, this, ManaField.STEP);
    }
}
