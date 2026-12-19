package eternia.dragonkind;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.SwordItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Presentation only; preserves existing effect descriptions and actual attribute values. */
@EventBusSubscriber(modid=Dragonkind.ID, bus=EventBusSubscriber.Bus.GAME, value=Dist.CLIENT)
public final class ArmoryTooltip {
    private static Component text(String key) {return Component.translatable("tooltip.eternia_dragonkind."+key);}
    private static int color(String s) {return switch(s){case "inferno"->0xFF8573;case "glacial"->0x92DDF6;case "tempest"->0xADA0FF;case "withered"->0xD595EE;case "earth"->0xB7BF89;default->0xF5DCA2;};}
    @SubscribeEvent public static void tooltip(ItemTooltipEvent event) {
        var stack=event.getItemStack();var item=stack.getItem();var key=BuiltInRegistries.ITEM.getKey(item);
        if(!key.getNamespace().equals(Dragonkind.ID))return;
        String[] parts=key.getPath().split("_",2);
        if(parts.length!=2||!Profiles.LEGACY.contains(parts[0])||parts[1].endsWith("egg"))return;
        String s=parts[0],kind=parts[1];int c=color(s);
        var lines=event.getToolTip();if(lines.isEmpty())return;
        boolean heart=kind.equals("heart");
        if(!stack.has(DataComponents.CUSTOM_NAME))
            lines.set(0,lines.get(0).copy().withStyle(style->style.withColor(c)));
        if(item instanceof ArmorItem){
            String weight=kind.startsWith("heavy_")?"heavy":kind.startsWith("light_")?"light":"standard";
            int count=0;
            if(event.getEntity()!=null) for(var equipped:event.getEntity().getArmorSlots()){
                if(equipped.getItem() instanceof DragonArmor plate && plate.armorDesign.split("_")[0].equals(s)) count++;
            }
            lines.add(1,text("weight."+weight).copy().withStyle(ChatFormatting.GRAY));
            var ward=text("ward").copy().withStyle(ChatFormatting.GRAY);
            if(event.getEntity()!=null)ward.append(Component.literal("  "+count+"/4").withStyle(count==4?ChatFormatting.GREEN:ChatFormatting.GRAY));
            lines.add(2,ward);
            lines.add(3,text("ward.detail").copy().withStyle(ChatFormatting.GRAY));
            lines.add(4,Component.literal("4/4 • When a dragon wounds you • 12s shared").withStyle(ChatFormatting.GRAY));
            lines.add(5,Component.literal(Resonance.blessing(s)).withStyle(ChatFormatting.AQUA));
        } else if(heart){
            lines.add(1,text("heart").copy().withStyle(ChatFormatting.GRAY));
        }
    }
}
