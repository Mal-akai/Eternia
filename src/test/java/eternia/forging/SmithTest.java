package eternia.forging;

import static eternia.forging.Smithing.*;

public final class SmithTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    static void act(Work w,int k){check(w.act(k));}
    static void warm(Work w){
        while(!w.hot())act(w,w.heat<w.ideal?(w.stage==0?0:14):1);
    }
    public static void main(String[] args){
        check(Plan.parse("0123400")==null&&Plan.parse("0000009")==null&&Plan.parse("abc")==null);
        check(Plan.parse("0445540").rune()==2&&Plan.parse("0445500").rune()==1);
        check(Plan.parse("0445540").alloy().equals("Celestium"));
        check(Plan.parse("0444400").life(60)<Plan.parse("0333300").life(60));
        // The effort must pay: hand-forged blades outlast the crafting-table Mythril (750) and Star Metal (1800) swords and a diamond one.
        check(Plan.parse("0333330").life(60)>750&&Plan.parse("0555550").life(60)>=1790&&Plan.parse("0666660").life(60)>2031);
        for(int i=0;i<TOOLS.length;i++)check(Plan.parse(i+"666600").life(60)>Plan.parse(i+"000000").life(60)*1.5);
        check(Plan.parse("3353401").alloyKey().equals(Plan.parse("1534302").alloyKey()));
        check(Plan.parse("3333300").automatable()&&!Plan.parse("3444400").automatable());
        check(Plan.parse("4333301").protection(100)>Plan.parse("4333301").protection(60));
        int n=0;
        for(int tool=0;tool<TOOLS.length;tool++)for(int metal=0;metal<7;metal++)for(int seed=-25;seed<25;seed++){
            Plan p=Plan.parse(tool+String.valueOf(metal).repeat(4)+"00");
            Work w=new Work(p,seed,0);
            check(!w.act(-1)&&!w.act(3)&&!w.act(100));
            while(w.slag>0){warm(w);act(w,2);}
            warm(w);act(w,3);
            for(int i=0;i<7;i++)while(w.shape[i]>w.target[i]){
                warm(w);act(w,w.shape[i]-w.target[i]>=2?i+7:i);
            }
            act(w,15);
            while(w.stage==2)act(w,w.depth==w.quenchTarget()?2:w.depth<w.quenchTarget()?0:1);
            while(w.stage==3)act(w,w.angle==w.edgeTarget()?2:w.angle<w.edgeTarget()?0:1);
            check(w.stage==4&&w.quality()==100&&!w.act(2));
            Work replay=Work.replay(p,seed,0,w.log);
            check(replay.stage==4&&replay.quality()==100&&replay.log.equals(w.log));
            check(Work.replay(p,seed,0,w.log+"a")==null);
            Work cold=new Work(p,seed,0);act(cold,2);check(cold.quality()<100);
            Work exhausted=Work.replay(p,seed,0,"a".repeat(MAX));check(exhausted.stage==4&&exhausted.quality()==0);
            n++;
        }
        System.out.println(n+" perfect runs, replay, cap, invalid and cold inputs passed");
    }
}
