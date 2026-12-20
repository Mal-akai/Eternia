package eternia.dragonkind;

final class WrapPhysics {
    // Apply once per tick, independent of view pitch or movement keys.
    static double descent(double vy){
        return Math.max(-2.75,Math.min(-.86,vy-.21));
    }
    static double drift(double velocity){return velocity*.42;}
}
