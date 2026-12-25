package eternia.dragonkind;

/** One flyer's barrel roll. Degrees, positive to the right; 180 is upside down. No game types, so it can be tested alone. */
final class RollPath {
    static final double TOP=15, GAIN=2.6;
    private double old, angle, rate;

    /** Call once per tick. steer is -1 (left), 0 or 1 (right); with 0 the flyer swings back upright the short way. */
    void tick(int steer){
        old=angle;
        if(steer!=0)rate=WingRig.approach(rate,steer*TOP,GAIN);
        else{
            double error=FlightPath.delta(angle);
            rate=WingRig.approach(rate,Math.clamp(-error*.2,-TOP,TOP),GAIN);
            if(Math.abs(error)<.6&&Math.abs(rate)<.6){rate=0;angle-=error;}
        }
        angle+=rate;
        double turns=360*Math.rint(angle/360);
        angle-=turns;old-=turns;
    }
    /** For other players, whose angle arrives from the server: ease toward it the short way round. */
    void follow(double target){
        old=angle;
        angle+=FlightPath.delta(target-angle)*.45;
        double turns=360*Math.rint(angle/360);
        angle-=turns;old-=turns;
    }
    boolean level(){return angle==0&&old==0&&rate==0;}
    double angle(){return angle;}
    double angle(double partial){return old+(angle-old)*Math.clamp(partial,0,1);}

    /** Degrees of heading per tick a banked wing pulls: strongest on edge, none upright or upside down. */
    static double carve(double angle,double speed){
        return 2.6*Math.sin(Math.toRadians(angle))*Math.clamp((speed-.2)/.7,0,1);
    }
    /** Height lost per tick when the wings no longer hold you up. Upright costs nothing. */
    static double sink(double angle){
        return .045*Math.max(0,-Math.cos(Math.toRadians(angle)));
    }
}
