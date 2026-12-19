package eternia.dragonkind;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import software.bernie.geckolib.cache.object.GeoBone;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@EventBusSubscriber(modid = Dragonkind.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class DragonClient {
    @SubscribeEvent public static void colors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event){
        for(var entry:Engine.eggs.entrySet()){
            String key=entry.getKey();if(key.endsWith("_nest"))continue;
            int stage=Profiles.AGES.indexOf(key.substring(key.lastIndexOf('_')+1));
            int[] c=switch(key.split("_")[0]){
                case "inferno" -> new int[]{0x912d22,0xffae36};
                case "glacial" -> new int[]{0x3387c3,0xc6ffff};
                case "withered" -> new int[]{0x351742,0xb367ef};
                case "tempest" -> new int[]{0x7798a6,0xd5efe7};
                case "light" -> new int[]{0xfff3c4,0xe79b25};
                case "water" -> new int[]{0x16465d,0x76d6d6};
                case "lightning" -> new int[]{0x665521,0xffe060};
                case "thunder" -> new int[]{0x384151,0xc3c8d5};
                case "acid" -> new int[]{0x5a671c,0xd4f14a};
                case "psychic" -> new int[]{0x57205f,0xf18cda};
                case "poison" -> new int[]{0x173e2c,0x8bc65a};
                default -> new int[]{0x765032,0xaace64};
            };
            int rgb=c[0],amount=96-stage*14;
            int base=(((rgb>>16)*(256-amount))>>8)<<16|((((rgb>>8)&255)*(256-amount))>>8)<<8|((rgb&255)*(256-amount)>>8);
            int spots=key.contains("_female_")?(c[1]>>1&0x7f7f7f)+0x7f7f7f:key.contains("_male_")?c[1]:(c[1]>>1&0x7f7f7f)+0x404040;
            event.register((stack,index)->0xff000000|(index==0?base:spots),entry.getValue().get());
        }
    }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Dragonkind.INFERNO.get(), Renderer::new);
    }
    private static final class Renderer extends GeoEntityRenderer<InfernoDragon> {
        @Override protected float getDeathMaxRotation(InfernoDragon dragon){return 0;}
        private Vec3 muzzle;
        Renderer(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx){
            super(ctx,new Model());
            addRenderLayer(new software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer<>(this));
        }
        @Override public RenderType getRenderType(InfernoDragon d,net.minecraft.resources.ResourceLocation texture,MultiBufferSource buffers,float partial){
            return d.art().equals("water")?RenderType.entityCutoutNoCull(texture):super.getRenderType(d,texture,buffers,partial);
        }
        @Override public void renderRecursively(PoseStack stack,InfernoDragon d,GeoBone bone,RenderType type,
                MultiBufferSource buffers,VertexConsumer vertices,boolean again,float partial,int light,int overlay,int color){
            boolean track=bone.getName().equals("muzzle")&&!again&&d.beamColor()!=0;
            if(track)bone.setTrackingMatrices(true);
            String key=bone.getName();
            float oldY=bone.getPosY(),oldX=bone.getRotX(),oldYaw=bone.getRotY(),oldRoll=bone.getRotZ();
            int joint=switch(key){case "neck1"->0;case "neck2"->1;case "neck3"->2;case "neck4"->3;case "head"->4;default->-1;};
            float scaleX=bone.getScaleX(),scaleY=bone.getScaleY(),scaleZ=bone.getScaleZ(),oldZ=bone.getPosZ();
            try{
                int age=d.renderTier();
                String form=DragonAnatomy.rig(d.art());
                var anatomy=DragonAnatomy.get(d.art());
                float unit=switch(form){case "inferno","earth"->.237f;case "glacial"->.49f;case "tempest","light"->.411f;case "withered"->.478f;default->1f;};
                float size=1;
                if(key.equals("eterniaRoot")){
                    float bank=d.oldLean+(d.lean-d.oldLean)*partial;
                    float sway=d.oldGroundRoll+(d.groundRoll-d.oldGroundRoll)*partial;
                    bone.setRotZ(oldRoll+bank+sway);
                    bone.setRotX(oldX+d.oldAttitude+(d.attitude-d.oldAttitude)*partial);
                    float width=(d.femaleForm()?.93f:1.06f)*switch(age){case 0->.95f;case 1->.9f;case 3->1.04f;case 4->1.08f;default->1f;};
                    float length=switch(age){case 0->.93f;case 3->1.04f;case 4->1.08f;default->1f;};
                    bone.setScaleX(scaleX*unit*width*anatomy.width());bone.setScaleY(scaleY*unit*anatomy.height());bone.setScaleZ(scaleZ*unit*length*anatomy.length());
                }else if(key.equals("head"))size=switch(age){case 0->1.24f;case 1->1.07f;case 3->1.02f;case 4->1.04f;default->1f;};
                else if(key.equals("lefthorn")||key.equals("righthorn")||key.equals("spine1"))
                    size=(d.femaleForm()?.86f:1.04f)*switch(age){case 0->.4f;case 1->.65f;case 3->1.17f;case 4->1.34f;default->1f;};
                else if(key.equals("leftwing")||key.equals("rightwing")||form.equals("glacial")&&(key.equals("leftarm")||key.equals("rightarm")))
                    size=switch(age){case 0->.8f;case 1->.94f;case 3->1.03f;case 4->1.06f;default->1f;};
                // The nasal crest pivots 11.15 units above the snout. Keep its base seated as it grows.
                if(key.equals("spine1")&&form.equals("tempest"))bone.setPosY(oldY+11.15f*(size-1)-.3f);
                if(size!=1){bone.setScaleX(scaleX*size);bone.setScaleY(scaleY*size);bone.setScaleZ(scaleZ*size);}
                var shape=DragonAnatomy.part(d.art(),key);
                if(shape!=null){bone.setScaleX(bone.getScaleX()*shape[0]);bone.setScaleY(bone.getScaleY()*shape[1]);bone.setScaleZ(bone.getScaleZ()*shape[2]);}
                if(joint>=0){
                    int links=form.equals("withered")?2:(form.equals("tempest")||form.equals("light"))?3:4;
                    int j=Math.min(3,joint);
                    float f=(joint==4?.34f:.66f/links)*(float)Math.PI/180;
                    float turn=d.oldGaze[j]+partial*(d.gaze[j]-d.oldGaze[j]);
                    float nod=d.oldGaze[j+4]+partial*(d.gaze[j+4]-d.oldGaze[j+4]);
                    boolean serpent=form.equals("glacial")||form.equals("withered");
                    if(serpent&&d.beamColor()==0)nod=Math.clamp(nod,-6f,16f);
                    bone.setRotY(oldYaw-turn*f);bone.setRotX(oldX-nod*f);
                    bone.setRotZ(oldRoll-turn*f*(joint==4?-.18f:.09f));
                }
                if(key.startsWith("ridge")){
                    bone.setRotX(oldX+(d.mood()==2||d.mood()==3?.14f:0));
                }
                if(key.startsWith("iris")||key.equals("eyes")||key.equals("eyeballs")&&!form.equals("glacial")){
                    float phase=d.tickCount+partial+d.getId()*37;
                    if(key.startsWith("iris")){
                        float lead=Math.clamp((d.gaze[3]-d.gaze[0])*.055f,-1f,1f);
                        bone.setPosZ(oldZ+(key.equals("irisL")?1:-1)*lead*.085f/unit);
                        bone.setPosY(oldY-Math.clamp(d.gaze[7]-d.gaze[4],-8f,8f)*.008f/unit);
                    }
                    float blink=d.isDeadOrDying()?Math.min(1,(d.deathTime+partial)/12):Math.max(0,1-Math.abs(phase%(98+d.getId()%47)-3)/3);
                    bone.setScaleY(scaleY*(1-.88f*blink)*(d.mood()==4?.28f:d.mood()==2?.86f:1));
                }
                int foot=switch(key){
                    case "leftfrontfeet"->0;case "rightfrontfeet"->1;
                    case "leftbackfeet","leftfeet","leftfoot"->2;case "rightbackfeet","rightfeet","rightfoot"->3;
                    case "eterniaRoot"->4;default->-1;};
                if(foot>=0){
                    float h=d.previousSupport[foot]+partial*(d.support[foot]-d.previousSupport[foot]);
                    float clearance=switch(form){case "glacial"->2.4f;case "withered"->.5f;case "inferno","earth"->1.65f;default->1.1f;};
                    bone.setPosY(oldY+(foot==4?h+clearance:Math.clamp(h/unit,-4f,4f)));
                }
                if(d.dream>0||d.priorDream>0){
                    float sleep=(float)WingRig.ease(d.priorDream+partial*(d.dream-d.priorDream));
                    float breath=(float)Math.sin((d.tickCount+partial)*Math.PI/48);
                    if(key.equals("eterniaRoot")){
                        float sink=switch(form){case "glacial","withered"->1.25f;default->3.2f;};
                        bone.setPosY(bone.getPosY()+sleep*(-sink+.21f*breath));
                    }
                    if(joint>=0){
                        bone.setRotX(oldX+sleep*(joint==0?-.22f:joint==1?-.12f:joint==4?.21f:0));
                        bone.setRotZ(oldRoll+sleep*(joint==4?-.21f:0));
                    }
                    double bend=Roost.curl(key);
                    if(bend!=0)bone.setRotY(oldYaw+(float)Math.toRadians(bend)*sleep);
                    if(key.startsWith("iris")||key.startsWith("eye"))bone.setScaleY(bone.getScaleY()*(1-.985f*sleep));
                    if(key.equals("leftfrontleg")||key.equals("rightfrontleg"))bone.setRotX(oldX+.58f*sleep);
                    if(key.equals("leftbackleg")||key.equals("rightbackleg")||key.equals("leftleg")||key.equals("rightleg"))
                        bone.setRotX(oldX-.47f*sleep);
                }
                super.renderRecursively(stack,d,bone,type,buffers,vertices,again,partial,light,overlay,color);
            }finally{
                if(key.equals("eterniaRoot"))bone.setRotZ(oldRoll);
                bone.setRotY(oldYaw);if(joint>=0)bone.setRotZ(oldRoll);
                bone.setScaleX(scaleX);bone.setScaleY(scaleY);bone.setScaleZ(scaleZ);bone.setPosZ(oldZ);bone.setPosY(oldY);bone.setRotX(oldX);
            }
            if(track){
                var p=bone.getLocalPosition();
                muzzle=new Vec3(p.x,p.y,p.z);
            }
        }
        @Override public void render(InfernoDragon d,float yaw,float partial,PoseStack stack,MultiBufferSource buffers,int light){
            muzzle=null;
            float latest=d.yBodyRot,previous=d.yBodyRotO;
            try{
                if(d.tickCount>2&&d.isAlive()&&d.action()==0&&d.renderTier()>=3){
                    d.yBodyRotO=d.priorYaw;d.yBodyRot=d.renderYaw;
                }
                super.render(d,yaw,partial,stack,buffers,light);
            }finally{d.yBodyRot=latest;d.yBodyRotO=previous;}
            if(d.cargoId()!=0&&!d.isInvisible()&&d.isAlive()){
                var dir=Vec3.directionFromRotation(0,d.yBodyRot).scale(d.getScale()*.65);
                stack.pushPose();
                try {
                    stack.translate(dir.x-.5,.12*d.getScale()-.65,dir.z-.5);
                    net.minecraft.client.Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                        net.minecraft.world.level.block.Block.stateById(d.cargoId()),stack,buffers,light,
                        net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
                } finally {stack.popPose();}
            }
            int color=d.beamColor();
            if(color==0||!d.isAlive()||d.isInvisible())return;
            Vec3 eye=new Vec3(0,d.getEyeHeight(),0),end=eye.add(d.beamVector());
            var dir=end.subtract(eye);
            if(dir.lengthSqr()<.25)return;
            Vec3 start=muzzle;
            if(start==null||!(start.distanceToSqr(eye)<Math.pow(5*d.getScale(),2))||
                start.subtract(eye).dot(dir)>=dir.lengthSqr())
                start=eye.add(dir.normalize().scale(Math.min(2*d.getScale(),dir.length()*.4)));
            Vec3 axis=end.subtract(start).normalize();
            Vec3 right=axis.cross(Math.abs(axis.y)>.96?new Vec3(1,0,0):new Vec3(0,1,0)).normalize();
            Vec3 up=right.cross(axis);
            var out=buffers.getBuffer(RenderType.lightning());
            var matrix=stack.last().pose();
            double clock=(d.tickCount+partial)*.68;
            boolean storm=color==0xffcf44,ice=color==0x30bcff,decay=color==0x9f32e5;
            boolean sun=color==0xffef95,earth=color==0x946137;
            int hot=sun?0xffffff:earth?0xffca72:ice?0xcdffff:storm?0xf1edff:decay?0xffb2ff:color==0xff410a?0xfff5df:color;
            double camera=net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(d.position());
            boolean far=camera>48*48;
            int segments=far?9:Math.max(10,Math.min(22,(int)(end.distanceTo(start)*1.1)));
            // A bright core and two twisting, translucent shells share the clipped endpoint.
            for(int layer=0;layer<3;layer+=far?2:1){
                int rgb=layer==0?hot:storm?(layer==1?0x789bff:0xb34aff):decay&&layer==2?0x511377:color;
                Vec3[] last=null;
                for(int j=0;j<=segments;j++){
                    double t=(double)j/segments,wave=clock-t*24;
                    double envelope=Math.sin(Math.PI*t);
                    double twist=storm?Math.floor(clock*1.6)+j*41.73:wave*(decay?.6:1);
                    double arc=envelope*(storm?.42:decay?.26:ice?.035:.12);
                    Vec3 center=start.lerp(end,t).add(up.scale(arc*Math.sin(twist))).add(right.scale(arc*Math.cos(twist*1.7)));
                    double pulse=Math.pow(.5+.5*Math.cos(clock*1.6-t*19),5);
                    double spread=Combat.radius(dir.length()*t,d.getScale());
                    double width=spread*(layer==0?.17+.13*pulse:layer==1?.53+.22*pulse:.88+.12*Math.sin(wave));
                    if(layer==1)width*=storm?.84:ice?.89+.12*(j%2):decay?.88+.12*pulse:1;
                    Vec3[] ring=new Vec3[7];
                    for(int i=0;i<7;i++){
                        double angle=i*Math.PI*2/7+layer*.4+t*(decay?8:2)+clock*(ice?.05:.19);
                        double radius=width*(1+(ice?.21:.16)*Math.sin(3*angle+wave));
                        if(layer==2&&storm&&i==j%7)radius*=1.12;
                        ring[i]=center.add(up.scale(radius*Math.sin(angle))).add(right.scale(radius*Math.cos(angle)));
                    }
                    if(last!=null)for(int i=0;i<7;i++){
                        int next=(i+1)%7,alpha=layer==0?175:layer==1?85:32;
                        if(layer==2)alpha=(int)(22+32*pulse);
                        if(color==0xff410a)rgb=layer==0?0xffefac:layer==1?(pulse>.32?0xffbc28:0xff6413):0xc32e0c;
                        vertex(matrix,out,last[i],rgb,alpha);vertex(matrix,out,last[next],rgb,alpha);
                        vertex(matrix,out,ring[next],rgb,alpha);vertex(matrix,out,ring[i],rgb,alpha);
                    }
                    last=ring;
                }
            }
            if(far)return;
            // Luminous lobes travel out from the jaws. Each has a fading rim and an offset core.
            int lobes=ice?30:storm?16:36;
            for(int l=0;l<lobes;l++){
                double u=(l*.618034+clock*(ice?.043:decay?.035:.055))%1;
                double a=l*2.39996+clock*(decay?.38:.105);
                double r=Combat.radius(dir.length()*u,d.getScale());
                Vec3 radial=up.scale(Math.sin(a)).add(right.scale(Math.cos(a)));
                Vec3 cross=axis.cross(radial);
                double band=.28+.39*(.5+.5*Math.sin(l*41.72));
                Vec3 center=start.lerp(end,u).add(radial.scale(r*band));
                double radius=Math.min((1-u)*dir.length()*.7,Math.min(u*dir.length()*.6,r*(ice?.23:.36)));
                if(radius<.03)continue;
                int glow=sun?0xfffff5:earth?0xe8b36a:ice?0xc4fcff:storm?0xf7edff:decay?0xc98aff:color==0xff410a?(l%3==0?0xff7020:0xffc348):color;
                int rim=sun?0xffd252:earth?0x58452e:ice?0x449eef:storm?0x8844ff:decay?0x741a92:color==0xff410a?0xe82c08:color;
                int alpha=(int)((ice?156:105)*Math.sin(Math.PI*u));
                Vec3 tip=center.add(axis.scale(radius));
                Vec3 trail=center.subtract(axis.scale(radius));
                Vec3 side=cross.scale(radius*(ice?.33:1));
                Vec3 peak=center.add(radial.scale(radius));
                Vec3 low=center.subtract(radial.scale(radius));
                vertex(matrix,out,trail,rim,0);vertex(matrix,out,center.add(side),rim,alpha/2);
                vertex(matrix,out,tip,glow,alpha);vertex(matrix,out,center.subtract(side),rim,alpha/2);
                vertex(matrix,out,low,rim,0);vertex(matrix,out,center.subtract(side),rim,alpha/3);
                vertex(matrix,out,peak,glow,alpha);vertex(matrix,out,center.add(side),rim,alpha/3);
            }
            // Advect short hot filaments along the surface instead of sending extra particle packets.
            for(int strand=0;strand<14;strand++){
                double t=(clock*.082+strand*.381966)%1;
                double back=Math.max(0,t-.11);
                double a=strand*2.4+clock*.19;
                Vec3 radial=up.scale(Math.sin(a)).add(right.scale(Math.cos(a)));
                Vec3 tangent=axis.cross(radial);
                double band=.68+.22*Math.sin(strand*1.8);
                Vec3 head=start.lerp(end,t).add(radial.scale(band*Combat.radius(dir.length()*t,d.getScale())));
                Vec3 tail=start.lerp(end,back).add(radial.scale(band*Combat.radius(dir.length()*back,d.getScale())));
                Vec3 w=tangent.scale((ice?.09:.06)+.06*t);
                int shade=sun?0xfffee7:earth?0x927147:decay?0xc998ff:storm?0xe1eaff:ice?0xe6ffff:color==0xff410a?0xffbb47:color;
                int alpha=(int)(175*Math.sin(Math.PI*t));
                vertex(matrix,out,tail.subtract(w),shade,0);vertex(matrix,out,tail.add(w),shade,0);
                vertex(matrix,out,head.add(w),shade,alpha);vertex(matrix,out,head.subtract(w),shade,alpha);
            }
            // Bounded client-only ribbon branches. Fade them out before the obstruction.
            if(storm||decay||ice){
                int hue=sun?0xffdd71:earth?0xdfa456:storm?0xbcbaff:decay?0xb56aff:0xe8ffff;
                for(int branch=0;branch<5;branch++){
                    double angle=branch*2.4+(storm?Math.floor(clock*1.6):clock*.22);
                    Vec3 radial=right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
                    Vec3 edge=axis.cross(radial);
                    double origin=.11+branch*.145;
                    Vec3 prev=start.lerp(end,origin);
                    for(int seg=1;seg<=5;seg++){
                        double t=seg*.2;
                        double spread=Combat.radius(dir.length()*origin,d.getScale())*(storm?.25+Math.abs(Math.sin(angle+seg*1.7))*1.2:ice?.96:Math.sin(t*Math.PI)*1.26);
                        Vec3 p=start.lerp(end,origin+t*(ice?.045:.18)).add(radial.scale(t*spread));
                        if(decay)p=p.add(edge.scale(.33*Math.sin(t*6+clock)));
                        Vec3 e=edge.scale((ice?.15:.052)*(1.1-t));
                        vertex(matrix,out,prev.subtract(e),hue,154);vertex(matrix,out,prev.add(e),hue,154);
                        vertex(matrix,out,p.add(e),hue,112);vertex(matrix,out,p.subtract(e),hue,112);
                        prev=p;
                    }
                }
            }
        }
        private static void vertex(org.joml.Matrix4f m,VertexConsumer out,Vec3 v,int rgb,int alpha){
            out.addVertex(m,(float)v.x,(float)v.y,(float)v.z).setColor((rgb>>16)&255,(rgb>>8)&255,rgb&255,alpha);
        }
    }
    private static final class Model extends GeoModel<InfernoDragon> {
        @Override public ResourceLocation getModelResource(InfernoDragon dragon) { return ResourceLocation.fromNamespaceAndPath(Dragonkind.ID,"geo/"+dragon.geometry()+".geo.json"); }
        @Override public ResourceLocation getTextureResource(InfernoDragon dragon) { return ResourceLocation.fromNamespaceAndPath(Dragonkind.ID,"textures/entity/"+dragon.texture()+".png"); }
        @Override public ResourceLocation getAnimationResource(InfernoDragon dragon) { return ResourceLocation.fromNamespaceAndPath(Dragonkind.ID,"animations/"+dragon.art()+".animation.json"); }
    }
}
