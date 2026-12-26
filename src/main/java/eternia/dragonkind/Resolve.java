package eternia.dragonkind;
/** Panic policy: no last-stand override once wounded. */
final class Resolve {
    /** Share of its health a dragon in hiding wins back each second: about two minutes until it returns to the fight. */
    static final float RECOVERY=.00125f;
    static boolean withdraw(double hp,boolean fled){return hp<=.50;}
    static double escapeSpeed(double flight){return .8*Math.clamp(1.08+flight*.85,1.35,2.2);}
    static double climb(double aboveThreat){return Math.clamp((15-aboveThreat)*.06,0,.72);}
    static double speed(double distance,double top){
        double t=Math.clamp((133-distance)/25,0,1);
        return .24+(top-.24)*t*t*(3-2*t);
    }
    static boolean safe(double distance2,int sinceHit){return distance2>=120*120&&sinceHit>=40;}
}
