package eternia.dragonkind;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Passive, server-only observations. Do not credit self-buffs or guess a missing source. */
@EventBusSubscriber(modid=Dragonkind.ID)
public final class Aid {
    private static final java.util.Map<Player,Aid> recent=new java.util.WeakHashMap<>();
    private final java.util.UUID receiver;
    private final int tick;
    private final boolean healing;
    private Aid(Player to,Player from,boolean healing){
        receiver=to.getUUID();tick=from.tickCount;this.healing=healing;
    }
    @SubscribeEvent
    public static void armor(net.neoforged.neoforge.event.entity.living.ArmorHurtEvent event){
        if(!(event.getDamageSource().getDirectEntity() instanceof InfernoDragon))return;
        // The high raw breath values must not destroy a full suit in one volley.
        for(var entry:event.getArmorMap().values())entry.newDamage=Math.min(3F,entry.newDamage);
    }
    @SubscribeEvent
    public static void effect(MobEffectEvent.Added event){
        if(!(event.getEntity() instanceof Player to)||to.level().isClientSide())return;
        if(!(event.getEffectSource() instanceof Player from)||to==from||from.level()!=to.level())return;
        var type=event.getEffectInstance().getEffect();
        if(!type.value().isBeneficial())return;
        recent.put(from,new Aid(to,from,type.equals(MobEffects.REGENERATION)||type.equals(MobEffects.INSTANT_HEALTH)));
    }
    static void observe(Player source,java.util.List<Player> visible,Encounter record){
        var aid=recent.get(source);
        if(aid==null||source.tickCount-aid.tick>15||record.lastAid==aid.tick)return;
        for(var other:visible)if(aid.receiver.equals(other.getUUID())){
            record.lastAid=aid.tick;
            record.assist(aid.healing);
            break;
        }
    }
}
