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
    // Trail ribbons, halos, ground cracks and Ascension visuals were drawn here with the pre-26.3 render API.
    // Pending port to the 26.3 level render stages; trail points are still captured by tick() above.
}
