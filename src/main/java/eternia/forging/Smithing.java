package eternia.forging;

import java.util.Arrays;
import java.util.Random;

/** Shared deterministic rules. One character per physical operation, never a client-supplied score. */
public final class Smithing {
    private Smithing() {}
    enum Metal {
        // hard, tough, weight, rank, edge (damage of a solid sword at Standard quality), colour
        IRON("Iron",5,6,6,0,7,0xd2c9c0), COPPER("Copper",3,4,5,0,6,0xec8e60),
        GOLD("Gold",2,3,9,1,5,0xffcf54), MYTHRIL("Mythril",7,8,3,2,13,0x95cffe),
        PURE("Pure Mythril",5,5,2,3,11,0xd8c9ff), STAR("Star Metal",8,7,5,4,18,0x50edec),
        ADAMANT("Adamantite",10,10,9,4,24,0x7b8297),
        // Added 29 Dec 2026 from GOD/Noxys's metal notes. Only ever append: saved designs store the position.
        AETHER("Aetherium",10,9,4,5,28,0xdfe9ff), NTH("Nth Metal",14,16,8,6,36,0xffd76a);
        /** Ferromagnetic metals hold mana and let it seep out. The rest conduct it, except Nth Metal, which turns what it takes in into Tao. */
        boolean storesMana(){return this==IRON||this==ADAMANT||this==STAR||this==NTH;}
        final String label;
        final int hard,tough,weight,rank,edge,color;
        Metal(String label,int hard,int tough,int weight,int rank,int edge,int color){
            this.label=label;this.hard=hard;this.tough=tough;this.weight=weight;this.rank=rank;this.edge=edge;this.color=color;
        }
    }
    static final Metal[] METALS=Metal.values();
    static final String[] TOOLS={"Sword","Pickaxe","Axe","Helmet","Chestplate","Leggings","Boots","Dagger","Warhammer"};
    static final String[] GRIPS={"Oak","Leather","Heartwood"};
    static final String[] RARITY={"Common","Uncommon","Rare","Epic","Legendary","Mythic","Transcendent"};
    static final String[] STAGES={"Crucible","Anvil","Quench","Grindstone","Finished"};
    static final int MAX=192;
    /** Forging time is counted in steps of this many milliseconds, and one press can wait at most this many steps (20 minutes). */
    static final int UNIT=25,LONGEST=48000;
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
        boolean armour(){return tool>=3&&tool<=6;}
        boolean sword(){return tool==0||tool==7;}
        String supportName(){return armour()?"Reinforcement":sword()?"Guard":"Binding";}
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
            return (int)Math.round((body*13+support.tough*(sword()?9:5)+grip*22)*(1+ranks*(armour()?.04:.2))*factor(quality));
        }
        boolean high(){return hardness()>=28;}
        double swing(){return (tool==0?1.6:tool==1?1.2:tool==7?2.4:tool==8?.7:high()?1.0:.9)+speed();}
        /** Full attack damage, as the tooltip shows it. The metal decides most of it and craftsmanship the rest. */
        double hit(int quality){return hit(quality,0);}
        double hit(int quality,int growth){
            double edge=Arrays.stream(mix()).mapToInt(m->m.edge).average().orElseThrow()*
                (tool==0?1:tool==1?.6:tool==7?.60:tool==8?1.55:1.35);
            // Quality and evolution are percentages of the same written edge, never multiplied together.
            return Math.round((edge+support.hard*.1)*(factor(quality)+.1*growth)*10)/10.0;
        }
        double speed(){return (24-weight())*.012+grip*.055-(support.weight-5)*.012;}
        /** Nth Metal is a fragment of the Garden: nothing solid made of it wears out, and it only yields to an enchanted forge. */
        boolean eternal(){return count(Metal.NTH)==4;}
        boolean needsEnchantedForge(){return tier()>=5||support.rank>=5;}
        String composition(){
            var parts=new java.util.ArrayList<String>();
            for(Metal m:METALS)if(count(m)>0)parts.add(count(m)*25+"% "+m.label);
            return String.join(" / ",parts);
        }
        String alloy(){
            for(Metal m:METALS)if(count(m)==4)return m.label;
            if(count(Metal.STAR)==2&&count(Metal.MYTHRIL)==2)return "Starsilver";
            if(count(Metal.NTH)==2&&count(Metal.STAR)==2)return "Aetherium";
            if(count(Metal.STAR)==2&&count(Metal.PURE)==2)return "Celestium";
            if(count(Metal.ADAMANT)==2&&count(Metal.MYTHRIL)==2)return "Adamythril";
            return "Alloy";
        }
        String code(){return ""+tool+a.ordinal()+b.ordinal()+c.ordinal()+d.ordinal()+support.ordinal()+grip;}
        static Plan parse(String s){
            if(!s.matches("[0-8][0-8]{5}[0-2]"))return null;
            var p=new Plan(s.charAt(0)-48,METALS[s.charAt(1)-48],METALS[s.charAt(2)-48],
                METALS[s.charAt(3)-48],METALS[s.charAt(4)-48],METALS[s.charAt(5)-48],s.charAt(6)-48);
            return Arrays.stream(p.mix()).distinct().count()<=3?p:null;
        }
    }
    /**
     * One paid piece on its way through the four stages. The metal loses heat and the hammer, bath and wheel keep moving in
     * real time, so every press carries how long the smith waited (in {@link #UNIT} ms). Server and client replay the same
     * presses to the same result; {@link Smithy} checks the claimed waiting against its own clock.
     */
    static final class Work {
        final Plan plan;
        final int seed,level,hard,band,ideal;
        final int[] scores={100,100,100,100}, shape=new int[7], target=new int[7], dips=new int[8], seams=new int[4];
        int stage,milli=25000,slag,steps,actions;
        long time;
        /** What the last timed press cost: 0 is a clean one, -1 means it was not a timed press. */
        int lost=-1;
        final StringBuilder log=new StringBuilder();
        Work(Plan p,int seed,int level){
            this.plan=p;this.seed=seed;this.level=level;
            hard=p.tier();
            ideal=55+hard*5;
            band=14-hard+level;
            Random random=new Random(seed);
            slag=2+hard/2+random.nextInt(2);
            int[][] designs={{6,6,5,5,4,3,1},{1,3,5,7,5,3,1},{3,4,5,6,6,6,5},
                {3,5,6,7,6,5,3},{6,7,5,4,5,7,6},{7,6,5,2,5,6,7},{5,5,2,1,2,5,5},{4,4,3,3,2,2,1},{7,7,4,3,4,7,7}};
            for(int i=0;i<7;i++){
                target[i]=designs[p.tool][i];
                shape[i]=Math.min(9,target[i]+1+random.nextInt(2+hard/2));
            }
            for(int i=0;i<dips.length;i++)dips[i]=35+random.nextInt(46);
            for(int i=0;i<4;i++)seams[i]=32+random.nextInt(37);
        }
        /** Heat after waiting a little longer, without changing anything. Harder metal cools faster. */
        int heat(long wait){return (int)(Math.max(0,milli-(stage<2?wait*(31+6*hard):0))/1000);}
        int heat(){return heat(0);}
        boolean hot(long wait){return Math.abs(heat(wait)-ideal)<=band;}
        boolean shaped(){return Arrays.equals(shape,target);}
        int quality(){return (20*scores[0]+40*scores[1]+20*scores[2]+20*scores[3])/100;}
        int dipCount(){return 3+hard/3;}
        private static double wave(long t,double period){
            double phase=t%period/period;
            return 100*(1-Math.abs(2*phase-1));
        }
        /** Where the moving mark is, 0 to 100: the swinging hammer, the cooling colour or the shaking edge. */
        double mark(long wait){
            long t=time+wait;
            return switch(stage){
                case 1->wave(t,56-4*hard);
                case 2->100*(t%(80.0-5*hard)/(80-5*hard));
                case 3->{double p=100-6*hard;yield wave(t,p)*.6+wave(t,p*.618)*.4;}
                default->50;
            };
        }
        int goal(){return stage==2?dips[Math.min(steps,7)]:stage==3?seams[Math.min(steps,3)]:50;}
        /** Half the width of the good zone. A heavy blow asks for better timing. */
        double zone(boolean heavy){
            return switch(stage){
                case 1->(12-hard+.8*level)*(heavy?.6:1);
                case 2->6-.35*hard+.4*level;
                default->7-.45*hard+.5*level;
            };
        }
        boolean clean(long wait,boolean heavy){return Math.abs(mark(wait)-goal())<=zone(heavy);}
        private void lose(int n){scores[stage]=Math.max(0,scores[stage]-n);}
        private void next(){stage++;steps=0;}
        private void timed(long wait,boolean heavy,int base,double each){
            double miss=Math.abs(mark(wait)-goal())-zone(heavy);
            lost=miss<=0?0:base+(int)(miss*each);
            lose(lost);
        }
        private void warm(int n){milli+=n*1000;}
        boolean act(int wait,int k){
            if(wait<0||wait>LONGEST||k<0||k>15||stage==4||actions>=MAX)return false;
            boolean hot=hot(wait);
            switch(stage){
                case 0 -> {if(k>3||k==2&&slag==0||k==3&&slag>0)return false;}
                case 1 -> {if(k<14&&shape[k%7]<=target[k%7])return false;}
                default -> {if(k!=2)return false;}
            }
            lost=-1;
            int at=stage;
            if(stage==1&&k<14)timed(wait,k>=7,5,1/4.0);
            else if(stage>=2)timed(wait,false,12,1.2);
            if(stage<2)milli=Math.max(0,milli-wait*(31+6*hard));
            time+=wait;
            switch(at){
                case 0 -> {
                    if(k==0)warm(10);
                    else if(k==1)warm(-5);
                    else if(k==2){if(!hot)lose(18);slag--;warm(-5);}
                    else{if(!hot)lose(30);next();}
                }
                case 1 -> {
                    if(k==14)warm(10);
                    else if(k==15){
                        int miss=0;
                        for(int i=0;i<7;i++)miss+=Math.abs(shape[i]-target[i]);
                        lose(miss*8);next();
                    }else{
                        int i=k%7;
                        if(!hot)lose(8);
                        shape[i]-=k<7?1:2;
                        if(shape[i]<target[i])lose(8);
                        warm(k<7?-2:-4);
                    }
                }
                case 2 -> {if(++steps==dipCount())next();}
                case 3 -> {if(++steps==4)next();}
            }
            if(milli>100000&&at<2)lose(10);
            milli=Math.clamp(milli,0,100000);
            log.append((char)(wait+32)).append((char)('a'+k));
            // No paid workpiece can get stuck, even if the smith exhausts the input budget.
            if(++actions==MAX&&stage<4){Arrays.fill(scores,stage,4,0);stage=4;}
            return true;
        }
        static Work replay(Plan p,int seed,int level,String history){
            if(p==null||history.length()>MAX*2||history.length()%2!=0)return null;
            Work w=new Work(p,seed,level);
            for(int i=0;i<history.length();i+=2)if(!w.act(history.charAt(i)-32,history.charAt(i+1)-'a'))return null;
            return w;
        }
    }
}
