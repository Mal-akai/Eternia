package eternia.artisans;

import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.effect.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.AnvilMenu;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

final class Energy {
    private static final Map<ServerPlayer,Signal> last=new WeakHashMap<>(),lastPools=new WeakHashMap<>(),lastTraining=new WeakHashMap<>();
    static void register(){
        var bus=net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        Martial.register();
        bus.addListener(Energy::tick);bus.addListener(Energy::xp);bus.addListener(Energy::levels);
        bus.addListener(Energy::food);
        bus.addListener(Energy::exerciseHit);bus.addListener(Training::struggle);
        bus.addListener(net.neoforged.bus.api.EventPriority.LOWEST,Energy::exerciseBlock);
        bus.addListener(net.neoforged.bus.api.EventPriority.LOWEST,Resistance::damage);
        bus.addListener(net.neoforged.bus.api.EventPriority.LOWEST,Energy::death);
        if(net.neoforged.fml.loading.FMLEnvironment.getDist().isClient())RuneScreen.install();
    }
    static boolean survival(ServerPlayer p){return p.isAlive()&&!p.isSpectator()&&!p.isCreative();}
    static int feed(ServerPlayer p,int amount,boolean overflow){
        var d=Meditation.journal(p);int added=Tao.restore(d,amount,overflow);
        if(added>0){Meditation.get(p).setDirty();sync(p);}
        return added;
    }
    static void exerciseHit(LivingDamageEvent.Post e){
        if(e.getInflictedDamage()>0&&e.getSource().is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)&&e.getSource().getDirectEntity() instanceof ServerPlayer p)Cultivation.train(p,Meditation.journal(p),0);   // what a swing costs is up to its timing: eternia.combat.Clash
    }
    static void exerciseBlock(net.neoforged.neoforge.event.level.block.BreakBlockEvent e){
        if(!eternia.world.Twister.tearing&&!e.isCanceled()&&e.getPlayer() instanceof ServerPlayer p&&!e.getState().is(net.minecraft.world.level.block.Blocks.AIR)&&e.getState().getDestroySpeed(e.getLevel(),e.getPos())>=1)Cultivation.train(p,Meditation.journal(p),2);
    }
    static void food(LivingEntityUseItemEvent.Finish e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!survival(p))return;
        var food=e.getItem().get(DataComponents.FOOD);
        if(food!=null)feed(p,food.nutrition()*4,false);
    }
    static void death(LivingDeathEvent e){
        if(e.isCanceled())return;
        if(e.getEntity() instanceof ServerPlayer dead){
            var d=Meditation.journal(dead);
            d.putInt("taoLeft",Math.min(Tao.current(d),Tao.max(d)));d.remove("overAge");d.putInt("absorb",0);
            Meditation.get(dead).setDirty();
            return;
        }
        if(!(e.getSource().getEntity() instanceof ServerPlayer p)||!survival(p)||!(e.getEntity() instanceof Mob mob))return;
        if(mob.entityTags().contains("eternia_soul_taken"))return;
        mob.addTag("eternia_soul_taken");
        // Native creature souls: the killer captures part of the creature's actual Tao, the rest returns to the area.
        int held=eternia.life.Souls.of(mob).current();
        int added=eternia.life.Souls.harvestKill(mob,p);
        eternia.race.Demon.devoured(p,held);
        Meditation.get(p).setDirty();sync(p);
        if(added>0)Artisans.tell(p,"Absorbed "+added+" Tao"+(Runes.pool(p).current()>Runes.pool(p).max()?" • over-saturation!":""));
    }
    static void poison(ServerPlayer p,int excess,int max){
        if(excess<=0)return;
        int severity=Math.min(2,(int)((long)excess*4/max));
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,45,severity,false,true,true));
        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,45,severity,false,true,true));
        if(severity>0)p.addEffect(new MobEffectInstance(MobEffects.NAUSEA,80,0,false,true,true));
        if(p.tickCount%40==0)p.hurt(new net.minecraft.world.damagesource.DamageSource(p.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getOrThrow(Resistance.taoPoison())),1+severity);
    }
    static void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var d=Meditation.journal(p);
        if(p.tickCount%20==0&&survival(p)){
            Cultivation.tick(p,d);
            int max=Tao.max(d);
            int seconds=d.getIntOr("soulAgeSeconds",0)+1;d.putInt("soulAgeSeconds",seconds);
            if(Tao.current(d)<=max&&!eternia.science.Voids.over(p)&&p.level().dimensionType().hasSkyLight()&&p.level().isBrightOutside()
                &&!p.level().isRaining()&&p.level().canSeeSky(p.blockPosition().above()))Tao.restore(d,1,false);
            int mode=d.getIntOr("absorb",0);
            if(mode>0){
                int room=(mode==2?Tao.STORE:max)-Tao.current(d);
                int rate=3+(int)eternia.progress.TreeData.perk(PlayerPoints.soulNodes(p),"tao_absorb"); // Tao buffs only from the Soul Tree (Noxys, 21 Dec 2026)
                Tao.absorb(d,Ambient.take(p,Math.min(rate,Math.max(0,room))),mode==2);
            }
            poison(p,Tao.current(d)-max,max);
            Tao.settle(d);
            // Passive time-based soul growth removed (Noxys, 18 Dec 2026): capacity grows only from real sources.
            Meditation.get(p).setDirty();
        }
        if(p.tickCount%20==0||!last.containsKey(p))Body.apply(p,d);
        if(p.tickCount%10==0||!last.containsKey(p))sync(p);
        int units=p.containerMenu instanceof AnvilMenu?Runes.pool(p).current():0;
        if(p.experienceLevel!=units||p.experienceProgress!=0||p.totalExperience!=0){
            p.experienceLevel=units;p.experienceProgress=0;p.totalExperience=0;
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetExperiencePacket(0,0,units));
        }
    }
    static void xp(PlayerXpEvent.XpChange e){if(e.getAmount()>0)e.setCanceled(true);}
    static void levels(PlayerXpEvent.LevelChange e){
        if(e.getLevels()<0&&e.getEntity() instanceof ServerPlayer p&&p.containerMenu instanceof AnvilMenu)
            Runes.charge(p,Math.min(Runes.pool(p).current(),-e.getLevels()));
        if(e.getLevels()>0)e.setCanceled(true);
    }
    static void sync(ServerPlayer p){
        var pool=Runes.pool(p);
        var v=new Signal(32,0,pool.current(),pool.max(),Ambient.local(p),0,0,0);
        if(!v.equals(last.put(p,v)))PacketDistributor.sendToPlayer(p,v);
        var d=pool.data();var state=new Signal(43,(Cultivation.monarch(d)?1:0)|(Meditation.get(p).systemus?2:0)|(Martial.ready(p,d)?4:0)|(Tao.ascended(d)?8:0),
            Cultivation.stamina(d),Cultivation.staminaMax(d),Cultivation.mana(d),Cultivation.manaMax(d),
            Cultivation.freeRanks(d),Cultivation.workers(d),Ambient.magika(p));
        if(!state.equals(lastPools.put(p,state)))PacketDistributor.sendToPlayer(p,state);
        var training=new Signal(44,Cultivation.naturalFree(d),Cultivation.workoutGain(d),Cultivation.channelGain(d),0,0,0,0);
        if(!training.equals(lastTraining.put(p,training)))PacketDistributor.sendToPlayer(p,training);
    }
}
