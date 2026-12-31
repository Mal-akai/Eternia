package eternia.world;

import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Admin-only sandbox for existing weather/disaster systems and the new flora. No arbitrary commands from the client. */
public final class NatureControl {
    private NatureControl(){}
    enum Action {
        REFRESH, SPRING,SUMMER,AUTUMN,WINTER, CLEAR,RAIN,THUNDER,
        CLIMATE_CLEAR,HEATWAVE,DROUGHT,LONG_WINTER,YEAR_WITHOUT_SUMMER,COLD_SNAP,DELUGE,
        LOCAL_COLD,LOCAL_HEAT,LOCAL_WET,LOCAL_DRY,LOCAL_CLEAR,
        SHAKE,SPLIT,SMASH,VOLCANO,WAKE,TORNADO,DUST,STOP,NATURAL,PROTECT,
        SUNPETAL,FROSTBELL,RAINREED,EMBERBLOOM,MOONWORT,SILVERFERN,GARDEN,SAMPLE,GROW,
        GEN_PREVIEW,GEN_MEADOW,GEN_DESERT,GEN_MARSH,GEN_TUNDRA,GEN_FOREST,GEN_RAISE,GEN_LOWER,GEN_LEVEL,
        GEN_PAUSE,GEN_RESUME,GEN_CANCEL,GEN_UNDO,GEN_DISCARD,METEOR,HERD,PREDATORS,GEN_BIOME_PLAINS,GEN_BIOME_FOREST,GEN_BIOME_DESERT,GEN_BIOME_SWAMP,GEN_BIOME_SNOWY_PLAINS
    }
    record View(int ticket,boolean open,String season,String climate,String soil,String influence,String ground,boolean natural,boolean protection,String notice) implements CustomPacketPayload {
        static final Type<View> TYPE=new Type<>(Identifier.fromNamespaceAndPath("eternia","nature_view"));
        public Type<View> type(){return TYPE;}
        static final StreamCodec<RegistryFriendlyByteBuf,View> CODEC=StreamCodec.of((b,v)->{
            b.writeInt(v.ticket);b.writeBoolean(v.open);b.writeUtf(v.season);b.writeUtf(v.climate);b.writeUtf(v.soil);
            b.writeUtf(v.influence);b.writeUtf(v.ground);b.writeBoolean(v.natural);b.writeBoolean(v.protection);b.writeUtf(v.notice);
        },b->new View(b.readInt(),b.readBoolean(),b.readUtf(256),b.readUtf(256),b.readUtf(256),b.readUtf(256),b.readUtf(256),b.readBoolean(),b.readBoolean(),b.readUtf(256)));
    }
    record Input(int ticket,int action,int magnitude,int radius,boolean confirmed) implements CustomPacketPayload {
        static final Type<Input> TYPE=new Type<>(Identifier.fromNamespaceAndPath("eternia","nature_input"));
        public Type<Input> type(){return TYPE;}
        static final StreamCodec<RegistryFriendlyByteBuf,Input> CODEC=StreamCodec.of((b,v)->{
            b.writeInt(v.ticket);b.writeVarInt(v.action);b.writeVarInt(v.magnitude);b.writeVarInt(v.radius);b.writeBoolean(v.confirmed);
        },b->new Input(b.readInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readBoolean()));
    }
    private record Session(int ticket,long last){}
    private static final Map<UUID,Session> SESSIONS=new HashMap<>();
    private record Target(BlockPos at,int radius){}
    private static final Map<UUID,Target> TARGETS=new HashMap<>();
    static boolean allowed(ServerPlayer p){return p.createCommandSourceStack().permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER) && p.level().dimension()==Level.OVERWORLD;}
    public static void register(IEventBus bus){
        GenesisBrush.register();
        bus.addListener((RegisterPayloadHandlersEvent e)->{
            var r=e.registrar("1");
            r.playToClient(View.TYPE,View.CODEC,(m,c)->NatureScreen.receive(m));
            r.playToServer(Input.TYPE,Input.CODEC,(m,c)->{if(c.player() instanceof ServerPlayer p) input(p,m);});
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e)->{for(String name: new String[]{"nature","genesis","genesisui"}) e.getDispatcher().register(Commands.literal(name)
            .requires(src->src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
            .executes(c->{var p=c.getSource().getPlayerOrException();if(!allowed(p)){c.getSource().sendFailure(Component.literal("Nature controls require an operator in the Overworld."));return 0;}open(p);return 1;}));});
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e)->{SESSIONS.remove(e.getEntity().getUUID());TARGETS.remove(e.getEntity().getUUID());});
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e)->{SESSIONS.clear();TARGETS.clear();});
    }
    static void open(ServerPlayer p){
        TARGETS.remove(p.getUUID());
        int ticket=p.getRandom().nextInt();
        SESSIONS.put(p.getUUID(),new Session(ticket,p.level().getGameTime()-10));
        PacketDistributor.sendToPlayer(p,view(p,ticket,true,"Choose a system to test."));
    }
    static View view(ServerPlayer p,int ticket,boolean open,String notice){
        ServerLevel l=p.level();BlockPos at=p.blockPosition();var st=Seasons.state(l);
        var climate=Disasters.climate(l);
        return new View(ticket,open,Seasons.describe(l,at).getString(),climate==Disasters.Climate.NONE?"No climate event":climate.title,
            String.format(java.util.Locale.ROOT,"Soil moisture %d%%  •  temperature %.2f",Math.round(SoilMoisture.read(l,at)*100),Seasons.temperature(l,at)),
            Seasons.influenceLine(l,at),Disasters.status(l,at).getString(),st.disasters,!st.wreckBuilds,notice);
    }
    static boolean danger(Action a){return switch(a){case SPLIT,SMASH,VOLCANO,WAKE,TORNADO,HEATWAVE,DROUGHT,LONG_WINTER,YEAR_WITHOUT_SUMMER,COLD_SNAP,DELUGE,GEN_MEADOW,GEN_DESERT,GEN_MARSH,GEN_TUNDRA,GEN_FOREST,GEN_RAISE,GEN_LOWER,GEN_LEVEL,GEN_UNDO,GEN_DISCARD,METEOR,HERD,PREDATORS,GEN_BIOME_PLAINS,GEN_BIOME_FOREST,GEN_BIOME_DESERT,GEN_BIOME_SWAMP,GEN_BIOME_SNOWY_PLAINS->true;default->false;};}
    private static void input(ServerPlayer p,Input in){
        if(!allowed(p))return;
        Session s=SESSIONS.get(p.getUUID());long now=p.level().getGameTime();
        if(s==null||in.ticket!=s.ticket||now-s.last<4||in.action<0||in.action>=Action.values().length||in.magnitude<1||in.magnitude>10||in.radius<16||in.radius>128)return;
        Action a=Action.values()[in.action];
        SESSIONS.put(p.getUUID(),new Session(s.ticket,now));
        if(danger(a)&&!in.confirmed){PacketDistributor.sendToPlayer(p,view(p,s.ticket,false,"Confirm terrain changes first."));return;}
        String result=act(p,a,in.magnitude,in.radius);
        PacketDistributor.sendToPlayer(p,view(p,s.ticket,false,result));
    }
    static void setSeason(ServerLevel l,Seasons.Season want){
        var st=Seasons.state(l);
        long old=Seasons.elapsed(l);
        st.offsetDays=Math.floorMod(want.ordinal()*Seasons.DAYS-Seasons.realDays(l),4L*Seasons.DAYS);
        long now=Seasons.elapsed(l);
        if(!st.climate.isEmpty())st.climateEnd+=now-old;
        st.lastSeason=Math.floorDiv(Seasons.day(l),Seasons.DAYS);
        st.setDirty();Seasons.sync(l,null);
    }
    static String key(ServerPlayer p){return "nature-test:"+p.getUUID();}
    /** Called only from the checked handler. Operations use the normal world engines. */
    static String act(ServerPlayer p,Action a,int magnitude,int radius){
        ServerLevel l=p.level();BlockPos at=p.blockPosition();var st=Seasons.state(l);
        switch(a){
            case REFRESH:return GenesisBrush.status(l);
            case GEN_PREVIEW:
                int r=Math.min(radius,64);
                BlockPos center=l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,at);
                TARGETS.put(p.getUUID(),new Target(center,r));
                return GenesisBrush.preview(p,center,r);
            case GEN_MEADOW,GEN_DESERT,GEN_MARSH,GEN_TUNDRA,GEN_FOREST,GEN_RAISE,GEN_LOWER,GEN_LEVEL,GEN_BIOME_PLAINS,GEN_BIOME_FOREST,GEN_BIOME_DESERT,GEN_BIOME_SWAMP,GEN_BIOME_SNOWY_PLAINS:
                Target target=TARGETS.get(p.getUUID());
                if(target==null||target.radius()!=Math.min(radius,64))return "Preview this radius first to lock the target.";
                if(!Loaded.at(l, target.at())||p.distanceToSqr(Vec3.atCenterOf(target.at()))>128*128)return "Return near the previewed area.";
                return GenesisBrush.start(p,target.at(),GenesisBrush.Brush.valueOf(a.name().substring(4)),radius,magnitude);
            case GEN_PAUSE,GEN_RESUME,GEN_CANCEL,GEN_UNDO,GEN_DISCARD:
                return GenesisBrush.control(p,a);
            case METEOR:return eternia.forging.Starfall.admin(p);
            case HERD,PREDATORS:return Wildlife.summon(p,a==Action.PREDATORS);
            case SPRING,SUMMER,AUTUMN,WINTER:
                setSeason(l,Seasons.Season.valueOf(a.name()));return "Season changed for the Overworld.";
            case CLEAR,RAIN,THUNDER:
                Disasters.weather(l,a.name().toLowerCase(java.util.Locale.ROOT)+" 600");return "Weather set for ten minutes.";
            case CLIMATE_CLEAR,HEATWAVE,DROUGHT,LONG_WINTER,YEAR_WITHOUT_SUMMER,COLD_SNAP,DELUGE:
                Disasters.begin(l,a==Action.CLIMATE_CLEAR?Disasters.Climate.NONE:Disasters.Climate.valueOf(a.name()));Seasons.sync(l,null);return "Climate event updated.";
            case LOCAL_COLD,LOCAL_HEAT,LOCAL_WET,LOCAL_DRY:
                float heat=a==Action.LOCAL_COLD?-1.3f:a==Action.LOCAL_HEAT?1f:0;
                float wet=a==Action.LOCAL_WET?.95f:a==Action.LOCAL_DRY?-.95f:0;
                Influences.sustain(l,key(p),"admin "+a.name().substring(6).toLowerCase(java.util.Locale.ROOT),at,radius,heat,wet,600_000L);
                Seasons.sync(l,null);return "Local influence set for ten minutes.";
            case LOCAL_CLEAR:
                Influences.remove(l,key(p));Seasons.sync(l,null);return "Only your test influence was removed.";
            case NATURAL:
                st.disasters=!st.disasters;st.setDirty();return st.disasters?"Random disasters enabled.":"Random disasters disabled.";
            case PROTECT:
                st.wreckBuilds=false;st.setDirty();return "Build protection enabled.";
            case STOP:
                Disasters.QUAKES.clear();Upheaval.clear();Volcanoes.stop(l);Twister.clear();Disasters.begin(l,Disasters.Climate.NONE);Disasters.weather(l,"clear 600");
                for(var player:l.players())PacketDistributor.sendToPlayer(player,new Quake(0,0));
                Influences.remove(l,key(p));Seasons.sync(l,null);return "Active disasters stopped. Terrain changes remain.";
            case SHAKE,SPLIT,SMASH,VOLCANO:
                if(Disasters.QUAKES.size()>=2)return "Two quakes are already active. Wait or stop them.";
                var fault=switch(a){case SHAKE->Disasters.Fault.NONE;case SPLIT->Disasters.Fault.SPLIT;case SMASH->Disasters.Fault.SMASH;default->Disasters.Fault.VOLCANO;};
                if(fault!=Disasters.Fault.NONE&&magnitude<3)return "Choose magnitude 3 or higher to reshape terrain.";
                Disasters.quake(l,at,magnitude,fault,true);return "Quake requested. Follow the foreshock warning.";
            case WAKE:
                var old=Volcanoes.nearest(l,at,400);var peak=old!=null?old.at:Disasters.peak(l,at,true);
                if(peak==null)return "No nearby mountain or volcano. Create a volcano first.";
                return Volcanoes.wake(l,old!=null?peak:peak.below(),Math.max(3,magnitude),20,true)!=null?"Volcano waking.":"Volcano could not be woken.";
            case TORNADO,DUST:
                Vec3 ahead=p.position().add(p.getLookAngle().multiply(1,0,1).normalize().scale(12));BlockPos q=BlockPos.containing(ahead);
                if(!Loaded.at(l, q))return "The target column is not loaded.";
                q=l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,q);
                Twister.start(p,Vec3.atBottomCenterOf(q),a==Action.DUST);return "Whirlwind requested ahead of you.";
            case SUNPETAL,FROSTBELL,RAINREED,EMBERBLOOM,MOONWORT,SILVERFERN:
                var kind=Flora.Kind.valueOf(a.name());var planted=Flora.sample(l,at,kind);
                return planted==null?"No nearby open natural soil. Move to a clearing.":kind.label+" planted at "+planted.getX()+", "+planted.getY()+", "+planted.getZ()+".";
            case GARDEN:
                int count=0;for(var k:Flora.Kind.values())if(Flora.sample(l,at,k)!=null)count++;
                return "Planted "+count+" of "+Flora.Kind.values().length+" mature samples.";
            case GROW:
                int tested=0;
                for(int dx=-8;dx<=8&&tested<32;dx++)for(int dz=-8;dz<=8&&tested<32;dz++){
                    var col=at.offset(dx,0,dz);if(!Loaded.at(l, col))continue;
                    var top=l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,col);
                    var plant=l.getBlockState(top);
                    if(plant.getBlock() instanceof Flora.WildPlant wild){
                        for(int i=0;i<6;i++){plant=l.getBlockState(top);if(plant.getBlock()!=wild)break;wild.randomTick(plant,l,top,l.getRandom());}
                        tested++;
                    }
                }
                return "Simulated growth on "+tested+" nearby plants.";
            case SAMPLE:
                for(int i=0;i<48;i++)Seasons.column(l,st,at.offset(Seasons.RNG.nextInt(33)-16,0,Seasons.RNG.nextInt(33)-16),l.isRaining());
                return "Ran 48 local seasonal column samples.";
        }
        return "Unknown test.";
    }
}
