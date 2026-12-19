package eternia.dragonkind;

import com.mojang.blaze3d.vertex.*;
import java.util.WeakHashMap;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import eternia.dragonkind.WingRig.P;

@EventBusSubscriber(modid=Dragonkind.ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class WingLayer extends RenderLayer<AbstractClientPlayer,PlayerModel<AbstractClientPlayer>> {
    private static final WeakHashMap<AbstractClientPlayer,WingRig.Motion> STATES=new WeakHashMap<>();
    static double flare(AbstractClientPlayer p,double t){
        var m=STATES.get(p);
        return m==null?0:m.catchAt(t);
    }
    private WingLayer(PlayerRenderer renderer){super(renderer);}
    @SubscribeEvent public static void attach(EntityRenderersEvent.AddLayers event){
        for(var skin:event.getSkins()){
            PlayerRenderer renderer=event.getSkin(skin);
            if(renderer!=null)renderer.addLayer(new WingLayer(renderer));
        }
    }
    @EventBusSubscriber(modid=Dragonkind.ID,value=Dist.CLIENT)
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
            boolean ctrl=mc.screen==null&&mc.isWindowActive()&&p.onGround()&&!p.isShiftKeyDown()
                &&net.minecraft.client.gui.screens.Screen.hasControlDown()&&DragonWings.equipped(p);
            if(ctrl!=charging||ctrl&&p.tickCount%2==0)
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new Launch.Input(ctrl));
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
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new WingFlap.Request());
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
    @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,AbstractClientPlayer p,
        float swing,float amount,float partial,float age,float yaw,float pitch){
        if(!WingSlot.visible(p)||p.isInvisible()||p.isSpectator())return;
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        var v=buffers.getBuffer(RenderType.entityCutoutNoCull(ResourceLocation.fromNamespaceAndPath(Dragonkind.ID,"textures/item/forged/"+DragonWings.affinity(p)+"_wings.png")));
        var state=STATES.computeIfAbsent(p,k->new WingRig.Motion());
        state.affinity=DragonWings.affinity(p);
        state.emit(new Surface(pose.last(),v,light,p),partial,age);
        if(state.affinity.equals("lightning")){
            var attr=p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
            if(attr!=null&&attr.hasModifier(WingAbilities.POSE)){
                var pulse=buffers.getBuffer(RenderType.lightning());
                state.spark((a,b,c,d,u,t,w,h)->{
                    for(int sign=-1;sign<=1;sign+=2)for(P pt:new P[]{a,b,c,d})
                        pulse.addVertex(pose.last(),(float)(sign*pt.x()/16),(float)(pt.y()/16),(float)(pt.z()/16))
                            .setColor(255,229,91,195);
                },partial,age);
            }
        }
        pose.popPose();
    }
    private record Surface(PoseStack.Pose pose,VertexConsumer out,int light,AbstractClientPlayer player) implements WingRig.Sink {
        public void tip(P end){WingEffects.capture(player,pose.pose(),end);}
        void emit(P p,int side,P n,int u,int v){
            out.addVertex(pose,(float)(side*p.x()/16),(float)(p.y()/16),(float)(p.z()/16))
                .setColor(255,255,255,255).setUv(u/64f,v/64f).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose,(float)(n.x()*side),(float)n.y(),(float)n.z());
        }
        public void quad(P a,P b,P c,P d,int u,int v,int w,int h){
            P n=c.sub(a).cross(d.sub(b)).unit();
            emit(a,1,n,u,v);emit(b,1,n,u+w,v);emit(c,1,n,u+w,v+h);emit(d,1,n,u,v+h);
            emit(d,-1,n,u,v+h);emit(c,-1,n,u+w,v+h);emit(b,-1,n,u+w,v);emit(a,-1,n,u,v);
        }
    }
}
