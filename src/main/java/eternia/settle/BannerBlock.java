package eternia.settle;

import eternia.text.Voice;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The City Banner: planting it founds a settlement, and a click on it opens the city's page. The City Store works the same way. */
final class BannerBlock extends Block {
    private final boolean banner; private final VoxelShape shape;
    BannerBlock(Properties p, boolean banner) { super(p); this.banner = banner; shape = banner ? box(4, 0, 4, 12, 16, 12) : box(0, 0, 0, 16, 15, 16); registerDefaultState(defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.HORIZONTAL_FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, c.getHorizontalDirection().getOpposite()); }
    @Override protected BlockState rotate(BlockState s, net.minecraft.world.level.block.Rotation r) { return s.setValue(BlockStateProperties.HORIZONTAL_FACING, r.rotate(s.getValue(BlockStateProperties.HORIZONTAL_FACING))); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return shape; }

    @Override public void setPlacedBy(Level level, BlockPos at, BlockState s, LivingEntity by, ItemStack stack) {
        if (!banner || !(level instanceof ServerLevel l) || !(by instanceof ServerPlayer p)) return;
        String no = Desk.found(l, p, at); if (no == null) return;
        l.removeBlock(at, false);
        if (!p.isCreative()) p.getInventory().placeItemBackInInventory(new ItemStack(Settle.BANNER_ITEM.get()), net.minecraft.util.Prediction.SERVER_ONLY);
        Voice.CITY.line(no).to(p);
    }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos at, Player player, BlockHitResult hit) {
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        var town = Settlements.at(p.level(), at, 8);
        if (town == null) return InteractionResult.CONSUME;
        if (Trophies.give(p, town, p.getMainHandItem())) return InteractionResult.CONSUME;
        if (!banner && !p.isShiftKeyDown() && !town.ruined && town.friend(p.getUUID())) { int n = Desk.put(town, p.getMainHandItem()); if (n > 0) { Wand.say(p, "{+" + n + "} put in the City Store."); return InteractionResult.CONSUME; } }
        if (town.ruined || town.friend(p.getUUID())) Desk.open(p, town, banner || town.ruined ? "home" : "store");
        else Wand.say(p, "**" + town.name + "**, a " + town.stage().title().toLowerCase(java.util.Locale.ROOT) + " of **" + town.people.size() + "** led by **" + town.ownerName + "**");
        return InteractionResult.CONSUME;
    }
}
