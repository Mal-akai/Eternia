package eternia.statue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A plinth and the two blocks over it, where the hero stands (drawn by client/StatueRenderer) or a sheet still hides them. */
public final class StatueBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Hero.Material> MATERIAL = EnumProperty.create("material", Hero.Material.class);
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
    public static final BooleanProperty VEILED = BooleanProperty.create("veiled");
    private static final VoxelShape FOOT = net.minecraft.world.phys.shapes.Shapes.or(box(0, 0, 0, 16, 3, 16), box(2, 3, 2, 14, 13, 14), box(1, 13, 1, 15, 16, 15)), BODY = box(3, 0, 3, 13, 16, 13);
    StatueBlock(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(MATERIAL, Hero.Material.STONE).setValue(PART, 0).setValue(VEILED, false)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, MATERIAL, PART, VEILED); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos at, CollisionContext c) { return s.getValue(PART) == 0 ? FOOT : BODY; }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    @Override protected BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }
    @Override public BlockEntity newBlockEntity(BlockPos at, BlockState s) { return s.getValue(PART) == 0 ? new StatueEntity(at, s) : null; }

    /** The plinth of the statue this block belongs to. */
    static BlockPos foot(BlockState s, BlockPos at) { return at.below(s.getValue(PART)); }
    static StatueEntity entity(BlockGetter l, BlockPos at) { var s = l.getBlockState(at); return s.getBlock() instanceof StatueBlock && l.getBlockEntity(foot(s, at)) instanceof StatueEntity e ? e : null; }

    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
        for (int i = 1; i <= 2; i++) if (!c.getLevel().getBlockState(c.getClickedPos().above(i)).canBeReplaced(c) || c.getLevel().isOutsideBuildHeight(c.getClickedPos().above(i))) return null;
        return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
    }
    @Override public void setPlacedBy(Level l, BlockPos at, BlockState s, LivingEntity by, ItemStack item) {
        for (int i = 1; i <= 2; i++) l.setBlock(at.above(i), s.setValue(PART, i), UPDATE_ALL);
        if (by instanceof Player p && !l.isClientSide() && l.getBlockEntity(at) instanceof StatueEntity e) e.placed(p.getUUID());
    }
    /** All three or none. */
    @Override protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos at, Direction to, BlockPos next, BlockState n, RandomSource r) {
        int part = s.getValue(PART), want = to == Direction.UP ? part + 1 : to == Direction.DOWN ? part - 1 : -1;
        return want < 0 || want > 2 || n.is(this) && n.getValue(PART) == want ? s : Blocks.AIR.defaultBlockState();
    }
    @Override public BlockState playerWillDestroy(Level l, BlockPos at, BlockState s, Player p) {
        if (!l.isClientSide() && !p.isCreative() && entity(l, at) instanceof StatueEntity e && !e.city()) popResource(l, foot(s, at), Statues.item(e.hero()));
        return super.playerWillDestroy(l, at, s, p);
    }
    @Override protected ItemStack getCloneItemStack(LevelReader l, BlockPos at, BlockState s, boolean data) { var e = entity(l, at); return e == null || e.hero() == null ? super.getCloneItemStack(l, at, s, data) : Statues.item(e.hero()); }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p && entity(l, at) instanceof StatueEntity e) Statues.read(p, e);
        return InteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useItemOn(ItemStack x, BlockState s, Level l, BlockPos at, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(x.getItem() instanceof net.minecraft.world.item.BlockItem b && b.getBlock().defaultBlockState().is(net.minecraft.tags.BlockTags.FLOWERS)) || s.getValue(VEILED)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (player instanceof ServerPlayer p && entity(l, at) instanceof StatueEntity e) Statues.flower(p, e, x);
        return InteractionResult.SUCCESS;
    }
}
