package eternia.artisans;
import static eternia.artisans.Focus.*;
import static eternia.artisans.Rules.*;
public class FocusTest {
 public static void main(String[] args){
    assert paired(10000,10000)==10000&&paired(8000,9000)==7200&&paired(0,10000)==0;
    assert allowance(1000,0,0)==250;
    assert allowance(1080,80,100)==150;
    assert allowance(1080,80,250)==0;
    assert allowance(1250,250,250)==0;
    assert allowance(1250,0,0)==312;
    assert allowance(3,0,0)==0;
    assert allowance(2,200,300)==0;
    assert remaining(35999,0)==1&&remaining(36000,0)==0&&remaining(36000,500)==500;
    assert amount(250,60000)==25&&amount(250,0)==0&&amount(250,3000)==1;
    assert amount(10000000,60000)==1000000;
    for(int t=0;t<7;t++)for(int i=0;i<NODES[t];i++){
        assert end(t,i)>i&&end(t,i)<=NODES[t]&&end(t,i)-i<=6;
        assert flash(t)>=360;
    }
    for(int seed=-5000;seed<5000;seed++){
        int d=duration(seed);
        assert d>=1050&&d<=2100;
        assert accuracy(0,seed)==0&&accuracy(d,seed)==10000;
        assert accuracy(d-18,seed)==10000&&accuracy(d+18,seed)==10000;
        assert accuracy(d-180,seed)==0&&accuracy(d+180,seed)==0;
        int prev=10000;
        for(int dt=0;dt<=560;dt+=7){
            int v=accuracy(d+dt,seed);
            assert v>=0&&v<=prev&&v==accuracy(d-dt,seed);
            prev=v;
        }
    }
    System.out.println("Pass: 10000 breath seeds, all mining batch boundaries, allowance, expiry and conversion.");
 }
}
