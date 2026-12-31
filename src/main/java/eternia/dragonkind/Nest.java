package eternia.dragonkind;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;

/** Operator-only prototype encounter. Never excavates, forces chunks or replaces blocks. */
final class Nest {
    static String create(ServerLevel world, BlockPos center, Profiles.Species profile, boolean den) {
        int radius=den?12:10;
        var rim=new ArrayList<BlockPos>();
        var lining=new ArrayList<BlockPos>();
        var spires=new ArrayList<BlockPos>();
        // Preflight every position before spawning or placing anything.
        for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++){
            int squared=x*x+z*z;
            if(squared>radius*radius)continue;
            var pos=center.offset(x,0,z);
            if(!eternia.world.Loaded.column(world, pos)||!world.getWorldBorder().isWithinBounds(pos)||world.isOutsideBuildHeight(pos))return "ERROR: Nest area not loaded or outside bounds";
            // Leave two opposing gates. The centre and approach lane stay clear.
            if(Math.abs(x)<3||squared<25)continue;
            double distance=Math.sqrt(squared);
            double angle=Math.atan2(z,x);
            double edge=radius-1.1+.7*Math.cos(5*angle);
            boolean outer=Math.abs(distance-edge)<.82;
            boolean inner=!den&&distance<edge-1&&distance>=5.8&&Math.cos(4*angle)>.05;
            if(!outer&&!inner)continue;
            int height=outer?1+(int)((den?5:2)*Math.pow(.5+.5*Math.cos(8*angle),3)):1;
            if(!world.getBlockState(pos.below()).isFaceSturdy(world,pos.below(),Direction.UP))
                return "ERROR: Habitat needs a solid floor under its walls";
            for(int y=0;y<height;y++){
                var at=pos.above(y);
                if(world.isOutsideBuildHeight(at)||!world.isEmptyBlock(at))return "ERROR: Habitat obstructed";
                if(inner)lining.add(at);
                else if(y>0&&y==height-1)spires.add(at);
                else rim.add(at);
            }
        }
        var parent=Engine.spawn(world,Vec3.atBottomCenterOf(center).add(0,1,0),profile,den?3:2,null);
        if(parent==null)return "ERROR: Dragon spawn obstructed";
        BlockState shell=switch(profile.power()){
            case "frost" -> Blocks.PACKED_ICE.defaultBlockState();
            case "gust" -> Blocks.AMETHYST_BLOCK.defaultBlockState();
            case "decay" -> Blocks.BLACKSTONE.defaultBlockState();
            default -> Blocks.BASALT.defaultBlockState();
        };
        for(var pos:rim)if(world.isEmptyBlock(pos))world.setBlockAndUpdate(pos,shell);
        BlockState accent=switch(profile.power()){
            case "frost" -> Blocks.BLUE_ICE.defaultBlockState();
            case "gust" -> Blocks.CALCITE.defaultBlockState();
            case "decay" -> Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
            default -> Blocks.RED_NETHER_BRICKS.defaultBlockState();
        };
        for(var pos:spires)if(world.isEmptyBlock(pos))world.setBlockAndUpdate(pos,accent);
        for(var pos:lining)if(world.isEmptyBlock(pos))world.setBlockAndUpdate(pos,Blocks.ROOTED_DIRT.defaultBlockState());
        if(!den){
            var young=Engine.spawn(world,Vec3.atBottomCenterOf(center.offset(0,1,6)),profile,0,null);
            if(young!=null)parent.adopt(young);
        }
        return den?"Den arena placed • Elder dragon • no rewards":"Sheltered nest placed • Prime and Wyrmling if space permits • no rewards";
    }
}
