package eternia.dragonkind;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid=Dragonkind.ID)
public final class DragonWings extends ElytraItem {
    private static final ResourceLocation LIFT=ResourceLocation.fromNamespaceAndPath(Dragonkind.ID,"wing_lift");
    // Synced, zero-value flag for observers. Never contributes flight permission.
    static final ResourceLocation BEATING=ResourceLocation.fromNamespaceAndPath(Dragonkind.ID,"wing_motion");
    private static final AttributeModifier ACTIVE=new AttributeModifier(BEATING,0,AttributeModifier.Operation.ADD_VALUE);
    private static final ResourceLocation BACK=ResourceLocation.fromNamespaceAndPath(Dragonkind.ID,"back_lift");
    private static final AttributeModifier BACK_LIFT=new AttributeModifier(BACK,1,AttributeModifier.Operation.ADD_VALUE);
    final String affinity;
    public DragonWings(){this("inferno");}
    public DragonWings(String affinity){
        super(new Item.Properties().durability(432).fireResistant().rarity(Rarity.EPIC)
            .component(DataComponents.UNBREAKABLE,new Unbreakable(false))
            .attributes(ItemAttributeModifiers.builder().add(NeoForgeMod.CREATIVE_FLIGHT,
                new AttributeModifier(LIFT,1,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.CHEST).build().withTooltip(false)));
        this.affinity=affinity;
    }
    static String affinity(Player p){
        return WingSlot.equipped(p).getItem() instanceof DragonWings w?w.affinity:"inferno";
    }
    static boolean equipped(Player p){
        return WingSlot.equipped(p).getItem() instanceof DragonWings;
    }
    @Override public boolean canElytraFly(ItemStack s, LivingEntity e){
        return (!(e instanceof Player p) || (!p.getAbilities().flying && !p.isShiftKeyDown())) && super.canElytraFly(s,e);
    }
    @Override public Component getName(ItemStack stack){return WingPresentation.tint(Component.translatable("wing.eternia_dragonkind."+affinity+".name"),affinity);}
    @Override public void appendHoverText(ItemStack s,TooltipContext c,List<Component> lines,TooltipFlag flag){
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
