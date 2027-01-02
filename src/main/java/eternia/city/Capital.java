package eternia.city;

import eternia.text.Voice;
import java.util.Set;
import eternia.building.Building;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** First capital district. All generation stays server-side and is journalled by column.
 * Existing worlds get an explicit disabled state: never silently overwrite their builds. */
public final class Capital {
    private Capital(){}
    static final String RESIDENT="eternia_capital_resident", BANKER="eternia_capital_banker";
    static final class State extends SavedData {
        static final SavedDataType<State> TYPE=new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia","capital"),State::new,CompoundTag.CODEC.xmap(State::load,State::save),null);
        boolean decided,enabled,ready,neighborhood;
        int layout=2;   // 1: the first Veyr, 192 blocks wide. 2: walls and quarters.
        int floor,cursor,residents;
        static State load(CompoundTag n){State s=new State();s.decided=n.getBooleanOr("decided",false);s.enabled=n.getBooleanOr("enabled",false);s.ready=n.getBooleanOr("ready",false);s.neighborhood=n.getBooleanOr("neighborhood",false);s.floor=n.getIntOr("floor",0);s.layout=n.getIntOr("layout",1);s.cursor=Math.clamp(n.getIntOr("cursor",0),0,CityPlan.COLUMNS);s.residents=Math.clamp(n.getIntOr("residents",0),0,CityPlan.LOTS);if(s.layout<2&&!s.ready){s.layout=2;s.cursor=s.residents=0;}return s;}   // a first Veyr that was never finished starts over as the new one
        CompoundTag save(){var n=new CompoundTag();n.putBoolean("decided",decided);n.putBoolean("enabled",enabled);n.putBoolean("ready",ready);n.putBoolean("neighborhood",neighborhood);n.putInt("floor",floor);n.putInt("cursor",cursor);n.putInt("residents",residents);n.putInt("layout",layout);return n;}
    }
    private static State state(ServerLevel l){return l.getServer().overworld().getDataStorage().computeIfAbsent(State.TYPE);}
    public static boolean generating(ServerLevel l){State s=state(l);return s.enabled&&!s.ready;}
    public static boolean ready(ServerLevel l){return state(l).ready;}
    public static boolean enabled(ServerLevel l){return state(l).enabled;}
    /** True where the walled city with its quarters stands, so that CityPlan describes what is there. False in worlds that still have the first Veyr. */
    public static boolean modern(ServerLevel l){return state(l).layout>1;}
    private static boolean within(State s,int x,int z){return s.layout>1?CityPlan.inside(x,z):CityPlan.First.inside(x,z);}
    /** The first block over the ground here, once the walled city is there; null before that. */
    public static BlockPos over(ServerLevel l,int x,int z){return ready(l)&&modern(l)?new BlockPos(x,floor(l)+grade(l,x,z)+1,z):null;}
    static int floor(ServerLevel l){return state(l).floor;}
    /** The height of the plaza. */
    public static int street(ServerLevel l){return state(l).floor;}
    /** In front of the Quiet Door, at the west end of the archive under the library. Null where the walled Veyr does not stand. */
    public static BlockPos quietDoor(ServerLevel l){return ready(l)&&modern(l)?new BlockPos(-27,floor(l)-11,28):null;}
    /** From the library's floor down the stairs, for a way that leads below. */
    public static java.util.List<BlockPos> archiveStairs(ServerLevel l){int y=floor(l);return java.util.List.of(new BlockPos(-5,y+1,20),new BlockPos(-5,y-11,33),new BlockPos(-9,y-11,31));}
    static int grade(ServerLevel l,int x,int z){return state(l).layout>1?CityPlan.grade(x,z):CityPlan.First.grade(x,z);}
    /** Inside one of the cities: Veyr, or Ordel far away from it. Nothing is broken, blown up or hunted there. */
    public static boolean zone(ServerLevel l,BlockPos p){return veyr(l,p)||eternia.margin.Margin.keeps(l,p)||eternia.city.town.Town.within(l,p);}
    private static boolean veyr(ServerLevel l,BlockPos p){
        if(l.dimension()!=Level.OVERWORLD||!CityPlan.inside(p.getX(),p.getZ()))return false;
        State s=state(l);return s.enabled&&within(s,p.getX(),p.getZ())&&p.getY()>=s.floor+(CityPlan.undercity(p.getX(),p.getZ())?-17:grade(l,p.getX(),p.getZ())-4);
    }
    public static boolean intersects(ServerLevel l,BlockPos p,int r){if(eternia.city.town.Town.near(l,p,r))return true;if(l.dimension()!=Level.OVERWORLD||!state(l).enabled)return false;int min=modern(l)?CityPlan.MIN:CityPlan.First.MIN,max=modern(l)?CityPlan.MAX:CityPlan.First.MAX;return p.getX()+r>=min&&p.getX()-r<=max&&p.getZ()+r>=min&&p.getZ()-r<=max;}
    public static boolean warm(ServerLevel l,BlockPos p){return l.dimension()==Level.OVERWORLD&&CityPlan.warm(p.getX(),p.getZ())&&state(l).enabled;}
    public static float warmth(ServerLevel l,BlockPos p){return l.dimension()==Level.OVERWORLD&&state(l).enabled?CityPlan.warmth(p.getX(),p.getZ()):0;}
    /** To the plaza, from any world. */
    public static void home(ServerPlayer p){stand(p,p.level().getServer().overworld());}
    /** Where people arrive, side by side: several who came together stood inside each other and saw nothing but a face. */
    private static final int[][] STAND={{0,0},{2,0},{-2,0},{4,0},{-4,0},{1,-2},{-1,-2},{3,-2},{-3,-2},{0,-4},{2,-4},{-2,-4},{4,-4},{-4,-4}};
    private static void stand(ServerPlayer p,ServerLevel l){
        double x=.5,y=state(l).floor+1,z=-7.5;
        l.getChunk(-1,-1);l.getChunk(0,-1);   // in land that is not there yet every spot looks like a hole, and everybody got the first one
        for(int[] s:STAND){
            var box=p.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(.5+s[0],y,-7.5+s[1]);
            if(l.players().stream().anyMatch(o->o!=p&&!o.isSpectator()&&o.getBoundingBox().intersects(box.inflate(.4)))||!l.noBlockCollision(p,box)||l.noBlockCollision(p,box.move(0,-.2,0)))continue;
            x=.5+s[0];z=-7.5+s[1];break;
        }
        p.teleportTo(l,x,y,z,Set.of(),180,0,false);   // the tower stands right behind them
    }
    public static boolean arrive(ServerPlayer p){
        ServerLevel l=p.level().getServer().overworld();State s=state(l);if(!s.ready)return false;
        home(p);
        seen(p);
        Voice.CITY.say("Welcome to Veyr!", "**Guild and bank:** west of the plaza. **Shops:** all around it. **Forge:** south. **Homes:** far west. **Palace:** straight ahead, north.").from("The city above Avalon").to(p);
        return true;
    }
    /** Without a bed, players wake up within 10 blocks of the plaza's middle, where the tower stands. Nobody can climb down from its roof. */
    static boolean offRoof(ServerPlayer p){
        ServerLevel l=p.level();if(p.getRespawnConfig()!=null||!veyr(l,p.blockPosition()))return false;
        int floor=state(l).floor;if(p.getY()<=floor+grade(l,p.getBlockX(),p.getBlockZ())+4)return false;
        stand(p,l);
        return true;
    }
    private static final String ARRIVED="eternia_capital_arrived";
    private static void seen(ServerPlayer p){var all=p.getPersistentData();var kept=all.getCompoundOrEmpty(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);kept.putBoolean(ARRIVED,true);all.put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG,kept);}
    /** Kept through death: whoever has been here respawns at their own bed. Before 0.19.1 the mark was lost with every death. */
    public static boolean arrived(ServerPlayer p){
        var all=p.getPersistentData();
        if(all.getBooleanOr(ARRIVED,false)){all.remove(ARRIVED);seen(p);}
        return all.getCompoundOrEmpty(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getBooleanOr(ARRIVED,false);
    }
    public static void register(){
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e)->{
            ServerLevel l=e.getServer().overworld();State s=state(l);
            if(s.decided)return;
            s.decided=true;
            // Game time is monotonic, unlike /time. Test worlds retain their pre-existing smoke fixtures.
            s.enabled=l.getGameTime()==0&&!Boolean.getBoolean("eternia.smoke");
            if(s.enabled){s.neighborhood=true;l.getChunk(0,0);s.floor=Math.clamp(l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,0,0),65,l.getMaxY()-48);}
            s.setDirty();
            if(Boolean.getBoolean("eternia.smoke"))smoke(l);
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e)->tick(e.getServer().overworld()));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent e)->{if(!e.isEndConquered()&&e.getEntity() instanceof ServerPlayer p)offRoof(p);});
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.PlayerTickEvent.Post e)->{
            if(!(e.getEntity() instanceof ServerPlayer p)||p.tickCount%20!=0||p.isSpectator()||arrived(p))return;
            if(p.level().dimension()==Level.OVERWORLD&&!eternia.creation.Creation.pending(p)&&ready(p.level()))arrive(p);
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e)->e.getDispatcher().register(Commands.literal("capital")
            .executes(c->{var l=c.getSource().getServer().overworld();var s=state(l);c.getSource().sendSuccess(()->Component.literal(!s.enabled?"Capital not enabled in this existing world.":s.ready?"Capital at 0, 0. Guild: -24,-8; guild mews: -24,-24; inn: -24,24; bakery: 24,-24; infirmary: 24,24; bank: -24,8; market: 24,-8; Gribble: 24,8; forge: 8,24. Archive stairs: -6,21."+(s.layout>1?" Palace: 0,-84. Manors: north-west and north-east. Homes: west of -48. Harbour: 95,0. Aquarium: 56,8. Theatre: -24,56. Gates: -128,0 and 0,128 and 128,0.":" This is the first Veyr. An operator can replace it: /capital rebuild"):"Capital generation: "+s.cursor+"/"+CityPlan.COLUMNS),false);return 1;})
            .then(Commands.literal("visit").requires(c->c.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)).executes(c->arrive(c.getSource().getPlayerOrException())?1:0))
            .then(Commands.literal("rebuild").requires(c->c.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))
                .executes(c->{c.getSource().sendSuccess(()->eternia.text.Emphasis.CHAT.of("This builds the **new walled Veyr** over the old one. {-Everything within 144 blocks of the tower is replaced}, builds and chests outside the old walls too. **Back up the world first**, then type **/capital rebuild confirm**."),false);return 1;})
                .then(Commands.literal("confirm").executes(c->{
                    var l=c.getSource().getServer().overworld();
                    if(!rebuild(l)){c.getSource().sendFailure(Component.literal("There is no finished capital in this world to rebuild."));return 0;}
                    c.getSource().sendSuccess(()->eternia.text.Emphasis.CHAT.of("**Veyr is being rebuilt.** It takes about a minute. /capital shows how far it is."),true);return 1;
                })))));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.EntityTickEvent.Post e)->{
            if(!(e.getEntity() instanceof AbstractVillager v)||v instanceof eternia.folk.Citizen c&&!c.slot.isEmpty()||!(v.level() instanceof ServerLevel l)||!v.entityTags().contains(RESIDENT)||v.tickCount%100!=0)return;   // citizens walk about
            var d=v.getPersistentData();int x=d.getIntOr("capital_home_x",v.getBlockX()),z=d.getIntOr("capital_home_z",v.getBlockZ());
            if(!veyr(l,v.blockPosition())||Math.abs(v.getBlockX()-x)>24||Math.abs(v.getBlockZ()-z)>24){
                var pos=new BlockPos(x,state(l).floor+grade(l,x,z)+1,z);if(l.dimension()==Level.OVERWORLD&&eternia.world.Loaded.at(l, pos))v.snapTo(x+.5,pos.getY(),z+.5,180,0);
            }
        });
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e)->{
            if(e.getLevel() instanceof ServerLevel l&&e.loadedFromDisk()&&stale(l,e.getEntity())){e.setCanceled(true);return;}
            if(e.getLevel() instanceof ServerLevel l&&!e.loadedFromDisk()&&e.getEntity().entityTags().contains(RESIDENT)&&modern(l))e.getEntity().addTag(SETTLED);
            if(e.getLevel() instanceof ServerLevel l&&e.getEntity().getType().getCategory()==MobCategory.MONSTER&&!eternia.maker.Quests.foe(e.getEntity())&&zone(l,e.getEntity().blockPosition()))e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent e)->{
            if(e.getEntity() instanceof ServerPlayer p&&(generating(p.level())&&zone(p.level(),p.blockPosition())||eternia.city.town.Town.rising(p.level(),p.blockPosition())))e.setCanceled(true);   // walls grow around whoever watches a rebuild
            else if(e.getEntity().level() instanceof ServerLevel l&&zone(l,e.getEntity().blockPosition())&&
                (e.getEntity().entityTags().contains(RESIDENT)||e.getEntity() instanceof ServerPlayer&&e.getSource().getEntity()!=null&&!eternia.maker.Quests.foe(e.getSource().getEntity())&&!eternia.combat.Spar.on(e.getSource().getEntity())))e.setCanceled(true);
            else if(e.getSource().getEntity() instanceof ServerPlayer p&&zone(p.level(),p.blockPosition())&&e.getEntity() instanceof ServerPlayer)e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.block.BreakBlockEvent e)->{
            if(e.getLevel() instanceof ServerLevel l&&zone(l,e.getPos())&&!e.getPlayer().isCreative()&&!(e.getState().getBlock() instanceof CropBlock))e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((BlockEvent.EntityPlaceEvent e)->{
            if(e.getLevel() instanceof ServerLevel l&&zone(l,e.getPos())&&!(e.getEntity() instanceof ServerPlayer p&&p.isCreative())&&!(e.getPlacedBlock().getBlock() instanceof CropBlock))e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.ExplosionEvent.Detonate e)->{
            if(e.getLevel() instanceof ServerLevel l)e.getAffectedBlocks().removeIf(p->zone(l,p));
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract e)->{
            if(e.getHand()!=InteractionHand.MAIN_HAND||!(e.getEntity() instanceof ServerPlayer p))return;
            if(e.getTarget() instanceof net.minecraft.world.entity.animal.wolf.Wolf w&&w.entityTags().contains(RESIDENT)){
                e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
                Voice.GUILD.say("The dogs are resting", "Lost your body? **Press <key.eternia.body>** and one of them goes out for it.").to(p);
                return;
            }
            if(!(e.getTarget() instanceof AbstractVillager v)||!v.entityTags().contains(RESIDENT)||v instanceof eternia.folk.Citizen)return;   // citizens speak for themselves
            if(v.entityTags().contains(BANKER)){e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);com.eternia.glory.shop.GloryShop.open(p);return;}
            if(v.getType()==EntityTypes.WANDERING_TRADER){
                long day=p.level().getGameTime()/24000;var data=v.getPersistentData();
                if(data.getLongOr("capital_stock_day",-1)!=day){v.getOffers().forEach(o->o.resetUses());data.putLong("capital_stock_day",day);}
                return;
            }
            e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
            p.sendSystemMessage(Component.literal(switch(CityPlan.lot(v.getBlockX(),v.getBlockZ())){
                case GUILD->"Registrar: Take a quest from the board behind me. Finish your first one and the Guild sends you a raven of your own. If you die out there, press O: our dogs fetch your things for 5 silver, or for bones.";
                case GUILD_YARD->"Kennel Keeper: The Guild's dogs can bring back your fallen gear. Press O to request a retrieval. The ravens carry your quests and rewards.";
                case INN->"Innkeeper: You are welcome to rest here. The upstairs rooms and common tables are open to travellers.";
                case BAKERY->"Baker: The city's farms supply our ovens. The market to the south has provisions for sale.";
                case INFIRMARY->"Healer: This is a quiet place to rest. The Codex explains remedies and resistances.";
                case FARM->"Farmer: You may harvest and replant the crops. Leave something growing for the next traveller.";
                case THEATRE->"Storyteller: Pull up a seat. There is always a story to tell about old Avalon.";
                case FORGE->"Master Smith: Use the alloy crucible first, then the smith's anvil, quench basin, finishing wheel and assembly table.";
                case LIBRARY->"Archivist: Open the Codex to learn about spells, skills, races and progression.";
                default->"Citizen: The beacon has stood here since the fall of Avalon. Stay close to the walls until you are ready.";
            }));
        });
    }
    /** Everyone who belongs to this Veyr carries this tag, so that a rebuilt city does not keep the people of the one before. */
    static final String SETTLED="eternia_capital_v2";
    private static boolean stale(ServerLevel l,net.minecraft.world.entity.Entity e){return e.entityTags().contains(RESIDENT)&&!e.entityTags().contains(SETTLED)&&modern(l);}
    static boolean rebuild(ServerLevel l){
        State s=state(l);if(!s.enabled||!s.ready)return false;
        s.layout=2;s.cursor=s.residents=0;s.ready=false;s.neighborhood=true;s.setDirty();
        var old=new java.util.ArrayList<net.minecraft.world.entity.Entity>();
        for(var e:l.getAllEntities())if(e.entityTags().contains(RESIDENT))old.add(e);
        old.forEach(net.minecraft.world.entity.Entity::discard);
        return true;
    }
    static void tick(ServerLevel l){
        State s=state(l);if(!s.enabled)return;
        if(s.ready){if(s.neighborhood&&l.getGameTime()%100==0)guildAnimals(l,s.floor);return;}
        // Nobody can play before Veyr stands, so it may take a good part of the tick. Land is asked for ahead and never waited for.
        long until=System.nanoTime()+Builders.budget(l.getServer(),8_000_000L,20_000_000L);
        if(s.cursor<CityPlan.COLUMNS){
            if(l.getServer().getTickCount()%20==0)for(int i=1;i<=Builders.ahead(l.getServer());i++)if(s.cursor+i*256<CityPlan.COLUMNS)Builders.ask(l,CityPlan.x(s.cursor+i*256)>>4,CityPlan.z(s.cursor+i*256)>>4);
            while(s.cursor<CityPlan.COLUMNS&&System.nanoTime()<until){
                int x=CityPlan.x(s.cursor),z=CityPlan.z(s.cursor);
                if(!Builders.there(l,x>>4,z>>4))break;
                do{x=CityPlan.x(s.cursor);z=CityPlan.z(s.cursor);column(l,s.floor,x,z);archive(l,s.floor,x,z);grotto(l,s.floor,x,z);s.cursor++;}while(s.cursor%256!=0&&System.nanoTime()<until);
                s.setDirty();
            }
            return;
        }
        while(s.residents<CityPlan.LOTS&&System.nanoTime()<until){
            int a=s.residents%CityPlan.TILES-CityPlan.TILES/2,b=s.residents/CityPlan.TILES-CityPlan.TILES/2;
            int x=a*16+8,z=b*16+8;
            if(CityPlan.inside(x,z)&&CityPlan.anchor(x,z)){if(!Builders.there(l,x>>4,z>>4))return;resident(l,s.floor,x,z);}
            s.residents++;s.setDirty();
        }
        if(s.residents<CityPlan.LOTS)return;
        s.ready=true;s.setDirty();
        for(var p:l.players())if(CityPlan.inside(p.getBlockX(),p.getBlockZ())&&!p.isSpectator())stand(p,l);
        var server=l.getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),"setworldspawn 0 "+(s.floor+1)+" -8");

    }
    static void set(ServerLevel l,int x,int y,int z,Block block){Builders.lay(l,new BlockPos(x,y,z),block.defaultBlockState());}
    static void column(ServerLevel l,int y,int x,int z){column(l,y,x,z,0,0);}
    static void column(ServerLevel l,int baseY,int logicalX,int logicalZ,int offsetX,int offsetZ){
        int x=logicalX+offsetX,z=logicalZ+offsetZ;
        int y=baseY+CityPlan.grade(logicalX,logicalZ);
        l.getChunk(x>>4,z>>4);
        if(CityPlan.lot(logicalX,logicalZ)==CityPlan.Lot.OUTSIDE){Quarters.outskirts(new Quarters.Pen(l,x,y,z,logicalX,logicalZ));return;}
        int surface=l.getHeight(Heightmap.Types.WORLD_SURFACE,x,z);
        for(int h=y+1;h<surface;h++)if(!l.getBlockState(new BlockPos(x,h,z)).is(Blocks.BEDROCK))set(l,x,h,z,Blocks.AIR);
        // Down to real ground: a felled tree or an overhang must not leave a hollow under the street.
        for(int h=y-1;h>l.getMinY()&&!Quarters.ground(l,new BlockPos(x,h,z));h--)set(l,x,h,z,Blocks.STONE);
        var lot=CityPlan.lot(logicalX,logicalZ);int a=CityPlan.local(logicalX),b=CityPlan.local(logicalZ);   // plain plot coordinates; buildings turn them further down
        boolean road=CityPlan.road(logicalX,logicalZ);
        var pen=new Quarters.Pen(l,x,y,z,logicalX,logicalZ);
        if(Quarters.draw(pen,lot,road))return;
        set(l,x,y,z,lot==CityPlan.Lot.PLAZA?Building.block((a+b)%4==0?"veyr_mosaic":"veyr_ashlar"):Blocks.GRASS_BLOCK);
        if(CityPlan.tower(logicalX,logicalZ)){
            // A narrow pale tower with a golden crown, ancient dark footing, and a functioning beacon.
            int d=Math.max(Math.abs(logicalX),Math.abs(logicalZ));
            for(int h=1;h<=32;h++){
                if(h<=2||d==3&&h<20||d==2&&h>=19&&h<28||d<=1&&h>=27)set(l,x,y+h,z,h<=2?Blocks.POLISHED_BLACKSTONE_BRICKS:h>=29?Building.block("veyr_frieze"):Building.block(h%7==0?"veyr_ashlar":"veyr_limestone"));
            }
            if(d<=1)set(l,x,y+32,z,Blocks.IRON_BLOCK);
            if(d==0)set(l,x,y+33,z,Blocks.BEACON);
            return;
        }
        if(lot==CityPlan.Lot.PLAZA){Quarters.plaza(pen);return;}
        if(lot==CityPlan.Lot.AQUARIUM){
            // Full-height glass tank enclosed on all six sides; a dry public viewing aisle.
            set(l,x,y,z,Building.block("veyr_mosaic"));
            if(a>=7&&a<=12&&b>=3&&b<=12){
                boolean rim=a==7||a==12||b==3||b==12;
                set(l,x,y,z,Blocks.PRISMARINE_BRICKS);
                for(int h=1;h<=5;h++)set(l,x,y+h,z,rim||h==5?Blocks.GLASS:Blocks.WATER);
                if(!rim&&(a+b)%4==0){set(l,x,y,z,Blocks.SEA_LANTERN);}
                if(!rim&&(a+b)%5==0)set(l,x,y+1,z,Blocks.TUBE_CORAL_BLOCK);
                else if(!rim&&(a+b)%3==0){set(l,x,y+1,z,Blocks.KELP_PLANT);set(l,x,y+2,z,Blocks.KELP);}
            }else{
                if(a==4&&(b==4||b==11))set(l,x,y+1,z,Building.block("ivory_settee"));
                if(a==5&&b==8){set(l,x,y+1,z,Building.block("stone_planter"));plant(l,x,y+2,z,"monstera");}
                if(a==3&&(b==3||b==12))for(int h=1;h<=5;h++)set(l,x,y+h,z,Building.block("limestone_column"));
            }
            set(l,x,y+6,z,Building.block("veyr_frieze"));
            if(a<7&&a>=3&&b>=3&&b<=12&&(a+b)%3!=0)set(l,x,y+6,z,Blocks.GLASS);
            if(a==5&&(b==5||b==10))set(l,x,y+5,z,Building.block("bronze_pendant"));
            return;
        }
        if(lot==CityPlan.Lot.THEATRE){
            int dx=a-8,dz=b-11;
            int r=dx*dx+dz*dz;
            set(l,x,y,z,Building.block("veyr_mosaic"));
            if(b<=10&&r>=9&&r<48){
                int h=r>=32?2:r>=19?1:0;
                for(int k=1;k<=h;k++)set(l,x,y+k,z,Building.block("veyr_ashlar"));
                Builders.lay(l,new BlockPos(x,y+h+1,z),Blocks.SMOOTH_SANDSTONE_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
            }else if(b>=11&&a>=4&&a<=11)set(l,x,y+1,z,Building.block("veyr_limestone"));
            if(b==13&&(a==3||a==12)){for(int h=1;h<=3;h++)set(l,x,y+h,z,Building.block("limestone_column"));set(l,x,y+4,z,Building.block("limestone_column_capital"));}
            if(b==13&&a>=3&&a<=12)set(l,x,y+5,z,Building.block("veyr_frieze"));
            if(b==13&&a>=4&&a<=11)for(int h=2;h<=4;h++)set(l,x,y+h,z,Rooms.block(h==4?"yellow_wool":a==4||a==5||a==10||a==11?"red_wool":h==3?"light_blue_wool":"lime_wool"));   // the curtain is open on a painted hillside
            String prop=b==12?switch(a){case 4->"=bronze_brazier";case 5->"Yv";case 10->"=Orr";case 11->"=bronze_brazier";default->".";}:".";
            Rooms.place(pen,prop,1,Direction.NORTH,Direction.EAST,Rooms.CROWN);
            if(a==13&&b==9)Rooms.place(pen,"N^",0,Direction.SOUTH,Direction.EAST,Rooms.CROWN);
            return;
        }
        if(lot==CityPlan.Lot.TRAINING){
            // Safe-city exercise court: non-combat targets, seating, shade and water.
            set(l,x,y,z,Blocks.PACKED_MUD);
            if(b==3&&a>=4&&a<=11)Builders.lay(l,new BlockPos(x,y+1,z),Building.facing("cedar_bench",Direction.SOUTH));
            if((a==3||a==12)&&b==3)for(int h=1;h<=3;h++)set(l,x,y+h,z,Building.block("limestone_column"));
            if(b==3&&a>=3&&a<=12)Builders.lay(l,new BlockPos(x,y+4,z),Building.facing("cedar_pergola",Direction.EAST));
            if(a==3&&b==8)set(l,x,y+1,z,Building.block("limestone_fountain_basin"));
            if(b==11&&a>=4&&a<=11){set(l,x,y+1,z,Blocks.HAY_BLOCK);set(l,x,y+2,z,Blocks.TARGET);}
            return;
        }
        if(lot==CityPlan.Lot.HOT_SPRING){
            if(a>=4&&a<=11&&b>=4&&b<=11){
                boolean rim=a==4||a==11||b==4||b==11;
                set(l,x,y,z,rim?Building.block("veyr_mosaic"):Blocks.WATER);
                set(l,x,y-1,z,Blocks.SMOOTH_BASALT);
                if(!rim&&(a+b)%5==0)set(l,x,y-2,z,Blocks.MAGMA_BLOCK);
            }else{                                                           // towels, benches and a little privacy round the baths
                set(l,x,y,z,Building.block("veyr_limestone"));
                boolean side=a<4||a>11;int k=side?b:a;Direction in=side?(a<4?Direction.EAST:Direction.WEST):(b<4?Direction.SOUTH:Direction.NORTH);
                boolean corner=(a==2||a==13)&&(b==2||b==13),outer=a==2||a==13||b==2||b==13;
                if(corner)Rooms.place(pen,"*parlor_palm",0,in,in.getClockWise(),Rooms.CROWN);
                else if(outer&&k!=7&&k!=8)Rooms.place(pen,switch(k){case 3,12->"Q";case 4,11->"B";case 5->"Rt";case 10->"Y";default->"*white_jasmine";},0,in,in.getClockWise(),Rooms.CROWN);
            }
            return;
        }
        if(lot==CityPlan.Lot.PARK||lot==CityPlan.Lot.GARDEN||lot==CityPlan.Lot.FARM){
            if(lot==CityPlan.Lot.FARM&&a>=4&&a<=11&&b>=4&&b<=11){
                if(a==8&&b==7){set(l,x,y,z,Blocks.DIRT);Quarters.scarecrow(pen);}else if(a==8)set(l,x,y,z,Blocks.WATER);else {set(l,x,y,z,Blocks.FARMLAND);var crop=(CropBlock)switch(CityPlan.homeStyle(logicalX,logicalZ)){case 1->Blocks.CARROTS;case 2->Blocks.POTATOES;case 3->Blocks.BEETROOTS;default->Blocks.WHEAT;};Builders.lay(l,new BlockPos(x,y+1,z),crop.getStateForAge(crop.getMaxAge()));}
            }else if(lot==CityPlan.Lot.FARM)Quarters.farmyard(pen,a,b);
            else{
                boolean formal=lot==CityPlan.Lot.GARDEN;
                // Larger layered crowns, trunk branches, mixed garden beds and open paths.
                int dx=a-8,dz=b-8;
                if(!formal){
                    if(a==8&&b==8)for(int h=1;h<=7;h++)set(l,x,y+h,z,Blocks.JUNGLE_LOG);
                    for(int h=5;h<=9;h++){
                        int radius=h==5?2:h<=7?4:h==8?3:1;
                        if(dx*dx+dz*dz<=radius*radius+1&&(dx!=0||dz!=0||h>7))
                            Builders.lay(l,new BlockPos(x,y+h,z),Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT,true));
                    }
                    if((Math.abs(dx)+Math.abs(dz)<=2)&&(dx==0||dz==0)&&(dx!=0||dz!=0))set(l,x,y+5,z,Blocks.JUNGLE_LOG);
                }else{
                    // Pergola walk with lush border beds and a small central tiled reflecting pool.
                    if((a==3||a==12)&&(b==3||b==12)){
                        for(int h=1;h<=3;h++)set(l,x,y+h,z,Building.block("limestone_column"));
                        set(l,x,y+4,z,Building.block("limestone_column_capital"));
                    }
                    if((a==3||a==12)&&b>=3&&b<=12|| (b==3||b==12)&&a>=3&&a<=12){
                        Builders.lay(l,new BlockPos(x,y+5,z),Building.facing("cedar_pergola",b==3||b==12?Direction.EAST:Direction.NORTH));
                        if((a+b)%2==0)Builders.lay(l,new BlockPos(x,y+6,z),Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT,true));
                    }
                    if(a>=6&&a<=9&&b>=6&&b<=9){
                        boolean rim=a==6||a==9||b==6||b==9;
                        set(l,x,y,z,rim?Building.block("veyr_mosaic"):Blocks.WATER);
                        set(l,x,y-1,z,Building.block("veyr_ashlar"));
                        if(!rim&&a==7&&b==7)set(l,x,y+1,z,Building.block("limestone_fountain_basin"));
                        return;
                    }
                }
                if((a==5||a==10)&&b>=3&&b<=12|| (b==5||b==10)&&a>=3&&a<=12)set(l,x,y,z,Building.block("veyr_limestone"));
                else if((a+b)%3==0&&(a!=8||b!=8))plant(l,x,y+1,z,gardenPlant(logicalX,logicalZ));
                if((a==4||a==12)&&b==8)Builders.lay(l,new BlockPos(x,y+1,z),Building.facing("cedar_bench",a==4?Direction.EAST:Direction.WEST));
                if(a==4&&b==4)set(l,x,y+1,z,Building.block("clay_amphora"));
            }
            return;
        }
        a=CityPlan.across(logicalX,logicalZ);b=CityPlan.along(logicalX,logicalZ);   // from here on b=0 is the front, wherever it looks
        // Mediterranean houses and public porticos, with deliberately varied heights and warm plaster.
        boolean tall=CityPlan.twoStoreys(logicalX,logicalZ),home=CityPlan.house(lot);
        int top=tall?10:6;
        Block plaster=Building.block(home?CityPlan.plaster(logicalX,logicalZ):switch(lot){
            case GUILD_YARD,INFIRMARY->"sage_plaster";case BAKERY->"ochre_plaster";case INN->"rose_plaster";case SHOP->CityPlan.plaster(logicalX,logicalZ);case WAREHOUSE->"ochre_plaster";default->"ivory_plaster";});
        if(a>=2&&a<=13&&b>=2&&b<=13){
            if(a>=3&&a<=12&&b>=3&&b<=12)set(l,x,y,z,Building.block(home?"veyr_limestone":"veyr_mosaic"));
            boolean wall=(a==3||a==12)&&b>=4&&b<=12|| (b==4||b==12)&&a>=3&&a<=12;
            for(int h=1;h<top;h++){
                if(!wall)continue;
                int level=(h-1)%5;
                boolean entry=b==4&&(a==7||a==8)&&h<=3;
                boolean balconyDoor=tall&&b==4&&(a==7||a==8)&&h>=6&&h<=8;
                boolean stairDoor=tall&&a==12&&b==10&&h>=6&&h<=8;
                if(entry||balconyDoor||stairDoor)continue;
                boolean window=(b==4||b==12)&&(a==5||a==10)||(a==3||a==12)&&(b==7||b==10);
                Block block=level==0?Building.block("veyr_ashlar"):level==4?Building.block("veyr_frieze"):window&&(level==1||level==2)?Blocks.GLASS:plaster;
                set(l,x,y+h,z,block);
            }
            // Open front loggia: a classical colonnade, decorative entablature and optional accessible balcony.
            if(b==2&&(a==3||a==6||a==9||a==12)){
                set(l,x,y+1,z,Building.block("limestone_column_base"));
                for(int h=2;h<=3;h++)set(l,x,y+h,z,Building.block("limestone_column"));
                set(l,x,y+4,z,Building.block("limestone_column_capital"));
            }
            if(b==2&&a>=3&&a<=12)set(l,x,y+5,z,Building.block("veyr_frieze"));
            if(!home&&b==2&&(a==7||a==8))set(l,x,y+4,z,Building.block(a==7?"limestone_arch_left":"limestone_arch_right"));
            if(!home&&b==2&&a>=3&&a<=12)Builders.lay(l,new BlockPos(x,y+6,z),Building.facing("limestone_cornice",pen.dir(Direction.NORTH)));
            if(tall&&a>=3&&a<=12&&b>=2&&b<=12){
                set(l,x,y+5,z,Building.block(b<=3?"veyr_ashlar":"veyr_limestone"));
                if(b==2)set(l,x,y+6,z,Building.block("limestone_balustrade"));
            }
            if(tall&&a==13&&b>=5&&b<=10){
                if(b<=9){
                    int h=b-4;
                    Builders.lay(l,new BlockPos(x,y+h,z),Blocks.SMOOTH_SANDSTONE_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,pen.dir(Direction.SOUTH)));
                    for(int fill=1;fill<h;fill++)set(l,x,y+fill,z,Building.block("veyr_ashlar"));
                }else set(l,x,y+5,z,Building.block("veyr_ashlar"));
            }
            // Each roof course climbs half a block. Rounded tile ridge and overhanging eaves.
            int distance=Math.min(a-2,13-a),ridge=top+distance/2;
            if(distance==5)Builders.lay(l,new BlockPos(x,y+ridge,z),Building.facing("terracotta_roof_ridge",pen.dir(Direction.NORTH)));
            else if(distance%2==0)Builders.lay(l,new BlockPos(x,y+ridge,z),Building.facing("terracotta_roof_slope",a<8?pen.dir(Direction.EAST):pen.dir(Direction.WEST)));
            else set(l,x,y+ridge,z,Building.block("terracotta_roof_tile"));
            if((b==4||b==12)&&a>=3&&a<=12)for(int h=top;h<ridge;h++)set(l,x,y+h,z,plaster);
        }
        // Rooms are drawn in RoomPlans; what players use is put in afterwards, where it has always been.
        Quarters.furnish(pen,lot,a,b,tall,top);
        if(home){
            if(a==8&&b==8){
                set(l,x,y+(tall?4:5),z,Building.block("bronze_pendant"));
                for(int h=top;h<top+2;h++)set(l,x,y+h,z,Blocks.STRIPPED_SPRUCE_LOG);
            }
            if(tall&&(a==4||a==11)&&b==3){set(l,x,y+6,z,Building.block("ceramic_flower_box"));plant(l,x,y+7,z,a==4?"bougainvillea":"white_jasmine");}
            if((a==5||a==10)&&b==3){set(l,x,y+1,z,Building.block("ceramic_flower_box"));plant(l,x,y+2,z,gardenPlant(logicalX,logicalZ));}
            if(b==3&&(a==6||a==9))Builders.lay(l,new BlockPos(x,y+3,z),Building.facing("cedar_shutter",pen.dir(Direction.NORTH)));
            if(b==3&&(a==4||a==11))for(int h=2;h<=4;h++)Builders.lay(l,new BlockPos(x,y+h,z),Blocks.VINE.defaultBlockState().setValue(BlockStateProperties.SOUTH,true));
            if(a==11&&b==3)set(l,x,y+1,z,Building.block("clay_amphora"));
        }
        if(lot==CityPlan.Lot.GUILD_YARD){
            // Covered public mews. Beds, low partitions, a feeding basin and a raised raven roost.
            if(b>=8&&b<=11&&(a==4||a==5||a==10||a==11))set(l,x,y,z,Blocks.SPRUCE_PLANKS);
            if(b==10&&(a==5||a==10))set(l,x,y+1,z,Building.block("woven_rug"));
            if(b==11&&(a==4||a==6||a==9||a==11))set(l,x,y+1,z,Building.block("clay_amphora"));
            if(b==8&&(a==4||a==11))set(l,x,y+1,z,Building.block("limestone_fountain_basin"));
            if(b==11&&a==8){set(l,x,y+1,z,Blocks.STRIPPED_SPRUCE_LOG);set(l,x,y+2,z,Building.block("cedar_table"));}
            if(b==11&&(a==7||a==9))set(l,x,y+2,z,Building.block("stacked_books"));
            if(b==6&&a==4)set(l,x,y+1,z,Building.block("cedar_counter"));
            if(b==6&&a==11)set(l,x,y+1,z,Building.block("clay_amphora"));
            if(a==8&&b==7)set(l,x,y+5,z,Building.block("bronze_pendant"));
        }
        if((lot==CityPlan.Lot.BAKERY||lot==CityPlan.Lot.MARKET||lot==CityPlan.Lot.GRIBBLE)&&b==3&&a>=4&&a<=11)Builders.lay(l,new BlockPos(x,y+4,z),Building.facing("striped_awning",pen.dir(Direction.NORTH)));
        if(lot==CityPlan.Lot.GRIBBLE){
            if(a==8&&b==8){set(l,x,y+4,z,Building.block("bronze_pendant"));for(int h=5;h<=7;h++)set(l,x,y+h,z,Blocks.SPRUCE_FENCE);}
            if(a>=6&&a<=9&&b>=6&&b<=9){int ridge=top+Math.min(a-2,13-a)/2;set(l,x,y+ridge,z,Blocks.GLASS);}
        }
        if(lot==CityPlan.Lot.GUILD&&a==6&&b==10)set(l,x,y+1,z,eternia.hunt.Hunts.BOARD.get());
        if(lot==CityPlan.Lot.FORGE){
            String id=b==11?switch(a){case 4->"alloy_crucible";case 5->"smith_anvil";case 6->"quench_basin";case 7->"finishing_wheel";case 8->"assembly_table";case 9->"casting_table";case 10->"smith_forge";case 11->"engraving_table";default->""; }:"";
            if(!id.isEmpty())BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath("eternia",id)).ifPresent(block->set(l,x,y+1,z,block));
        }
        Quarters.trim(pen,lot,a,b,tall,top);
    }
    /** 26.3 has changed the static names of dyed blocks. Resolve the registered bed if it exists,
     * not a version-specific Blocks constant; otherwise provide a decorative sleeping berth. */
    private static Block bedBlock(String color){
        for(String name:new String[]{color+"_bed","bed"}){
            var block=BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath("minecraft",name)).orElse(null);
            if(block instanceof net.minecraft.world.level.block.BedBlock)return block;
        }
        return null;
    }
    static void bed(ServerLevel l,int x,int y,int z,String color,boolean head,Direction towards){
        var block=bedBlock(color);
        if(block==null){Builders.lay(l,new BlockPos(x,y,z),Building.facing("ivory_settee",towards));return;}
        Builders.lay(l,new BlockPos(x,y,z),block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,towards)
            .setValue(net.minecraft.world.level.block.BedBlock.PART,head?net.minecraft.world.level.block.state.properties.BedPart.HEAD:net.minecraft.world.level.block.state.properties.BedPart.FOOT));
    }
    /** Original subterranean public reading hall, built column-wise after the surface.
     *  Full stone shell isolates it from natural lava and caves. */
    static void archive(ServerLevel l,int y,int x,int z){archive(l,y,x,z,0,0);}
    static void archive(ServerLevel l,int y,int logicalX,int logicalZ,int ox,int oz){
        if(!CityPlan.archive(logicalX,logicalZ))return;
        int x=logicalX+ox,z=logicalZ+oz;
        boolean edge=logicalX==-29||logicalX==-3||logicalZ==18||logicalZ==38;
        int hash=Math.floorMod(logicalX*37+logicalZ*19,11);
        set(l,x,y-12,z,Blocks.POLISHED_DEEPSLATE);
        set(l,x,y-3,z,edge?Blocks.DEEPSLATE_BRICKS:Blocks.DEEPSLATE_TILES);
        for(int h=-11;h<=-4;h++)set(l,x,y+h,z,edge?(hash<4?Blocks.AMETHYST_BLOCK:Blocks.DEEPSLATE_BRICKS):Blocks.AIR);
        if(CityPlan.quietDoor(logicalX,logicalZ)){   // it was here before the city: two leaves in a frame that nothing breaks, with light in the gap
            boolean frame=logicalZ==26||logicalZ==30;
            for(int h=-11;h<=-7;h++)set(l,x,y+h,z,frame||h==-7?Blocks.REINFORCED_DEEPSLATE:logicalZ==28?Blocks.MAGMA_BLOCK:h==-9?Blocks.GILDED_BLACKSTONE:Blocks.POLISHED_BLACKSTONE_BRICKS);
            return;
        }
        if(edge){
            if(logicalX==-3&&logicalZ>=28&&logicalZ<=30)for(int h=-11;h<=-8;h++)set(l,x,y+h,z,Blocks.AIR);
            return;
        }
        if(CityPlan.stair(logicalX,logicalZ)){
            int step=y-CityPlan.stairDepth(logicalZ);
            for(int h=y-12;h<step;h++)set(l,x,h,z,Blocks.DEEPSLATE_BRICKS);
            Builders.lay(l,new BlockPos(x,step,z),Blocks.POLISHED_DEEPSLATE_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
            for(int h=step+1;h<=step+3;h++)set(l,x,h,z,Blocks.AIR);
            return;
        }
        if(logicalX==-4&&logicalZ>=28&&logicalZ<=30)return; // keep the reservoir doorway clear
        if(CityPlan.quietStep(logicalX,logicalZ)){
            if(logicalX==-28&&(logicalZ==25||logicalZ==31))for(int h=-11;h<=-5;h++)set(l,x,y+h,z,h==-8?Blocks.SHROOMLIGHT:Blocks.POLISHED_BASALT);
            return;
        }
        if(logicalX==-28||logicalX==-4||logicalZ==19||logicalZ==37){
            if(hash<3)for(int h=-11;h<=-5;h++)set(l,x,y+h,z,Blocks.AMETHYST_BLOCK);
            else if(hash<8)for(int h=-11;h<=-8;h++)set(l,x,y+h,z,Blocks.BOOKSHELF);
            else {set(l,x,y-11,z,Building.block("stone_planter"));plant(l,x,y-10,z,"garden_hosta");}
        }else if(logicalX<=-9&&logicalX>=-24&&logicalZ>=23&&logicalZ<=33){
            if(Math.floorMod(logicalX,6)==0&&Math.floorMod(logicalZ,5)==0){
                set(l,x,y-11,z,Building.block("cedar_table"));set(l,x,y-10,z,Building.block("stacked_books"));
            }else if(Math.floorMod(logicalX,6)==1&&Math.floorMod(logicalZ,5)==0)set(l,x,y-11,z,Building.block("cedar_stool"));
            else if(Math.floorMod(logicalX,6)==0&&Math.floorMod(logicalZ,5)==1)set(l,x,y-11,z,Building.block("woven_rug"));
        }
        if(hash==0)set(l,x,y-4,z,Building.block("bronze_pendant"));
        if(hash==3){set(l,x,y-4,z,Blocks.CAVE_VINES_PLANT);set(l,x,y-5,z,Blocks.CAVE_VINES);}
        // Inlaid light and mineral pillars from the old foundations, no harvestable loot caches.
        if((logicalX==-21||logicalX==-13)&&(logicalZ==21||logicalZ==35)){
            for(int h=-11;h<=-4;h++)set(l,x,y+h,z,h==-7?Blocks.SEA_LANTERN:Blocks.AMETHYST_BLOCK);
        }
    }
    /** Old geothermal reservoir and public boardwalk east of the archive.
     *  Flowing liquids stay inside a solid shell, away from the walking deck. */
    static void grotto(ServerLevel l,int y,int x,int z){grotto(l,y,x,z,0,0);}
    static void grotto(ServerLevel l,int y,int logicalX,int logicalZ,int ox,int oz){
        if(!CityPlan.grotto(logicalX,logicalZ))return;
        int x=logicalX+ox,z=logicalZ+oz;
        boolean edge=logicalX==-2||logicalX==28||logicalZ==18||logicalZ==38;
        int hash=Math.floorMod(logicalX*31+logicalZ*17,13);
        set(l,x,y-16,z,Blocks.SMOOTH_BASALT);
        set(l,x,y-3,z,Blocks.DEEPSLATE_TILES);
        for(int h=-15;h<=-4;h++)set(l,x,y+h,z,edge?(hash<3?Blocks.AMETHYST_BLOCK:Blocks.DEEPSLATE_BRICKS):Blocks.AIR);
        if(edge){
            if(logicalX==-2&&logicalZ>=28&&logicalZ<=30){
                set(l,x,y-12,z,Blocks.POLISHED_DEEPSLATE);
                for(int h=-11;h<=-8;h++)set(l,x,y+h,z,Blocks.AIR);
            }
            return;
        }
        boolean lake=logicalX>=1&&logicalX<=20&&logicalZ>=20&&logicalZ<=36;
        boolean bridge=logicalZ>=28&&logicalZ<=30||logicalX>=14&&logicalX<=16;
        boolean vent=logicalX>=22&&logicalX<=24&&logicalZ>=23&&logicalZ<=33;
        if(lake){
            for(int h=-15;h<=-14;h++)set(l,x,y+h,z,Blocks.WATER);
            if(hash==0)set(l,x,y-16,z,Blocks.PRISMARINE_BRICKS);
            if(bridge){
                set(l,x,y-12,z,Blocks.SPRUCE_PLANKS);
                if(hash<3)for(int h=-15;h<=-13;h++)set(l,x,y+h,z,Blocks.STRIPPED_SPRUCE_LOG);
                boolean rail=(logicalZ==28||logicalZ==30)&&!(logicalX>=14&&logicalX<=16)
                    ||(logicalX==14||logicalX==16)&&!(logicalZ>=28&&logicalZ<=30);
                if(rail)set(l,x,y-11,z,Blocks.SPRUCE_FENCE);
                if(rail&&hash==0)set(l,x,y-10,z,Building.block("bronze_brazier"));
            }
        }else if(vent){
            boolean rim=logicalX!=23||logicalZ==23||logicalZ==33;
            for(int h=-15;h<=-13;h++)set(l,x,y+h,z,rim?Blocks.POLISHED_BLACKSTONE_BRICKS:h==-13?Blocks.GLASS:Blocks.LAVA);
            set(l,x,y-12,z,rim?Blocks.POLISHED_BLACKSTONE_BRICKS:Blocks.GLASS);
        }else{
            for(int h=-15;h<=-12;h++)set(l,x,y+h,z,Blocks.DEEPSLATE_BRICKS);
            if(hash==0&&logicalX>0){set(l,x,y-11,z,Building.block("stone_planter"));plant(l,x,y-10,z,"monstera");}
            if(hash==5&&logicalX>0)set(l,x,y-11,z,Building.block("bronze_brazier"));
        }
        if(hash==1||hash==8){
            int len=logicalX%3==0?4:2;
            for(int h=0;h<len-1;h++)set(l,x,y-4-h,z,Blocks.CAVE_VINES_PLANT);
            set(l,x,y-3-len,z,Blocks.CAVE_VINES);
        }
        if(hash==4)set(l,x,y-4,z,Building.block("bronze_pendant"));
    }
    /** The normal CI world is not replaced; exercise real blocks in a remote scratch chunk. */
    static void smoke(ServerLevel l){
        String plan=CityPlan.test()+"; "+Rooms.test();
        State sample=new State();sample.decided=true;sample.enabled=true;sample.neighborhood=true;sample.cursor=257;sample.floor=85;sample.residents=2;
        State copy=State.load(sample.save());
        if(!copy.decided||!copy.enabled||!copy.neighborhood||copy.ready||copy.cursor!=257||copy.floor!=85||copy.residents!=2)throw new IllegalStateException("capital save roundtrip");
        int o=3200;l.getChunk(o>>4,o>>4);int y=Math.clamp(l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,o,o),65,l.getMaxY()-48);
        column(l,y,0,0,o,o);
        column(l,y,-27,-10,o,o);
        column(l,y,4,27,o,o);
        column(l,y,-19,-13,o,o); // guild portico base at a=3,b=2, looking east at the plaza
        if(!l.getBlockState(new BlockPos(o-19,y+1,o-13)).is(Building.block("limestone_column_base")))throw new IllegalStateException("capital architecture portico");
        if(Building.block("cedar_table").defaultBlockState().getCollisionShape(l,new BlockPos(o,y,o)).isEmpty())throw new IllegalStateException("furniture shape");
        if(!l.getBlockState(new BlockPos(o,y+33,o)).is(Blocks.BEACON)
            ||!l.getBlockState(new BlockPos(o-27,y+1,o-10)).is(eternia.hunt.Hunts.BOARD.get())
            ||!BuiltInRegistries.BLOCK.getKey(l.getBlockState(new BlockPos(o+4,y+1,o+27)).getBlock()).equals(Identifier.fromNamespaceAndPath("eternia","alloy_crucible")))
            throw new IllegalStateException("capital block placement");
        column(l,y,56,8,o,o);column(l,y,86,23,o,o);
        column(l,y,0,-106,o,o);column(l,y,-124,40,o,o);column(l,y,-126,0,o,o);
        archive(l,y,-6,21,o,o);
        archive(l,y,-6,32,o,o);
        archive(l,y,-20,25,o,o);
        grotto(l,y,8,29,o,o);
        for(int x=-4;x<=0;x++){
            archive(l,y,x,29,o,o);
            grotto(l,y,x,29,o,o);
            for(int h=-11;h<=-10;h++)if(!l.getBlockState(new BlockPos(o+x,y+h,o+29)).isAir())throw new IllegalStateException("archive passage blocked");
        }
        if(!l.getBlockState(new BlockPos(o+56,y+1,o+8)).is(Blocks.WATER)
            ||!l.getBlockState(new BlockPos(o+86,y-2,o+23)).is(Blocks.SPRUCE_PLANKS)
            ||!l.getBlockState(new BlockPos(o,y+9,o-106)).is(Building.block("royal_throne"))
            ||!l.getBlockState(new BlockPos(o-124,y+13,o+40)).is(Building.block("veyr_limestone"))
            ||!l.getBlockState(new BlockPos(o-126,y+5,o)).isAir()
            ||!l.getBlockState(new BlockPos(o-6,y-1,o+21)).is(Blocks.POLISHED_DEEPSLATE_STAIRS)
            ||!l.getBlockState(new BlockPos(o-6,y-12,o+32)).is(Blocks.POLISHED_DEEPSLATE_STAIRS)
            ||!l.getBlockState(new BlockPos(o-20,y-12,o+25)).is(Blocks.POLISHED_DEEPSLATE)
            ||!l.getBlockState(new BlockPos(o+8,y-12,o+29)).is(Blocks.SPRUCE_PLANKS))
            throw new IllegalStateException("capital waterfront/archive");
        column(l,y,-24,-21,o,o);
        column(l,y,26,-28,o,o);
        column(l,y,21,25,o,o);
        column(l,y,21,26,o,o);
        if(!l.getBlockState(new BlockPos(o-24,y+2,o-21)).is(Building.block("cedar_table"))
            ||!l.getBlockState(new BlockPos(o+26,y+1,o-28)).is(Blocks.SMOKER)
            ||!l.getBlockState(new BlockPos(o+21,y+1,o+26)).is(bedBlock("white")==null?Building.block("ivory_settee"):bedBlock("white")))throw new IllegalStateException("capital civic buildings");
        var merchant=EntityTypes.WANDERING_TRADER.create(l,EntitySpawnReason.COMMAND);
        if(merchant==null)throw new IllegalStateException("capital merchant creation");
        eternia.economy.Market.capitalShop(merchant);
        if(merchant.getOffers().size()!=6)throw new IllegalStateException("capital merchant stock");
        System.out.println("Eternia smoke: "+plan+"; save and live tower/guild/forge/market OK");
    }
    /** Station animals are scenery, never a second delivery or retrieval mechanic. A no-save raven is restored only
     * when its actual mews chunk is loaded. Tagged dogs survive ordinary saves and cannot be adopted or attacked. */
    static void guildAnimals(ServerLevel l,int y){
        var at=new BlockPos(-24,y+1,-24);
        // Creatures of a chunk load after its blocks. Looking too early finds nobody and adds a second pair of dogs that is saved for good.
        if(!eternia.world.Loaded.at(l, at)||!l.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.containing(at).pack())||!l.getBlockState(new BlockPos(-24,y+2,-21)).is(Building.block("cedar_table")))return;
        var room=new net.minecraft.world.phys.AABB(-30,y,-30,-17,y+8,-17);
        for(int i=0;i<2;i++){
            String tag="eternia_capital_dog_"+i;
            var here=l.getEntitiesOfClass(net.minecraft.world.entity.animal.wolf.Wolf.class,room,w->w.entityTags().contains(tag));
            for(int extra=1;extra<here.size();extra++)here.get(extra).discard();
            if(!here.isEmpty()){sit(here.getFirst());continue;}
            var dog=EntityTypes.WOLF.create(l,EntitySpawnReason.COMMAND);
            if(dog==null)continue;
            dog.addTag(tag);dog.addTag(RESIDENT);dog.setNoAi(true);dog.setPersistenceRequired();sit(dog);
            dog.setCustomName(Component.literal(i==0?"Guild Dog • Bramble":"Guild Dog • Flint"));
            dog.snapTo(i==0?-26.5:-21.5,y+1,-21.5,180,0);l.addFreshEntity(dog);
        }
        eternia.hunt.Raven.station(l,-23.5,y+3,-20.5);
    }
    /** Only the order to sit is saved with a dog. Its pose alone is gone after a reload. */
    private static void sit(net.minecraft.world.entity.animal.wolf.Wolf dog){dog.setOrderedToSit(true);dog.setInSittingPose(true);}
    private static final String[] GARDEN_PLANTS={"monstera","parlor_palm","trailing_ivy","bougainvillea","olive_shrub","young_cypress","lavender","white_jasmine","hibiscus","garden_hosta"};
    static String gardenPlant(int x,int z){return GARDEN_PLANTS[Math.floorMod(x*29+z*17,GARDEN_PLANTS.length)];}
    static void plant(ServerLevel l,int x,int y,int z,String id){Builders.lay(l,new BlockPos(x,y,z),eternia.world.SpiritGarden.decoration(id));}
    static void resident(ServerLevel l,int baseY,int x,int z){
        int y=baseY+CityPlan.grade(x,z);
        var lot=CityPlan.lot(x,z);
        if(lot==CityPlan.Lot.AQUARIUM){
            l.getChunk(x>>4,z>>4);
            var tank=new net.minecraft.world.phys.AABB(x,y,z-5,x+5,y+5,z+5);
            for(int i=0;i<5;i++){
                String tag="eternia_capital_fish_"+i;
                if(!l.getEntitiesOfClass(net.minecraft.world.entity.Entity.class,tank,v->v.entityTags().contains(tag)).isEmpty())continue;
                var fish=EntityTypes.TROPICAL_FISH.create(l,EntitySpawnReason.COMMAND);
                if(fish==null)continue;
                fish.addTag(tag);fish.addTag(RESIDENT);fish.setPersistenceRequired();
                fish.snapTo(x+1.5+(i%2),y+3,z-2.5+i,0,0);l.addFreshEntity(fish);
            }
            return;
        }
        if(lot!=CityPlan.Lot.GRIBBLE)return;   // everyone else: Citizens
        l.getChunk(x>>4,z>>4);
        String tag="eternia_capital_"+x+"_"+z;
        if(!l.getEntitiesOfClass(AbstractVillager.class,new net.minecraft.world.phys.AABB(x-7,y-1,z-7,x+8,y+10,z+8),v->v.entityTags().contains(tag)).isEmpty())return;
        var trader=EntityTypes.WANDERING_TRADER.create(l,EntitySpawnReason.COMMAND);
        if(trader==null)return;
        trader.setDespawnDelay(0);trader.addTag(tag);trader.addTag(RESIDENT);trader.setNoAi(true);trader.setPersistenceRequired();
        trader.getPersistentData().putInt("capital_home_x",x);trader.getPersistentData().putInt("capital_home_z",z);
        int[] seat=CityPlan.station(x,z);int seatX=seat[0],seatZ=seat[1];
        trader.snapTo(seatX+.5,y+1,seatZ+.5,180,0);
        eternia.vesper.Vesper.capitalShop(trader);
        l.addFreshEntity(trader);
    }
}
