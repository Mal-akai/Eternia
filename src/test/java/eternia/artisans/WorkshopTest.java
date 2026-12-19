package eternia.artisans;
import static eternia.artisans.Pockets.*;
import static eternia.artisans.Rules.*;
import java.util.*;
import com.mojang.serialization.JsonOps;
import com.google.gson.*;
import java.nio.file.*;

public class WorkshopTest {
    public static void main(String[] args)throws Exception{
        Random random=new Random(9876);
        int[] count=new int[5],finds=new int[Mineral.values().length];boolean epicPair=false;
        for(int k=0;k<10000;k++){
            int seed=random.nextInt(),t=k%7;
            int[] gems=tiers(seed,t);
            count[gems.length]++;
            assert gems[0]==t&&Arrays.equals(gems,tiers(seed,t));
            if(t==3&&gems[1]==3)epicPair=true;
            for(int i=1;i<gems.length;i++){
                assert gems[i]<6;
                int mp=energy(seed,i,gems[i]);
                assert mp>=LIMIT[gems[i]]&&mp<=LIMIT[gems[i]+1];
            }
            int stageCount=0,items=0;
            for(int step=0;step<NODES[t];step++){
                assert !completed(t,step,step);
                assert completed(t,step,step+2)==(step+2==Focus.end(t,step));
                if(!completed(t,step,step+1))continue;
                int group=stage(t,step);
                assert group==++stageCount;
                Find f=find(seed,group);
                assert f.equals(find(seed,group))&&f.equals(Find.decode(f.code()));
                finds[f.mineral().ordinal()]++;
                items+=f.count();
                if(group==2)assert items>0;
                if(f.mineral()==Mineral.DIAMOND)assert f.count()==2;
                if(f.mineral()==Mineral.NONE)assert f.count()==0;
                else assert f.count()>0&&f.count()<=10;
            }
            assert stageCount==stages(t)&&stageCount>=3&&stageCount<=6;
            assert !completed(t,NODES[t],NODES[t]);
            int live=gems.length;
            for(int m=1;m<=5;m++){
                if(breaksExtra(m-1,m,live))live--;
                assert !breaksExtra(m,m,live)&&live>0;
            }
            assert live==gems.length-1;
        }
        for(int n:finds)assert n>0;
        System.out.println("Find counts by mineral: "+Arrays.toString(finds));
        assert epicPair&&count[2]>0&&count[3]>0&&count[4]>0;
        assert cutTime(1000,true)==850&&cutTime(1000,false)==1000;
        for(int tier=0;tier<7;tier++){
            assert accepts(tier,tier,13987,1,Integer.MAX_VALUE);
            assert !accepts(tier,tier,0,1,Integer.MAX_VALUE);
        }
        System.out.println("Pass: 10k deposits "+Arrays.toString(count)+", stage rewards and third-miss losses, speed and gem matching.");
    }
}
