package eternia.artisans;

import java.util.Random;

final class Rules {
    static final String[] NAME={"Common","Uncommon","Rare","Epic","Legendary","Mythic","Transcendent"};
    static final int[] LIMIT={100,1000,5000,10000,50000,250000,1000000,10000000};
    static final int[] COLOR={0xfaf2db,0x68ffc3,0x52dfff,0xc996ff,0xffbc42,0xff557c,0xffa8ed};
    static final int[] NODES={8,12,16,20,24,30,36}, CUTS={5,7,9,12,15,18,24};
    private static final int[] end={5000,8000,9400,9900,9990,10000};
    static int rarity(int roll){
        for(int i=0;i<end.length;i++) if(roll<end[i]) return i;
        throw new IllegalArgumentException();
    }
    static int pool(int previous){
        if(previous<0||previous>=end.length)return 10000;
        return 10000-end[previous]+(previous==0?0:end[previous-1]);
    }
    // Skip the previous tier's entire slice of the weighted distribution.
    static int regrow(int previous,int roll){
        int size=pool(previous);
        if(roll<0||roll>=size)throw new IllegalArgumentException("Invalid regrowth roll");
        if(size==10000)return rarity(roll);
        int begin=previous==0?0:end[previous-1];
        return rarity(roll<begin?roll:roll+10000-size);
    }
    static int potential(int tier,Random random){
        return LIMIT[tier]+random.nextInt(LIMIT[tier+1]-LIMIT[tier]+1);
    }
    static String grade(int bp){
        return bp==10000?"SSS":bp>=9700?"SS":bp>=9300?"S":bp>=8500?"A":bp>=7500?"B":bp>=6500?"C":bp>=5000?"D":bp>=3000?"E":"F";
    }
    static int capacity(int mp,int bp){return (int)((long)mp*bp/10000);}
    static int target(int seed){return new Random(seed).nextInt(360);}
    static final int FAILS=5;
    enum Outcome { CONTINUE, RECOVER, SHATTER, FINISH }
    static Outcome outcome(boolean mining,int t,int hits,int misses){
        if(misses>=FAILS)return Outcome.SHATTER;
        if(mining)return hits>=NODES[t]?Outcome.RECOVER:Outcome.CONTINUE;
        return hits>=CUTS[t]?Outcome.FINISH:Outcome.CONTINUE;
    }
    static int goal(int t){ return (NODES[t]*4+4)/5; }
    static int recoveredTier(int t,int misses,int centers){
        if(t==6)return 6; // existing cut/uncut items retain their grade
        if(t==5)return misses==0?6:5;
        return misses==0 && centers>=goal(t)?Math.min(5,t+1):Math.min(5,t);
    }
    static int reserve(int t,int raw,int misses,int centers){
        int result=recoveredTier(t,misses,centers);
        double pct=Math.clamp((raw-LIMIT[t])/(double)(LIMIT[t+1]-LIMIT[t]),0,1);
        double bonus=misses==0 && centers>=goal(t) && t==6 ? .50 : .05*(FAILS-misses);
        return LIMIT[result]+(int)Math.round((LIMIT[result+1]-LIMIT[result])*(pct+(1-pct)*bonus));
    }
    static double speed(int t,int seed){
        return (.178+.018*t)*(0.89+((seed>>>6)&255)*.22/255);
    }
    static int direction(int seed){return (seed&1)==0?1:-1;}
    static double startDistance(int seed){return 150+((seed>>>16)&255)*.55;}
    static double angle(int tier,int seed,long ms){
        double a=target(seed)+direction(seed)*(ms*speed(tier,seed)-startDistance(seed));
        return (a%360+360)%360;
    }
    static double perfect(int tier){return 5.4-tier*.54;}
    static int score(int tier,int seed,long ms){
        return quality(tier,target(seed),angle(tier,seed,ms));
    }
    static int quality(int tier,int center,double angle){return quality(tier,center,angle,false);}
    static int quality(int tier,int center,double angle,boolean glasses){
        double diff=Math.abs(angle-center);
        double d=Math.min(diff,360-diff), perfect=perfect(tier)*(glasses?1.4:1);
        if(d<=perfect)return 10000;
        if(d<=perfect*2.2)return 9800;
        if(d<=perfect*3.6)return 9500;
        if(d<=perfect*(17.0/3))return 9000;
        return 0;
    }
    static int recutBase(int expected,int t,int mp,int q,int stored,boolean drained){
        if(t<0||t>6||drained||mp<=0||q<=0||q>10000||(expected>=0&&expected!=t))return 0;
        // Legacy items lack potential. Recover the lowest possible initial value.
        int base=stored==0?(int)Math.min(LIMIT[t+1],Math.max(LIMIT[t],((long)mp*10000+q-1)/q)):stored;
        return base>=LIMIT[t]&&base<=LIMIT[t+1]&&capacity(base,q)==mp?base:0;
    }
    static int dustCount(int bp){return 1+(10000-Math.clamp(bp,0,10000))*9/10000;}
    static int cutYield(int step,int misses,int sum){
        return (int)Math.clamp(10000L-2000L*misses-10000L*step+sum,0,10000);
    }
    static final String[] GRADES={"F","E","D","C","B","A","S","SS","SSS"};
    static int model(int tier,int bp){
        return 1+tier*9+java.util.Arrays.asList(GRADES).indexOf(grade(bp));
    }
    // Fixed-point GUI coordinates keep the visible and accepted radii aligned.
    static final int UNIT=128;
    static double radius(int tier){ return 8-tier*.5; }
    static boolean centerHit(int x,int y,int[] point,int tier){return centerHit(x,y,point,tier,1);}
    static boolean centerHit(int x,int y,int[] point,int tier,double scale){
        return Math.hypot(x/(double)UNIT-point[0],y/(double)UNIT-point[1])<=radius(tier)*.80*scale;
    }
    /** In-world extraction aims with the crosshair at a 1-block face, so targets are larger than on the old board. */
    static final double WORLD_SCALE=2.2;
    /** Board coordinates (fixed-point, as on the old board) for a point on a block face, or null when off the face. */
    static int[] boardAt(net.minecraft.core.Direction face,double lx,double ly,double lz){
        double u,v;
        switch(face){
            case NORTH -> {u=1-lx;v=1-ly;}
            case SOUTH -> {u=lx;v=1-ly;}
            case WEST -> {u=lz;v=1-ly;}
            case EAST -> {u=1-lz;v=1-ly;}
            case UP -> {u=lx;v=lz;}
            default -> {u=lx;v=1-lz;}
        }
        if(u<-.08||u>1.08||v<-.08||v>1.08)return null;
        return new int[]{(int)Math.round((u-.5)*240*UNIT),(int)Math.round((v-.5)*140*UNIT)};
    }
    /** The inverse: the in-block local position (0..1) of a board point on a face, nudged out of the surface. */
    static double[] localAt(net.minecraft.core.Direction face,double bx,double by,double out){
        double u=bx/240+.5,v=by/140+.5;
        return switch(face){
            case NORTH -> new double[]{1-u,1-v,-out};
            case SOUTH -> new double[]{u,1-v,1+out};
            case WEST -> new double[]{-out,1-v,u};
            case EAST -> new double[]{1+out,1-v,1-u};
            case UP -> new double[]{u,1+out,v};
            default -> new double[]{u,-out,1-v};
        };
    }
    static int hitRadius(int tier){return (int)Math.round(radius(tier))+4;}
    static boolean onTarget(int x,int y,int[] point,int tier){return onTarget(x,y,point,tier,1);}
    static boolean onTarget(int x,int y,int[] point,int tier,double scale){
        long r=(long)(hitRadius(tier)*scale)*UNIT;
        return Math.abs((long)x-point[0]*UNIT)<=r && Math.abs((long)y-point[1]*UNIT)<=r;
    }
    // Where the padding overlaps, choose the nearest visible fissure, regardless of order.
    static int pickIndex(int x,int y,int[][] points,int tier,int step){
        return pickIndex(x,y,points,tier,step,0);
    }
    static int pickIndex(int x,int y,int[][] points,int tier,int step,int advantage){return pickIndex(x,y,points,tier,step,advantage,1);}
    static int pickIndex(int x,int y,int[][] points,int tier,int step,int advantage,double scale){
        int chosen=-1;
        double best=Double.POSITIVE_INFINITY;
        for(int i=step;i<Focus.end(tier,step);i=Technique.next(tier,i,advantage)){
            if(!onTarget(x,y,points[i],tier,scale))continue;
            double dx=Math.abs(x/(double)UNIT-points[i][0]),dy=Math.abs(y/(double)UNIT-points[i][1]);
            // Prefer the actual sprite to a neighbouring crack's padding.
            double dist=Math.hypot(dx,dy)+(Math.max(dx,dy)>hitRadius(tier)*scale-2?100:0);
            if(dist<best){best=dist;chosen=i;}
        }
        return chosen;
    }
    static boolean perfectCut(int tier,int hits,int misses,int score){
        return hits==CUTS[tier]&&misses==0&&score==10000*hits;
    }
    // Shuffle without replacement. A resumed job always gets the same field.
    static int[][] field(int seed){
        Random random=new Random(seed);
        int[][] points=new int[40][2];
        for(int i=0;i<40;i++){
            int j=random.nextInt(i+1);
            points[i]=points[j];
            points[j]=new int[]{(i%8)*30-105+random.nextInt(13)-6,
                (i/8)*28-56+random.nextInt(11)-5};
        }
        return points;
    }
}
