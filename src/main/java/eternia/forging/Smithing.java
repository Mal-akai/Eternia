package eternia.forging;

import java.util.Arrays;
import java.util.Random;

/** Shared deterministic rules. One character per physical operation, never a client-supplied score. */
public final class Smithing {
    private Smithing() {}
    enum Metal {
        IRON("Iron",5,6,6,0,0xd2c9c0), COPPER("Copper",3,4,5,0,0xec8e60),
        GOLD("Gold",2,3,9,1,0xffcf54), MYTHRIL("Mythril",7,8,3,2,0x95cffe),
        PURE("Pure Mythril",5,5,2,3,0xd8c9ff), STAR("Star Metal",8,7,5,4,0x50edec),
        ADAMANT("Adamantite",10,10,9,4,0x7b8297);
        final String label;
        final int hard,tough,weight,rank,color;
        Metal(String label,int hard,int tough,int weight,int rank,int color){
            this.label=label;this.hard=hard;this.tough=tough;this.weight=weight;this.rank=rank;this.color=color;
        }
    }
    static final Metal[] METALS=Metal.values();
    static final String[] TOOLS={"Sword","Pickaxe","Axe","Helmet","Chestplate","Leggings","Boots"};
    static final String[] GRIPS={"Oak","Leather","Heartwood"};
    static final String[] RARITY={"Common","Uncommon","Rare","Epic","Legendary"};
    static final String[] STAGES={"Crucible","Anvil","Quench","Grindstone","Finished"};
    static final int MAX=192;
    static String grade(int q){
        return q==100?"Perfect":q>=95?"Masterwork":q>=85?"Superior":q>=75?"Fine":
            q>=60?"Standard":q>=40?"Ordinary":q>=20?"Crude":"Defective";
    }
    static double factor(int q){
        return q==100?1.5:q>=95?1.35:q>=85?1.2:q>=75?1.1:q>=60?1:q>=40?.9:q>=20?.7:.5;
    }
    // Four equal measures, with at most three distinct metals. The guard or binding costs one extra.
    record Plan(int tool,Metal a,Metal b,Metal c,Metal d,Metal support,int grip){
        Metal[] mix(){return new Metal[]{a,b,c,d};}
        boolean armour(){return tool>=3;}
        String supportName(){return armour()?"Reinforcement":tool==0?"Guard":"Binding";}
        String gripName(){return armour()?"Lining":"Grip";}
        String alloyKey(){
            char[] m=code().substring(1,5).toCharArray();
            Arrays.sort(m);
            return new String(m);
        }
        int tint(){
            int rgb=0;
            for(int shift:new int[]{0,8,16}){
                int channel=0;
                for(Metal m:mix())channel+=(m.color>>shift)&255;
                rgb|=(channel/4)<<shift;
            }
            return rgb;
        }
        double protection(int quality){
            double slot=switch(tool){case 3->2;case 4->6;case 5->5;case 6->2;default->0;};
            return Math.round(slot*(.6+hardness()*.02)*factor(quality)*10)/10.0;
        }
        double mobility(){return (24-weight())*.0015+(grip-1)*.008;}
        boolean automatable(){return tier()<=2&&support.rank<=2;}
        int count(Metal m){return (int)Arrays.stream(mix()).filter(x->x==m).count();}
        int tier(){return Arrays.stream(mix()).mapToInt(m->m.rank).max().orElseThrow();}
        int hardness(){return Arrays.stream(mix()).mapToInt(m->m.hard).sum();}
        int weight(){return Arrays.stream(mix()).mapToInt(m->m.weight).sum();}
        int rune(){return Math.max(support==Metal.PURE?2:0,count(Metal.PURE)/2);}
        int life(int quality){
            int body=Arrays.stream(mix()).mapToInt(m->m.tough).sum();
            int ranks=Arrays.stream(mix()).mapToInt(m->m.rank).sum();
            // Rarer metal lasts longer, so a hand-forged Mythril or Star Metal blade outlives the one from a crafting table.
            return (int)Math.round((body*13+support.tough*(tool==0?9:5)+grip*22)*(1+ranks*(armour()?.04:.2))*factor(quality));
        }
        boolean high(){return hardness()>=28;}
        /** What the item's tooltip will say: the vanilla base plus the forged bonus. */
        double hit(int quality){return (switch(tool){case 0->high()?7:6;case 1->high()?5:4;default->9;})+damage(quality);}
        double swing(){return (tool==0?1.6:tool==1?1.2:high()?1.0:.9)+speed();}
        double damage(int quality){return (hardness()/4.0-5)*.60+5*(factor(quality)-1);}
        double speed(){return (24-weight())*.012+grip*.055-(support.weight-5)*.012;}
        String composition(){
            var parts=new java.util.ArrayList<String>();
            for(Metal m:METALS)if(count(m)>0)parts.add(count(m)*25+"% "+m.label);
            return String.join(" / ",parts);
        }
        String alloy(){
            for(Metal m:METALS)if(count(m)==4)return m.label;
            if(count(Metal.STAR)==2&&count(Metal.MYTHRIL)==2)return "Aetherium";
            if(count(Metal.STAR)==2&&count(Metal.PURE)==2)return "Celestium";
            if(count(Metal.ADAMANT)==2&&count(Metal.MYTHRIL)==2)return "Adamythril";
            return "Alloy";
        }
        String code(){return ""+tool+a.ordinal()+b.ordinal()+c.ordinal()+d.ordinal()+support.ordinal()+grip;}
        static Plan parse(String s){
            if(!s.matches("[0-6]{6}[0-2]"))return null;
            var p=new Plan(s.charAt(0)-48,METALS[s.charAt(1)-48],METALS[s.charAt(2)-48],
                METALS[s.charAt(3)-48],METALS[s.charAt(4)-48],METALS[s.charAt(5)-48],s.charAt(6)-48);
            return Arrays.stream(p.mix()).distinct().count()<=3?p:null;
        }
    }
    static final class Work {
        final Plan plan;
        final int seed,level,band,ideal;
        final int[] scores={100,100,100,100}, shape=new int[7], target=new int[7], seams=new int[4];
        int stage,heat=25,slag,steps,depth,angle=2;
        String log="";
        Work(Plan p,int seed,int level){
            this.plan=p;this.seed=seed;this.level=level;
            ideal=55+p.tier()*5;
            band=13-2*p.tier()+level;
            Random random=new Random(seed);
            slag=2+p.tier()+random.nextInt(2);
            int[][] designs={{6,6,5,5,4,3,1},{1,3,5,7,5,3,1},{3,4,5,6,6,6,5},
                {3,5,6,7,6,5,3},{6,7,5,4,5,7,6},{7,6,5,2,5,6,7},{5,5,2,1,2,5,5}};
            for(int i=0;i<7;i++){
                target[i]=designs[p.tool][i];
                shape[i]=target[i]+1+random.nextInt(2+p.tier()/2);
            }
            for(int i=0;i<4;i++)seams[i]=1+random.nextInt(4);
        }
        boolean hot(){return Math.abs(heat-ideal)<=band;}
        boolean shaped(){return Arrays.equals(shape,target);}
        int quality(){return (25*scores[0]+40*scores[1]+20*scores[2]+15*scores[3])/100;}
        int quenchTarget(){return 3+Math.floorMod(seed+steps*7+plan.hardness(),4);}
        int edgeTarget(){return seams[Math.min(steps,3)];}
        private void lose(int n){scores[stage]=Math.max(0,scores[stage]-n);}
        private void next(){stage++;steps=0;}
        boolean act(int k){
            if(k<0||k>15||stage==4||log.length()>=MAX)return false;
            switch(stage){
                case 0 -> {
                    if(k==0)heat+=10;
                    else if(k==1)heat-=5;
                    else if(k==2&&slag>0){if(!hot())lose(18);slag--;heat-=5;}
                    else if(k==3&&slag==0){if(!hot())lose(30);next();}
                    else return false;
                }
                case 1 -> {
                    if(k==14)heat+=10;
                    else if(k==15){
                        int miss=0;
                        for(int i=0;i<7;i++)miss+=Math.abs(shape[i]-target[i]);
                        lose(miss*8);next();
                    } else {
                        int i=k%7;
                        if(shape[i]<=target[i])return false;
                        if(!hot())lose(8);
                        shape[i]-=k<7?1:2;
                        if(shape[i]<target[i])lose(6);
                        heat-=k<7?2:4;
                    }
                }
                case 2 -> {
                    if(k==0&&depth<8)depth++;
                    else if(k==1&&depth>0)depth--;
                    else if(k==2){
                        lose(Math.abs(depth-quenchTarget())*(5+plan.tier()));
                        if(++steps==3+plan.tier()/2)next();
                    } else return false;
                }
                case 3 -> {
                    if(k==0&&angle<4)angle++;
                    else if(k==1&&angle>1)angle--;
                    else if(k==2){
                        lose(Math.abs(angle-edgeTarget())*(8+plan.tier()));
                        if(++steps==4)next();
                    } else return false;
                }
            }
            if(heat>100&&stage<2)lose(10);
            heat=Math.clamp(heat,0,100);
            log+=(char)('a'+k);
            // No paid workpiece can get stuck, even if the smith exhausts the input budget.
            if(log.length()==MAX&&stage<4){Arrays.fill(scores,stage,4,0);stage=4;}
            return true;
        }
        static Work replay(Plan p,int seed,int level,String history){
            if(history.length()>MAX)return null;
            Work w=new Work(p,seed,level);
            for(int i=0;i<history.length();i++)if(!w.act(history.charAt(i)-'a'))return null;
            return w;
        }
    }
}
