package eternia.dragonkind;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.item.equipment.Equippable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = "eternia")
public final class DragonWings extends Item {
    private static final Identifier LIFT=Identifier.fromNamespaceAndPath(Dragonkind.ID,"wing_lift");
    // Synced, zero-value flag for observers. Never contributes flight permission.
    static final Identifier BEATING=Identifier.fromNamespaceAndPath(Dragonkind.ID,"wing_motion");
    private static final AttributeModifier ACTIVE=new AttributeModifier(BEATING,0,AttributeModifier.Operation.ADD_VALUE);
    private static final Identifier BACK=Identifier.fromNamespaceAndPath(Dragonkind.ID,"back_lift");
    private static final AttributeModifier BACK_LIFT=new AttributeModifier(BACK,1,AttributeModifier.Operation.ADD_VALUE);
    final String affinity;
    public DragonWings(Item.Properties p,String affinity){
        super(p.durability(432).component(DataComponents.GLIDER,net.minecraft.util.Unit.INSTANCE).component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST)
            .setAsset(net.minecraft.resources.ResourceKey.create(net.minecraft.world.item.equipment.EquipmentAssets.ROOT_ID,
                Identifier.fromNamespaceAndPath(Dragonkind.ID,"dragon_gear/"+affinity))).build()).fireResistant().rarity(Rarity.EPIC)
            .component(DataComponents.UNBREAKABLE,net.minecraft.util.Unit.INSTANCE)
            .attributes(ItemAttributeModifiers.builder().add(NeoForgeMod.CREATIVE_FLIGHT,
                new AttributeModifier(LIFT,1,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.CHEST).build()));
        this.affinity=affinity;
    }
    public static boolean thrusting(Player p){
        var a=p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        return a!=null&&a.hasModifier(WingFlap.FLAG);
    }
    static String affinity(Player p){
        return WingSlot.equipped(p).getItem() instanceof DragonWings w?w.affinity:"inferno";
    }
    static boolean equipped(Player p){
        return WingSlot.equipped(p).getItem() instanceof DragonWings;
    }
    @Override public Component getName(ItemStack stack){return WingPresentation.tint(Component.translatable("wing.eternia_dragonkind."+affinity+".name"),affinity);}
    @Override public void appendHoverText(ItemStack s,Item.TooltipContext c,net.minecraft.world.item.component.TooltipDisplay tooltipDisplay,java.util.function.Consumer<Component> tooltipOut,TooltipFlag flag){java.util.List<Component> lines=new Lines(tooltipOut);
        String key="wing.eternia_dragonkind."+affinity;
        lines.add(WingPresentation.muted(Component.translatable(key+".lore")).withStyle(ChatFormatting.ITALIC));
        lines.add(Component.empty());
        lines.add(WingPresentation.tint(Component.translatable(key+".ability"),affinity));
        lines.add(WingPresentation.muted(Component.translatable(key+".description")));
        var move=Ascension.of(affinity);
        if(move!=null){
            lines.add(WingPresentation.tint(Component.literal("✦ "+move.name),affinity));
            lines.add(WingPresentation.muted(Component.literal("Crouch on the ground and look skyward")));
        }
        lines.add(WingPresentation.muted(Component.translatable("tooltip.eternia_dragonkind.wings.roll")));
        if(flag.isAdvanced())lines.add(WingPresentation.muted(Component.translatable("tooltip.eternia_dragonkind.wings.flap")));
    }
    @SubscribeEvent public static void update(PlayerTickEvent.Post event){
        if(!(event.getEntity() instanceof ServerPlayer p))return;
        WingFlap.tick(p);
        WingAbilities.tick(p);
        var attr=p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if(attr==null)return;
        boolean shown=attr.hasModifier(BEATING);
        boolean worn=equipped(p);
        boolean back=worn&&p.isAlive()&&!p.isSpectator()&&!(p.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof DragonWings);
        boolean hadBack=attr.hasModifier(BACK);
        if(hadBack&&!back)attr.removeModifier(BACK);
        if(!hadBack&&back)attr.addTransientModifier(BACK_LIFT);
        if(!shown&&!worn&&!hadBack)return;
        var abilities=p.getAbilities();
        if(WingRig.stopFlight(shown||worn||hadBack,abilities.flying,p.mayFly())){
            abilities.flying=false;
            p.onUpdateAbilities();
        }
        boolean flying=worn&&abilities.flying&&p.isAlive()&&!p.isSpectator()&&!p.isPassenger();
        if(flying&&!shown)attr.addTransientModifier(ACTIVE);
        if(!flying&&shown)attr.removeModifier(BEATING);
    }
}

