package eternia.dragonkind;

/** One dive per airborne flight. Distance is measured from takeoff into the shell. */
final class EarthDive {
    static boolean bowl(int x,int z,int depth,int radius){
        int d=x*x+z*z;
        return d>0&&d<radius*radius*(1-depth/(radius==14?8.0:4.0));
    }
    boolean falling;
    private double start;
    private int ticks;
    static double velocity(int ticks){return -Math.min(2.75,.65+.21*ticks);}
    static boolean ring(int x,int z,int radius){
        int d=x*x+z*z;
        return d>0&&d<=radius*radius;
    }
    // Returns impact radius once on touchdown, or zero when cancelled.
    int step(boolean held,boolean flight,boolean ground,boolean blocked,double y){
        if(!held||blocked||!Double.isFinite(y)){falling=false;ticks=0;return 0;}
        if(ground){
            boolean valid=falling&&ticks>=4&&start-y>=6;
            falling=false;ticks=0;
            return valid?(start-y>=16?2:1):0;
        }
        if(!falling&&flight){start=y;falling=true;ticks=0;}
        if(falling)ticks=Math.min(100,ticks+1);
        return 0;
    }
    double speed(){return velocity(ticks);}
}
