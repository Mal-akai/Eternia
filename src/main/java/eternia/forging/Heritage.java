package eternia.forging;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.*;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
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
    static void register(){
        var bus=NeoForge.EVENT_BUS;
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
    static int say(ServerPlayer p,String msg){p.sendSystemMessage(Component.literal(msg).withColor(0xeec579));return 1;}
    String name(Plan plan){return data.getStringOr("name_"+plan.alloyKey(),plan.alloy());}
    static void discover(ServerPlayer p,ItemStack stack,Plan plan){
        if(p.isCreative()||!plan.alloy().equals("Alloy")||read(stack).getIntOr("quality",0)<60)return;
        var h=of(p.level());String key=plan.alloyKey();
        if(h.data.contains("owner_"+key))return;
        h.data.putString("owner_"+key,p.getStringUUID());
        h.data.putString("smith_"+key,p.getName().getString());h.setDirty();
        say(p,"You discovered a stable alloy! Hold it and use /alloy name <name>.");
    }
    static int describe(ServerPlayer p){
        Plan plan=plan(p.getMainHandItem());
        if(plan==null)return say(p,"Hold a forged item. Discover a new blend at 60% quality to name it.");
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
        stack.set(DataComponents.CUSTOM_NAME,Component.literal(name+" "+TOOLS[plan.tool()]).withColor(plan.tint()));
        for(var player:p.level().getServer().getPlayerList().getPlayers())
            say(player,p.getName().getString()+" has discovered "+name+"!");
        return 1;
    }
    static final int[] MILESTONES={100,500,2000};
    static int rank(int xp){return xp>=2000?3:xp>=500?2:xp>=100?1:0;}
    static Component progress(int xp){
        int r=rank(xp);
        String label=switch(r){case 0->"Forged";case 1->"Awakened";case 2->"Evolved";default->"Ascendant";};
        return Component.literal(label+(r==3?" • Nth Metal recoverable":" • "+xp+"/"+MILESTONES[r]+" growth")).withColor(0x8be1db);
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
        if(plan.tool()==1&&e.getState().is(Tags.Blocks.ORES))grow(p,stack,EquipmentSlot.MAINHAND,4);
        if(plan.tool()==2&&e.getState().is(BlockTags.LOGS))grow(p,stack,EquipmentSlot.MAINHAND,2);
    }
    static void grow(ServerPlayer p,ItemStack stack,EquipmentSlot slot,int gain){
        if(p.isCreative()||p.isSpectator())return;
        Plan plan=plan(stack);
        if(plan==null||slot(plan)!=slot)return;
        var d=read(stack);
        int was=d.getIntOr("growth",0);
        long now=p.level().getGameTime();
        if(was>=2000||now<d.getLongOr("nextGrowth",0L))return;
        int xp=Math.min(2000,was+gain);
        d.putLong("nextGrowth",now+20);d.putInt("growth",xp);
        stack.set(DataComponents.CUSTOM_DATA,CustomData.of(d));
        var lines=new ArrayList<>(stack.getOrDefault(DataComponents.LORE,ItemLore.EMPTY).lines());
        if(!lines.isEmpty())lines.set(lines.size()-1,progress(xp));
        else lines.add(progress(xp));
        stack.set(DataComponents.LORE,new ItemLore(lines));
        if(rank(xp)==rank(was))return;
        var stat=plan.armour()?Attributes.ARMOR_TOUGHNESS:plan.tool()==1?Attributes.MINING_EFFICIENCY:Attributes.ATTACK_DAMAGE;
        var bonus=new AttributeModifier(id("evolution_"+plan.tool()+"_"+rank(xp)),plan.armour()?.5:1,AttributeModifier.Operation.ADD_VALUE);
        var mods=stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,ItemAttributeModifiers.EMPTY);
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS,mods.withModifierAdded(stat,bonus,EquipmentSlotGroup.bySlot(slot)));
        stack.set(DataComponents.MAX_DAMAGE,stack.getMaxDamage()+50);
        p.sendSystemMessage(Component.empty().append(stack.getHoverName()).append(" • ").append(progress(xp)));
    }
    boolean redeem(String serial){
        if(serial.isBlank()||data.contains("spent_"+serial))return false;
        data.putBoolean("spent_"+serial,true);setDirty();return true;
    }
}
