package eternia.dragonkind;

import java.util.WeakHashMap;
import net.minecraft.client.player.AbstractClientPlayer;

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
    static boolean banking(AbstractClientPlayer p){return paths.containsKey(p);}
}
