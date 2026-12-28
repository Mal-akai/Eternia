package eternia.forging;

import eternia.artisans.PlayerPoints;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.*;

/** Short flights are transient. The deposited fragment cools by saved block ticks. Never excavate a build. */
final class Starfall {
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("eternia");
    private static final IntegerProperty HEAT=IntegerProperty.create("heat",0,12);
    private static final DeferredBlock<Block> ROCK=BLOCKS.registerBlock("star_fragment",Fragment::new,
        ()->BlockBehaviour.Properties.of().strength(8f,24f).requiresCorrectToolForDrops()
            .sound(SoundType.DEEPSLATE).pushReaction(PushReaction.IMMOVEABLE));
    private record Flight(BlockPos target,long ends,int direction){}
    private static final Map<ServerLevel,Flight> FLIGHTS=new WeakHashMap<>();
    static void register(IEventBus bus){
        BLOCKS.register(bus);
        NeoForge.EVENT_BUS.addListener(Starfall::tick);
    }
    private static boolean safe(ServerLevel l,BlockPos p){
        if(!l.isLoaded(p)||p.getY()>=l.getMaxY()-1||!l.getBlockState(p).isAir())return false;
        BlockState ground=l.getBlockState(p.below());
        return ground.is(Blocks.STONE)||ground.is(Blocks.GRASS_BLOCK)||ground.is(Blocks.SAND)
            ||ground.is(Blocks.GRAVEL)||ground.is(Blocks.DIRT)||ground.is(Blocks.SNOW_BLOCK);
    }
    static void tick(LevelTickEvent.Post e){
        if(!(e.getLevel() instanceof ServerLevel l)||l.dimension()!=Level.OVERWORLD)return;
        long now=l.getGameTime();
        var f=FLIGHTS.get(l);
        if(f==null){
            if(now%600!=0||l.players().isEmpty()||!l.isDarkOutside()||l.isRaining())return;
            var rng=l.getRandom();
            if(rng.nextInt(8)!=0)return;
            var player=l.players().get(rng.nextInt(l.players().size()));
            if(player.isSpectator())return;
            for(int i=0;i<12;i++){
                int dx=rng.nextInt(97)-48,dz=rng.nextInt(97)-48;
                if(dx*dx+dz*dz<24*24||dx*dx+dz*dz>48*48)continue;
                var at=player.blockPosition().offset(dx,0,dz);
                if(!l.isLoaded(at))continue;
                at=at.atY(l.getHeight(Heightmap.Types.WORLD_SURFACE,at.getX(),at.getZ()));
                if(!safe(l,at))continue;
                FLIGHTS.put(l,new Flight(at,now+80,dx<0?-1:1));
                for(var p:l.players())if(p.distanceToSqr(Vec3.atCenterOf(at))<96*96)
                    p.sendOverlayMessage(Component.literal("A shooting star streaks "+(dz>0?"south":"north")+(dx>0?"east":"west")+"!").withColor(0x93eeee));
                break;
            }
            return;
        }
        var at=f.target;long left=f.ends-now;
        if(left>0){
            var v=Vec3.atCenterOf(at).add(-left*.75*f.direction,left*1.15,0);
            l.sendParticles(ParticleTypes.END_ROD,v.x,v.y,v.z,9,.24,.24,.24,.04);
            l.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,v.x,v.y,v.z,5,.4,.4,.4,.025);
            return;
        }
        FLIGHTS.remove(l);
        if(!safe(l,at)||!l.setBlockAndUpdate(at,ROCK.get().defaultBlockState().setValue(HEAT,12)))return;
        l.scheduleTick(at,ROCK.get(),20);
        l.playSound(null,at,SoundEvents.LIGHTNING_BOLT_THUNDER,SoundSource.AMBIENT,4f,1.6f);
        l.sendParticles(ParticleTypes.END_ROD,at.getX()+.5,at.getY()+1,at.getZ()+.5,65,.5,.5,.5,.25);
        for(var p:l.players())if(p.distanceToSqr(Vec3.atCenterOf(at))<96*96)
            p.sendSystemMessage(Component.literal("Star Metal landed near X "+at.getX()+", Z "+at.getZ()+". Fresh fragments radiate Mana.").withColor(0x96dddd));
    }
    static final class Fragment extends Block {
        Fragment(Properties p){super(p);}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(HEAT);}
        @Override protected void tick(BlockState state,ServerLevel l,BlockPos pos,RandomSource r){
            int heat=state.getValue(HEAT);
            if(heat<=0)return;
            var center=Vec3.atCenterOf(pos);
            l.sendParticles(ParticleTypes.END_ROD,center.x,center.y+.6,center.z,heat,.45,.35,.45,.03);
            for(var p:l.players()){
                if(!p.isAlive()||p.isCreative()||p.isSpectator()||p.distanceToSqr(center)>64)continue;
                int dose=heat+(p.distanceToSqr(center)<16?8:0);
                int spare=Math.max(0,PlayerPoints.manaMax(p)-PlayerPoints.mana(p));
                PlayerPoints.restoreMana(p,dose);
                if(dose>spare){
                    p.sendOverlayMessage(Component.literal("Magika oversaturation! Move away from the meteorite.").withColor(0xff986a));
                    p.hurtServer(l,l.damageSources().magic(),Math.min(4f,(dose-spare)*.25f));
                }else p.sendOverlayMessage(Component.literal("Absorbing Mana • "+(spare-dose)+" capacity left").withColor(0x83f3ed));
            }
            l.setBlockAndUpdate(pos,state.setValue(HEAT,heat-1));
            if(heat>1)l.scheduleTick(pos,this,60);
        }
    }
}
