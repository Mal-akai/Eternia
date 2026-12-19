package eternia.artisans;

import java.util.Random;

final class Focus {
    static final int ROUNDS=6, WINDOW=36000;
    static long remaining(long now,long tick){return Math.max(0,WINDOW-(now-tick));}
    static int allowance(double ep,long recentlyGained,long used){
        if(!Double.isFinite(ep))return 0;
        return (int)Math.clamp(Math.floor((ep-recentlyGained)/4.0)-used,0,Integer.MAX_VALUE);
    }
    static int duration(int seed){return 1050+new Random(seed).nextInt(1051);}
    static int accuracy(long hold,int seed){
        long delta=Math.abs(hold-duration(seed));
        if(delta<=18)return 10000;
        if(delta>=180)return 0;
        return (int)Math.round(10000*Math.pow((180-delta)/162.0,1.4));
    }
    static int paired(int inhale,int exhale){return inhale*exhale/10000;}
    static int amount(int drain,int sum){return (int)((long)drain*sum/(100000*ROUNDS));}
    static String rank(int bp){
        return bp==10000?"Perfect":bp>=9000?"Serene":bp>=7500?"Focused":bp>=5000?"Steady":bp>=2500?"Distracted":bp>0?"Poor":"Lost";
    }
    static int group(int t){return 3+t/2;}
    static int flash(int t){return 600-40*t;}
    static int end(int t,int step){return Math.min(Rules.NODES[t],(step/group(t)+1)*group(t));}
}
