package eternia.dragonkind;

/** Angles in degrees. Positive yaw turns toward -X from +Z. */
final class FlightPath {
    private double heading, oldBank, bank;
    private boolean tracked;
    static double delta(double angle){return Math.IEEEremainder(angle,360);}
    static double yaw(double x,double z){return Math.toDegrees(Math.atan2(-x,z));}

    // Assist a carve without changing vertical speed or injecting energy.
    static double steer(double x,double z,double look,double pitch){
        double speed=Math.hypot(x,z);
        if(!Double.isFinite(speed+look+pitch)||speed<.35||Math.abs(pitch)>=85)return 0;
        double error=delta(look-yaw(x,z));
        double limit=Math.min(3.5,6/speed);
        return Math.toRadians(Math.clamp(error*.065,-limit,limit)*Math.cos(Math.toRadians(pitch)));
    }
    void tick(double x,double z,double look,double pitch){
        double speed=Math.hypot(x,z);
        oldBank=bank;
        if(!Double.isFinite(speed+look+pitch)||speed>35){
            oldBank=bank=0;tracked=false;return;
        }
        double next=yaw(x,z), turn=tracked?delta(next-heading):0;
        tracked=speed>.16;
        heading=next;
        double load=Math.clamp((speed-.12)/.78,0,1)*Math.clamp((85-Math.abs(pitch))/22,0,1);
        double slip=delta(look-next);
        double target=load*Math.clamp((Math.abs(turn)>50?0:turn*5.4)+38*Math.sin(Math.toRadians(slip)),-52,52);
        bank+=(target-bank)*.35;
    }
    double bank(double partial){return oldBank+(bank-oldBank)*Math.clamp(partial,0,1);}
    static double curve(double a,double b,double c,double d,double t){
        return b+.5*t*((c-a)+t*((2*a-5*b+4*c-d)+t*(3*(b-c)+d-a)));
    }
}
