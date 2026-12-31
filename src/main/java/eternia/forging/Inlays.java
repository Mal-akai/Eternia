package eternia.forging;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import java.util.ArrayList;
import static eternia.forging.Smithing.*;

/** Permanent, paid, one-per-kind additions to actual forged equipment. No ticking or world-position state. */
final class Inlays {
    private Inlays(){}
    private static final String GEM="inlayGem",DRAGON="inlayDragon",MONSTER="inlayMonster";
    private static final TagKey<net.minecraft.world.item.Item> HIDES=TagKey.create(Registries.ITEM,Smithy.id("hides"));
    private static final TagKey<net.minecraft.world.item.Item> TROPHIES=TagKey.create(Registries.ITEM,Smithy.id("apex_parts"));

    static String kind(ItemStack material,Plan plan){
        if(material.isEmpty())return "";
        var key=BuiltInRegistries.ITEM.getKey(material.getItem());
        var data=Heritage.read(material);
        if(key.toString().equals("eternia_artisans:gem")&&data.getIntOr("tier",-1)>=2&&data.getIntOr("tier",7)<=6
            &&data.getIntOr("mp",0)>=100&&data.getIntOr("quality",0)>=5000)return GEM;
        if(key.getNamespace().equals("eternia_dragonkind")&&key.getPath().endsWith(plan.armour()?"_scale":"_claw"))return DRAGON;
        if(material.is(plan.armour()?HIDES:TROPHIES))return MONSTER;
        return "";
    }
    static String install(ItemStack gear,ItemStack material,boolean creative){
        Plan plan=Heritage.plan(gear);
        if(plan==null)return "Hold hand-forged equipment.";
        var data=Heritage.read(gear);
        if(data.getIntOr("quality",0)<60)return "The work must be Standard (60%) or better.";
        String kind=kind(material,plan);
        if(kind.isEmpty())return "Use a Rare+ cut gem (50% quality, 100 energy), "+(plan.armour()?"dragon scale or monster hide.":"dragon claw or apex trophy.");
        if(data.contains(kind))return "That socket is already filled.";
        int potency=kind.equals(GEM)?Math.min(8,2+Heritage.read(material).getIntOr("tier",2)):1;
        data.putInt(kind,potency);
        if(kind.equals(GEM))data.putInt("runicBoost",Math.min(2,plan.rune()+1));
        gear.set(DataComponents.CUSTOM_DATA,CustomData.of(data));
        var current=gear.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,ItemAttributeModifiers.EMPTY);
        gear.set(DataComponents.ATTRIBUTE_MODIFIERS,stats(gear,plan,Smithy.stats(plan,data.getIntOr("quality",60),Heritage.rank(Heritage.growth(gear).xp()),current)));
        var lore=new ArrayList<>(gear.getOrDefault(DataComponents.LORE,ItemLore.EMPTY).lines());
        lore.add(Component.literal(switch(kind){
            case GEM->"Gem socket: +"+potency+"% magic • runic +1 (max +2)";
            case DRAGON->plan.armour()?"Dragon scale: +5% plate protection":"Dragon claw: +8% strike damage";
            default->plan.armour()?"Monster hide: +0.5 toughness":"Apex trophy: +5% strike damage";
        }).withColor(0x9fd8ff).withStyle(s->s.withItalic(false)));
        gear.set(DataComponents.LORE,new ItemLore(lore));
        if(!creative)material.shrink(1);
        return "";
    }
    static void install(ServerPlayer p){
        String result=install(p.getMainHandItem(),p.getOffhandItem(),p.isCreative());
        if(result.isEmpty()){
            p.getInventory().setChanged();
            Heritage.say(p,"{+Inlay fitted.} Its gift stays with the piece, even after evolution.");
        }else Heritage.say(p,"{-"+result+"}");
    }
    static ItemAttributeModifiers stats(ItemStack stack,Plan plan,ItemAttributeModifiers base){
        var data=Heritage.read(stack);
        var slot=net.minecraft.world.entity.EquipmentSlotGroup.bySlot(Heritage.slot(plan));
        // These IDs are stable and recalculated, so reloading or evolving cannot stack a second copy.
        if(data.contains(DRAGON)){
            if(plan.armour())base=base.withModifierAdded(Attributes.ARMOR,
                new AttributeModifier(Smithy.id("forged_inlay_dragon"),plan.protection(data.getIntOr("quality",60))*.05,AttributeModifier.Operation.ADD_VALUE),slot);
            else base=base.withModifierAdded(Attributes.ATTACK_DAMAGE,
                new AttributeModifier(Smithy.id("forged_inlay_dragon"),.08,AttributeModifier.Operation.ADD_MULTIPLIED_BASE),slot);
        }
        if(data.contains(MONSTER)){
            if(plan.armour())base=base.withModifierAdded(Attributes.ARMOR_TOUGHNESS,
                new AttributeModifier(Smithy.id("forged_inlay_monster"),.5,AttributeModifier.Operation.ADD_VALUE),slot);
            else base=base.withModifierAdded(Attributes.ATTACK_DAMAGE,
                new AttributeModifier(Smithy.id("forged_inlay_monster"),.05,AttributeModifier.Operation.ADD_MULTIPLIED_BASE),slot);
        }
        return base;
    }
    static double magic(ServerPlayer p){
        int bonus=0;
        for(var slot:new EquipmentSlot[]{EquipmentSlot.MAINHAND,EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET}){
            var stack=p.getItemBySlot(slot);Plan plan=Heritage.plan(stack);
            if(plan!=null&&Heritage.slot(plan)==slot)bonus+=Math.clamp(Heritage.read(stack).getIntOr(GEM,0),0,8);
        }
        return Math.min(20,bonus)/100.0;
    }
}
