import eternia.progress.TableRules;
class TableRulesTest {
    public static void main(String[] args) {
        int[] bands={1,1,1,3,3,5,5,8,8,12,20};
        int n=0;
        for(int ch=1;ch<=4;ch++) for(int cost=1;cost<=ch;cost++)
            for(int risk=0;risk<=10;risk++) for(int die=1;die<=20;die++) {
                int next=Math.min(10,risk+cost);
                var r=TableRules.spend(ch,risk,cost,cost,die);
                assert r.charges()==ch-cost;
                assert r.backlash()==(die<=bands[next]);
                assert r.risk()==Math.max(0,next-(r.backlash()?3:0));
                n++;
            }
        try { TableRules.spend(1,0,2,2,20); throw new AssertionError(); }
        catch(IllegalArgumentException expected) {}
        assert TableRules.overclock(1,4,2,3).equals(new TableRules.Result(0,6,true));
        assert TableRules.overclock(0,9,2,3).risk()==7;
        assert TableRules.spend(4,0,2,3,20).risk()==3;
        assert TableRules.shortRest(2,4)==0 && TableRules.shortRest(6,3)==3;
        for(int i=1;i<=20;i++) {
            assert !TableRules.crisis(false,i);
            assert TableRules.crisis(true,i)==(i<15);
        }
        System.out.println(n+" charge and backlash cases passed, plus rest, belief and overspend checks");
    }
}
