package eternia.relics;

import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.LinkedHashMap;
import java.util.Map;

/** Initial original native armaments. No external skill, enchantment or energy dependency.
 *  Values are playtest tuning, not lore or finalized conceptual authorities. */
public final class SacredRelics {
    public static final String ID="eternia_relics";
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(ID);
    private static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,ID);
    private static final Map<String,DeferredItem<Item>> ARMAMENTS=new LinkedHashMap<>();
    private static final DeferredItem<Item> CORE=ITEMS.registerSimpleItem("engraving_core",()->new Item.Properties().rarity(Rarity.RARE));
    private static final DeferredItem<Item> GUARD=ITEMS.registerSimpleItem("relic_guard",()->new Item.Properties().rarity(Rarity.RARE));
    private record Spec(String id,float bonus,float speed,double reach,double sweep,String hint){}
    // Public-domain legendary weapon names from the historical Eternia inventory.
    // Distinct original models; no game/anime character, depiction or named external ability.
    private static final Spec[] STOCK={
        new Spec("balmung",30f,-3.0f,.55,.15,"Heavy greatblade • extra melee damage against native Dragonkind"),
        new Spec("durandal",26f,-2.55f,.20,.0,"Reinforced blade • modest bonus against armored enemies, not armor bypass"),
        new Spec("excalibur",28f,-2.65f,.25,.20,"Balanced long blade • wide ordinary sweep"),
        new Spec("fragarach",18f,-1.65f,.0,.0,"Quick dueling blade • faster recovery"),
        new Spec("harpe",23f,-2.40f,.15,.50,"Hooked blade • sweeping attacks"),
        new Spec("gae_bolg",24f,-2.75f,1.35,.0,"Long spear • extended melee reach")
    };
    private static Identifier key(String k){return Identifier.fromNamespaceAndPath(ID,k);}
    private static ItemAttributeModifiers mods(Spec s){
        var b=ItemAttributeModifiers.builder()
            .add(Attributes.ATTACK_DAMAGE,new AttributeModifier(key("base_damage"),s.bonus()+4,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND)
            .add(Attributes.ATTACK_SPEED,new AttributeModifier(key("base_speed"),s.speed(),AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND);
        if(s.reach()!=0)b.add(Attributes.ENTITY_INTERACTION_RANGE,new AttributeModifier(key("reach"),s.reach(),AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND);
        if(s.sweep()!=0)b.add(Attributes.SWEEPING_DAMAGE_RATIO,new AttributeModifier(key("sweep"),s.sweep(),AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND);
        return b.build();
    }
    private static final class RelicWeapon extends Item {
        final Spec spec;
        RelicWeapon(Item.Properties p, Spec s) {
            super(p.sword(ToolMaterial.NETHERITE,s.bonus(),s.speed()).rarity(Rarity.EPIC).fireResistant().attributes(mods(s)));
            spec=s;
        }
        @Override public void appendHoverText(ItemStack stack,Item.TooltipContext c,net.minecraft.world.item.component.TooltipDisplay display,java.util.function.Consumer<Component> out,TooltipFlag flag){
            out.accept(Component.literal(spec.hint()).withStyle(net.minecraft.ChatFormatting.GRAY));
            out.accept(Component.literal("Sacred Relic • physical armament").withStyle(net.minecraft.ChatFormatting.GOLD));
        }
    }
    public static void register(IEventBus bus){
        for(Spec s:STOCK) ARMAMENTS.put(s.id(),ITEMS.registerItem(s.id(),p->new RelicWeapon(p,s)));
        TABS.register("sacred_relics",()->CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.eternia_relics.sacred_relics"))
            .icon(()->new ItemStack(ARMAMENTS.get("balmung").get()))
            .displayItems((params,out)->{out.accept(CORE.get());out.accept(GUARD.get());ARMAMENTS.values().forEach(item->out.accept(item.get()));}).build());
        ITEMS.register(bus);TABS.register(bus);
        NeoForge.EVENT_BUS.addListener(SacredRelics::strike);
    }
    // Only a player's direct melee attack with the actual held relic. Bounded and
    // ordinary incoming damage, so existing resistance/barrier/armor can still act.
    static void strike(LivingIncomingDamageEvent e){
        if(e.isCanceled()||e.getAmount()<=0||!e.getSource().is(DamageTypes.PLAYER_ATTACK)
            ||!(e.getSource().getDirectEntity() instanceof ServerPlayer p)
            || !(p.getMainHandItem().getItem() instanceof RelicWeapon weapon))return;
        double factor=1;
        if(weapon.spec.id().equals("balmung")){
            var id=BuiltInRegistries.ENTITY_TYPE.getKey(e.getEntity().getType());
            if(id!=null&&id.getNamespace().equals("eternia_dragonkind")&&id.getPath().endsWith("_dragon"))factor=1.25;
        }else if(weapon.spec.id().equals("durandal")){
            factor=1+Math.min(.20,Math.max(0,e.getEntity().getArmorValue())*.006);
        }
        if(factor>1)e.setAmount((float)(e.getAmount()*factor));
    }
    private SacredRelics(){}
}
