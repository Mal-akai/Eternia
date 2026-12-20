package eternia.dragonkind;

import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

/** One shared edit allowance per pulse. Target checks are strictly read-only. */
final class ElementalBreath {
    private final ServerLevel world;
    private final InfernoDragon dragon;
    private final String power;
    private final Vec3 from;
    private int edits;
    ElementalBreath(ServerLevel w,InfernoDragon d,String power,Vec3 eye){
        world=w;dragon=d;this.power=power;from=eye;
        edits=Ecology.cfg.breathTerrain&&Ecology.grief(w,d)?24:0;
    }
    Vec3 pulse(Vec3 dir,double range,int phase){
        var end=from.add(dir.scale(range));
        var stop=trace(end,true);
        if(edits>0&&!power.equals("gust")){
            Vec3 right=dir.cross(Math.abs(dir.y)>.98?new Vec3(1,0,0):new Vec3(0,1,0)).normalize();
            Vec3 up=right.cross(dir);
            double width=Combat.radius(range,dragon.getScale())*.62;
            for(int i=0;i<8&&edits>0;i++){
                double a=phase*.61+i*Math.PI*.25;
                trace(end.add(right.scale(width*Math.cos(a))).add(up.scale(width*Math.sin(a))),true);
            }
        }
        return stop;
    }
    void deposit(Vec3 end,Vec3 dir){
        if(edits<=0||!(power.equals("quake")||power.equals("frost")))return;
        for(int n=0;n<2&&edits>0;n++){
            var p=BlockPos.containing(end.subtract(dir.scale(.7)).add(world.getRandom().nextDouble()*4-2, power.equals("quake")?3:0,world.getRandom().nextDouble()*4-2));
            if(!Ecology.loaded(world,p)||!world.isEmptyBlock(p)||!world.getFluidState(p).isEmpty())continue;
            if(power.equals("frost")){
                for(int down=0;down<5&&Ecology.loaded(world,p.below())&&world.isEmptyBlock(p.below());down++)p=p.below();
                if(!Ecology.loaded(world,p)||!world.isEmptyBlock(p))continue;
            }
            var state=power.equals("quake")?(world.getRandom().nextBoolean()?Blocks.SAND:Blocks.GRAVEL).defaultBlockState():(world.getRandom().nextBoolean()?Blocks.SNOW_BLOCK:Blocks.SNOW).defaultBlockState();
            if(power.equals("frost")&&!state.canSurvive(world,p))continue;
            var snapshot=BlockSnapshot.create(world.dimension(),world,p);
            if(world.setBlock(p,state,2)){
                if(EventHooks.onBlockPlace(dragon,snapshot,Direction.UP))snapshot.restore();
                else{edits--;world.updateNeighborsAt(p,state.getBlock());if(power.equals("quake"))world.scheduleTick(p,state.getBlock(),2);}
            }
        }
    }
    boolean reaches(Vec3 to){return trace(to,false)==to;}
    private Vec3 trace(Vec3 to,boolean edit){
        return BlockGetter.traverseBlocks(from,to,new Ray(),(r,p)->r.visit(p,to,edit),r->to);
    }
    private final class Ray {
        int remaining=6;
        Vec3 visit(BlockPos p,Vec3 to,boolean edit){
            if(!Ecology.loaded(world,p))return Vec3.atCenterOf(p);
            var s=world.getBlockState(p);
            if(s.isAir())return null;
            var shape=s.getCollisionShape(world,p);
            var hit=shape.clip(from,to,p);
            if(hit==null&&!shape.isEmpty()&&!p.equals(BlockPos.containing(from)))return null;
            Vec3 stop=hit==null?Vec3.atCenterOf(p):hit.getLocation();
            if(s.hasBlockEntity()||s.getBlock() instanceof Ecology.Shell||s.getDestroySpeed(world,p)<0)
                return shape.isEmpty()?null:stop;
            boolean plants=s.is(BlockTags.LEAVES)||s.is(BlockTags.FLOWERS)||s.is(BlockTags.CROPS)
                ||s.is(BlockTags.SAPLINGS)||s.is(Blocks.SHORT_GRASS)||s.is(Blocks.TALL_GRASS)
                ||s.is(Blocks.VINE)||s.is(Blocks.FERN)||s.is(Blocks.MOSS_BLOCK)||s.is(Blocks.MOSS_CARPET);
            boolean rot=power.equals("decay"),cold=power.equals("frost"),storm=power.equals("lightning")||power.equals("thunder");
            boolean sun=power.equals("radiance"),earth=power.equals("quake");
            boolean breakable=earth&&(s.is(Blocks.SAND)||s.is(Blocks.RED_SAND)||s.is(Blocks.GRAVEL)||s.is(Blocks.CLAY))
                ||sun&&s.is(Blocks.COBWEB);
            int cost=0;
            if(sun&&(s.is(Blocks.GLASS)||s.is(Blocks.GLASS_PANE)))cost=1;
            if(storm){
                if(s.is(BlockTags.COPPER)||s.getBlock() instanceof WeatheringCopper
                    ||net.minecraft.world.item.HoneycombItem.WAX_OFF_BY_BLOCK.get().get(s.getBlock()) instanceof WeatheringCopper
                    ||s.getBlock()==Kit.block("lightning_rod"))cost=1;
                else if(s.is(Blocks.STONE)||s.is(Blocks.COBBLESTONE)||s.is(Blocks.STONE_BRICKS))cost=3;
            }else if(rot&&(plants||s.is(BlockTags.LOGS)||s.is(BlockTags.PLANKS)||s.is(BlockTags.DIRT)))cost=1;
            boolean ice=cold&&s.is(Blocks.WATER)&&s.getFluidState().isSource()
                &&Ecology.loaded(world,p.above())&&world.isEmptyBlock(p.above());
            boolean burn=edit&&edits>0&&power.equals("fire")&&(s.is(BlockTags.LOGS)
                ||s.isFlammable(world,p,hit==null?Direction.UP:hit.getDirection()));
            if(edit&&edits>0&&(breakable||burn||rot&&plants||ice||cold&&s.is(BlockTags.FIRE))){
                var at=p.immutable();
                if(s.canEntityDestroy(world,at,dragon)&&EventHooks.onEntityDestroyBlock(dragon,at,s)&&world.getBlockState(at)==s){
                    if(ice){
                        var snap=BlockSnapshot.create(world.dimension(),world,at);
                        if(world.setBlock(at,Blocks.FROSTED_ICE.defaultBlockState(),2)){
                            if(EventHooks.onBlockPlace(dragon,snap,Direction.UP))snap.restore();
                            else{
                                edits--;world.updateNeighborsAt(at,Blocks.FROSTED_ICE);
                                world.scheduleTick(at,Blocks.FROSTED_ICE,80+world.getRandom().nextInt(60));
                                return stop;
                            }
                        }
                    }else if(world.destroyBlock(at,false,dragon)){
                        edits--;
                        world.sendParticles(sun?ParticleTypes.END_ROD:earth?ParticleTypes.CRIT:burn?ParticleTypes.FLAME:rot?ParticleTypes.ASH:ParticleTypes.CLOUD,
                            at.getX()+.5,at.getY()+.5,at.getZ()+.5,5,.28,.32,.28,.035);
                        return null;
                    }
                }
            }
            if(shape.isEmpty())return null;
            if(cost>0&&remaining>=cost){remaining-=cost;return null;}
            return stop;
        }
    }
}
