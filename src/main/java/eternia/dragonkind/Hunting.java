package eternia.dragonkind;

/** Pure decisions shared by the server AI and the standalone scenario tests. */
final class Hunting {
    static final int MEMORY=120;
    static double score(double distance,double health,int allies,boolean running,boolean attacker,boolean locked){
        double wound=1-Math.clamp(health,0,1);
        return 60-distance+38*wound+(health<.3?12:0)+(allies==0?15:0)
            +(running?7:0)+(attacker?13:0)+(locked?18:0);
    }
    static double lead(double range,boolean airborne){
        return Math.clamp(range*.38+(airborne?2:0),3,11);
    }
    static int attack(boolean close,boolean rear,boolean grip,boolean airborne,boolean mobbed,
                      boolean high,boolean fleeing,boolean weak,boolean moving,int previous,
                      int pressure,int step,int misses,String power){
        if(close){
            if((rear||mobbed)&&previous!=4)return 4;
            if(grip&&(weak||fleeing||pressure>=2||previous==2||previous==9||step%2==1))
                return airborne||power.equals("gust")||step%4<2?6:7;
            return previous==1?5:previous==5?4:1;
        }
        if(high&&!mobbed&&previous!=8&&(weak||fleeing||misses>=2||power.equals("gust")))return 8;
        if(mobbed||misses>0||moving&&previous!=9)return 9;
        return 2;
    }
    static int recovery(int base,int move,boolean desperate,boolean enraged,boolean weak){
        double delay=switch(move){
            case 2,9 -> .52;
            case 4,8 -> .33;
            default -> .25;
        };
        return Math.max(5,(int)(base*delay*(desperate?.36:enraged?.74:weak?.78:1)));
    }
}
