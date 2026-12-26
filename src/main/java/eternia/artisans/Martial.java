package eternia.artisans;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.minecraft.tags.BlockTags;
import net.neoforged.bus.api.EventPriority;
final class Martial {
    static final int COST=15;
    static void register(){
        var bus=net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        bus.addListener(Martial::impact);bus.addListener(Martial::speed);bus.addListener(EventPriority.LOWEST,Martial::breakStructure);
    }
    static boolean ready(ServerPlayer p,net.minecraft.nbt.CompoundTag d){
        return Energy.survival(p)&&d.getLongOr("impactUntil",0L)>Meditation.clock(p)&&Cultivation.stamina(d)>=COST;
    }
    static int arm(ServerPlayer p){
        if(!WordRegistry.enabled("technique_impact"))return 0;
        var d=Meditation.journal(p);
        if(!Energy.survival(p)||Soul.rank(d,0)<1||Cultivation.stamina(d)<COST||Meditation.clock(p)<d.getLongOr("impactReady",0L)){
            Artisans.tell(p,"Train Body rank I and recover stamina before arming Impact.");return 0;
        }
        d.putLong("impactUntil",Meditation.clock(p)+200);d.putLong("impactReady",Meditation.clock(p)+220);
        Meditation.get(p).setDirty();Energy.sync(p);Artisans.tell(p,"Impact • Force. The next melee strike or hard block break is empowered.");return 1;
    }
    static void spend(ServerPlayer p,net.minecraft.nbt.CompoundTag d){
        Cultivation.payStamina(d,COST);d.remove("impactUntil");d.putLong("lastExertion",Meditation.clock(p));Meditation.get(p).setDirty();Energy.sync(p);
    }
    static void impact(LivingIncomingDamageEvent e){
        if(e.isCanceled()||e.getAmount()<=0||!e.getSource().is(DamageTypes.PLAYER_ATTACK)||!(e.getSource().getDirectEntity() instanceof ServerPlayer p))return;
        var d=Meditation.journal(p);if(!ready(p,d)||p.isAlliedTo(e.getEntity()))return;
        e.setAmount(e.getAmount()+2+Soul.rank(d,0)*2);
        spend(p,d);
    }
    static boolean structure(net.minecraft.world.level.block.state.BlockState state){return state.is(BlockTags.MINEABLE_WITH_PICKAXE)||state.is(BlockTags.MINEABLE_WITH_AXE);}
    static void breakStructure(net.neoforged.neoforge.event.level.block.BreakBlockEvent e){
        if(eternia.world.Twister.tearing||e.isCanceled()||!(e.getPlayer() instanceof ServerPlayer p)||!structure(e.getState()))return;
        var d=Meditation.journal(p);if(ready(p,d))spend(p,d);
    }
    static void speed(PlayerEvent.BreakSpeed e){
        if(!structure(e.getState()))return;
        boolean active=e.getEntity() instanceof ServerPlayer p?ready(p,Meditation.journal(p)):
            e.getEntity().level().isClientSide()&&clientArmed();
        if(active)e.setNewSpeed(e.getNewSpeed()*1.4f);
    }
    static boolean clientArmed(){return (RuneScreen.flags&4)!=0;}

}
