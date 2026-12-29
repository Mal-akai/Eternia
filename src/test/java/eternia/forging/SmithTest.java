package eternia.forging;

import static eternia.forging.Smithing.*;

public final class SmithTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    /** Presses with perfect timing: waits until the mark is in the green, reheating whenever the metal would be too cold by then. */
    static void perfect(Work w){
        while(w.stage<4){
            if(w.stage==0){
                int k=w.hot(2)?w.slag>0?2:3:w.heat(2)<w.ideal?0:1;
                check(w.act(2,k));continue;
            }
            if(w.stage==1&&w.shaped()){check(w.act(0,15));continue;}
            int k=2;boolean heavy=false;
            if(w.stage==1){
                k=0;while(w.shape[k]<=w.target[k])k++;
                heavy=w.shape[k]-w.target[k]>=2;if(heavy)k+=7;
            }
            int wait=0;while(wait<4000&&!w.clean(wait,heavy))wait++;
            check(wait<4000);
            if(w.stage==1&&!w.hot(wait)){check(w.act(1,w.heat(1)<w.ideal?14:k));continue;}
            check(w.act(wait,k)&&w.lost==0);
        }
    }
    /** A person: aims for the middle of the green, presses with some error, and reheats when the metal looks too cold. */
    static int human(Plan p,int seed,int level,double ms){
        Work w=new Work(p,seed,level);var r=new java.util.Random(seed*31L+7);
        while(w.stage<4){
            if(w.stage==0){w.act(12,w.hot(12)?w.slag>0?2:3:w.heat(12)<w.ideal?0:1);continue;}
            if(w.stage==1&&w.shaped()){w.act(12,15);continue;}
            if(w.stage==1&&w.heat(30)<w.ideal-w.band+3){w.act(12,14);continue;}
            int k=2;
            if(w.stage==1){k=0;while(w.shape[k]<=w.target[k])k++;}
            int wait=14;double best=999;
            for(int i=14;i<14+(w.stage==3?220:110);i++){double d=Math.abs(w.mark(i)-w.goal());if(d<best-.01){best=d;wait=i;}}
            w.act(Math.max(1,wait+(int)Math.round(r.nextGaussian()*ms/UNIT)),k);
        }
        return w.quality();
    }
    public static void main(String[] args){
        check(Plan.parse("0123400")==null&&Plan.parse("0000009")==null&&Plan.parse("abc")==null);
        check(Plan.parse("0445540").rune()==2&&Plan.parse("0445500").rune()==1);
        check(Plan.parse("0445540").alloy().equals("Celestium"));
        check(Plan.parse("0444400").life(60)<Plan.parse("0333300").life(60));
        // The effort must pay: hand-forged blades outlast the crafting-table Mythril (750) and Star Metal (1800) swords and a diamond one.
        check(Plan.parse("0333330").life(60)>750&&Plan.parse("0555550").life(60)>=1790&&Plan.parse("0666660").life(60)>2031);
        // "The strength of the weapons is quite weak" (GOD/Noxys): every step up the metals has to be felt, up to the relics (22 to 34).
        double last=0;
        for(int metal:new int[]{2,1,0,4,3,5,6,7,8}){double hit=Plan.parse("0"+String.valueOf(metal).repeat(4)+"00").hit(60);check(hit>last);last=hit;}
        check(Plan.parse("0333300").hit(60)>10&&Plan.parse("0555500").hit(100)>25&&Plan.parse("0888800").hit(100)>50);
        for(int i=0;i<TOOLS.length;i++)check(Plan.parse(i+"666600").life(60)>Plan.parse(i+"000000").life(60)*1.5);
        check(Plan.parse("3353401").alloyKey().equals(Plan.parse("1534302").alloyKey()));
        check(Plan.parse("3333300").automatable()&&!Plan.parse("3444400").automatable());
        check(Plan.parse("4333301").protection(100)>Plan.parse("4333301").protection(60));
        int n=0;
        for(int tool=0;tool<TOOLS.length;tool++)for(int metal=0;metal<METALS.length;metal++)for(int seed=-25;seed<25;seed++){
            Plan p=Plan.parse(tool+String.valueOf(metal).repeat(4)+"00");
            Work w=new Work(p,seed,0);
            check(!w.act(1,-1)&&!w.act(1,3)&&!w.act(1,100)&&!w.act(-1,0)&&!w.act(LONGEST+1,0));
            perfect(w);
            check(w.stage==4&&w.quality()==100&&!w.act(1,2));
            Work replay=Work.replay(p,seed,0,w.log.toString());
            check(replay.stage==4&&replay.quality()==100&&replay.log.toString().equals(w.log.toString()));
            check(Work.replay(p,seed,0,w.log+" a")==null&&Work.replay(p,seed,0,w.log+"a")==null);
            Work cold=new Work(p,seed,0);cold.act(1,2);check(cold.quality()<100);
            Work idle=new Work(p,seed,0);idle.act(1,0);check(idle.heat(20000)==0);
            Work exhausted=Work.replay(p,seed,0," a".repeat(MAX));check(exhausted.stage==4&&exhausted.quality()==0);
            n++;
        }
        // Skill has to show. A beginner is about 90 ms off, a practised player about 35 ms.
        for(int metal=0;metal<METALS.length;metal++){
            var line=new StringBuilder(METALS[metal].label);
            for(double[] who:new double[][]{{0,90},{0,35},{5,35},{0,1000}}){
                double sum=0;for(int seed=0;seed<200;seed++)sum+=human(Plan.parse("0"+String.valueOf(metal).repeat(4)+"00"),seed,(int)who[0],who[1]);
                line.append(String.format("  rank %d, %d ms off: %.0f%%",(int)who[0]+1,(int)who[1],sum/200));
            }
            var solid=Plan.parse("0"+String.valueOf(metal).repeat(4)+"00");
            line.append(String.format("  sword damage %.1f / %.1f, uses %d",solid.hit(60),solid.hit(100),solid.life(60)));
            System.out.println(line);
        }
        System.out.println(n+" perfect runs, replay, cap, invalid and cold inputs passed");
    }
}
