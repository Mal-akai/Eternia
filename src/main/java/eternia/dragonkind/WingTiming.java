package eternia.dragonkind;

/** Short grace windows absorb the vanilla glide flag clearing before ground contact. */
final class WingTiming {
    int dive,slow;
    boolean armed=true;
    boolean landing(boolean glide,boolean grounded,boolean cancel,double vertical){
        if(cancel){dive=0;return false;}
        if(glide&&vertical<-.65)dive=4;
        boolean fire=grounded&&dive>0;
        dive=grounded?0:Math.max(0,dive-1);
        return fire;
    }
    boolean boom(double speed){
        slow=speed<1.35?slow+1:0;
        if(slow>=8)armed=true;
        return armed&&speed>=1.85;
    }
    static double segment(double x,double y,double z,double dx,double dy,double dz){
        return Math.clamp((x*dx+y*dy+z*dz)/Math.max(1e-7,dx*dx+dy*dy+dz*dz),0,1);
    }
}
