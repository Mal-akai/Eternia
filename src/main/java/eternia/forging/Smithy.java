package eternia.forging;

import eternia.artisans.PlayerPoints;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import static eternia.forging.Smithing.*;

/** One paid project per character. Reopening a table renews the ticket without rerolling the work. */
public final class Smithy {
    private Smithy(){}
    static Identifier id(String path){return Identifier.fromNamespaceAndPath("eternia",path);}
    record Input(int ticket,int step,int key,String plan) implements CustomPacketPayload {
        static final Type<Input> TYPE=new Type<>(id("smith_input"));
        public Type<Input> type(){return TYPE;}
        static final StreamCodec<RegistryFriendlyByteBuf,Input> CODEC=StreamCodec.of(
            (b,a)->{b.writeInt(a.ticket);b.writeInt(a.step);b.writeInt(a.key);b.writeUtf(a.plan,7);},
            b->new Input(b.readInt(),b.readInt(),b.readInt(),b.readUtf(7)));
    }
    record View(int ticket,int seed,int level,String plan,String history,String last,String notice,boolean split,CompoundTag names) implements CustomPacketPayload {
        static final Type<View> TYPE=new Type<>(id("smith_view"));
        public Type<View> type(){return TYPE;}
        static final StreamCodec<RegistryFriendlyByteBuf,View> CODEC=StreamCodec.of(
            (b,a)->{b.writeInt(a.ticket);b.writeInt(a.seed);b.writeInt(a.level);b.writeUtf(a.plan);
                b.writeUtf(a.history);b.writeUtf(a.last);b.writeUtf(a.notice);b.writeBoolean(a.split);b.writeNbt(a.names);},
            b->new View(b.readInt(),b.readInt(),b.readInt(),b.readUtf(7),b.readUtf(MAX),b.readUtf(7),b.readUtf(256),b.readBoolean(),Objects.requireNonNullElseGet(b.readNbt(),CompoundTag::new)));
    }
    static void register(IEventBus bus){
        bus.addListener((RegisterPayloadHandlersEvent e)->{
            var r=e.registrar("1");
            r.playToClient(View.TYPE,View.CODEC,(v,c)->SmithScreen.receive(v));
            r.playToServer(Input.TYPE,Input.CODEC,(a,c)->{if(c.player() instanceof ServerPlayer p)input(p,a);});
        });
        NeoForge.EVENT_BUS.addListener(Smithy::open);
    }
    private static void open(RightClickBlock e){
        if(e.getHand()!=InteractionHand.MAIN_HAND||!e.getEntity().isShiftKeyDown()||!e.getItemStack().isEmpty()
            ||!e.getLevel().getBlockState(e.getPos()).is(Blocks.SMITHING_TABLE))return;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.SUCCESS);
        if(!(e.getEntity() instanceof ServerPlayer p)||p.isSpectator())return;
        openAt(p,e.getPos());
    }
    static void openAt(ServerPlayer p,BlockPos pos){
        var j=PlayerPoints.journal(p);
        j.putLong("smithPos",pos.asLong());
        j.putString("smithWorld",p.level().dimension().identifier().toString());
        show(p,"");
    }
    private static void show(ServerPlayer p,String message){
        var j=PlayerPoints.journal(p);
        int ticket=p.getRandom().nextInt();
        j.putInt("smithTicket",ticket);
        PlayerPoints.save(p);
        PacketDistributor.sendToPlayer(p,new View(ticket,j.getIntOr("smithSeed",0),Math.min(5,j.getIntOr("smithXP",0)/5),
            j.getStringOr("smithPlan",""),j.getStringOr("smithLog",""),j.getStringOr("smithLast","0000000"),message,
            !p.level().getBlockState(BlockPos.of(j.getLongOr("smithPos",0L))).is(Blocks.SMITHING_TABLE),Heritage.of(p.level()).names()));
    }
    static Item metal(Metal m){
        return switch(m){
            case IRON->Items.IRON_INGOT;case COPPER->Items.COPPER_INGOT;case GOLD->Items.GOLD_INGOT;
            case MYTHRIL->Forging.MAGISTEEL.get();case PURE->Forging.PURE.get();
            case STAR->Forging.ORICHALCUM.get();case ADAMANT->Forging.ADAMANTITE.get();
        };
    }
    static Map<Item,Integer> bill(Plan plan){
        Map<Item,Integer> cost=new LinkedHashMap<>();
        for(Metal m:plan.mix())cost.merge(metal(m),1,Integer::sum);
        cost.merge(metal(plan.support()),1,Integer::sum);
        cost.put(switch(plan.grip()){
            case 0->Items.OAK_PLANKS;case 1->Items.LEATHER;default->BuiltInRegistries.ITEM.getValue(id("heartwood"));
        },1);
        cost.put(Items.COAL,1);
        return cost;
    }
    /** "Need 2 Star Metal, 1 Coal", or nothing when every count is covered. */
    static String lacking(Map<Item,Integer> cost){
        var parts=new ArrayList<String>();
        cost.forEach((item,n)->{if(n>0)parts.add(n+" "+new ItemStack(item).getHoverName().getString().replace(" Ingot",""));});
        return parts.isEmpty()?"":"Need "+String.join(", ",parts);
    }
    private static String pay(ServerPlayer p,Plan plan){
        if(p.isCreative())return "";
        var cost=bill(plan);
        var inventory=p.getInventory();
        for(int i=0;i<36;i++){
            var stack=inventory.getItem(i);
            if(!stack.isEmpty())cost.computeIfPresent(stack.getItem(),(item,n)->n-stack.getCount());
        }
        String missing=lacking(cost);
        if(!missing.isEmpty())return missing;
        cost=bill(plan);
        for(int i=0;i<36;i++){
            var stack=inventory.getItem(i);
            Item item=stack.getItem();
            int n=Math.min(cost.getOrDefault(item,0),stack.getCount());
            if(n>0){stack.shrink(n);cost.put(item,cost.get(item)-n);}
        }
        inventory.setChanged();
        return "";
    }
    private static void input(ServerPlayer p,Input a){
        var j=PlayerPoints.journal(p);
        if(!p.isAlive()||p.isSpectator()||!j.contains("smithTicket")||a.ticket!=j.getIntOr("smithTicket",0)
            ||!p.level().dimension().identifier().toString().equals(j.getStringOr("smithWorld","")))return;
        var pos=BlockPos.of(j.getLongOr("smithPos",0L));
        if(p.distanceToSqr(Vec3.atCenterOf(pos))>36||!p.level().isLoaded(pos))return;
        var block=p.level().getBlockState(pos).getBlock();
        boolean split=block!=Blocks.SMITHING_TABLE;
        String code=j.getStringOr("smithPlan","");
        if(code.isEmpty()){
            Plan plan=Plan.parse(a.plan);
            if(a.step!=-1||plan==null||split&&!Stations.accepts(block,0))return;
            j.putString("smithLast",a.plan);   // kept even when a metal is missing, so nobody has to pick it all again
            String missing=pay(p,plan);
            if(!missing.isEmpty()){show(p,missing);return;}
            j.putString("smithPlan",a.plan);j.putString("smithLog","");
            j.putInt("smithSeed",p.getRandom().nextInt());
            show(p,"");return;
        }
        String history=j.getStringOr("smithLog","");
        if(a.step!=history.length())return;
        Plan plan=Plan.parse(code);
        if(plan==null)return;
        Work w=Work.replay(plan,j.getIntOr("smithSeed",0),Math.min(5,j.getIntOr("smithXP",0)/5),history);
        if(w==null)return;
        int stage=w.stage;
        if(split&&!Stations.accepts(block,stage))return;
        if(stage==4){
            if(a.key!=16)return;
            if(p.getInventory().getFreeSlot()<0){show(p,"Clear an inventory slot to collect.");return;}
            var out=product(p,w);
            Heritage.discover(p,out,plan);
            j.remove("smithPlan");j.remove("smithLog");j.remove("smithSeed");j.remove("smithTicket");
            if(!p.isCreative()&&w.quality()>=60)j.putInt("smithXP",Math.min(25,j.getIntOr("smithXP",0)+1));
            PlayerPoints.save(p);
            eternia.rewards.Rewards.give(p,out);
            eternia.guide.Guide.mark(p,"forge");
            p.level().playSound(null,pos,SoundEvents.PLAYER_LEVELUP,SoundSource.BLOCKS,.5f,1.25f);
            Heritage.say(p,"Forged **"+out.getHoverName().getString()+"** • {+"+grade(w.quality())+" "+w.quality()+"%}");
            return;
        }
        if(!w.act(a.key))return;
        j.putString("smithLog",w.log);
        if(split&&stage!=w.stage){
            j.remove("smithTicket");
            Heritage.say(p,"Work saved. Next: the **"+Stations.next(w.stage)+"**.");
        }
        PlayerPoints.save(p);
        long now=p.level().getGameTime();
        if(now-j.getLongOr("smithSound",-10L)>=3){
            j.putLong("smithSound",now);
            var sound=switch(stage){case 1->SoundEvents.ANVIL_USE;case 2->SoundEvents.FIRE_EXTINGUISH;
                case 3->SoundEvents.GRINDSTONE_USE;default->SoundEvents.LAVA_EXTINGUISH;};
            p.level().playSound(null,pos,sound,SoundSource.BLOCKS,.28f,1+plan.tier()*.1f);
        }
    }
    /** Real output fixture for the existing enchanting-table smoke test. Never given to the player. */
    public static ItemStack testBlade(ServerPlayer p){
        Plan plan=Plan.parse("0335542");
        if(bill(plan).values().stream().mapToInt(Integer::intValue).sum()!=7||bill(plan).containsKey(Items.AIR))
            throw new IllegalStateException("Invalid smithing ingredients");
        return product(p,new Work(plan,3,0));
    }
    static ItemStack product(ServerPlayer p,Work w){
        return product(w.plan,w.quality(),p.getName().getString(),Heritage.of(p.level()).name(w.plan));
    }
    static ItemStack product(Plan plan,int q,String maker,String alloy){
        int tool=plan.tool();
        boolean high=plan.high();
        var stack=new ItemStack(switch(tool){
            case 0->high?Items.DIAMOND_SWORD:Items.IRON_SWORD;
            case 1->high?Items.DIAMOND_PICKAXE:Items.IRON_PICKAXE;
            case 2->high?Items.DIAMOND_AXE:Items.IRON_AXE;
            case 3->Items.LEATHER_HELMET;case 4->Items.LEATHER_CHESTPLATE;
            case 5->Items.LEATHER_LEGGINGS;case 6->Items.LEATHER_BOOTS;
            default->throw new IllegalArgumentException();
        });
        stack.set(DataComponents.MAX_DAMAGE,plan.life(q));
        var add=AttributeModifier.Operation.ADD_VALUE;
        if(plan.armour()){
            var slot=EquipmentSlotGroup.bySlot(Heritage.slot(plan));
            String key="forged_"+tool;
            var armour=ItemAttributeModifiers.EMPTY
                .withModifierAdded(Attributes.ARMOR,new AttributeModifier(id(key+"_plate"),plan.protection(q),add),slot)
                .withModifierAdded(Attributes.ARMOR_TOUGHNESS,new AttributeModifier(id(key+"_support"),plan.support().tough*.18,add),slot)
                .withModifierAdded(Attributes.MOVEMENT_SPEED,new AttributeModifier(id(key+"_lining"),plan.mobility(),AttributeModifier.Operation.ADD_MULTIPLIED_BASE),slot);
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS,armour);
            stack.set(DataComponents.DYED_COLOR,new DyedItemColor(plan.tint()));
            // Plate, not leather: the iron armour's own pictures in the alloy's colour, so resource packs restyle it too.
            stack.set(DataComponents.EQUIPPABLE,Equippable.builder(Heritage.slot(plan)).setEquipSound(SoundEvents.ARMOR_EQUIP_IRON)
                .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID,id("forged"))).build());
        }else{
        var hand=EquipmentSlotGroup.MAINHAND;
        var modifiers=stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,ItemAttributeModifiers.EMPTY)
            .withModifierAdded(Attributes.ATTACK_DAMAGE,new AttributeModifier(id("forged_edge"),plan.damage(q),add),hand)
            .withModifierAdded(Attributes.ATTACK_SPEED,new AttributeModifier(id("forged_grip"),plan.speed(),add),hand);
        if(tool==0)modifiers=modifiers.withModifierAdded(Attributes.ARMOR,
            new AttributeModifier(id("forged_guard"),plan.support().tough*.18,add),hand);
        else modifiers=modifiers.withModifierAdded(Attributes.BLOCK_BREAK_SPEED,new AttributeModifier(id("forged_head"),
            (plan.hardness()-20)*.015+(factor(q)-1)*.55,AttributeModifier.Operation.ADD_MULTIPLIED_BASE),hand);
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS,modifiers);
        }
        var tag=new CompoundTag();
        tag.putString("smithId",UUID.randomUUID().toString());
        tag.putString("maker",maker);
        tag.putString("smithPlan",plan.code());tag.putInt("quality",q);tag.putInt("runicBoost",plan.rune());
        stack.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));
        stack.set(DataComponents.ITEM_NAME,Component.literal(alloy+" "+TOOLS[tool]).withColor(plan.tint()));
        var lore=new ArrayList<Component>();
        lore.add(Component.literal(RARITY[plan.tier()]+" • "+grade(q)+" "+q+"%").withColor(0xeec579));
        lore.add(Component.literal(plan.composition()));
        lore.add(Component.literal(plan.supportName()+": "+plan.support().label+" • "+GRIPS[plan.grip()]+" "+plan.gripName()));
        if(plan.rune()>0)lore.add(Component.literal("Runic amplification +"+plan.rune()).withColor(0x94f2ef));
        lore.add(Component.literal("Forged by "+maker));
        stack.set(DataComponents.LORE,new ItemLore(lore.stream().<Component>map(c->c.copy().withStyle(s->s.withItalic(false))).toList()));
        stack.set(DataComponents.ITEM_MODEL,id("forged_"+TOOLS[tool].toLowerCase(Locale.ROOT)));
        if(plan.armour())return stack;
        stack.set(DataComponents.CUSTOM_MODEL_DATA,new CustomModelData(List.of(),List.of(),List.of(),
            List.of(plan.tint(),plan.support().color,new int[]{0x95633c,0x673f36,0x497d66}[plan.grip()])));
        return stack;
    }
}
