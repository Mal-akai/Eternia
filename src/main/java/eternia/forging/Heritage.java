package eternia.forging;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import eternia.text.Emphasis;
import io.netty.buffer.ByteBuf;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.*;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import static eternia.forging.Smithing.*;
import static eternia.forging.Smithy.id;

/** The discovery ledger and receipts for destroyed items belong to the save, across dimensions. */
final class Heritage extends SavedData {
    private static final SavedDataType<Heritage> TYPE=new SavedDataType<>(id("smith_heritage"),
        Heritage::new,CompoundTag.CODEC.xmap(Heritage::new,h->h.data),null);
    private final CompoundTag data;
    Heritage(){this(new CompoundTag());}
    private Heritage(CompoundTag d){data=d.copy();}
    static Heritage of(ServerLevel world){return world.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);}
    static void register(IEventBus mod){
        COMPONENTS.register(mod);
        var bus=NeoForge.EVENT_BUS;
        bus.addListener(Heritage::tooltip);
        bus.addListener(Heritage::combat);
        bus.addListener(EventPriority.LOWEST,Heritage::mined);
        bus.addListener((RegisterCommandsEvent e)->e.getDispatcher().register(Commands.literal("alloy")
            .executes(c->describe(c.getSource().getPlayerOrException()))
            .then(Commands.literal("name").then(Commands.argument("name",StringArgumentType.greedyString())
                .executes(c->nameHeld(c.getSource().getPlayerOrException(),StringArgumentType.getString(c,"name")))))));
    }
    static CompoundTag read(ItemStack stack){return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();}
    static Plan plan(ItemStack stack){
        if(stack.isEmpty()||stack.getCount()!=1||!stack.has(DataComponents.CUSTOM_DATA))return null;
        var d=read(stack);
        return d.contains("smithId")?Plan.parse(d.getStringOr("smithPlan","")):null;
    }
    static EquipmentSlot slot(Plan plan){
        return switch(plan.tool()){
            case 3->EquipmentSlot.HEAD;case 4->EquipmentSlot.CHEST;case 5->EquipmentSlot.LEGS;case 6->EquipmentSlot.FEET;
            default->EquipmentSlot.MAINHAND;
        };
    }
    static int say(ServerPlayer p,String msg){p.sendSystemMessage(Emphasis.CHAT.of(msg).withColor(0xe8dfcb));return 1;}
    /** Every alloy named in this world, by its mix. The smithing screen shows these instead of a plain "Alloy". */
    CompoundTag names(){
        var out=new CompoundTag();
        for(String k:data.keySet())if(k.startsWith("name_"))out.putString(k.substring(5),data.getStringOr(k,""));
        return out;
    }
    /** Growth has a component of its own, so gaining it does not make the held item dip as if it had been swapped. */
    record Growth(int xp,long next){
        static final Growth NONE=new Growth(0,0);
        static final Codec<Growth> CODEC=RecordCodecBuilder.create(i->i.group(Codec.INT.fieldOf("xp").forGetter(Growth::xp),
            Codec.LONG.optionalFieldOf("next",0L).forGetter(Growth::next)).apply(i,Growth::new));
        static final StreamCodec<ByteBuf,Growth> STREAM=ByteBufCodecs.VAR_INT.map(xp->new Growth(xp,0),Growth::xp);
    }
    private static final DeferredRegister.DataComponents COMPONENTS=DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE,"eternia");
    static final Supplier<DataComponentType<Growth>> GROWTH=COMPONENTS.registerComponentType("forged_growth",
        b->b.persistent(Growth.CODEC).networkSynchronized(Growth.STREAM).ignoreSwapAnimation());
    static Growth growth(ItemStack stack){
        var g=stack.get(GROWTH.get());
        return g!=null?g:new Growth(read(stack).getIntOr("growth",0),0);   // items forged before 29 Dec 2026 kept it in custom data
    }
    /** Moves growth out of an older item's custom data and its description. */
    private static void modernize(ItemStack stack){
        var d=read(stack);
        d.remove("growth");d.remove("nextGrowth");
        stack.set(DataComponents.CUSTOM_DATA,CustomData.of(d));
        var lines=stack.getOrDefault(DataComponents.LORE,ItemLore.EMPTY).lines();
        if(oldLine(lines))stack.set(DataComponents.LORE,new ItemLore(List.copyOf(lines.subList(0,lines.size()-1))));
    }
    private static boolean oldLine(List<Component> lines){
        return !lines.isEmpty()&&lines.getLast().getString().matches("(Forged|Awakened|Evolved|Ascendant) • .*");
    }
    private static void tooltip(ItemTooltipEvent e){
        var stack=e.getItemStack();
        if(plan(stack)==null||!stack.has(GROWTH.get())&&oldLine(stack.getOrDefault(DataComponents.LORE,ItemLore.EMPTY).lines()))return;
        int at=Math.min(e.getToolTip().size(),1+stack.getOrDefault(DataComponents.LORE,ItemLore.EMPTY).lines().size());
        e.getToolTip().add(at,progress(growth(stack).xp));
    }
    String name(Plan plan){return data.getStringOr("name_"+plan.alloyKey(),plan.alloy());}
    static void discover(ServerPlayer p,ItemStack stack,Plan plan){
        if(p.isCreative()||!plan.alloy().equals("Alloy")||read(stack).getIntOr("quality",0)<60)return;
        var h=of(p.level());String key=plan.alloyKey();
        if(h.data.contains("owner_"+key))return;
        h.data.putString("owner_"+key,p.getStringUUID());
        h.data.putString("smith_"+key,p.getName().getString());h.setDirty();
        say(p,"{+You discovered a new alloy!} Hold it and type **/alloy name** and a name. It keeps that name **forever**.");
    }
    static int describe(ServerPlayer p){
        Plan plan=plan(p.getMainHandItem());
        if(plan==null)return say(p,"**Hold a forged item.** Forge a new mix at 60% or better and you may **name it**.");
        var h=of(p.level());
        String key=plan.alloyKey();
        return say(p,h.name(plan)+" • "+plan.composition()+" • "+h.data.getStringOr("smith_"+key,plan.alloy().equals("Alloy")?"Undiscovered":"Known material"));
    }
    static int nameHeld(ServerPlayer p,String raw){
        ItemStack stack=p.getMainHandItem();
        Plan plan=plan(stack);
        if(plan==null||p.isSpectator())return say(p,"Hold your forged alloy.");
        String key=plan.alloyKey(),name=raw.strip().replaceAll(" +"," ");
        var h=of(p.level());
        if(!p.getStringUUID().equals(h.data.getStringOr("owner_"+key,"")))return say(p,"Only the original discoverer may name this blend.");
        if(h.data.contains("name_"+key))return say(p,"This alloy already has a permanent name.");
        String lower=name.toLowerCase(Locale.ROOT);
        if(!name.matches("[A-Za-z][A-Za-z0-9 '-]{2,23}"))return say(p,"Use 3–24 letters, numbers, spaces, hyphens or apostrophes.");
        if(h.data.contains("taken_"+lower)||List.of("nth metal","alloy","aetherium","adamythril","celestium").contains(lower)
           ||Arrays.stream(METALS).anyMatch(m->m.label.equalsIgnoreCase(name)))return say(p,"That name is already taken.");
        h.data.putString("name_"+key,name);h.data.putString("taken_"+lower,key);h.setDirty();
        stack.remove(DataComponents.CUSTOM_NAME);
        stack.set(DataComponents.ITEM_NAME,Component.literal(name+" "+TOOLS[plan.tool()]).withColor(plan.tint()));
        for(var player:p.level().getServer().getPlayerList().getPlayers())
            say(player,"**"+p.getName().getString()+"** has discovered {+"+name+"}!");
        return 1;
    }
    static final int[] MILESTONES={100,500,2000};
    static int rank(int xp){return xp>=2000?3:xp>=500?2:xp>=100?1:0;}
    private static final String[] NAMES={"Forged","Awakened","Evolved","Ascendant"};
    static Component progress(int xp){
        int r=rank(xp);
        return Component.literal(NAMES[r]+(r==3?" • Nth Metal recoverable":" • "+xp+"/"+MILESTONES[r]+" growth")).withColor(0x8be1db);
    }
    private static final EquipmentSlot[] WORN={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
    static void combat(LivingDamageEvent.Post e){
        if(e.getInflictedDamage()<=0)return;
        if(e.getEntity() instanceof Mob&&e.getSource().is(DamageTypes.PLAYER_ATTACK)&&e.getSource().getDirectEntity() instanceof ServerPlayer p)
            grow(p,p.getMainHandItem(),EquipmentSlot.MAINHAND,Math.clamp((int)e.getInflictedDamage(),1,12));
        if(e.getEntity() instanceof ServerPlayer p&&e.getSource().getEntity() instanceof Mob)
            for(var slot:WORN)grow(p,p.getItemBySlot(slot),slot,Math.clamp((int)e.getInflictedDamage(),1,10));
    }
    static void mined(BlockDropsEvent e){
        if(e.getDrops().isEmpty()||!(e.getBreaker() instanceof ServerPlayer p))return;
        var stack=p.getMainHandItem();var plan=plan(stack);
        if(plan==null||!ItemStack.isSameItem(stack,e.getTool()))return;
        if(plan.tool()==1&&e.getState().is(Tags.Blocks.ORES)
            &&e.getDrops().stream().noneMatch(d->d.getItem().is(e.getState().getBlock().asItem())))   // no placing one ore again and again with Silk Touch
            grow(p,stack,EquipmentSlot.MAINHAND,4);
        if(plan.tool()==2&&e.getState().is(BlockTags.LOGS))grow(p,stack,EquipmentSlot.MAINHAND,2);
    }
    static void grow(ServerPlayer p,ItemStack stack,EquipmentSlot slot,int gain){
        if(p.isCreative()||p.isSpectator())return;
        Plan plan=plan(stack);
        if(plan==null||slot(plan)!=slot)return;
        var g=growth(stack);
        int was=g.xp;
        long now=p.level().getGameTime();
        if(was>=2000||now<g.next&&g.next-now<=20)return;
        int xp=Math.min(2000,was+gain);
        if(read(stack).contains("growth")||oldLine(stack.getOrDefault(DataComponents.LORE,ItemLore.EMPTY).lines()))modernize(stack);
        stack.set(GROWTH.get(),new Growth(xp,now+20));
        if(rank(xp)==rank(was))return;
        var stat=plan.armour()?Attributes.ARMOR_TOUGHNESS:plan.tool()==1?Attributes.MINING_EFFICIENCY:Attributes.ATTACK_DAMAGE;
        var bonus=new AttributeModifier(id("evolution_"+plan.tool()+"_"+rank(xp)),plan.armour()?.5:1,AttributeModifier.Operation.ADD_VALUE);
        var mods=stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,ItemAttributeModifiers.EMPTY);
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS,mods.withModifierAdded(stat,bonus,EquipmentSlotGroup.bySlot(slot)));
        stack.set(DataComponents.MAX_DAMAGE,stack.getMaxDamage()+50);
        String gain2=plan.armour()?"+0.5 armour toughness":plan.tool()==1?"+1 mining efficiency":"+1 attack damage";
        say(p,"**"+stack.getHoverName().getString()+"** is now {+"+NAMES[rank(xp)]+"}: "+gain2+" and +50 durability.");
        p.level().playSound(null,p.blockPosition(),SoundEvents.PLAYER_LEVELUP,SoundSource.PLAYERS,.4f,1.5f);
    }
    boolean redeem(String serial){
        if(serial.isBlank()||data.contains("spent_"+serial))return false;
        data.putBoolean("spent_"+serial,true);setDirty();return true;
    }
}
