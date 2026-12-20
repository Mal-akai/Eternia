package eternia.dragonkind;

/** One dragon's short-lived evidence about one opponent. No entity references. */
final class Encounter {
    int recoveredAt=-1,updated,lastSeen=-10000,lastAid=-1,readAt=-10000,lastHit=-10000;
    double inferred,damage,healing,support,repaired,blocked,closeHits,guard;
    float health=-1;
    boolean medic,buffer;
    final java.util.Map<String,Integer> cooldowns=new java.util.HashMap<>();
    Encounter(int now){updated=now;}
    void advance(int now){
        if(now<=updated)return;
        double fade=Math.pow(.5,(now-updated)/100.);
        inferred*=fade;damage*=fade;healing*=fade;support*=fade;blocked*=fade;closeHits*=fade;repaired*=fade;
        updated=now;
    }
    void incoming(double fraction,boolean close){
        damage=Math.min(86,damage+Math.min(50,Math.max(0,fraction)*700+3));
        if(close)closeHits=Math.min(32,closeHits+9);
    }
    void impact(double sent,double lost,double absorbed,int now){
        if(sent<=0||now-lastHit<10)return;
        lastHit=now;
        double efficiency=Math.clamp((lost+.45*absorbed)/sent,0,1);
        blocked=efficiency<.25?Math.min(90,blocked+35):efficiency<.6?Math.min(70,blocked+14):blocked*.32;
    }
    void assist(boolean heal){
        if(heal)healing=Math.min(118,healing+92);
        else support=Math.min(88,support+62);
    }
    boolean sample(float hp,float maximum,int now){
        double amount=hp-health;
        boolean gain=health>=0&&now-lastSeen<=25&&amount>=Math.max(2,maximum*.015);
        if(gain)recoveredAt=now;
        if(gain)repaired=Math.min(40,repaired+amount/maximum*140+7);
        lastSeen=now;health=hp;
        return gain;
    }
    static int capability(String path){
        return switch(path){
            case "healer","healing","healing_rain","recovery","area_heal","greater_healing" -> 2;
            case "protection","reinforced_barrier","wind_protection","magic_wall","barrier","magic_barrier","anti_magic_area" -> 1;
            default -> 0;
        };
    }
    boolean cast(String key,int cooldown){
        Integer previous=cooldowns.put(key,cooldown);
        return previous!=null&&cooldown>previous&&cooldown>0;
    }
    double adjustment(double hp,boolean party){
        double focus=inferred+damage+closeHits*.45+healing+support*.9;
        if(party)focus+=medic?24:buffer?12:0;
        // A dying frontliner is worth finishing. A fresh wall is worth bypassing.
        if(hp<=.20)return focus+36;
        return focus-(party?guard+blocked+repaired*.65:0);
    }
    String role(){
        if(healing>24)return "healer";
        if(support>20)return "support";
        if(damage>18)return closeHits>10?"frontline":"damage";
        if(blocked+guard+repaired>34)return "tank";
        if(medic)return "potential healer";
        if(buffer)return "potential support";
        return "prey";
    }
}
