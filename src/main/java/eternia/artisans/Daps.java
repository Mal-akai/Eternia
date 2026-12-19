package eternia.artisans;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import static net.minecraft.commands.Commands.*;

/** Small standalone return of the existing DapYourBrothers social loop, not the full animation port. */
public final class Daps {
    private static final long OFFER_TICKS=100,COOLDOWN_TICKS=1200;
    private record Offer(UUID recipient,long expires){}
    private static final Map<UUID,Offer> offers=new HashMap<>();
    public static void install(){
        var bus=NeoForge.EVENT_BUS;
        bus.addListener(Daps::commands);bus.addListener(Daps::interact);
        bus.addListener((ServerStoppingEvent e)->offers.clear());
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e)->{
            UUID id=e.getEntity().getUUID();offers.remove(id);
            offers.values().removeIf(o->o.recipient().equals(id));
        });
    }
    static void commands(RegisterCommandsEvent e){
        e.getDispatcher().register(literal("dap").executes(c->{
            Artisans.tell(c.getSource().getPlayerOrException(),"Crouch + right-click an empty-handed player, or /dap <player>. They must return the offer.");
            return 1;
        }).then(literal("profile").executes(c->profile(c.getSource().getPlayerOrException())))
        .then(literal("cancel").executes(c->{offers.remove(c.getSource().getPlayerOrException().getUUID());return 1;}))
        .then(argument("player",EntityArgument.player()).executes(c->offer(c.getSource().getPlayerOrException(),EntityArgument.getPlayer(c,"player")))));
    }
    static void interact(PlayerInteractEvent.EntityInteract e){
        if(e.getHand()!=InteractionHand.MAIN_HAND||!(e.getEntity() instanceof ServerPlayer p)
            ||!(e.getTarget() instanceof ServerPlayer target)||!p.isShiftKeyDown()||!p.getMainHandItem().isEmpty())return;
        if(!Energy.survival(p)||!Energy.survival(target))return;
        e.setCanceled(true);e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        offer(p,target);
    }
    static boolean valid(ServerPlayer a,ServerPlayer b){
        return a!=b&&Energy.survival(a)&&Energy.survival(b)&&a.level()==b.level()&&a.distanceToSqr(b)<=16.0;
    }
    static int offer(ServerPlayer a,ServerPlayer b){
        if(!valid(a,b)){Artisans.tell(a,"Dap requires two nearby living survival players.");return 0;}
        long now=Meditation.clock(a);
        offers.entrySet().removeIf(e->e.getValue().expires()<=now);
        var da=Meditation.journal(a);var db=Meditation.journal(b);
        if(now<da.getLongOr("dapReady",0L)||now<db.getLongOr("dapReady",0L)){
            Artisans.tell(a,"One of you is recovering from a dap. Try again in a moment.");return 0;
        }
        var reciprocal=offers.get(b.getUUID());
        if(reciprocal!=null&&reciprocal.recipient().equals(a.getUUID())){
            offers.remove(a.getUUID());offers.remove(b.getUUID());
            // Cooldown is per player and persisted so relogging or changing partners cannot farm rewards.
            boolean resonance=a.getRandom().nextInt(64)==0;
            finish(a,now,resonance);finish(b,now,resonance);
            var pos=a.position().add(b.position()).scale(.5).add(0,1,0);
            a.level().playSound(null,pos.x,pos.y,pos.z,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,1f,resonance?.7f:1.25f);
            a.level().sendParticles(resonance?ParticleTypes.END_ROD:ParticleTypes.HAPPY_VILLAGER,pos.x,pos.y,pos.z,resonance?36:12,.3,.25,.3,.07);
            return 1;
        }
        if(offers.containsKey(a.getUUID())){Artisans.tell(a,"Your offer is already pending. /dap cancel");return 0;}
        offers.put(a.getUUID(),new Offer(b.getUUID(),now+OFFER_TICKS));
        Artisans.tell(a,"Dap offered to "+b.getScoreboardName()+".");
        Artisans.tell(b,a.getScoreboardName()+" offered a dap! Crouch + right-click them or /dap "+a.getScoreboardName());
        return 1;
    }
    static void finish(ServerPlayer p,long now,boolean resonance){
        var d=Meditation.journal(p);
        d.putLong("dapReady",now+COOLDOWN_TICKS);
        d.putLong("daps",Math.min(1000000000L,d.getLongOr("daps",0L)+1));
        if(resonance)d.putLong("resonantDaps",Math.min(1000000000L,d.getLongOr("resonantDaps",0L)+1));
        int before=Cultivation.stamina(d);
        int after=Math.min(Cultivation.staminaMax(d),before+(resonance?20:8));
        d.putInt("stamina",after);Meditation.get(p).setDirty();Energy.sync(p);
        p.swing(InteractionHand.MAIN_HAND);
        if(resonance)p.addEffect(new MobEffectInstance(MobEffects.SPEED,200,0,false,true,true));
        Artisans.tell(p,(resonance?"RESONANT DAP":"Clean dap")+" • +"+(after-before)+" stamina");
    }
    static int profile(ServerPlayer p){
        var d=Meditation.journal(p);
        p.sendSystemMessage(Component.literal("Dap profile • "+d.getLongOr("daps",0L)+" completed • "+d.getLongOr("resonantDaps",0L)+" resonant").withColor(0xffce71));
        return 1;
    }
    private Daps(){}
}
