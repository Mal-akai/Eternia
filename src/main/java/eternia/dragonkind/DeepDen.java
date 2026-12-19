package eternia.dragonkind;

import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

final class DeepDen {
    private static final class Budget {long tick=-1;int edits,checks;}
    private static final WeakHashMap<ServerLevel,Budget> budgets=new WeakHashMap<>();
    static boolean supported(ServerLevel w){
        return w.dimension().equals(Level.OVERWORLD)&&w.getMinBuildHeight()<DenPlan.FLOOR-1;
    }
    private static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> ORES=
        net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c","ores"));
    static boolean ore(BlockState b){
        if(b.is(ORES)||b.is(Blocks.ANCIENT_DEBRIS)||b.is(Blocks.NETHER_QUARTZ_ORE)||b.is(Blocks.NETHER_GOLD_ORE))return true;
        var id=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b.getBlock());
        if(id.getNamespace().equals("minecraft"))return false;
        String path=id.getPath();
        return path.endsWith("_ore")||path.startsWith("ore_")||path.contains("_ore_")
            ||b.getTags().anyMatch(t->t.location().getPath().equals("ores")||t.location().getPath().startsWith("ores/"));
    }
    static boolean natural(BlockState b){
        return b.is(BlockTags.BASE_STONE_OVERWORLD)||b.is(BlockTags.DIRT)||b.is(BlockTags.SAND)
            ||b.is(Blocks.GRAVEL)||b.is(Blocks.CLAY)||b.is(Blocks.SNOW_BLOCK)||b.is(Blocks.SNOW)
            ||b.is(Blocks.SANDSTONE)||b.is(Blocks.DRIPSTONE_BLOCK)||b.is(Blocks.POINTED_DRIPSTONE)
            ||b.is(BlockTags.COAL_ORES)||b.is(BlockTags.IRON_ORES)||b.is(BlockTags.COPPER_ORES)
            ||b.is(BlockTags.GOLD_ORES)||b.is(BlockTags.REDSTONE_ORES)||b.is(BlockTags.LAPIS_ORES)
            ||b.is(BlockTags.DIAMOND_ORES)||b.is(BlockTags.EMERALD_ORES)||ore(b);
    }
    static boolean begin(ServerLevel w,InfernoDragon dragon,BlockPos mouth){
        if(!supported(w)||mouth.getY()-Burrow.DEPTH-1<=w.getMinBuildHeight()||!Ecology.grief(w,dragon))return false;
        var db=Territories.of(w);
        int first=w.random.nextInt(4);
        for(int i=0;i<4;i++){
            var dir=Direction.from2DDataValue((first+i)%4);
            var floor=mouth.relative(dir,Burrow.RUN).below(Burrow.DEPTH);
            if(!Ecology.loaded(w,floor)||db.near(floor,Ecology.cfg.denDistance)
                ||!w.getWorldBorder().isWithinBounds(floor.offset(16,0,16))
                ||!w.getWorldBorder().isWithinBounds(floor.offset(-16,0,-16))
                ||!w.getWorldBorder().isWithinBounds(mouth.offset(8,0,8))
                ||!w.getWorldBorder().isWithinBounds(mouth.offset(-8,0,-8)))continue;
            boolean ok=true;
            for(int x=0;x<=Burrow.RUN&&ok;x+=4){
                var foot=mouth.relative(dir,x).below(Hollow.drop(x));
                if(!Ecology.loaded(w,foot)){ok=false;break;}
                for(int y=0;y<10;y+=3){
                    var state=w.getBlockState(foot.above(y));
                    if(!state.getFluidState().isEmpty()||state.hasBlockEntity()||!state.isAir()&&!natural(state)){ok=false;break;}
                }
            }
            if(!ok)continue;
            for(int x=-12;x<=12&&ok;x+=6)for(int z=-12;z<=12;z+=6){
                var q=floor.offset(x,0,z);
                if(!Ecology.loaded(w,q)||!natural(w.getBlockState(q.below()))||
                   !natural(w.getBlockState(q.above(Burrow.HEIGHT)))){ok=false;break;}
            }
            if(!ok)continue;
            var l=dragon.life;
            l.hollow=true;l.mouth=mouth;l.den=floor;l.cursor=0;l.build=0;l.task="excavate";
            db.claims.put(dragon.getUUID(),floor);db.setDirty();
            dragon.home=mouth;return true;
        }
        return false;
    }
    static boolean slope(Brood l){
        if(l.mouth==null||l.den==null||l.mouth.getY()-l.den.getY()!=Burrow.DEPTH)return false;
        int x=Math.abs(l.mouth.getX()-l.den.getX()),z=Math.abs(l.mouth.getZ()-l.den.getZ());
        return (x==0||z==0)&&x+z==Burrow.RUN;
    }
    static int total(Brood l){return l.hollow?Hollow.TOTAL:slope(l)?Burrow.TOTAL:DenPlan.total(l.mouth.getY());}
    static boolean digging(Brood l){return l.mouth!=null&&l.den!=null&&l.cursor<total(l);}
    static BlockPos local(Brood l,int x,int y,int z){
        int dx=Integer.signum(l.den.getX()-l.mouth.getX()),dz=Integer.signum(l.den.getZ()-l.mouth.getZ());
        return l.mouth.offset(x*dx-z*dz,y,x*dz+z*dx);
    }
    static BlockPos ramp(InfernoDragon d,Brood l,boolean inward,int limit){
        int dx=Integer.signum(l.den.getX()-l.mouth.getX()),dz=Integer.signum(l.den.getZ()-l.mouth.getZ());
        double x=d.getX()-l.mouth.getX()-.5,z=d.getZ()-l.mouth.getZ()-.5;
        int along=(int)Math.round(x*dx+z*dz);
        if(inward&&d.getY()>=l.mouth.getY()-1&&(Math.abs(x*dz-z*dx)>5||along< -5||along>12))return l.mouth.above(3);
        if(!inward&&along<=3)return l.mouth.above(4);
        int next=Math.clamp(along+(inward?9:-9),0,limit);
        if(l.hollow){
            int y=Math.max(2,(int)Math.ceil(d.getBbWidth()*.42));
            return local(l,next,(next>=25?3:y)-Hollow.drop(next),0);
        }
        return local(l,next,3-Burrow.drop(next),0);
    }
    static BlockPos waypoint(InfernoDragon d,BlockPos to){
        var l=d.life;
        if(l.mouth==null||l.den==null)return to;
        if(slope(l)){
            if(to.closerToCenterThan(Vec3.atCenterOf(l.den),10))return ramp(d,l,true,Burrow.RUN);
            if(d.getY()<l.mouth.getY()&&d.distanceToSqr(Vec3.atCenterOf(l.den))<52*52)return ramp(d,l,false,Burrow.RUN);
            return to;
        }
        double x=d.getX()-l.mouth.getX()-.5,z=d.getZ()-l.mouth.getZ()-.5;
        if(to.getY()<l.mouth.getY()-10&&d.getY()>l.den.getY()+10&&x*x+z*z>4)
            return l.mouth.atY((int)Math.max(l.mouth.getY()+3,d.getY()));
        if(to.getY()>=l.mouth.getY()-10&&d.getY()<l.mouth.getY()+2)
            return x*x+z*z>4?l.mouth.atY((int)d.getY()+1):l.mouth.above(5);
        return to;
    }
    static void work(ServerLevel w,InfernoDragon d){
        var l=d.life;
        if(!digging(l)||!Ecology.cfg.breeding||d.getTarget()!=null||!d.isAlive()||!Ecology.grief(w,d))return;
        int top=l.mouth.getY(),total=total(l);
        boolean slope=slope(l);
        int front=Math.max(DenPlan.FLOOR+4,top+4-l.cursor/DenPlan.SMALL+3);
        if(l.cursor>=DenPlan.tunnel(top))front=DenPlan.FLOOR+DenPlan.HEIGHT+1;
        BlockPos goal=l.mouth.atY(front);
        l.task="excavate";
        if(slope){
            int head=l.hollow?Math.clamp(l.cursor/Hollow.SLICE-6,0,40):Math.min(Burrow.RUN,l.cursor/Burrow.SLICE);
            goal=ramp(d,l,true,Math.max(0,head-3));
            front=goal.getY();
            if(d.tickCount%10==0)Ecology.fly(w,d,goal,"excavate");
            if(!local(l,head,3-(l.hollow?Hollow.drop(head):Burrow.drop(head)),0).closerToCenterThan(d.position(),28))return;
        }else{
        Vec3 delta=Vec3.atBottomCenterOf(goal).subtract(d.position());
        if(delta.horizontalDistanceSqr()<4&&delta.y< -1.5){
            if(!d.isNoGravity())d.launch();
            d.getNavigation().stop();
            Vec3 drift=new Vec3(delta.x*.12,-.48,delta.z*.12);
            if(w.noCollision(d,d.getBoundingBox().move(drift)))d.setDeltaMovement(drift);
        }else if(d.tickCount%10==0){
            if(delta.horizontalDistanceSqr()>4&&d.getY()>top-2)goal=l.mouth.above(5);
            Ecology.fly(w,d,goal,"excavate");
        }
        if(!l.mouth.atY(front).closerToCenterThan(d.position(),30))return;
        }
        Budget b=budgets.computeIfAbsent(w,key->new Budget());
        if(b.tick!=w.getGameTime()){b.tick=w.getGameTime();b.edits=144;b.checks=700;}
        int seed=l.den.hashCode();
        Hoard theme=l.hollow?Hoard.of(d.art()):null;
        int edits=0,checks=0;
        while(l.cursor<total&&edits<64&&checks++<240&&b.edits>0&&b.checks>0){
            b.checks--;
            boolean pile=l.hollow&&l.cursor>=Hollow.VAULT;
            var c=l.hollow?Hollow.at(l.cursor,seed):slope?Burrow.at(l.cursor):DenPlan.at(top,l.cursor);
            if(c==null){l.cursor++;continue;}
            var pos=slope?local(l,c.x(),c.y(),c.z()):l.den.offset(c.x(),c.y(),c.z());
            if(!Ecology.loaded(w,pos))break;
            l.cursor++;
            var old=w.getBlockState(pos);
            if(pile){
                if(old.isAir()&&w.getBlockState(pos.below()).isSolid()&&Ecology.put(w,d,pos,
                    theme.choose(c.x()-40,c.y()+18,c.z(),seed,true))){edits++;b.edits--;}
                continue;
            }
            if(old.hasBlockEntity()||!old.getFluidState().isEmpty()||!natural(old)||old.getDestroySpeed(w,pos)<0
                ||!old.canEntityDestroy(w,pos,d)||!EventHooks.onEntityDestroyBlock(d,pos,old)||w.getBlockState(pos)!=old)continue;
            if(c.lining()){
                var metal=l.hollow?theme.choose(c.x()-40,c.y()+18,c.z(),seed,false):switch(DenPlan.metal(c.x()-(slope?Burrow.RUN:0),c.z(),c.y())){
                    case 0->Blocks.GOLD_BLOCK;case 1->Blocks.IRON_BLOCK;default->Blocks.COPPER_BLOCK;
                };
                var snapshot=BlockSnapshot.create(w.dimension(),w,pos);
                if(!w.setBlock(pos,metal.defaultBlockState(),2))continue;
                if(EventHooks.onBlockPlace(d,snapshot,Direction.UP)){snapshot.restore();continue;}
                w.updateNeighborsAt(pos,metal);
            }else if(!w.setBlock(pos,Blocks.AIR.defaultBlockState(),3))continue;
            edits++;b.edits--;
        }
        if(edits>0&&d.tickCount%16==0){
            w.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF,goal.getX()+.5,front-2,goal.getZ()+.5,12,3,.6,3,.08);
            d.playSound(net.minecraft.sounds.SoundEvents.DEEPSLATE_BREAK,1.3f,.75f);
        }
        if(l.cursor>=total){l.build=24;d.home=l.den;l.task="return";Ecology.fly(w,d,l.den.above(3),"return");}
    }
}
