package eternia.forging;

import eternia.text.Voice;
import eternia.artisans.PlayerPoints;
import eternia.text.Emphasis;
import eternia.vfx.SpellFx;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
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
import eternia.power.Vfx;

/** Short flights are transient. The deposited fragment cools by saved block ticks. Never excavate a build. */
public final class Starfall {
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("eternia");
    private static final IntegerProperty HEAT=IntegerProperty.create("heat",0,12);
    /** Ticks until a landed star is cold: the first step after 20, then eleven more. */
    private static final int COOLING=20+11*60;
    private static final DeferredBlock<Fragment> ROCK=BLOCKS.registerBlock("star_fragment",Fragment::new,
        ()->BlockBehaviour.Properties.of().strength(8f,24f).requiresCorrectToolForDrops()
            .sound(SoundType.DEEPSLATE).pushReaction(PushReaction.IMMOVEABLE)
            .noOcclusion().lightLevel(s->s.getValue(HEAT)>0?9+s.getValue(HEAT)/2:7));
    private record Flight(BlockPos target,long ends){}
    private static final int FALL=80;
    private static final Map<ServerLevel,Flight> FLIGHTS=new WeakHashMap<>();
    static void register(IEventBus bus){
        BLOCKS.register(bus);
        NeoForge.EVENT_BUS.addListener(Starfall::tick);
    }
    static boolean safe(ServerLevel l,BlockPos p){
        if(!eternia.world.Loaded.at(l, p)||p.getY()>=l.getMaxY()-1)return false;
        BlockState at=l.getBlockState(p),ground=l.getBlockState(p.below());
        if(!at.canBeReplaced()||!at.getFluidState().isEmpty())return false;   // grass and thin snow give way, flowers and torches do not
        return (ground.is(BlockTags.SUBSTRATE_OVERWORLD)||ground.is(BlockTags.SAND)||ground.is(BlockTags.BASE_STONE_OVERWORLD)
            ||ground.is(BlockTags.BADLANDS_TERRACOTTA)||ground.is(BlockTags.SNOW)||ground.is(Blocks.GRAVEL))
            &&eternia.world.Seasons.natural(l,p);
    }
    /** The direction from where this player stands, not from the player the star was aimed near. */
    private static String way(Vec3 from,BlockPos to){
        double dx=to.getX()+.5-from.x,dz=to.getZ()+.5-from.z;
        String ns=Math.abs(dz)*2<Math.abs(dx)?"":dz>0?"south":"north",ew=Math.abs(dx)*2<Math.abs(dz)?"":dx>0?"east":"west";
        return ns+ew;
    }
    /** The whole flight is one effect that waits at the landing place; {@link SpellFx#starPath} says where the star is. */
    private static void fall(ServerLevel l,BlockPos at){
        FLIGHTS.put(l,new Flight(at,l.getGameTime()+FALL));
        double a=l.getRandom().nextDouble()*Math.PI*2;
        SpellFx.spawn(l,Vec3.atCenterOf(at),SpellFx.FALLING_STAR,0xffffff,1,FALL,new Vec3(Math.cos(a),0,Math.sin(a)),0, -1);
    }
    /** For local pictures: a star falls here and three stones of different heat stand beside {@code stones}. */
    public static void film(ServerLevel l,BlockPos at,BlockPos stones){
        if(at!=null)fall(l,at);
        if(stones!=null)for(int i=0;i<3;i++)l.setBlock(stones.offset(i*2-2,0,0),ROCK.get().defaultBlockState().setValue(HEAT,new int[]{12,4,0}[i]),2);
    }
    /** True while this is a fallen star that still burns. */
    public static boolean hot(BlockState s){return s.is(ROCK.get())&&s.getValue(HEAT)>0;}
    /** Sends a star down 24 to 48 blocks from this player. False if one is already falling or there is no open natural ground. */
    static boolean launch(ServerLevel l,net.minecraft.server.level.ServerPlayer player){
        if(l.dimension()!=Level.OVERWORLD||FLIGHTS.get(l)!=null)return false;
        var rng=l.getRandom();
        for(int i=0;i<12;i++){
            int dx=rng.nextInt(97)-48,dz=rng.nextInt(97)-48;
            if(dx*dx+dz*dz<24*24||dx*dx+dz*dz>48*48)continue;
            var at=player.blockPosition().offset(dx,0,dz);
            if(!eternia.world.Loaded.at(l, at))continue;
            at=at.atY(l.getHeight(Heightmap.Types.MOTION_BLOCKING,at.getX(),at.getZ()));
            if(!safe(l,at))continue;
            fall(l,at);
            for(var p:l.players())if(p.distanceToSqr(Vec3.atCenterOf(at))<96*96)
                p.sendOverlayMessage(Emphasis.CHAT.of("A shooting star falls to the **"+way(p.position(),at)+"**!").withColor(0x93eeee));
            return true;
        }
        return false;
    }
    /** A star called down by an ability. */
    public static boolean call(net.minecraft.server.level.ServerPlayer p){return launch(p.level(),p);}
    /** Operator event: same flight, safety and impact path as a natural shooting star. */
    public static String admin(net.minecraft.server.level.ServerPlayer p){
        var l=p.level();
        if(l.dimension()!=Level.OVERWORLD||!p.createCommandSourceStack().permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))return "Operator only.";
        if(FLIGHTS.containsKey(l))return "A shooting star is already falling.";
        var rng=l.getRandom();
        for(int i=0;i<48;i++){
            int dx=rng.nextInt(65)-32,dz=rng.nextInt(65)-32;
            if(dx*dx+dz*dz<16*16||dx*dx+dz*dz>32*32)continue;
            var target=p.blockPosition().offset(dx,0,dz);
            if(!eternia.world.Loaded.at(l, target))continue;
            target=l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,target);
            if(!safe(l,target))continue;
            fall(l,target);
            return "Shooting star inbound at X "+target.getX()+" Z "+target.getZ()+".";
        }
        return "No safe meteor landing nearby; try open terrain.";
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
            if(!player.isSpectator())launch(l,player);
            return;
        }
        var at=f.target;long left=f.ends-now;
        if(left>0){
            if(left==26)l.playSound(null,at,SoundEvents.TRIDENT_RIPTIDE_3.value(),SoundSource.AMBIENT,5f,.5f);
            return;
        }
        FLIGHTS.remove(l);
        if(!safe(l,at)||!l.setBlockAndUpdate(at,ROCK.get().defaultBlockState().setValue(HEAT,12)))return;
        l.scheduleTick(at,ROCK.get(),20);
        l.playSound(null,at,SoundEvents.LIGHTNING_BOLT_THUNDER,SoundSource.AMBIENT,4f,1.6f);
        l.playSound(null,at,SoundEvents.GENERIC_EXPLODE.value(),SoundSource.AMBIENT,4f,.6f);
        SpellFx.spawn(l,Vec3.atCenterOf(at),SpellFx.STAR_IMPACT,0xffffff,1,COOLING,null,0, -1);
        for(var p:l.players()){
            double near=1-Math.sqrt(p.distanceToSqr(Vec3.atCenterOf(at)))/72;
            if(near>0)eternia.world.Disasters.shake(p,(float)(.4+1.4*near),24);
        }
        for(var p:l.players())if(p.distanceToSqr(Vec3.atCenterOf(at))<96*96)
            Voice.WORLD.say("A star has fallen", "**Stardust** at **X "+at.getX()+", Z "+at.getZ()+"**. {-It burns for 34 seconds}: wait, then mine it with an **iron pickaxe**.").to(p);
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
                    p.sendOverlayMessage(Emphasis.CHAT.of("{-Too much Mana! Move away from the star.}"));
                    p.hurtServer(l,l.damageSources().magic(),Math.min(4f,(dose-spare)*.25f));
                }else p.sendOverlayMessage(Component.literal("Absorbing Mana • "+(spare-dose)+" capacity left").withColor(0x83f3ed));
            }
            l.setBlockAndUpdate(pos,state.setValue(HEAT,heat-1));
            if(heat>1)l.scheduleTick(pos,this,60);else eternia.science.Research.star(l,pos);
        }
    }
}
