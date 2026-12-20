package eternia.dragonkind;

final class Aerobatics {
    static double drag(int ticks){
        double t=Math.clamp((ticks-1)/32.,0,1);
        return .992-.098*t*t*(3-2*t);
    }
    static boolean hover(int ticks,double horizontalSquared,double vertical){
        return ticks>=24&&horizontalSquared<.18*.18&&Math.abs(vertical)<.38;
    }
    static double trail(double speed,double sink,double turn,boolean held,boolean disabled){
        if(disabled||!Double.isFinite(speed+sink+turn)||speed<(held?.32:.48))return 0;
        double load=Math.clamp(Math.max(-sink*1.6,Math.abs(turn)/9),0,1);
        return Math.clamp(.38+.17*speed+.38*load,0,1);
    }
}
