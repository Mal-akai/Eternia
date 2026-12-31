package eternia.land;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** An old standing stone that asks the land to change. Mana and a gift in place of megawatts. */
final class RiteStone extends Block {
    private static final VoxelShape SHAPE = net.minecraft.world.phys.shapes.Shapes.or(box(1, 0, 1, 15, 3, 15), box(4, 3, 5, 12, 16, 11));
    RiteStone(Properties p) { super(p); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos at, CollisionContext c) { return SHAPE; }
    @Override protected void onPlace(BlockState s, Level l, BlockPos at, BlockState old, boolean moved) { if (!old.is(this)) l.scheduleTick(at, this, 20); }
    @Override protected void tick(BlockState s, ServerLevel l, BlockPos at, RandomSource r) {
        l.scheduleTick(at, this, 20); if (Lands.elsewhere(l)) return; var w = Chronicle.of(l).work(at); if (!w.on) return;
        l.sendParticles(ParticleTypes.ENCHANT, at.getX() + .5, at.getY() + 1.7, at.getZ() + .5, 8, .3, .3, .3, .3);
        Lands.rite(l, at, w);
    }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos at, Player player, BlockHitResult hit) { if (player instanceof ServerPlayer p) Lands.open(p, at); return InteractionResult.SUCCESS; }
    @Override protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos at, boolean moved) { if (!l.getBlockState(at).is(this)) Lands.gone(l, at); super.affectNeighborsAfterRemoval(s, l, at, moved); }
}
