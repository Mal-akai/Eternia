package eternia.dragonkind;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

final class Armory {
    static void register(){
        for(String type:Profiles.LEGACY)
            Engine.materials.add(Engine.ITEMS.registerItem(type+"_shield",p->new Guard(p,type)));
        NeoForge.EVENT_BUS.addListener(Armory::block);
    }
    static final class Guard extends ShieldItem {
        final String species;
        Guard(Item.Properties p,String id){super(eternia.item.Shields.ordinary(p).durability(3600).fireResistant().rarity(Rarity.EPIC));species=id;}
        @Override public ItemUseAnimation getUseAnimation(ItemStack stack){return ItemUseAnimation.BLOCK;}
        @Override public int getUseDuration(ItemStack stack, net.minecraft.world.entity.LivingEntity user){return 72000;}
        @Override public void appendHoverText(ItemStack stack,Item.TooltipContext c,net.minecraft.world.item.component.TooltipDisplay tooltipDisplay,java.util.function.Consumer<Component> tooltipOut,TooltipFlag flag){java.util.List<Component> lines=new Lines(tooltipOut);
            Resonance.describe(species,lines);
            lines.add(Component.literal("On block • 8s shared recharge • "+switch(species){
                case "light" -> "Restore 4% health";
                case "earth" -> "Resistance II for 4s";
                case "inferno" -> "Strength III for 5s";
                case "glacial" -> "Absorption IV for 6s";
                case "tempest" -> "Speed III for 5s";
                default -> "Cleanse poison, Wither and weakness";
            }).withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }
    static boolean ready(Player p,String key,int ticks){
        long now=p.level().getGameTime(),left=p.getPersistentData().getLongOr(key,0L)-now;
        if(left>0&&left<=ticks)return false;
        p.getPersistentData().putLong(key,now+ticks);return true;
    }
    static void cleanse(Player p){
        p.removeEffect(MobEffects.WITHER);p.removeEffect(MobEffects.POISON);p.removeEffect(MobEffects.WEAKNESS);
    }
    static void block(LivingShieldBlockEvent e){
        if(!(e.getEntity() instanceof Player p)||p.level().isClientSide()||!e.getBlocked()||e.getBlockedDamage()<=0||
            !(p.getUseItem().getItem() instanceof Guard shield)||!ready(p,"DKShieldUntil",160))return;
        Resonance.defend(p,shield.species);
        switch(shield.species){
            case "light" -> p.heal(p.getMaxHealth()*.04f);
            case "earth" -> p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,80,1));
            case "inferno" -> p.addEffect(new MobEffectInstance(MobEffects.STRENGTH,100,2));
            case "glacial" -> p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,120,3));
            case "tempest" -> p.addEffect(new MobEffectInstance(MobEffects.SPEED,100,2));
            default -> cleanse(p);
        }
    }
}
