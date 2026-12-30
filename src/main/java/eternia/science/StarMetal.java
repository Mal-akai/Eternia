package eternia.science;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A Block of Star Metal is its own south pole: it draws Mana from the land from the moment it is placed. */
final class StarMetal extends Block {
    StarMetal(Properties p) { super(p); }
    @Override protected void onPlace(BlockState s, Level level, BlockPos at, BlockState old, boolean moved) { if (level instanceof ServerLevel l && !old.is(this)) ManaField.of(l).notice(at, l.getGameTime()); }
    /** For blocks that lost their place in the ledger to lava, or were placed before this was here. */
    @Override protected void randomTick(BlockState s, ServerLevel l, BlockPos at, RandomSource r) { ManaField.of(l).notice(at, l.getGameTime()); }
}
