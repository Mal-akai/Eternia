package eternia.dragonkind;

import java.util.WeakHashMap;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.Vec3;

public final class FlightView {
    private static final WeakHashMap<AbstractClientPlayer,FlightPath> paths=new WeakHashMap<>();
    static void tick(AbstractClientPlayer p){
        if(!p.isFallFlying()||!p.isAlive()||!WingFlap.eligible(p)){
            paths.remove(p);return;
        }
        paths.computeIfAbsent(p,k->new FlightPath()).tick(p.getX()-p.xo,p.getZ()-p.zo,p.getYRot(),p.getXRot());
    }
    public static float pitch(float pitch,AbstractClientPlayer p,float partial){
        if(!p.isFallFlying()||p.isAutoSpinAttack())return pitch;
        return (float)(pitch-Math.min(38,Math.max(0,pitch+84))*WingLayer.flare(p,partial));
    }
    static double bank(AbstractClientPlayer p,double partial){
        var path=paths.get(p);
        return path==null?0:path.bank(partial)*(1-WingLayer.flare(p,partial));
    }
    // Only the renderer sees this vector. Vanilla measures the signed angle
    // between it and the look direction to roll the whole gliding pose.
    public static Vec3 renderDirection(Vec3 original,AbstractClientPlayer p,float partial){
        if(!paths.containsKey(p)||!p.isFallFlying()||p.isAutoSpinAttack())return original;
        Vec3 view=p.getViewVector(partial);
        double angle=Math.toRadians(bank(p,partial));
        double c=Math.cos(angle),s=Math.sin(angle);
        return new Vec3(view.x*c+view.z*s,view.y,view.z*c-view.x*s);
    }
}
