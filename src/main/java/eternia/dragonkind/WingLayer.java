package eternia.dragonkind;

import java.util.WeakHashMap;
import net.minecraft.client.player.*;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import eternia.dragonkind.WingRig.P;

@EventBusSubscriber(modid = "eternia",value=Dist.CLIENT)
public final class WingLayer {
    private static final WeakHashMap<AbstractClientPlayer,WingRig.Motion> STATES=new WeakHashMap<>();
    static double flare(AbstractClientPlayer p,double t){
        var m=STATES.get(p);
        return m==null?0:m.catchAt(t);
    }
    @EventBusSubscriber(modid = "eternia",value=Dist.CLIENT)
    public static final class Ticks {
        private static LocalPlayer accelerated;
        private static float previous;
        private static java.lang.ref.WeakReference<LocalPlayer> flapOwner=new java.lang.ref.WeakReference<>(null);
        private static int flapDelay;
        private static boolean charging;
        // Only change the local travel calculation. Never write boost speed into a save.
        @SubscribeEvent public static void before(PlayerTickEvent.Pre e){
            if(!(e.getEntity() instanceof LocalPlayer p))return;
            accelerated=null;
            var mc=net.minecraft.client.Minecraft.getInstance();
            boolean ctrl=mc.gui.screen()==null&&mc.isWindowActive()&&p.onGround()&&!p.isShiftKeyDown()
                &&mc.hasControlDown()&&DragonWings.equipped(p);
            if(ctrl!=charging||ctrl&&p.tickCount%2==0)
                net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Launch.Input(ctrl));
            charging=ctrl;
            if(WingWrap.held(p)){
                Pilot.braking=false;
                WingWrap.drop(p);
                return;
            }
            Pilot.tick(p);
            if(flapOwner.get()!=p){flapOwner=new java.lang.ref.WeakReference<>(p);flapDelay=0;}
            if(flapDelay>0)flapDelay--;
            if((WingFlap.eligible(p)&&net.minecraft.client.Minecraft.getInstance().options.keyJump.isDown()||WingFlap.surf(p))&&!Pilot.braking&&flapDelay==0){
                net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new WingFlap.Request());
                flapDelay=WingThrust.PERIOD;
            }
            if(!DragonWings.equipped(p))return;
            var a=p.getAbilities();
            if(!WingRig.boost(true,p.isSpectator(),p.isPassenger(),p.mayFly(),a.flying,a.getFlyingSpeed()))return;
            previous=a.getFlyingSpeed();accelerated=p;a.setFlyingSpeed(WingRig.BOOST);
        }
        @SubscribeEvent public static void after(PlayerTickEvent.Post e){
            if(!(e.getEntity() instanceof AbstractClientPlayer p))return;
            if(p==accelerated){
                if(p.getAbilities().getFlyingSpeed()==WingRig.BOOST)p.getAbilities().setFlyingSpeed(previous);
                accelerated=null;
            }
            if(p instanceof LocalPlayer local&&WingWrap.held(local))WingWrap.stop(local);
            FlightView.tick(p);
            if(!WingSlot.visible(p)){STATES.remove(p);WingEffects.clear(p);return;}
            var attr=p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
            boolean flight=p instanceof LocalPlayer?p.getAbilities().flying:attr!=null&&attr.hasModifier(DragonWings.BEATING);
            double dx=p.getX()-p.xo,dy=p.getY()-p.yo,dz=p.getZ()-p.zo;
            boolean thrust=attr!=null&&attr.hasModifier(WingFlap.FLAG);
            var motion=STATES.computeIfAbsent(p,k->new WingRig.Motion());
            motion.affinity=DragonWings.affinity(p);
            boolean swim=WingFlap.surf(p);
            boolean brace=p instanceof LocalPlayer?WingWrap.held(p):(!motion.affinity.equals("lightning")||p.isShiftKeyDown())&&attr!=null&&attr.hasModifier(WingAbilities.POSE);
            motion.posture(brace,swim,p.onGround(),dy);
            boolean braking=p instanceof LocalPlayer?Pilot.braking:attr!=null&&attr.hasModifier(WingFlap.BRAKING);
            motion.airBrake(braking&&!brace&&!swim);
            motion.tick(flight&&!p.isPassenger(),WingFlap.eligible(p)||swim,Math.sqrt(dx*dx+dy*dy+dz*dz),thrust||swim);
            motion.launch(attr!=null&&attr.hasModifier(Launch.CHARGE),attr!=null&&attr.hasModifier(Launch.STROKE));
            WingEffects.tick(p,motion,new net.minecraft.world.phys.Vec3(dx,dy,dz));
        }
    }
    // Wing drawing (procedural WingRig mesh, lightning pulse) used the pre-26.3 RenderLayer API. Pending port to
    // RenderLayer.submit with an original wing texture; see docs/ports/Dragonkind_Port.md. Flight input above is live.
}
