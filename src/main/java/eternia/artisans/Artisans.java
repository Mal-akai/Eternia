package eternia.artisans;

import eternia.text.Voice;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.util.RandomSource;
import net.neoforged.bus.api.IEventBus;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.*;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.*;
import java.util.*;
import static eternia.artisans.Rules.*;


public final class Artisans {
    static final String ID="eternia_artisans";
    static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(ID);
    static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(ID);
    static BlockBehaviour.Properties stone(){return BlockBehaviour.Properties.of().strength(-1,3600000).pushReaction(PushReaction.IMMOVEABLE);}
    static final IntegerProperty VEIN=IntegerProperty.create("vein",0,7);
    static final class Deposit extends Block {
        Deposit(Properties p){
            super(p);
            registerDefaultState(defaultBlockState().setValue(VEIN,7));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(VEIN);}
        @Override public void setPlacedBy(net.minecraft.world.level.Level level,BlockPos pos,BlockState state,
                net.minecraft.world.entity.LivingEntity placer,ItemStack item){
            if(level instanceof ServerLevel l){
                Deposits db=Deposits.get(l);
                if(db.entries.remove(pos.asLong())!=null)db.setDirty();
                if(state.getValue(VEIN)==7)l.setBlockAndUpdate(pos,rolled());
            }
        }
    }
    static BlockState rolled(){return ORE.get().defaultBlockState().setValue(VEIN,rarity(RNG.nextInt(10000)));}
    static final DeferredBlock<Block> ORE=BLOCKS.registerBlock("deposit",Deposit::new,()->stone().lightLevel(s->8));
    static final DeferredBlock<Block> EMPTY=BLOCKS.registerBlock("dormant",Dormant::new,()->BlockBehaviour.Properties.of().strength(3.5f,6f).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops().noLootTable().pushReaction(PushReaction.IMMOVEABLE));
    static final DeferredItem<BlockItem> BLOCK=ITEMS.registerSimpleBlockItem(ORE);
    static final DeferredItem<Item> BOOK=ITEMS.registerSimpleItem("handbook",()->new Item.Properties().stacksTo(1));
    static final DeferredItem<Item> RAW=ITEMS.registerItem("uncut",CrystalItem::new,()->new Item.Properties().stacksTo(64));
    static final DeferredItem<Item> GEM=ITEMS.registerItem("gem",CrystalItem::new,()->new Item.Properties().stacksTo(64));
    static final class CrystalItem extends Item {
        CrystalItem(Item.Properties props){super(props);}
        @Override public void inventoryTick(ItemStack stack,ServerLevel level,
                net.minecraft.world.entity.Entity owner,net.minecraft.world.entity.EquipmentSlot slot){
            if(!stack.has(DataComponents.CUSTOM_DATA))return;
            if(!stack.has(DataComponents.CUSTOM_MODEL_DATA))appearance(stack,tag(stack));
            if(stack.is(GEM.get())&&stack.has(DataComponents.CUSTOM_NAME)
                    && stack.get(DataComponents.CUSTOM_NAME).getString().endsWith(" MP")){
                CompoundTag data=tag(stack);
                if(data.contains("quality")&&data.getIntOr("mp",0)>0)
                    label(stack,data,NAME[Math.clamp(data.getIntOr("tier",0),0,6)]+" • "+grade(data.getIntOr("quality",0))+" • "+data.getIntOr("mp",0)+" energy");
            }
        }
    }
    static void appearance(ItemStack stack,CompoundTag d){
        if(!d.contains("tier"))return;
        int t=Math.clamp(d.getIntOr("tier",0),0,6);
        int id=stack.is(RAW.get())?1+t:model(t,d.getIntOr("quality",0));
        stack.set(DataComponents.CUSTOM_MODEL_DATA,new net.minecraft.world.item.component.CustomModelData(java.util.List.of((float)id),java.util.List.of(),java.util.List.of(),java.util.List.of()));
    }
    static final Random RNG=new Random();
    static class Dormant extends Block {
        Dormant(Properties p){super(p);}
        @Override protected void affectNeighborsAfterRemoval(BlockState state,ServerLevel level,BlockPos pos,boolean moving){
            if(!level.getBlockState(pos).is(this)){
                ServerLevel l=level;
                Deposits db=Deposits.get(l);
                if(db.entries.remove(pos.asLong())!=null)db.setDirty();
            }
            super.affectNeighborsAfterRemoval(state,level,pos,moving);
        }
        protected void tick(BlockState state,ServerLevel l,BlockPos pos,RandomSource r){
            wake(l,pos);
        }
    }
    static void wake(ServerLevel l,BlockPos pos){
        Deposits db=Deposits.get(l);
        CompoundTag d=db.entries.get(pos.asLong());
        if(!l.getBlockState(pos).is(EMPTY.get()))return;
        long left=d==null?0:d.getLongOr("ready",0L)-l.getGameTime();
        if(left>0){l.scheduleTick(pos,EMPTY.get(),(int)Math.min(left,1200));return;}
        db.entries.remove(pos.asLong());db.setDirty();
        int previous=d!=null&&d.contains("previousVein")?d.getIntOr("previousVein",0):-1;
        int next=regrow(previous,RNG.nextInt(pool(previous)));
        l.setBlockAndUpdate(pos,ORE.get().defaultBlockState().setValue(VEIN,next));
    }
    public Artisans(IEventBus bus){
        Runes.register();
        if(net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()){CharacterScreen.install(bus);EnchantingScreen.install(bus);}
        Workshop.register(bus);EnchantingMenu.MENUS.register(bus);BLOCKS.register(bus);ITEMS.register(bus);
        bus.addListener(Artisans::network);
        NeoForge.EVENT_BUS.addListener(Artisans::use);
        NeoForge.EVENT_BUS.addListener(Artisans::block);
        NeoForge.EVENT_BUS.addListener(Artisans::strike);
        if(net.neoforged.fml.loading.FMLEnvironment.getDist().isClient())WorldMining.install();
        NeoForge.EVENT_BUS.addListener(Artisans::logout);
    }
    static void logout(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){sessions.remove(p.getUUID());WORLD.remove(p.getUUID());LAST.remove(p.getUUID());Meditation.cancel(p);}
    }
    // NeoForge 26.3: the 3-argument playBidirectional registers only the server handler, and the
    // client then refuses to start ("missing client-side handlers"). Both handlers are passed here.
    static void network(RegisterPayloadHandlersEvent event){
        event.registrar("16").playBidirectional(Signal.TYPE,Signal.CODEC,Artisans::serverReceive,Artisans::clientReceive);
        event.registrar("16").playToServer(EnchantingMenu.Write.TYPE,EnchantingMenu.Write.CODEC,EnchantingMenu.Write::receive);
        event.registrar("16").playToClient(MineFace.TYPE,MineFace.CODEC,(m,c)->WorldMining.receive(m));
    }
    static void serverReceive(Signal s,net.neoforged.neoforge.network.handling.IPayloadContext c){
        if(!(c.player() instanceof ServerPlayer p))return;
        if(s.mode()==39)Pathways.allocateCharacter(p,s);else if(s.mode()==41)Resistance.sync(p);else if(s.mode()==42)Pathways.character(p,0);else if(!Meditation.receive(p,s))hit(p,s);
    }
    // Client-only classes are referenced only inside this method, which never runs on a dedicated server.
    static void clientReceive(Signal s,net.neoforged.neoforge.network.handling.IPayloadContext c){
        if(s.mode()==38||s.mode()==40)CharacterScreen.receive(s);else if(s.mode()==43||s.mode()==44||s.mode()==32||s.mode()==33||s.mode()==35||s.mode()==36)RuneScreen.receive(s);else Client.receive(s);
    }
    static CompoundTag tag(ItemStack stack){
        return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
    }
    static void label(ItemStack stack,CompoundTag d,String text){
        stack.set(DataComponents.CUSTOM_DATA,CustomData.of(d));
        appearance(stack,d);
        stack.set(DataComponents.CUSTOM_NAME,Component.literal(text).withColor(COLOR[d.getIntOr("tier",0)]));
    }
    static void tell(ServerPlayer p,String msg){p.sendSystemMessage(Component.literal(msg),true);}
    static void use(RightClickItem e){
        if(e.getHand()!=InteractionHand.MAIN_HAND)return;
        ItemStack stack=e.getItemStack();
        if(!stack.is(BOOK.get())&&!stack.is(GEM.get()))return;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
        if(!(e.getEntity() instanceof ServerPlayer p)||p.isSpectator())return;
        if(stack.is(BOOK.get())){
            PacketDistributor.sendToPlayer(p,new Signal(3,0,0,0,0,0,0,0));return;
        }
        Meditation.open(p,stack);
    }
    static void sound(ServerPlayer p,BlockPos pos,SoundEvent sound){
        p.level().playSound(null,pos,sound,SoundSource.BLOCKS,.6f,1.1f);
    }
    static void burst(ServerPlayer p,BlockPos pos,boolean reward){
        ServerLevel l=p.level();
        l.sendParticles(reward?ParticleTypes.HAPPY_VILLAGER:ParticleTypes.CRIT,
            pos.getX()+.5,pos.getY()+1.05,pos.getZ()+.5,reward?16:7,.32,.18,.32,.08);
        if(reward)l.playSound(null,pos,SoundEvents.EXPERIENCE_ORB_PICKUP,SoundSource.BLOCKS,.55f,1.15f);
    }
    static void block(RightClickBlock e){
        if(e.getHand()!=InteractionHand.MAIN_HAND)return;
        BlockPos pos=e.getPos().immutable();
        BlockState state=e.getLevel().getBlockState(pos);
        ItemStack tool=e.getItemStack();
        boolean mining=(state.is(ORE.get())||state.is(EMPTY.get()))&&Picks.rank(tool)>=0;
        boolean fine=state.is(Workshop.WHEEL.get());
        if(!mining&&!((fine||state.is(Blocks.GRINDSTONE))&&tool.is(RAW.get())))return;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
        if(!(e.getEntity() instanceof ServerPlayer p)||p.isSpectator())return;
        ServerLevel level=p.level();
        CompoundTag data;
        if(mining){
            Deposits db=Deposits.get(level);
            if(state.is(EMPTY.get())){
                wake(level,pos);
                if(level.getBlockState(pos).is(EMPTY.get())){tell(p,"Dormant • growing new crystals");return;}
            }
            data=db.entries.computeIfAbsent(pos.asLong(),k->new CompoundTag());
            if(!data.contains("potential")){
                int vein=level.getBlockState(pos).getValue(VEIN);
                int tier=vein==7?rarity(RNG.nextInt(10000)):Math.min(5,vein);
                data.putInt("pattern",RNG.nextInt());data.putInt("tier",tier);data.putInt("potential",potential(tier,RNG));db.setDirty();
            }
            if(data.getIntOr("tier",0)==6){
                // An old rainbow deposit is now a Mythic challenge. Keep its recorded mistakes.
                data.putInt("tier",5);
                data.putInt("potential",potential(5,new Random(data.getIntOr("pattern",0))));
                data.putInt("step",Math.min(NODES[5]-1,data.getIntOr("step",0)));
                db.setDirty();
            }
            if(level.getBlockState(pos).getValue(VEIN)!=data.getIntOr("tier",0))
                level.setBlockAndUpdate(pos,ORE.get().defaultBlockState().setValue(VEIN,data.getIntOr("tier",0)));
            if(data.getIntOr("miss",0)>=FAILS){
                exhaust(new Job(level,pos,tool,data,true,false,false,0,0,0),db);
                tell(p,"Previous extraction failed. Deposit depleted.");return;
            }
            int tier=data.getIntOr("tier",0);
            if(Technique.advantage(tier,Picks.rank(tool))<0){
                tell(p,NAME[tier]+" deposit • "+Technique.PICK[Technique.REQUIRED[tier]]+" pickaxe or better required");return;
            }
            sound(p,pos,SoundEvents.DEEPSLATE_BREAK);
            burst(p,pos,false);
            // Default to the textured excavation board, including with particles disabled.
            // Clear an earlier face session before selecting the new input mode.
            if(WORLD.containsKey(p.getUUID()))closeJob(p);
            if(p.isShiftKeyDown()){
                Direction face=e.getFace()!=null?e.getFace():p.getDirection().getOpposite();
                WORLD.put(p.getUUID(),face);
            }
            Meditation.cancel(p);
            prompt(p,new Job(level,pos,tool,data,true,false,false,0,0,0));
            return;
        }else{
            data=tag(tool);
            if((!data.contains("potential")&&!data.contains("bonus"))||data.getIntOr("tier",0)<0||data.getIntOr("tier",0)>6){tell(p,"Extract a natural crystal first.");return;}
            if(tool.getCount()>1){
                if(p.getInventory().getFreeSlot()<0){tell(p,"Leave a free slot to separate one crystal.");return;}
                var rest=tool.split(tool.getCount()-1);
                p.getInventory().setItem(p.getInventory().getFreeSlot(),rest);
            }
            tool.set(DataComponents.MAX_STACK_SIZE,1);
            if(!data.contains("potential")){
                int rawTier=data.getIntOr("tier",0);
                int raw=potential(rawTier,RNG);
                int room=LIMIT[rawTier+1]-raw;
                data.putInt("potential",raw+(int)Math.round(room*data.getIntOr("bonus",0)/100.0));
                data.remove("bonus");
            }
            if(!data.contains("cutSeed")){
                // Older versions counted misses as completed facets.
                data.putInt("step",Math.max(0,data.getIntOr("step",0)-data.getIntOr("miss",0)));
                data.putInt("cutSeed",RNG.nextInt());
                tool.set(DataComponents.CUSTOM_DATA,CustomData.of(data));
            }
            if(!data.getBooleanOr("fixedLoss",false)){
                int n=data.getIntOr("step",0);
                if(n>0){
                    int deficit=Math.max(0,10000*n-data.getIntOr("sum",0));
                    data.putInt("sum",10000*n-(deficit+n-1)/n);
                }
                data.putBoolean("fixedLoss",true);
                tool.set(DataComponents.CUSTOM_DATA,CustomData.of(data));
            }
            sound(p,pos,SoundEvents.GRINDSTONE_USE);
        }
        Meditation.cancel(p);
        prompt(p,new Job(level,pos,tool,data,mining,fine,false,0,0,0));
    }
    record Job(ServerLevel level,BlockPos pos,ItemStack tool,CompoundTag data,boolean mining,boolean fine,boolean assist,int token,long start,int revision){}
    static final Map<UUID,Job> sessions=new HashMap<>();
    static Item material(Pockets.Mineral type){
        return switch(type){
            case LAPIS -> Items.LAPIS_LAZULI;
            case QUARTZ -> Items.QUARTZ;
            case COPPER -> Items.RAW_COPPER;
            case IRON -> Items.RAW_IRON;
            case GOLD -> Items.RAW_GOLD;
            case DIAMOND -> Items.DIAMOND;
            default -> Items.AIR;
        };
    }
    static int report(CompoundTag data,Pockets.Find find){
        return data.getIntOr("lost",0)|(find.code()<<4);
    }
    static void prompt(ServerPlayer p,Job j){prompt(p,j,Pockets.EMPTY);}
    static void prompt(ServerPlayer p,Job j,Pockets.Find find){
        CompoundTag d=j.data;
        int token=RNG.nextInt();
        boolean assist=Lapidary.equipped(p,j.mining);
        sessions.put(p.getUUID(),new Job(j.level,j.pos,j.tool,d,j.mining,j.fine,assist,token,System.nanoTime(),d.getIntOr("rev",0)));
        Direction face=j.mining?WORLD.get(p.getUUID()):null;
        if(face!=null){
            PacketDistributor.sendToPlayer(p,new MineFace(j.pos.asLong(),face.get3DDataValue(),d.getIntOr("tier",0),d.getIntOr("step",0),d.getIntOr("miss",0),
                d.getIntOr("pattern",0),Technique.advantage(d.getIntOr("tier",0),Picks.rank(j.tool)),report(d,find)|(assist?8:0),true,-1));
            int t=d.getIntOr("tier",0);
            tell(p,NAME[t]+" deposit • strike "+Math.min(NODES[t],d.getIntOr("step",0)+1)+"/"+NODES[t]+" • misses "+d.getIntOr("miss",0)+"/"+FAILS
                +(find!=Pockets.EMPTY?" • found a mineral pocket":""));
            return;
        }
        PacketDistributor.sendToPlayer(p,new Signal(j.mining?1:2,token,d.getIntOr("tier",0),d.getIntOr("step",0),d.getIntOr("miss",0),j.mining?d.getIntOr("centers",0):d.getIntOr("sum",0),d.getIntOr("pattern",0),j.mining?Technique.advantage(d.getIntOr("tier",0),Picks.rank(j.tool)):wheel(d),j.mining?(report(d,find)|(assist?8:0)):((j.fine?1:0)|(assist?2:0))));
    }
    static int wheel(CompoundTag d){
        return new Random(d.getIntOr("cutSeed",0)+0x9e3779b97f4a7c15L*d.getIntOr("rev",0)).nextInt();
    }
    static void exhaust(Job j,Deposits db){
        CompoundTag timer=new CompoundTag();
        timer.putInt("previousVein",j.data.getIntOr("tier",0));
        timer.putLong("ready",j.level.getGameTime()+288000+RNG.nextInt(576001));
        db.entries.put(j.pos.asLong(),timer);db.setDirty();
        j.level.setBlockAndUpdate(j.pos,EMPTY.get().defaultBlockState());
        j.level.scheduleTick(j.pos,EMPTY.get(),1200);
    }
    static void closeJob(ServerPlayer p){
        if(WORLD.remove(p.getUUID())!=null){PacketDistributor.sendToPlayer(p,new MineFace(0,0,0,0,0,0,0,0,false,-1));return;}
        PacketDistributor.sendToPlayer(p,new Signal(0,0,0,0,0,0,0,0));
    }
    /** Players extracting in the world, and which face of the deposit they work. */
    static final Map<UUID,Direction> WORLD=new HashMap<>();
    static final Map<UUID,Long> LAST=new HashMap<>();
    /** A pickaxe strike on the deposit face. The server traces the player's own eye ray; the client only swings. */
    static void strike(LeftClickBlock e){
        if(!(e.getEntity() instanceof ServerPlayer p)||e.getAction()!=LeftClickBlock.Action.START)return;
        Direction face=WORLD.get(p.getUUID());
        Job j=sessions.get(p.getUUID());
        if(face==null||j==null||!j.mining||!j.pos.equals(e.getPos()))return;
        e.setCanceled(true);
        long now=System.currentTimeMillis();
        if(now-LAST.getOrDefault(p.getUUID(),0L)<180)return;   // one strike per swing, no automation spam
        LAST.put(p.getUUID(),now);
        strikeAt(p,j,face);
    }
    static void strikeAt(ServerPlayer p,Job j,Direction face){
        var eye=p.getEyePosition();var look=p.getViewVector(1f);
        // Where the eye ray meets the plane of the worked face.
        double px=j.pos.getX()+(face==Direction.EAST?1:0),py=j.pos.getY()+(face==Direction.UP?1:0),pz=j.pos.getZ()+(face==Direction.SOUTH?1:0);
        double n=face.getAxis()==Direction.Axis.X?look.x:face.getAxis()==Direction.Axis.Y?look.y:look.z;
        double o=face.getAxis()==Direction.Axis.X?px-eye.x:face.getAxis()==Direction.Axis.Y?py-eye.y:pz-eye.z;
        if(Math.abs(n)<1e-4)return;
        double t=o/n;
        if(t<0||t>6)return;
        var hit=eye.add(look.scale(t));
        int[] b=boardAt(face,hit.x-j.pos.getX(),hit.y-j.pos.getY(),hit.z-j.pos.getZ());
        if(b==null)return;   // struck beside the deposit: not a miss
        hit(p,new Signal(4,j.token,0,0,0,0,b[0],b[1]));
    }
    /** Smoke test for #23: a deposit in front of the player, one aimed strike on the weak point and one beside it. */
    public static String testWorld(ServerPlayer p){
        ServerLevel level=p.level();
        Direction toward=Direction.fromYRot(p.getYRot());
        BlockPos pos=BlockPos.containing(p.getEyePosition()).relative(toward,2);
        level.setBlockAndUpdate(pos,ORE.get().defaultBlockState().setValue(VEIN,1));
        Deposits db=Deposits.get(level);
        db.entries.remove(pos.asLong());
        CompoundTag data=db.entries.computeIfAbsent(pos.asLong(),k->new CompoundTag());
        data.putInt("pattern",12345);data.putInt("tier",1);data.putInt("potential",potential(1,RNG));db.setDirty();
        ItemStack pick=new ItemStack(Items.DIAMOND_PICKAXE);
        p.setItemInHand(InteractionHand.MAIN_HAND,pick);
        Direction face=toward.getOpposite();
        WORLD.put(p.getUUID(),face);
        prompt(p,new Job(level,pos,pick,data,true,false,false,0,0,0));
        int[][] board=field(12345);
        StringBuilder out=new StringBuilder();
        for(int k=0;k<2;k++){
            int[] target=k==0?board[data.getIntOr("step",0)]:new int[]{board[data.getIntOr("step",0)][0]>0?-100:100,board[data.getIntOr("step",0)][1]>0?-55:55};
            double[] l=localAt(face,target[0],target[1],0);
            var aim=new net.minecraft.world.phys.Vec3(pos.getX()+l[0],pos.getY()+l[1],pos.getZ()+l[2]);
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,aim);
            Job j=sessions.get(p.getUUID());
            if(j==null){out.append(" no session");break;}
            int before=data.getIntOr("step",0),missBefore=data.getIntOr("miss",0);
            strikeAt(p,j,face);
            CompoundTag now=db.entries.get(pos.asLong());
            out.append(k==0?" aimed: step ":" beside: step ").append(before).append("->").append(now==null?-1:now.getIntOr("step",0))
               .append(" misses ").append(missBefore).append("->").append(now==null?-1:now.getIntOr("miss",0));
        }
        return "world mining face="+face+out+" session="+(WORLD.containsKey(p.getUUID()));
    }
    static void hit(ServerPlayer p,Signal s){
        Job j=sessions.get(p.getUUID());
        if(j==null||j.token!=s.token())return;
        sessions.remove(p.getUUID());
        if(s.mode()==-1)return;
        if(s.mode()!=4)return;
        if(!p.isAlive()||p.isSpectator()||p.level()!=j.level||!j.pos.closerToCenterThan(p.position(),6)
           ||j.tool!=p.getMainHandItem()||j.tool.isEmpty()||!j.level.getBlockState(j.pos).is(j.mining?ORE.get():j.fine?Workshop.WHEEL.get():Blocks.GRINDSTONE)){closeJob(p);return;}
        CompoundTag d=j.data;
        Deposits db=Deposits.get(j.level);
        if(j.mining?(db.entries.get(j.pos.asLong())!=d||j.revision!=d.getIntOr("rev",0)):!tag(j.tool).equals(d)){closeJob(p);return;}
        long ms=(System.nanoTime()-j.start)/1000000;
        if(ms>300000){closeJob(p);return;}
        int tier=d.getIntOr("tier",0),step=d.getIntOr("step",0),miss=d.getIntOr("miss",0),sum=d.getIntOr("sum",0);
        int[][] board=j.mining?field(d.getIntOr("pattern",0)):null;
        int[] point=j.mining?board[step]:null;
        int advantage=j.mining?Technique.advantage(tier,Picks.rank(j.tool)):0;
        if(advantage<0){closeJob(p);return;}
        if(!j.mining&&!Technique.validFrame(s.x(),ms,p.connection.latency(),false)){
            tell(p,"Timing interrupted • retry the same facet");
            prompt(p,j);return;
        }
        double scale=j.mining&&WORLD.containsKey(p.getUUID())?WORLD_SCALE:1;
        int value=j.mining?(pickIndex(s.x(),s.y(),board,tier,step,advantage,scale)==step?10000:0)
            :Technique.strike(tier,wheel(d),s.x(),j.fine,j.assist);
        int prior=step,oldMiss=miss;
        if(value==0&&miss<FAILS)miss++;
        if(j.mining&&Pockets.breaksExtra(oldMiss,miss,
                Pockets.tiers(d.getIntOr("pattern",0),tier).length-d.getIntOr("lost",0))){
                d.putInt("lost",d.getIntOr("lost",0)+1);
                sound(p,j.pos,SoundEvents.GLASS_BREAK);
                Voice.COIN.say("Crack!", "One bonus crystal shattered. {+Your mineral finds are safe.}").from("Cutting table").to(p);
        }
        if(value>0)step=j.mining?Technique.next(tier,prior,advantage):prior+1;
        if(j.mining&&value>0&&centerHit(s.x(),s.y(),point,tier,scale))d.putInt("centers",d.getIntOr("centers",0)+step-prior);
        sum+=value;
        d.putInt("rev",j.revision+1);d.putInt("step",step);d.putInt("miss",miss);d.putInt("sum",sum);
        if(j.mining)db.setDirty();
        else label(j.tool,d,NAME[tier]+" • In progress • "+step+"/"+CUTS[tier]+" • "+miss+"/5 cracks");
        if(value==0)sound(p,j.pos,miss==FAILS&&!j.mining?SoundEvents.GLASS_BREAK:SoundEvents.CALCITE_BREAK);
        else if(j.mining){
            j.level.playSound(null,j.pos,SoundEvents.DEEPSLATE_BREAK,SoundSource.BLOCKS,.36f,.95f+step*.012f);
            if(centerHit(s.x(),s.y(),point,tier,scale))
                j.level.playSound(null,j.pos,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,.4f,1.2f);
        }else sound(p,j.pos,value==10000?SoundEvents.AMETHYST_BLOCK_CHIME:SoundEvents.AMETHYST_BLOCK_HIT);
        Outcome end=outcome(j.mining,tier,step,miss);
        if(!j.mining&&cutYield(step,miss,sum)==0)end=Outcome.SHATTER;
        // Only a verified advance across a stage boundary grants loot. The persisted
        // step and revision were updated before granting, even on the final stage.
        Pockets.Find find=Pockets.EMPTY;
        if(j.mining&&Pockets.completed(tier,prior,step)){
            find=Pockets.find(d.getIntOr("pattern",0),Pockets.stage(tier,prior));
            if(find.count()>0){
                ItemStack ore=new ItemStack(material(find.mineral()),find.count());
                if(!p.getInventory().add(ore))p.drop(ore,false,net.minecraft.util.Prediction.SERVER_ONLY);
                p.level().playSound(null,j.pos,SoundEvents.ITEM_PICKUP,SoundSource.BLOCKS,.5f,1.25f);
            }
        }
        if(end==Outcome.CONTINUE){prompt(p,j,find);return;}
        if(j.mining&&end!=Outcome.SHATTER&&tier>=3)eternia.science.Research.dug(p);
        if(!j.mining||end==Outcome.SHATTER)closeJob(p);
        if(j.mining)exhaust(j,db);else {
            j.tool.shrink(1);
            int dust=dustCount(end==Outcome.SHATTER?0:cutYield(step,miss,sum));
            Lapidary.give(p,new ItemStack(Lapidary.POWDER.get(tier).get(),dust));
        }
        if(end==Outcome.SHATTER){
            burst(p,j.pos,false);
            if(j.mining){
                sound(p,j.pos,SoundEvents.GLASS_BREAK);
                Voice.COIN.say("Nothing but dust", "**Five misses.** {-All the crystals shattered.} {+The minerals are still yours.}").from("Cutting table").to(p);
            }else {
                if(miss<FAILS)sound(p,j.pos,SoundEvents.GLASS_BREAK);
                tell(p,"Crystal shattered • no yield remaining");
            }
            return;
        }
        burst(p,j.pos,true);
        ItemStack prize=new ItemStack(j.mining?RAW.get():GEM.get());
        CompoundTag out=new CompoundTag();out.putInt("tier",tier);
        int potential=d.getIntOr("potential",0);
        if(j.mining){
            int centers=d.getIntOr("centers",0),base=tier;

            tier=recoveredTier(base,miss,centers);
            out.putInt("tier",tier);

            if(WORLD.remove(p.getUUID())!=null){
                PacketDistributor.sendToPlayer(p,new MineFace(j.pos.asLong(),0,base,step,miss,d.getIntOr("pattern",0),0,report(d,find),false,tier));
                tell(p,"Extracted • "+NAME[tier]+" crystal"+(tier>base?" (refined by precise strikes)":""));
            }else PacketDistributor.sendToPlayer(p,new Signal(5,0,base,step,miss,centers,d.getIntOr("pattern",0),tier,report(d,find)));
            out.putInt("bonus",5*(FAILS-miss));
            label(prize,out,NAME[tier]+" • Uncut crystal • +"+out.getIntOr("bonus",0)+"% refinement");
            int seed=d.getIntOr("pattern",0);
            int[] tiers=Pockets.tiers(seed,base);
            for(int i=1;i<tiers.length-d.getIntOr("lost",0);i++){
                int extra=tiers[i];
                CompoundTag bonus=new CompoundTag();
                bonus.putInt("tier",extra);bonus.putInt("bonus",0);
                ItemStack raw=new ItemStack(RAW.get());
                label(raw,bonus,NAME[extra]+" • Uncut crystal");
                if(!p.getInventory().add(raw))p.drop(raw,false,net.minecraft.util.Prediction.SERVER_ONLY);
            }
        }else{
            int bp=cutYield(step,miss,sum),mp=capacity(potential,bp);
            if(perfectCut(tier,step,miss,sum))Honours.perfect(p,tier);
            prize=Lapidary.cut(tier,potential,bp);
            Voice.COIN.say(String.format(Locale.ROOT,"A %.2f%% cut",bp/100.0), String.format(Locale.ROOT,"It holds **%,d** of %,d energy.",mp,potential)).from("Cutting table").to(p);
        }
        if(!p.getInventory().add(prize))p.drop(prize,false,net.minecraft.util.Prediction.SERVER_ONLY);
    }
}
