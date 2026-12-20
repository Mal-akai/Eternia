package eternia.dragonkind;

/** Shared by the server hit test, client renderer and balance checks. */
final class Combat {
    static double radius(double distance,double scale){
        return Math.min(7.5,.52*scale+.205*Math.max(0,distance));
    }
    static float falloff(double distance,double range){
        double t=Math.clamp((distance/Math.max(1,range)-.55)/.45,0,1);
        return (float)(1-.60*t*t*(3-2*t));
    }
    static boolean elevated(double dy,double horizontal,double reach){
        return Math.abs(dy)>2.6&&horizontal<reach+3;
    }
    static double shake(int stage,double distance,double ticks){
        if(stage<2||ticks<0||ticks>=11)return 0;
        double strength=(stage-1)*.55*Math.max(0,1-distance/30);
        return strength*Math.pow(1-ticks/11,2);
    }
    static boolean keep(int remaining,double difference){
        return remaining>35||difference<(remaining>0?32:8);
    }
    static boolean inferHeal(boolean cast,int recoveries,boolean self){
        return cast&&recoveries==1&&!self;
    }
    static int cost(boolean full){return full?3500:5000;}
    static boolean affordable(double mp,boolean full){return Double.isFinite(mp)&&mp>=cost(full);}

    static float breath(float multiplier,boolean sweep,double distance,double range){
        return multiplier*(sweep?2.35F:1.55F)*falloff(distance,range);
    }
    static int crush(int stage,boolean connected,float loss){
        return connected&&loss>0?12+8*stage:0;
    }
}
