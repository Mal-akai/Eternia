package eternia.dragonkind;

import java.util.WeakHashMap;
import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Bounded client-side world ribbons; no smoke, flames or particle packets. */
@EventBusSubscriber(modid = "eternia",value=Dist.CLIENT)
public final class WingEffects {
    private static final WeakHashMap<AbstractClientPlayer,WingEffects> states=new WeakHashMap<>();
    private final ArrayDeque<Vec3> left=new ArrayDeque<>(),right=new ArrayDeque<>();
    private float intensity;
    private int sample=-100;
    private String affinity;
    // Sample the animated distal claw after all player, body and flight transforms.
    private static Vec3 world(org.joml.Matrix4f m,WingRig.P p,int sign,Vec3 camera){
        var v=m.transformPosition((float)(sign*p.x()/16),(float)(p.y()/16),(float)(p.z()/16),new org.joml.Vector3f());
        return camera.add(v.x,v.y,v.z);
    }
    static void capture(AbstractClientPlayer player,org.joml.Matrix4f matrix,WingRig.P end){
        var state=states.get(player);
        if(state==null||state.intensity<=0||!WingFlap.eligible(player))return;
        var mc=Minecraft.getInstance();
        if(mc.level!=player.level()||mc.gui.screen()!=null||mc.player==player&&mc.options.getCameraType().isFirstPerson())return;
        var camera=mc.gameRenderer.mainCamera().position();
        Vec3 l=world(matrix,end,1,camera),r=world(matrix,end,-1,camera);
        if(!(l.distanceToSqr(player.position())<49&&r.distanceToSqr(player.position())<49))return;
        if(player.tickCount-state.sample>2){state.left.clear();state.right.clear();}
        if(state.sample==player.tickCount&&!state.left.isEmpty()&&!state.right.isEmpty()){
            state.left.removeLast();state.right.removeLast();
        }
        state.sample=player.tickCount;
        append(state.left,l);append(state.right,r);
    }
    static void clear(AbstractClientPlayer p){states.remove(p);}
    static void tick(AbstractClientPlayer p,WingRig.Motion rig,Vec3 motion){
        if(!WingFlap.eligible(p)||p.isInvisible()||!p.isAlive()||Minecraft.getInstance().gameRenderer.mainCamera().position().distanceToSqr(p.position())>80*80){clear(p);return;}
        boolean powered=rig.sail<.98||rig.drive>.04||p instanceof net.minecraft.client.player.LocalPlayer&&Minecraft.getInstance().options.keyJump.isDown();
        if(powered||rig.catchAir>.05||rig.guard>.05){clear(p);return;}
        var state=states.computeIfAbsent(p,k->new WingEffects());
        double speed=motion.length();
        if(!rig.affinity.equals(state.affinity)||speed>35||!Double.isFinite(speed)||rig.open<.7){
            state.left.clear();state.right.clear();state.affinity=rig.affinity;state.intensity=0;return;
        }
        var flight=p.getAttribute(net.neoforged.neoforge.common.NeoForgeMod.CREATIVE_FLIGHT);
        boolean braking=flight!=null&&flight.hasModifier(WingFlap.BRAKING);
        braking|=rig.catchAir>.05;
        double yaw=Math.abs(net.minecraft.util.Mth.wrapDegrees(p.getYRot()-p.yRotO));
        double turn=Math.max(Math.abs(FlightView.bank(p,1))*.5,yaw<80?yaw:0);
        double target=Aerobatics.trail(speed,motion.y,turn,state.intensity>0,braking||rig.guard>.05);
        state.intensity=(float)WingRig.approach(state.intensity,target,target>state.intensity?.38:.075);
        if(state.intensity<=0){state.left.clear();state.right.clear();}
    }
    private static void append(ArrayDeque<Vec3> points,Vec3 tip){
        if(!points.isEmpty()&&points.getLast().distanceToSqr(tip)>1296)points.clear();
        points.addLast(tip);while(points.size()>17)points.removeFirst();
    }
    /** Soft streaks behind the claws in a fast glide. */
    @SubscribeEvent public static void draw(net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent event){
        var mc=Minecraft.getInstance();
        if(states.isEmpty()||mc.level==null)return;
        Vec3 camera=event.getLevelRenderState().cameraRenderState.pos;
        for(var entry:states.entrySet()){
            var player=entry.getKey();var trail=entry.getValue();
            if(player==null||player.tickCount-trail.sample>1||player.isInvisible()||player.isRemoved()||player.level()!=mc.level||!WingFlap.eligible(player))continue;
            int color=WingPresentation.color(DragonWings.affinity(player));
            float intensity=trail.intensity;
            for(var points:java.util.List.of(trail.left,trail.right)){
                Vec3[] path=points.toArray(Vec3[]::new);
                if(path.length<2||intensity<=0)continue;
                event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(),net.minecraft.client.renderer.rendertype.RenderTypes.lightning(),
                    (pose,out)->ribbon(path,camera,pose,out,color,intensity));
            }
        }
    }
    private static void ribbon(Vec3[] path,Vec3 camera,com.mojang.blaze3d.vertex.PoseStack.Pose m,com.mojang.blaze3d.vertex.VertexConsumer out,int color,float intensity){
        int n=path.length,steps=path[n-1].distanceToSqr(camera)>900?1:3;
        Vec3 last=path[0].subtract(camera),edge=null;
        double previous=0;
        for(int i=0;i<n-1;i++){
            Vec3 a=path[Math.max(0,i-1)],b=path[i],c=path[i+1],d=path[Math.min(n-1,i+2)];
            for(int j=1;j<=steps;j++){
                double u=(double)j/steps,t=(i+u)/(n-1);
                Vec3 p=j==steps?c.subtract(camera):new Vec3(
                    FlightPath.curve(a.x,b.x,c.x,d.x,u)-camera.x,
                    FlightPath.curve(a.y,b.y,c.y,d.y,u)-camera.y,
                    FlightPath.curve(a.z,b.z,c.z,d.z,u)-camera.z);
                Vec3 side=p.subtract(last).cross(p);
                if(side.lengthSqr()<1e-12)continue;
                Vec3 width=side.normalize().scale((.007+.011*intensity)*(.2+.8*t));
                if(edge==null)edge=width;
                if(edge.dot(width)<0)width=width.scale(-1);
                strip(m,out,last,p,edge.scale(2.75),width.scale(2.75),color,53*intensity,previous,t);
                strip(m,out,last,p,edge,width,0xf5fbff,168*intensity,previous,t);
                edge=width;last=p;previous=t;
            }
        }
    }
    private static void strip(com.mojang.blaze3d.vertex.PoseStack.Pose m,com.mojang.blaze3d.vertex.VertexConsumer out,
                              Vec3 a,Vec3 b,Vec3 da,Vec3 db,int color,double peak,double start,double end){
        int prior=(int)(peak*start*start),alpha=(int)(peak*end*end);
        vertex(m,out,a.subtract(da),color,prior);vertex(m,out,a.add(da),color,prior);
        vertex(m,out,b.add(db),color,alpha);vertex(m,out,b.subtract(db),color,alpha);
        // This render type hides back faces, so draw the other side too.
        vertex(m,out,b.subtract(db),color,alpha);vertex(m,out,b.add(db),color,alpha);
        vertex(m,out,a.add(da),color,prior);vertex(m,out,a.subtract(da),color,prior);
    }
    private static void vertex(com.mojang.blaze3d.vertex.PoseStack.Pose m,com.mojang.blaze3d.vertex.VertexConsumer out,Vec3 v,int color,int alpha){
        out.addVertex(m,(float)v.x,(float)v.y,(float)v.z).setColor(color>>16&255,color>>8&255,color&255,alpha);
    }
    // Halos, ground cracks and Ascension visuals still wait for their 26.3 redraw (docs/ports/Dragonkind_Port.md).
}
