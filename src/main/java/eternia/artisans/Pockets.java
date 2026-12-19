package eternia.artisans;

import java.util.Random;
import static eternia.artisans.Rules.*;

final class Pockets {
    // Layout is linked to the existing persisted pattern, never to a client roll.
    static int[] tiers(int seed,int main){
        Random rng=new Random(0x4671dc2bdc93L^((long)seed*0x9e3779b97f4a7c15L));
        int roll=rng.nextInt(100);
        int[] tiers=new int[roll<60?2:roll<90?3:4];
        tiers[0]=main;
        for(int i=1;i<tiers.length;i++)tiers[i]=rarity(rng.nextInt(10000));
        return tiers;
    }
    static int energy(int seed,int index,int tier){
        return potential(tier,new Random((long)seed*3141592653L+index*0x3a96d93a12L));
    }
    static int stages(int t){return (NODES[t]+Focus.group(t)-1)/Focus.group(t);}
    static int stage(int t,int step){return Math.min(stages(t),1+step/Focus.group(t));}
    static boolean breaksExtra(int oldMiss,int miss,int alive){
        return alive>1 && miss>oldMiss && miss==3;
    }
    static boolean completed(int t,int prior,int next){
        return prior<NODES[t] && next>prior && next==Focus.end(t,prior);
    }
    enum Mineral { NONE, LAPIS, QUARTZ, COPPER, IRON, GOLD, DIAMOND }
    record Find(Mineral mineral,int count){
        int code(){return mineral.ordinal()*16+count;}
        static Find decode(int code){return new Find(Mineral.values()[code/16],code%16);}
    }
    static final Find EMPTY=new Find(Mineral.NONE,0);
    // A separate deterministic stream keeps the mineral and crystal rolls independent.
    static Find find(int seed,int stage){
        Random random=new Random((long)seed*0xd1342543de82ef95L+stage*0x2545f4914f6cdd1dL);
        if(random.nextInt(100)>=65 && !(stage==2&&find(seed,1).count()==0))return EMPTY;
        int roll=random.nextInt(100);
        if(roll<26)return new Find(Mineral.LAPIS,4+random.nextInt(7));
        if(roll<50)return new Find(Mineral.QUARTZ,2+random.nextInt(5));
        if(roll<68)return new Find(Mineral.COPPER,4+random.nextInt(5));
        if(roll<85)return new Find(Mineral.IRON,2+random.nextInt(3));
        if(roll<96)return new Find(Mineral.GOLD,2);
        return new Find(Mineral.DIAMOND,2);
    }
    static long cutTime(long ms,boolean upgraded,boolean glasses){
        long time=cutTime(ms,upgraded);return glasses?time*75/100:time;
    }
    static long cutTime(long ms,boolean upgraded){return upgraded?ms*85/100:ms;}
    static boolean accepts(int required,int tier,int energy,int min,int max){
        return required==tier&&energy>=min&&energy<=max;
    }
}
