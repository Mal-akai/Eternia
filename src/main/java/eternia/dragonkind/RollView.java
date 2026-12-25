package eternia.dragonkind;

import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;

/** Barrel rolls while gliding: hold strafe left or right. Let go and the wings level out by themselves. */
public final class RollView {
    private static final class Seen {final RollPath path=new RollPath();double target;}
    private static final WeakHashMap<AbstractClientPlayer,Seen> SEEN=new WeakHashMap<>();
    private static float sent;

    static void receive(Level level,AirRoll msg){
        if(level.getEntity(msg.player()) instanceof AbstractClientPlayer p&&!(p instanceof LocalPlayer))
            SEEN.computeIfAbsent(p,k->new Seen()).target=msg.angle();
    }
    static void tick(AbstractClientPlayer p){
        boolean flying=WingFlap.eligible(p);
        if(!(p instanceof LocalPlayer local)){
            var seen=SEEN.get(p);
            if(seen==null)return;
            if(!flying||seen.target==0&&Math.abs(seen.path.angle())<.6)SEEN.remove(p);
            else seen.path.follow(seen.target);
            return;
        }
        var mc=Minecraft.getInstance();
        int steer=0;
        if(flying&&!Pilot.braking&&mc.gui.screen()==null)
            steer=(mc.options.keyRight.isDown()?1:0)-(mc.options.keyLeft.isDown()?1:0);
        var seen=SEEN.get(p);
        if(seen==null){
            if(steer==0){share(local,0);return;}
            SEEN.put(p,seen=new Seen());
        }
        seen.path.tick(steer);
        double angle=seen.path.angle();
        if(flying)steer(local,angle);
        share(local,flying?(float)angle:0);
        if(steer==0&&seen.path.level()||!p.isAlive())SEEN.remove(p);
    }
    /** A banked wing carves the turn; upside down it stops holding you up. */
    private static void steer(LocalPlayer p,double angle){
        var v=p.getDeltaMovement();
        double turn=RollPath.carve(angle,v.length());
        double c=Math.cos(Math.toRadians(turn)),s=Math.sin(Math.toRadians(turn));
        p.setDeltaMovement(v.x*c-v.z*s,v.y-RollPath.sink(angle),v.z*c+v.x*s);
        p.setYRot(p.getYRot()+(float)turn);
    }
    private static void share(LocalPlayer p,float angle){
        if(angle==sent||angle!=0&&p.tickCount%2!=0)return;
        sent=angle;
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new AirRoll.Mine(angle));
    }
    static double angle(AbstractClientPlayer p,double partial){
        var seen=SEEN.get(p);
        return seen==null?0:seen.path.angle(partial);
    }
    /** How far the view tilts with the body: fully in first person, unless Minecraft's damage tilt setting is off. */
    static double camera(AbstractClientPlayer p,double partial){
        var o=Minecraft.getInstance().options;
        return o.getCameraType().isFirstPerson()&&o.damageTiltStrength().get()>0?angle(p,partial):0;
    }

    /** Mouse movement turned with the tilted view, so "up" on screen stays up. Null when nothing changes. */
    public static double[] mouse(Object turned,double x,double y){
        if(!(turned instanceof LocalPlayer p))return null;
        double a=Math.toRadians(camera(p,1));
        if(a==0)return null;
        return new double[]{x*Math.cos(a)-y*Math.sin(a),x*Math.sin(a)+y*Math.cos(a)};
    }
}
