package eternia.artisans;
import static eternia.artisans.Technique.*;
import static eternia.artisans.Rules.*;
public class TechniqueTest {
 public static void main(String[] args){
    int[][] expected={{8,6,5,4,3},{-1,12,10,8,6},{-1,-1,16,14,8},
        {-1,-1,-1,20,17},{-1,-1,-1,24,21},{-1,-1,-1,-1,30}};
    int[][] board=field(452);
    for(int t=0;t<6;t++)for(int rank=0;rank<=4;rank++){
        int a=advantage(t,rank);
        if(a<0){assert expected[t][rank]==-1;continue;}
        int step=0,hits=0,rewards=0,centers=0;
        while(step<NODES[t]){
            int count=flashes(t,step,a),limit=Focus.end(t,step);
            for(int n=0;n<count;n++){
                int after=next(t,step,a);
                assert after>step&&after<=limit;
                for(int j=step;j<limit;j=next(t,j,a))
                    assert pickIndex(board[j][0]*UNIT,board[j][1]*UNIT,board,t,step,a)==j;
                assert !Pockets.completed(t,step,step);
                if(Pockets.completed(t,step,after))rewards++;
                centers+=after-step;
                step=after;hits++;
            }
            assert step==limit;
        }
        assert rewards==Pockets.stages(t)&&centers==NODES[t];
        assert hits==expected[t][rank]:t+"/"+rank+" "+hits;
        assert recoveredTier(t,0,centers)==t+1;
        for(int resume=0;resume<NODES[t];resume++){
            int end=Focus.end(t,resume),current=resume;
            for(int i=0;i<flashes(t,resume,a);i++)current=next(t,current,a);
            assert current==end;
        }
    }
    int checks=0;
    for(int tier=0;tier<7;tier++)for(int seed=-24;seed<24;seed++)
    for(int flags=0;flags<4;flags++)for(int frame=0;frame<2200;frame+=17){
        boolean fine=(flags&1)!=0,lens=(flags&2)!=0;
        long dial=Pockets.cutTime(frame,fine,lens);
        int visible=quality(tier,target(seed),angle(tier,seed,dial),lens);
        for(int lag:new int[]{0,50,150,400,750,1200}){
            assert validFrame(frame,frame+lag+25,lag/2,false);
            assert strike(tier,seed,frame,fine,lens)==visible;
            checks++;
        }
    }
    assert !validFrame(-1,100,50,false)&&!validFrame(2000,300,50,false);
    assert !validFrame(0,9000,50,false)&&!validFrame(300001,300001,100,false);
    assert validFrame(1510,1250,150,true)&&validFrame(1510,2100,150,true);
    System.out.println("Pass: 30 pickaxe pairings, previews, resumed stages, centre credits, mineral rolls, "+checks+" delayed frame checks.");
 }
}
