package eternia.dragonkind;

import java.util.WeakHashMap;
import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Bounded client-side world ribbons; no smoke, flames or particle packets. */
@EventBusSubscriber(modid=Dragonkind.ID,value=Dist.CLIENT)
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
        if(mc.level!=player.level()||mc.screen!=null||mc.player==player&&mc.options.getCameraType().isFirstPerson())return;
        var camera=mc.gameRenderer.getMainCamera().getPosition();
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
        if(!WingFlap.eligible(p)||p.isInvisible()||!p.isAlive()||Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(p.position())>80*80){clear(p);return;}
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
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        if(e.getPoseStack()==null||states.isEmpty()&&Impact.pulses.isEmpty())return;
        var mc=Minecraft.getInstance();var buffers=mc.renderBuffers().bufferSource();
        var out=buffers.getBuffer(RenderType.lightning());var matrix=e.getPoseStack().last().pose();Vec3 camera=e.getCamera().getPosition();
        if(mc.level!=null&&Impact.world.get()==mc.level){
            long tick=mc.level.getGameTime();
            Impact.pulses.removeIf(p->tick-p.start()>=26||tick<p.start());
            for(var p:Impact.pulses){
                Impact a=p.impact();Vec3 origin=new Vec3(a.x(),a.y()+.12,a.z()).subtract(camera);
                if(origin.lengthSqr()>80*80)continue;
                double t=tick-p.start()+e.getPartialTick().getGameTimeDeltaPartialTick(false);
                boolean far=origin.lengthSqr()>36*36||Impact.pulses.size()>5;
                if((a.kind()==Signature.PYRE||a.kind()==Signature.WHITEOUT)&&a.radius()>1)
                    burst(matrix,out,origin,a.kind()==Signature.PYRE?a.radius():-a.radius(),t);
                int style=switch(a.kind()){case MIRAGE->61;case DAWN->62;case FAULT->63;case CLAP->64;default->0;};
                if(style!=0)halo(matrix,out,origin,style,t,a.radius());
                Crest.Sink mesh=(q,b,c,d,color,alpha)->{
                    point(matrix,out,origin,q,color,alpha);point(matrix,out,origin,b,color,alpha);
                    point(matrix,out,origin,c,color,alpha);point(matrix,out,origin,d,color,alpha);
                };
                if(a.phase()==0)Crest.draw(a.kind(),a.radius(),t,far,mesh);
                else for(var move:Ascension.values())if(move.art==a.kind()){
                    AscensionFX.draw(move,a.phase(),t,far,mesh);break;
                }
            }
        }else Impact.pulses.clear();
        for(var entry:states.entrySet()){
            var player=entry.getKey();if(player==null||player.tickCount-entry.getValue().sample>1||player.isInvisible()||player.isRemoved()||player.level()!=mc.level||!WingFlap.eligible(player))continue;
            int color=switch(DragonWings.affinity(player)){case "inferno"->0xffa17a;case "glacial"->0x93e5ff;case "earth"->0xdacba1;case "tempest"->0xffe193;case "light"->0xfff5d0;case "withered"->0xc7a0ff;case "water"->0x66baff;case "lightning"->0xf9f27b;case "thunder"->0xc1c8dc;case "acid"->0xd6f56f;case "psychic"->0xf6a0df;case "poison"->0x90d5a0;default->0xffffff;};
            ribbon(entry.getValue().left,camera,matrix,out,color,entry.getValue().intensity);ribbon(entry.getValue().right,camera,matrix,out,color,entry.getValue().intensity);
        }
        buffers.endBatch(RenderType.lightning());
        if(mc.level!=null)for(var pulse:Impact.pulses){
            Impact a=pulse.impact();
            double t=mc.level.getGameTime()-pulse.start()+e.getPartialTick().getGameTimeDeltaPartialTick(false);
            if(t>=22||a.radius()==1)continue;
            Vec3 origin=new Vec3(a.x(),a.y()+.09,a.z()).subtract(camera);
            if(origin.lengthSqr()>48*48)continue;
            int index=switch(a.kind()){
                case FAULT -> Math.min(3,(int)t/3);
                case PYRE -> 4;case DAWN -> 5;case CLAP -> 6;case ARC -> 7;case MIRAGE -> 8;
                default -> -1;
            };
            if(t>=0){
                var sprite=DECALS[Afterglow.sprite(a.kind(),t)];
                var layer=buffers.getBuffer(sprite);
                var left=e.getCamera().getLeftVector();
                var up=e.getCamera().getUpVector();
                Afterglow.draw(a.kind(),a.radius(),t,Impact.pulses.size()>4||origin.lengthSqr()>28*28,
                    (x,y,z,size,rgb,opacity)->{
                        for(int j=0;j<4;j++){
                            float u=j<2?0:1,v=j==0||j==3?1:0;
                            double h=(1-2*u)*size,k=(1-2*v)*size;
                            layer.addVertex(matrix,(float)(origin.x+x+left.x*h+up.x*k),
                                (float)(origin.y+y+left.y*h+up.y*k),(float)(origin.z+z+left.z*h+up.z*k))
                                .setColor(rgb>>16&255,rgb>>8&255,rgb&255,opacity).setUv(u,v)
                                .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(0,1,0);
                        }
                    });
                buffers.endBatch(sprite);
            }
            if(index<0)continue;
            var type=DECALS[index];
            var sheet=buffers.getBuffer(type);
            float r=(float)(Math.min(index<4?12:5,a.radius())*(.12+.88*Math.min(1,t/10)));
            int alpha=(int)(190*Math.min(1,(22-t)/9));
            decal(matrix,sheet,origin,-r,-r,0,0,alpha);decal(matrix,sheet,origin,-r,r,0,1,alpha);
            decal(matrix,sheet,origin,r,r,1,1,alpha);decal(matrix,sheet,origin,r,-r,1,0,alpha);
            buffers.endBatch(type);
        }
    }
    private static final RenderType[] DECALS=java.util.stream.Stream.of("crack_1","crack_2","crack_3","crack_4",
        "nuclear_burst","prestige_star_2","nuclear_shock","nuclear_ember","sun_mote",
        "nuclear_flare","nuclear_spark","nuclear_fallout","prestige_mote_0","prestige_mote_1","prestige_mote_2","prestige_mote_3",
        "prestige_star_0","prestige_star_1","prestige_star_2","prestige_star_3")
        .map(n->RenderType.entityTranslucent(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Dragonkind.ID,"textures/crest/"+n+".png")))
        .toArray(RenderType[]::new);
    private static void decal(org.joml.Matrix4f matrix,com.mojang.blaze3d.vertex.VertexConsumer out,Vec3 o,float x,float z,float u,float v,int a){
        out.addVertex(matrix,(float)o.x+x,(float)o.y,(float)o.z+z).setColor(255,255,255,a).setUv(u,v)
            .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(0,1,0);
    }
    private static void point(org.joml.Matrix4f m,com.mojang.blaze3d.vertex.VertexConsumer out,Vec3 o,WingRig.P p,int c,int a){
        out.addVertex(m,(float)(o.x+p.x()),(float)(o.y+p.y()),(float)(o.z+p.z())).setColor(c>>16&255,c>>8&255,c&255,a);
    }
    private static void ribbon(ArrayDeque<Vec3> points,Vec3 camera,org.joml.Matrix4f m,com.mojang.blaze3d.vertex.VertexConsumer out,int color,float intensity){
        int n=points.size();
        if(n<2||intensity<=0)return;
        Vec3[] path=points.toArray(Vec3[]::new);
        int steps=path[n-1].distanceToSqr(camera)>900?1:3;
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
                Vec3 width=side.normalize().scale((.014+.019*intensity)*(.2+.8*t));
                if(edge==null)edge=width;
                if(edge.dot(width)<0)width=width.scale(-1);
                strip(m,out,last,p,edge.scale(2.75),width.scale(2.75),color,90*intensity,previous,t);
                strip(m,out,last,p,edge,width,0xf5fbff,235*intensity,previous,t);
                edge=width;last=p;previous=t;
            }
        }
    }
    private static void strip(org.joml.Matrix4f m,com.mojang.blaze3d.vertex.VertexConsumer out,
                              Vec3 a,Vec3 b,Vec3 da,Vec3 db,int color,double peak,double start,double end){
        int prior=(int)(peak*start*start),alpha=(int)(peak*end*end);
        vertex(m,out,a.subtract(da),color,prior);vertex(m,out,a.add(da),color,prior);
        vertex(m,out,b.add(db),color,alpha);vertex(m,out,b.subtract(db),color,alpha);
    }
    private static void vertex(org.joml.Matrix4f m,com.mojang.blaze3d.vertex.VertexConsumer out,Vec3 v,int color,int alpha){
        out.addVertex(m,(float)v.x,(float)v.y,(float)v.z).setColor(color>>16&255,color>>8&255,color&255,alpha);
    }
    // An expanding pressure front followed by curling jets or a crown of split crystals.
    private static void halo(org.joml.Matrix4f m,com.mojang.blaze3d.vertex.VertexConsumer out,Vec3 o,int kind,double t,double reach){
        double u=Math.min(1,t/24),fade=Math.sin(Math.PI*u);
        int tint=switch(kind){case 61->0xc457ff;case 62->0xffcf47;case 63->0xf38c41;default->0x79dfff;};
        for(int band=0;band<4;band++){
            double angle=t*.08+band*Math.PI/3;
            Vec3 axis=new Vec3(Math.cos(angle),0,Math.sin(angle));
            double tilt=kind==61&&band<3?1.1:0;
            Vec3 other=new Vec3(-axis.z*Math.cos(tilt),Math.sin(tilt),axis.x*Math.cos(tilt));
            double radius=band==3?reach*(1-(1-u)*(1-u)):Math.min(reach,2+band+u*3);
            double h=band==3?.15:kind==62?.2+u*(3+band):kind==61?1.4:.15+band*.2;
            var center=o.add(0,h,0);
            Vec3 last=null;
            for(int i=0;i<=48;i++){
                double a=i*Math.PI/24;
                var v=axis.scale(radius*Math.cos(a)).add(other.scale(radius*Math.sin(a)));
                int alpha=(int)(195*fade);
                if(last!=null){
                    double k=band==3?.965:.93;
                    vertex(m,out,center.add(last),tint,alpha);vertex(m,out,center.add(v),tint,alpha);
                    vertex(m,out,center.add(v.scale(k)),0xffffff,0);vertex(m,out,center.add(last.scale(k)),0xffffff,0);
                    if(i%4==0&&band==1){
                        var top=center.add(v).add(0,fade*(kind==62?6:2),0);
                        vertex(m,out,center.add(v),0xffffff,alpha);vertex(m,out,center.add(v.scale(.9)),tint,alpha);
                        vertex(m,out,top.add(0,.6,0),tint,0);vertex(m,out,top,tint,0);
                    }
                }
                last=v;
            }
        }
    }
    private static void burst(org.joml.Matrix4f m,com.mojang.blaze3d.vertex.VertexConsumer out,Vec3 o,int signed,double t){
        boolean fire=signed>0;
        double r=Math.abs(signed),u=Math.min(1,t/11),reach=r*(1-Math.pow(1-u,2));
        int edge=fire?0xff490c:0x298eff,core=fire?0xffdf70:0xcdffff;
        int n=o.lengthSqr()>1600?12:24;
        for(int i=0;i<n;i++){
            double a=i*2*Math.PI/n,b=a+2*Math.PI/n;
            Vec3 d=new Vec3(Math.cos(a),0,Math.sin(a)),q=new Vec3(Math.cos(b),0,Math.sin(b));
            if(u<1){
                int alpha=(int)(210*(1-u));
                double width=reach*.16*(1-u);
                vertex(m,out,o.add(d.scale(reach-width)),edge,0);vertex(m,out,o.add(q.scale(reach-width)),edge,0);
                vertex(m,out,o.add(q.scale(reach)),core,alpha);vertex(m,out,o.add(d.scale(reach)),core,alpha);
            }
            double seed=.5+.5*Math.sin(i*16.83),v=(t-seed*4)/(fire?17:22);
            if(v<=0||v>=1)continue;
            double grow=1-Math.pow(Math.max(0,1-3*v),3);
            double h=(.25+.39*seed)*Math.min(12,r)*grow*(fire?1-v:Math.min(1,(1-v)*4));
            double dist=fire?reach*(.55+.42*seed):r*(.64+.31*seed);
            Vec3 foot=o.add(d.scale(dist)),side=new Vec3(-d.z,0,d.x);
            Vec3 tip=foot.add(d.scale(h*.30)).add(0,h,0).add(side.scale(fire?h*.36*Math.sin(7*v+i):0));
            Vec3 mid=foot.lerp(tip,fire?.46:.27).add(side.scale(fire?-.21*h:0));
            int alpha=(int)(220*Math.min(1,3*(1-v)));
            if(fire){
                // Two edges of a rising sheet of flame. A bright root rolls into a
                // narrow, wind-sheared tip instead of using the faceted ice mesh.
                Vec3 left=foot.subtract(side.scale(h*.22)),right=foot.add(side.scale(h*.22));
                for(int j=1;j<=6;j++){
                    double f=j/6.;
                    Vec3 center=foot.add(0,h*f,0).add(d.scale(h*.16*f))
                        .add(side.scale(h*f*(.5+.3*Math.sin(6*f-10*v+i))));
                    double w=h*(1-f)*(.27+.07*Math.sin(7*f+i));
                    Vec3 nextL=center.subtract(side.scale(w)),nextR=center.add(side.scale(w));
                    int lo=j<=2?0xffec86:j<=4?0xff9114:0xff4f09;
                    int hi=j<=1?0xffc235:j<=3?0xff6811:0xda2406;
                    vertex(m,out,left,lo,alpha);vertex(m,out,right,hi,alpha*2/3);
                    vertex(m,out,nextR,hi,alpha*(6-j)/7);vertex(m,out,nextL,lo,alpha*(7-j)/7);
                    left=nextL;right=nextR;
                }
            }else for(int j=0;j<4;j++){
                Vec3 l=mid.add((j%2==0?side:d).scale((j<2?1:-1)*h*.21));
                Vec3 k=mid.add((j%2==0?d:side).scale((j==0||j==3?1:-1)*h*.21));
                vertex(m,out,foot,fire?core:edge,alpha);vertex(m,out,l,edge,alpha/2);
                vertex(m,out,tip,fire?edge:core,fire?0:alpha);vertex(m,out,k,core,alpha);
            }
            Vec3 p=tip.add(d.scale(v*r*.26)).add(0,r*v*(fire?.74:1.2-v),0);
            double s=.08*(1-v);
            vertex(m,out,p.add(0,s*2,0),core,alpha);vertex(m,out,p.add(side.scale(s)),core,alpha);
            vertex(m,out,p.add(0,-s*2,0),edge,alpha);vertex(m,out,p.subtract(side.scale(s)),core,alpha);
        }
    }
}
