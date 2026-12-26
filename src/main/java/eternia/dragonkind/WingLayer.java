package eternia.dragonkind;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.WeakHashMap;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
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
            RollView.tick(p);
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
    /** What the wings look like this frame, worked out while the player's state is read and drawn later. */
    private record Worn(WingRig.Frame frame,WingTail.Pose tail,boolean pulse,@org.jspecify.annotations.Nullable AbstractClientPlayer player) {}
    private static final ContextKey<Worn> WORN=new ContextKey<>(Identifier.fromNamespaceAndPath(Dragonkind.ID,"worn_wings"));
    static WingTail.@org.jspecify.annotations.Nullable Pose tail(AvatarRenderState state){
        Worn worn=state.getRenderData(WORN);
        return worn==null?null:worn.tail();
    }
    /** Fully folded, for wearers that are not players (mannequins). */
    private static final WingRig.Motion FOLDED=new WingRig.Motion();

    @SubscribeEvent public static void modifiers(RegisterRenderStateModifiersEvent event){
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier(){
            @Override public <T extends Avatar & ClientAvatarEntity> void accept(T avatar,AvatarRenderState state){extract(avatar,state);}
        });
    }
    private static void extract(Avatar avatar,AvatarRenderState state){
        state.setRenderData(WORN,null);
        if(!(avatar.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof DragonWings wings))return;
        // Our own wings replace the vanilla glider shape, and a cape would cut through them.
        // The stack stays recognisable as wings; it only loses the part the vanilla layer draws from.
        var shown=state.chestEquipment.copy();
        shown.remove(DataComponents.EQUIPPABLE);
        state.chestEquipment=shown;
        state.showCape=false;
        if(state.isInvisible||state.isSpectator)return;
        var player=avatar instanceof AbstractClientPlayer p?p:null;
        var motion=player==null?FOLDED:STATES.getOrDefault(player,FOLDED);
        if(motion==FOLDED)FOLDED.affinity=wings.affinity;
        boolean pulse=false;
        float bank=0;
        if(player!=null){
            var attr=player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
            pulse=wings.affinity.equals("lightning")&&attr!=null&&attr.hasModifier(WingAbilities.POSE);
            // Lean into turns and rear up when air braking.
            if(state.isFallFlying&&!state.isAutoSpinAttack&&FlightView.banking(player)){
                state.shouldApplyFlyingYRot=true;
                bank=(float)FlightView.bank(player,state.partialTick);
                state.flyingYRot=(float)Math.toRadians(bank+RollView.angle(player,state.partialTick));
                state.xRot=FlightView.pitch(state.xRot,player,state.partialTick);
            }
        }
        var frame=motion.frame(state.partialTick,state.ageInTicks);
        state.setRenderData(WORN,new Worn(frame,WingTail.pose(state,frame,bank),pulse,player));
    }

    @SubscribeEvent public static void shapes(EntityRenderersEvent.RegisterLayerDefinitions event){
        event.registerLayerDefinition(WingTail.LAYER,WingTail::createLayer);
        event.registerLayerDefinition(WingPlates.LAYER,WingPlates::createLayer);
    }
    @SubscribeEvent public static void attach(EntityRenderersEvent.AddLayers event){
        for(var skin:event.getSkins()){
            var player=event.getPlayerRenderer(skin);
            if(player!=null)player.addLayer(new Drawn(player,event));
            var mannequin=event.getMannequinRenderer(skin);
            if(mannequin!=null)mannequin.addLayer(new Drawn(mannequin,event));
        }
    }

    static Identifier sheet(String set,String part){
        return Identifier.fromNamespaceAndPath(Dragonkind.ID,"textures/entity/dragon_gear/"+set+"_"+part+".png");
    }

    private static final class Drawn extends RenderLayer<AvatarRenderState,PlayerModel> {
        private static boolean reported;
        private final WingTail tail;
        private final WingPlates plates;
        Drawn(RenderLayerParent<AvatarRenderState,PlayerModel> parent,EntityRenderersEvent.AddLayers event){
            super(parent);
            tail=new WingTail(event.getContext().getModelSet().bakeLayer(WingTail.LAYER));
            plates=new WingPlates(event.getContext().getModelSet().bakeLayer(WingPlates.LAYER));
        }
        @Override public void submit(PoseStack pose,SubmitNodeCollector out,int light,AvatarRenderState state,float yRot,float xRot){
            Worn worn=state.getRenderData(WORN);
            if(worn==null)return;
            plates.submit(pose,out,getParentModel(),state,worn.frame().affinity(),light,LivingEntityRenderer.getOverlayCoords(state,0));
            pose.pushPose();
            getParentModel().body.translateAndRotate(pose);
            String set=worn.frame().affinity();
            var texture=sheet(set,"rig");
            int overlay=LivingEntityRenderer.getOverlayCoords(state,0);
            // entityCutout draws both sides of every face, so the membranes show from below too.
            out.submitCustomGeometry(pose,RenderTypes.entityCutout(texture),(at,buffer)->WingRig.build(new Surface(at,buffer,light,overlay),worn.frame()));
            out.submitModel(tail,state,pose,RenderTypes.entityCutout(sheet(set,"tail")),light,overlay,state.outlineColor);
            // The dragon's glowing marks shine in the dark, on the same shapes.
            out.submitCustomGeometry(pose,RenderTypes.entityTranslucentEmissive(sheet(set,"rig_glow")),(at,buffer)->WingRig.build(new Surface(at,buffer,LightCoordsUtil.FULL_BRIGHT,overlay),worn.frame()));
            out.submitModel(tail,state,pose,RenderTypes.entityTranslucentEmissive(sheet(set,"tail_glow")),LightCoordsUtil.FULL_BRIGHT,overlay,0);
            if(worn.pulse())out.submitCustomGeometry(pose,RenderTypes.lightning(),(at,buffer)->WingRig.Motion.spark((a,b,c,d,u,v,w,h)->{
                for(int side=-1;side<=1;side+=2)for(P p:new P[]{a,b,c,d})
                    buffer.addVertex(at,(float)(side*p.x()/16),(float)(p.y()/16),(float)(p.z()/16)).setColor(255,229,91,195);
            },worn.frame()));
            if(worn.player()!=null)WingEffects.capture(worn.player(),pose.last().pose(),worn.frame().end());
            pose.popPose();
            if(eternia.dev.Smoke.ACTIVE&&!reported){
                reported=true;
                eternia.dev.Smoke.LOG.info("Eternia smoke: drew worn wings {}",texture);
            }
        }
    }

    private record Surface(PoseStack.Pose pose,VertexConsumer out,int light,int overlay) implements WingRig.Sink {
        private void emit(P p,int side,P n,double u,double v){
            out.addVertex(pose,(float)(side*p.x()/16),(float)(p.y()/16),(float)(p.z()/16))
                .setColor(-1).setUv((float)(u/64),(float)(v/64)).setOverlay(overlay)
                .setLight(light).setNormal(pose,(float)(n.x()*side),(float)n.y(),(float)n.z());
        }
        @Override public void skin(P a,P b,P c,P d,P ta,P tb,P tc,P td){
            P n=c.sub(a).cross(d.sub(b)).unit();
            P[] at={a,b,c,d},from={ta,tb,tc,td};
            for(int i=0;i<4;i++)emit(at[i],1,n,from[i].x()+1,from[i].y()+14);
            for(int i=3;i>=0;i--)emit(at[i],-1,n,from[i].x()+1,from[i].y()+14);
        }
        @Override public void quad(P a,P b,P c,P d,int u,int v,int w,int h){
            P n=c.sub(a).cross(d.sub(b)).unit();
            emit(a,1,n,u,v);emit(b,1,n,u+w,v);emit(c,1,n,u+w,v+h);emit(d,1,n,u,v+h);
            emit(d,-1,n,u,v+h);emit(c,-1,n,u+w,v+h);emit(b,-1,n,u+w,v);emit(a,-1,n,u,v);
        }
    }
}
