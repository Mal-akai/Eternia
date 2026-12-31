package eternia.building;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

/** Public architecture and furnishings, independent of the capital world generator. */
public final class Building {
    private Building(){}
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("eternia");
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("eternia");
    private static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,"eternia");
    private static final Map<String,DeferredBlock<Block>> PARTS=new LinkedHashMap<>();
    public static void register(IEventBus bus){
        for(var entry:ArchitectureData.ALL){
            boolean full=entry.boxes().length==1&&java.util.Arrays.equals(entry.boxes()[0],new int[]{0,0,0,16,16,16});
            DeferredBlock<Block> b=BLOCKS.registerBlock(entry.id(),p->full?new Block(p):entry.rotate()?new TurningPiece(p,entry.boxes()):new Piece(p,entry.boxes()),()->{
                var props=BlockBehaviour.Properties.of().strength(entry.wood()?1.5f:2f,entry.wood()?3f:6f).sound(entry.wood()?SoundType.WOOD:SoundType.STONE).lightLevel(s->entry.light());
                return full?props:props.noOcclusion();
            });
            PARTS.put(entry.id(),b);ITEMS.registerSimpleBlockItem(b);
        }
        BLOCKS.register(bus);ITEMS.register(bus);
        TABS.register("architecture",()->CreativeModeTab.builder().title(Component.translatable("itemGroup.eternia.architecture"))
            .icon(()->new ItemStack(block("limestone_column"))).displayItems((p,out)->PARTS.values().forEach(b->out.accept(b.get()))).build());
        TABS.register(bus);
    }
    public static Block block(String id){
        var b=PARTS.get(id);if(b==null)throw new IllegalArgumentException("Unknown architecture piece "+id);
        return b.get();
    }
    public static BlockState facing(String id,Direction dir){return block(id).defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,dir);}
    private static VoxelShape shape(int[][] boxes,int turns){
        VoxelShape result=Shapes.empty();
        for(int[] b:boxes){
            int x=b[0],z=b[2],X=b[3],Z=b[5];
            for(int i=0;i<turns;i++){int tmp=x,other=X;x=16-Z;X=16-z;z=tmp;Z=other;}
            result=Shapes.or(result,Block.box(x,b[1],z,X,b[4],Z));
        }
        return result;
    }
    /** Tables, counters, crates and the like: solid, but nobody should stand on one. */
    public static boolean furniture(BlockState s,BlockGetter l,BlockPos at){return s.getBlock() instanceof Piece p&&p.form.max(Direction.Axis.Y)>.2&&!s.isCollisionShapeFullBlock(l,at);}
    private static class Piece extends Block{
        final VoxelShape form;
        Piece(Properties p,int[][] boxes){super(p);form=shape(boxes,0);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos at,CollisionContext c){return form;}
        /** By default only full cubes are in the way of a path: creatures would walk into every counter, planter and table until they gave up. */
        @Override protected boolean isPathfindable(BlockState s,net.minecraft.world.level.pathfinder.PathComputationType type){
            return type==net.minecraft.world.level.pathfinder.PathComputationType.LAND?form.max(Direction.Axis.Y)<=.2:super.isPathfindable(s,type);
        }
    }
    private static final class TurningPiece extends Piece{
        final Map<Direction,VoxelShape> forms;
        TurningPiece(Properties p,int[][] boxes){
            super(p,boxes);
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
            forms=Map.of(Direction.NORTH,form,Direction.EAST,shape(boxes,1),Direction.SOUTH,shape(boxes,2),Direction.WEST,shape(boxes,3));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BlockStateProperties.HORIZONTAL_FACING);}
        @Override public BlockState rotate(BlockState s,net.minecraft.world.level.block.Rotation way){return s.setValue(BlockStateProperties.HORIZONTAL_FACING,way.rotate(s.getValue(BlockStateProperties.HORIZONTAL_FACING)));}
        @Override public BlockState mirror(BlockState s,net.minecraft.world.level.block.Mirror way){return s.rotate(way.getRotation(s.getValue(BlockStateProperties.HORIZONTAL_FACING)));}
        @Override public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,c.getHorizontalDirection().getOpposite());}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos at,CollisionContext c){return forms.get(s.getValue(BlockStateProperties.HORIZONTAL_FACING));}
    }
}
