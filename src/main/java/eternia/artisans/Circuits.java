package eternia.artisans;

import net.minecraft.nbt.CompoundTag;

final class Circuits {
    static final String[] NAMES={"Cerebrum","Stomachus","Dextera","Sinistra","Pedes Dextera","Pedes Sinistra"};
    static final String[] PARTS={"Head","Torso","Right arm","Left arm","Right leg","Left leg"};
    static final String[] DOMAIN={"Mental","Aura","Offensive","Support","Mobility","Defensive"};
    static final String[] EFFECT={"+10% light spell duration","+1 intake/s per 10 circuits","+1 block emission range","+10% water spell duration","+10% air spell duration","+10% earth spell duration"};
    static final String[] MASTERY={"Ethereal Mind","Overaura Resonance","Mindfield Overflow","Spellblade Surge","Kinetic Casting","Aegis Core"};
    // Head, torso, right arm, left arm, right leg, left leg: no two limbs share a stat (Noxys, 20 Dec 2026; #45).
    static final int[][] PHYSICAL={{6},{4,5},{2,7},{3},{0},{1}};
    static int cap(int i){return i==0?10:6;}
    static int rank(int mask,int i){return (mask>>>(4*i))&15;}
    static int used(int mask){int n=0;for(int i=0;i<6;i++)n+=rank(mask,i);return n;}
    static boolean valid(int mask){if(mask>>>24!=0)return false;for(int i=0;i<6;i++)if(rank(mask,i)>cap(i))return false;return true;}
    static int rank(CompoundTag d,int i){return rank(d.getIntOr("circuits",0),i);}
    static boolean allocation(int body,int skills,int circuits,int max){
        return Body.valid(body,skills,max)&&Soul.valid(skills,max)&&valid(circuits)
            &&Body.used(body)+Soul.used(skills)+used(circuits)<=Soul.budget(max);
    }
    static int replace(int mask,int i,int value){return (mask&~(15<<(4*i)))|(value<<(4*i));}
}
