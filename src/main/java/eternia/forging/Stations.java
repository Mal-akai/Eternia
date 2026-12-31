package eternia.forging;

import eternia.artisans.PlayerPoints;
import eternia.rewards.Rewards;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.neoforged.neoforge.registries.*;
import static eternia.forging.Smithing.*;
import static eternia.forging.Heritage.say;

public final class Stations {
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("eternia");
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("eternia");
    private static final Map<String,DeferredBlock<Block>> BY_ID=new LinkedHashMap<>();
    static final Map<String,DeferredItem<BlockItem>> ITEMS_BY_ID=new LinkedHashMap<>();
    private static final String[] BENCHES={"alloy_crucible","smith_anvil","quench_basin","finishing_wheel","assembly_table"};
    private static final String[] NAMES={"Alloy Crucible","Smith's Anvil","Quench Basin","Finishing Wheel","Assembly Table"};
    private static final BooleanProperty RUNNING=BooleanProperty.create("running");
    static void register(IEventBus bus){
        for(String id:BENCHES)station(id,false);
        for(String id:List.of("casting_table","smith_forge","engraving_table","dismantling_table"))station(id,false);
        station("smeltery",true);station("power_hammer",true);
        BLOCKS.register(bus);ITEMS.register(bus);
        NeoForge.EVENT_BUS.addListener(Stations::use);
    }
    private static void station(String id,boolean machine){
        DeferredBlock<Block> block=BLOCKS.registerBlock(id,p->machine?new Machine(p):new Bench(p),
            ()->BlockBehaviour.Properties.of().strength(3.5f,6f).sound(SoundType.METAL)
                .lightLevel(s->machine?s.getValue(RUNNING)?12:0:id.equals("alloy_crucible")||id.equals("smith_forge")?9:0)
                .requiresCorrectToolForDrops().noOcclusion().pushReaction(PushReaction.IMMOVEABLE));
        BY_ID.put(id,block);
        ITEMS_BY_ID.put(id,ITEMS.registerSimpleBlockItem(block));
    }
    public static Block engraver(){return BY_ID.get("engraving_table").get();}
    static String next(int stage){return NAMES[stage];}
    static boolean accepts(Block block,int stage){return block==BY_ID.get(BENCHES[stage]).get();}
    private static void use(RightClickBlock e){
        if(e.getHand()!=InteractionHand.MAIN_HAND)return;
        var pos=e.getPos();var state=e.getLevel().getBlockState(pos);
        Block block=state.getBlock();
        if(!(block instanceof Machine)&&!(block instanceof Bench))return;
        if(block==engraver()||e.getItemStack().getItem() instanceof BlockItem&&e.getEntity().isShiftKeyDown())return;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
        if(!(e.getEntity() instanceof ServerPlayer p)||p.isSpectator()||!p.isAlive()||p.distanceToSqr(Vec3.atCenterOf(pos))>36)return;
        if(block instanceof Machine){
            boolean running=!state.getValue(RUNNING);
            if(running&&block==BY_ID.get("power_hammer").get()&&!p.isCreative()&&PlayerPoints.journal(p).getIntOr("smithXP",0)<10){
                say(p,"{-Needs smith rank 3.} Forge **10** items at 60% or better first.");return;
            }
            p.level().setBlockAndUpdate(pos,state.setValue(RUNNING,running));
            if(running)p.level().scheduleTick(pos,block,20);
            String wrong=running?trouble(p.level(),pos,block==BY_ID.get("power_hammer").get()):"";
            say(p,!running?"**Stopped.**":wrong.isEmpty()?"{+Running.}":"**Switched on, but waiting.** "+wrong);return;
        }
        if(block==BY_ID.get("assembly_table").get()&&Heritage.plan(p.getMainHandItem())!=null&&!p.getOffhandItem().isEmpty()&&p.isShiftKeyDown()){Inlays.install(p);return;}
        if(block==BY_ID.get("casting_table").get()){pattern(p);return;}
        if(block==BY_ID.get("smith_forge").get()){repair(p);return;}
        if(block==BY_ID.get("dismantling_table").get()){salvage(p,pos);return;}
        var j=PlayerPoints.journal(p);
        Plan plan=Plan.parse(j.getStringOr("smithPlan",""));
        Work w=plan==null?null:Work.replay(plan,j.getIntOr("smithSeed",0),Math.min(5,j.getIntOr("smithXP",0)/5),j.getStringOr("smithTimed",""));
        int stage=w==null?0:w.stage;
        if(!accepts(block,stage)){say(p,"{-Not this one yet.} Go to the **"+next(stage)+"**.");return;}
        Smithy.openAt(p,pos);
    }
    private static final class Bench extends Block {Bench(Properties p){super(p);}}
    private static void pattern(ServerPlayer p){
        ItemStack held=p.getMainHandItem();
        if(held.is(Items.PAPER)){
            Plan copy=Plan.parse(Heritage.read(held).getStringOr("pattern",""));
            if(copy!=null){
                PlayerPoints.journal(p).putString("smithLast",copy.code());PlayerPoints.save(p);
                say(p,"{+Design loaded.} Open the **Alloy Crucible** or a **smithing table** to use it.");return;
            }
        }
        Plan plan=Heritage.plan(held);
        if(plan==null||!p.getOffhandItem().is(Items.PAPER)||p.getOffhandItem().has(DataComponents.CUSTOM_DATA)){
            say(p,"**To copy:** hold forged gear, with **plain paper** in your other hand. **To load:** hold a pattern.");return;
        }
        ItemStack paper=new ItemStack(Items.PAPER);
        var tag=new CompoundTag();tag.putString("pattern",plan.code());
        paper.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));
        paper.set(DataComponents.CUSTOM_NAME,Component.literal(Heritage.of(p.level()).name(plan)+" "+TOOLS[plan.tool()]+" pattern"));
        paper.set(DataComponents.LORE,new ItemLore(List.of(Component.literal(plan.composition()),
            Component.literal(plan.supportName()+": "+plan.support().label+" • "+GRIPS[plan.grip()]),
            Component.literal(plan.automatable()?"Power hammer compatible":"Hand forging required"))));
        if(!p.isCreative())p.getOffhandItem().shrink(1);
        Rewards.give(p,paper);
    }
    private static void repair(ServerPlayer p){
        var held=p.getMainHandItem();Plan plan=Heritage.plan(held);
        if(plan==null){say(p,"**Hold damaged forged gear**, with 1 ingot of its "+"guard, binding or reinforcement metal in your other hand.");return;}
        if(held.getDamageValue()==0){say(p,"{+It is not damaged.}");return;}
        if(!p.getOffhandItem().is(Smithy.metal(plan.support()))){say(p,"{-Put 1 "+plan.support().label+" ingot in your other hand.}");return;}
        if(!p.isCreative())p.getOffhandItem().shrink(1);
        held.setDamageValue(Math.max(0,held.getDamageValue()-Math.max(1,held.getMaxDamage()/4)));
        p.level().playSound(null,p.blockPosition(),SoundEvents.ANVIL_USE,SoundSource.BLOCKS,.5f,1.2f);
        say(p,"{+Repaired.} "+(held.getMaxDamage()-held.getDamageValue())+" / "+held.getMaxDamage()+" durability. Enchantments and growth are kept.");
    }
    private static void salvage(ServerPlayer p,BlockPos pos){
        ItemStack held=p.getMainHandItem();Plan plan=Heritage.plan(held);
        if(plan==null||p.isCreative()){say(p,"**Hold a forged item** in survival to see what it breaks down into.");return;}
        var data=Heritage.read(held);String serial=data.getStringOr("smithId","");
        var j=PlayerPoints.journal(p);long now=p.level().getGameTime();
        boolean nth=Heritage.growth(held).xp()>=2000;
        String key=serial+"@"+pos.asLong()+p.level().dimension().identifier();
        if(!p.isShiftKeyDown()||!key.equals(j.getStringOr("salvageOffer",""))||now>=j.getLongOr("salvageExpiry",0)){
            j.putString("salvageOffer",key);j.putLong("salvageExpiry",now+120);PlayerPoints.save(p);
            say(p,"{-This destroys the item and its enchantments for good.} You get **"+(nth?"1 Nth Metal ingot":"1 "+plan.support().label+" ingot")+
                "**. To do it, **sneak and use again** within 6 seconds.");return;
        }
        j.remove("salvageOffer");PlayerPoints.save(p);
        if(!Heritage.of(p.level()).redeem(serial)){say(p,"{-This item was already salvaged.}");return;}
        held.shrink(1);
        Rewards.give(p,new ItemStack(nth?Forging.HIIHIIROKANE.get():Smithy.metal(plan.support())));
    }
    static final class Machine extends Block {
        Machine(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(RUNNING,false));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(RUNNING);}
        @Override protected void tick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){
            if(!state.getValue(RUNNING))return;
            boolean press=this==BY_ID.get("power_hammer").get();
            if(level.getBlockState(pos.above()).is(Blocks.DROPPER)&&level.getBlockState(pos.below()).is(Blocks.BARREL)
                &&level.getBlockEntity(pos.above()) instanceof Container input&&level.getBlockEntity(pos.below()) instanceof Container output
                &&cycle(input,output,press,Heritage.of(level))){
                level.playSound(null,pos,press?SoundEvents.ANVIL_USE:SoundEvents.LAVA_EXTINGUISH,SoundSource.BLOCKS,.4f,1.1f);
                level.sendParticles(ParticleTypes.CRIT,pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,8,.35,.12,.35,.04);
            }
            level.scheduleTick(pos,this,press?200:100);
        }
    }
    /** Why a machine that was just switched on will do nothing, or an empty string. */
    private static String trouble(ServerLevel l,BlockPos pos,boolean press){
        if(!(l.getBlockState(pos.above()).is(Blocks.DROPPER)&&l.getBlockEntity(pos.above()) instanceof Container in))return "Put a **dropper on top** and fill it.";
        if(!l.getBlockState(pos.below()).is(Blocks.BARREL))return "Put a **barrel underneath** for what it makes.";
        if(!press){
            boolean ore=false;
            for(int i=0;i<in.getContainerSize();i++){var s=in.getItem(i);ore|=s.is(Items.RAW_IRON)||s.is(Items.RAW_COPPER)||s.is(Items.RAW_GOLD);}
            return !ore?"Put **raw iron, copper or gold** in the dropper.":in.countItem(Items.COAL)==0?"Put **coal** in the dropper.":"";
        }
        Plan plan=in.getItem(0).is(Items.PAPER)?Plan.parse(Heritage.read(in.getItem(0)).getStringOr("pattern","")):null;
        if(plan==null)return "Put a **pattern** from the Casting Table in the dropper's **first slot**.";
        if(!plan.automatable())return "{-This pattern must be forged by hand.} The hammer works iron, copper, gold and Mythril.";
        var need=Smithy.bill(plan);
        need.replaceAll((item,n)->n-in.countItem(item));
        String lacking=Smithy.lacking(need);
        return lacking.isEmpty()?"":"**"+lacking+"** in the dropper.";
    }
    /** Plan the entire transaction before touching either vanilla inventory. Never eject overflow. */
    static boolean cycle(Container input,Container output,boolean press,Heritage ledger){
        if(input==output)return false;
        var cost=new LinkedHashMap<Item,Integer>();
        ItemStack result;
        if(press){
            ItemStack sheet=input.getItem(0);
            if(!sheet.is(Items.PAPER))return false;
            var plan=Plan.parse(Heritage.read(sheet).getStringOr("pattern",""));
            if(plan==null||!plan.automatable())return false;
            cost.putAll(Smithy.bill(plan));
            result=Smithy.product(plan,60,"Power Hammer",ledger.name(plan));
        }else{
            Item raw=null,metal=null;int n=0;
            for(int i=0;i<input.getContainerSize();i++){
                var s=input.getItem(i);
                if(s.isEmpty())continue;
                if(raw==null){
                    if(s.is(Items.RAW_IRON))metal=Items.IRON_INGOT;
                    else if(s.is(Items.RAW_COPPER))metal=Items.COPPER_INGOT;
                    else if(s.is(Items.RAW_GOLD))metal=Items.GOLD_INGOT;
                    else continue;
                    raw=s.getItem();
                }
                if(s.is(raw))n=Math.min(8,n+s.getCount());
            }
            if(n==0)return false;
            cost.put(raw,n);cost.put(Items.COAL,1);result=new ItemStack(metal,n);
        }
        int target=-1;
        for(int i=0;i<output.getContainerSize();i++){
            ItemStack there=output.getItem(i);
            if(there.isEmpty()){if(target<0)target=i;}
            else if(ItemStack.isSameItemSameComponents(there,result)&&there.getCount()+result.getCount()<=there.getMaxStackSize()){target=i;break;}
        }
        if(target<0)return false;
        int[] take=new int[input.getContainerSize()];
        for(int i=0;i<take.length;i++){
            ItemStack s=input.getItem(i);Item item=s.getItem();
            int needed=cost.getOrDefault(item,0);
            take[i]=Math.min(needed,s.getCount());
            if(take[i]>0)cost.put(item,needed-take[i]);
        }
        if(cost.values().stream().anyMatch(n->n>0))return false;
        for(int i=0;i<take.length;i++)if(take[i]>0)input.removeItem(i,take[i]);
        result.grow(output.getItem(target).getCount());
        output.setItem(target,result);input.setChanged();output.setChanged();
        return true;
    }
}
