package eternia.artisans;
import java.util.*;
import static eternia.artisans.Rules.*;
public class RulesTest {
    public static void main(String[] args){
        assert dustCount(10000)==1&&dustCount(0)==10;
        for(int i=1;i<=10000;i++)assert dustCount(i)<=dustCount(i-1);
        assert Pockets.cutTime(2000,true,true)==1275&&Pockets.cutTime(2000,false,true)==1500;
        for(int t=0;t<=6;t++){
            assert quality(t,0,perfect(t)*1.35,true)==10000;
            assert quality(t,0,perfect(t)*1.45,true)==9800;
            assert quality(t,0,perfect(t)*7.9,true)==9000;
            assert quality(t,0,perfect(t)*8,true)==0;
        }
        for(int tier=0;tier<7;tier++){
            int ceiling=LIMIT[tier+1];
            for(int bp:new int[]{1000,5000,7500,10000}){
                int energy=capacity(ceiling,bp);
                assert recutBase(tier,tier,energy,bp,ceiling,false)==ceiling;
                assert recutBase(tier,tier,energy,bp,0,false)==ceiling;
                assert recutBase((tier+1)%7,tier,energy,bp,ceiling,false)==0;
                assert recutBase(tier,tier,energy,bp,ceiling,true)==0;
                assert recutBase(tier,tier,energy-1,bp,ceiling,false)==0;
            }
        }
        System.out.println("Pass: 28 vendor grades, recut eligibility, legacy estimates, dust curve, lens widths and speeds.");
        int[] counts=new int[7];
        for(int n=0;n<10000;n++)counts[rarity(n)]++;
        assert Arrays.equals(counts,new int[]{5000,3000,1400,500,90,10,0});
        for(int prior=-1;prior<=6;prior++){
            int[] distribution=new int[7];
            for(int roll=0;roll<pool(prior);roll++){
                int next=regrow(prior,roll);
                assert next!=prior;
                distribution[next]++;
            }
            for(int t=0;t<7;t++)assert distribution[t]==(t==prior?0:counts[t]);
        }
        System.out.println("Pass: 70,000 regrowth outcomes including legacy deposits.");
        assert capacity(10000,8234)==8234;
        assert capacity(10000000,10000)==10000000;
        assert grade(9999).equals("SS")&&grade(10000).equals("SSS");
        assert quality(6,359,1)==10000;
        assert Arrays.equals(NODES,new int[]{8,12,16,20,24,30,36});
        Set<Integer> ids=new HashSet<>();
        for(int t=0;t<7;t++)for(int bp:new int[]{0,3000,5000,6500,7500,8500,9300,9700,10000})
            assert ids.add(model(t,bp));
        assert ids.size()==63;
        Random rng=new Random(7712);
        for(int tier=0;tier<=6;tier++){
            double w=perfect(tier);
            assert quality(tier,0,w*.9)==10000&&quality(tier,0,w*1.5)==9800;
            assert quality(tier,0,w*3)==9500&&quality(tier,0,w*5)==9000&&quality(tier,0,w*6)==0;
            int h=CUTS[tier];
            assert cutYield(h,2,h*10000)==6000&&cutYield(h,5,h*10000)==0;
            assert cutYield(4,1,10000+9800+9500+9000)==6300;
            assert perfectCut(tier,h,0,h*10000);
            assert !perfectCut(tier,h,0,h*10000-1);
            assert !perfectCut(tier,h,1,h*10000);
            assert !perfectCut(tier,h-1,0,(h-1)*10000);
            for(int i=0;i<1000;i++){
                int seed=rng.nextInt(),mp=potential(tier,rng);
                assert mp>=LIMIT[tier]&&mp<=LIMIT[tier+1];
                int[][] f=field(seed);
                assert Arrays.deepEquals(f,field(seed));
                for(int k=0;k<NODES[tier];k++){
                    int[] n=f[k];
                    assert Math.abs(n[0])<=111&&Math.abs(n[1])<=61;
                    for(int j=k;j<Focus.end(tier,k);j++)
                        assert pickIndex(f[j][0]*UNIT,f[j][1]*UNIT,f,tier,k)==j;
                    if(tier==5)for(int[] offset:new int[][]{{0,0},{2,-1},{3,-2},{8,-8}})
                        assert pickIndex((n[0]+offset[0])*UNIT,(n[1]+offset[1])*UNIT,f,tier,k)==k;
                    int edge=(int)((n[0]+hitRadius(tier))*UNIT);
                    assert onTarget(edge,n[1]*UNIT,n,tier);
                    assert !onTarget(edge+1,n[1]*UNIT,n,tier);
                    for(int j=k+1;j<NODES[tier];j++)
                        assert Math.hypot(n[0]-f[j][0],n[1]-f[j][1])>=18;
                }
                assert score(tier,seed,0)==0;
                assert score(tier,seed,Math.round(startDistance(seed)/speed(tier,seed)))==10000;
                for(int misses=0;misses<=5;misses++){
                    for(int center:new int[]{0,goal(tier)-1,goal(tier),NODES[tier]}){
                        int finalTier=recoveredTier(tier,misses,center);
                        assert finalTier==(misses==0&&(tier==5||center*5>=4*NODES[tier])?Math.min(6,tier+1):tier);
                        int reward=reserve(tier,mp,misses,center);
                        assert reward>=mp && reward>=LIMIT[finalTier] && reward<=LIMIT[finalTier+1];
                        if(misses==5)assert reward==mp;
                    }
                    assert outcome(true,tier,NODES[tier]-1,misses)==(misses==5?Outcome.SHATTER:Outcome.CONTINUE);
                    assert outcome(true,tier,NODES[tier],misses)==(misses==5?Outcome.SHATTER:Outcome.RECOVER);
                    assert outcome(false,tier,CUTS[tier]-1,misses)==(misses==5?Outcome.SHATTER:Outcome.CONTINUE);
                    if(misses<5)assert outcome(false,tier,CUTS[tier],misses)==Outcome.FINISH;
                }
                assert centerHit(0,0,new int[]{0,0},tier);
                assert !centerHit((int)(radius(tier)*UNIT*.9),0,new int[]{0,0},tier);
            }
        }
        System.out.println("Pass: rarity table, 7000 samples, node placement, timing, grading, failure outcomes, promotion thresholds and capacity.");
    }
}
