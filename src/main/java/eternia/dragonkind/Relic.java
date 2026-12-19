package eternia.dragonkind;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import java.util.List;

final class Relic extends Item {
    final String type;
    Relic(Item.Properties p,String type){super(p.stacksTo(1).rarity(Rarity.EPIC));this.type=type;}
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext context,net.minecraft.world.item.component.TooltipDisplay tooltipDisplay,java.util.function.Consumer<Component> tooltipOut,TooltipFlag flag){java.util.List<Component> lines=new Lines(tooltipOut);
        lines.add(Component.literal(switch(type){
            case "light" -> "Cleanse and restore 12% health to self and nearby allies";
            case "earth" -> "Resistance III and Haste III for 12s";
            case "inferno" -> "Fire Resistance 30s • Strength III 12s";
            case "glacial" -> "Resistance II • Absorption IV 10s";
            case "withered" -> "Purge Wither, Weakness and Poison • Night Vision 45s";
            default -> "Speed III, Jump Boost II and Slow Falling • 15s";
        }).withStyle(net.minecraft.ChatFormatting.GRAY));
        Resonance.describe(type,lines);
        lines.add(Component.literal("Use • 90s shared cooldown").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
    @Override public InteractionResult use(Level level,Player p,InteractionHand hand){
        var stack=p.getItemInHand(hand);
        if(p.getCooldowns().isOnCooldown(new ItemStack(this)))return InteractionResult.FAIL;
        if(!level.isClientSide()){
            switch(type){
                case "light" -> {
                    for(Player ally:level.getEntitiesOfClass(Player.class,p.getBoundingBox().inflate(12),
                        q->q.isAlive()&&!q.isSpectator()&&(p==q||p.isAlliedTo(q)&&p.distanceToSqr(q)<=144&&p.hasLineOfSight(q)))){
                        Armory.cleanse(ally);ally.heal(ally.getMaxHealth()*.12f);
                    }
                }
                case "earth" -> {
                    p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,240,2));
                    p.addEffect(new MobEffectInstance(MobEffects.HASTE,240,2));
                }
                case "inferno" -> {
                    p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE,600,0));
                    p.addEffect(new MobEffectInstance(MobEffects.STRENGTH,240,2));
                }
                case "glacial" -> {
                    p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,200,1));
                    p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,200,3));
                }
                case "withered" -> {
                    p.removeEffect(MobEffects.WITHER);p.removeEffect(MobEffects.POISON);p.removeEffect(MobEffects.WEAKNESS);
                    p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,900,0));
                }
                default -> {
                    p.addEffect(new MobEffectInstance(MobEffects.SPEED,300,2));
                    p.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST,300,1));
                    p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,300,0));
                }
            }
            Resonance.defend(p,type);
            for(var token:Engine.relics)p.getCooldowns().addCooldown(new ItemStack(token.get()),1800);
            level.playSound(null,p.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,p.getSoundSource(),1.4F,.65F);
        }
        return InteractionResult.SUCCESS;
    }
}
