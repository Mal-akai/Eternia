package eternia.dragonkind;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import java.util.List;

/** One shared defensive trigger prevents swapping pieces to repeat a burst. */
final class Resonance {
    static String blessing(String id){
        return switch(id){
            case "inferno" -> "Quench fire and resist flames for 8s";
            case "glacial" -> "Clear frost and slowness, absorb 8 HP for 8s";
            case "earth" -> "Brace with Resistance II for 5s";
            case "tempest" -> "Gain Speed III and Slow Falling for 5s";
            case "light" -> "Cleanse and recover 3% health";
            case "withered" -> "Purge darkness and blindness, see in the dark for 15s";
            case "psychic" -> "Clear blindness and nausea, gain 8 absorption HP for 6s";
            case "lightning" -> "Gain Speed II and Haste II for 6s";
            case "water" -> "Extinguish flames and breathe underwater for 15s";
            case "thunder" -> "Brace with Resistance II for 5s";
            case "acid" -> "Clear weakness and gain Resistance for 8s";
            case "poison" -> "Purge poison and withering, recover 3% health";
            default -> throw new IllegalArgumentException(id);
        };
    }
    static void describe(String id,List<Component> lines){
        lines.add(Component.literal("Resonance • "+blessing(id)).withStyle(ChatFormatting.AQUA));
        lines.add(Component.literal("Shared 12s recharge").withStyle(ChatFormatting.GRAY));
    }
    static void defend(Player p,String id){
        if(!(p.level() instanceof ServerLevel w)||!p.isAlive()||p.isSpectator()
                ||!Armory.ready(p,"DKResonanceUntil",240))return;
        switch(id){
            case "inferno" -> {p.clearFire();p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE,160));}
            case "glacial" -> {
                p.setTicksFrozen(0);p.removeEffect(MobEffects.SLOWNESS);
                p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,160,1));
            }
            case "psychic" -> {
                p.removeEffect(MobEffects.BLINDNESS); p.removeEffect(MobEffects.NAUSEA);
                p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,120,1));
            }
            case "lightning" -> {
                p.addEffect(new MobEffectInstance(MobEffects.SPEED,120,1));
                p.addEffect(new MobEffectInstance(MobEffects.HASTE,120,1));
            }
            case "water" -> { p.clearFire(); p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING,300)); }
            case "acid" -> { p.removeEffect(MobEffects.WEAKNESS); p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,160)); }
            case "poison" -> {
                p.removeEffect(MobEffects.POISON); p.removeEffect(MobEffects.WITHER);
                p.heal(p.getMaxHealth()*.03f);
            }
            case "earth", "thunder" -> p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,100,1));
            case "tempest" -> {
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,100));
                p.addEffect(new MobEffectInstance(MobEffects.SPEED,100,2));
            }
            case "light" -> {Armory.cleanse(p);p.heal(p.getMaxHealth()*.03f);}
            case "withered" -> {
                p.removeEffect(MobEffects.BLINDNESS);p.removeEffect(MobEffects.DARKNESS);
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,300));
            }
        }
        net.minecraft.core.particles.SimpleParticleType fx=switch(id){
            case "inferno" -> ParticleTypes.SMALL_FLAME;
            case "earth" -> ParticleTypes.CRIT;
            case "glacial" -> ParticleTypes.SNOWFLAKE;
            case "light" -> ParticleTypes.END_ROD;
            case "tempest" -> ParticleTypes.CLOUD;
            default -> ParticleTypes.REVERSE_PORTAL;
        };
        for(int i=0;i<12;i++){
            double angle=i*Math.PI/6;
            w.sendParticles(fx,p.getX()+Math.cos(angle),p.getY()+.25+i*.09,p.getZ()+Math.sin(angle),1,0,0,0,.025);
        }
    }
    static float contact(String id,LivingEntity target){
        if(!(target instanceof InfernoDragon d))return 1;
        return (float)TaoAffinity.find(id).contactDamageTo(TaoAffinity.find(d.profile.id()));
    }
}
