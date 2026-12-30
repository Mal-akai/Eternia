package eternia.artisans;

import net.minecraft.nbt.CompoundTag;

final class Circuits {
    static final String[] NAMES={"Cerebrum","Stomachus","Dextera","Sinistra","Pedes Dextera","Pedes Sinistra"};
    static final String[] PARTS={"Head","Torso","Right arm","Left arm","Right leg","Left leg"};
    // General buffs that work for any character, any affinity, any ability (Noxys, 21 Dec 2026): no element bonuses.
    // Circuits are Systemus and never touch Tao; Tao buffs live in the Soul Tree only.
    static final String[] DOMAIN={"Focus","Reservoir","Power","Support","Flow","Ward"};
    static final String[] EFFECT={"+8% duration of magical effects","+8 max Mana","+8% Mana skill damage","+10% magical healing and shields","-5% Mana skill cooldowns","-6% magical damage taken"};
    /** Multipliers from the circuits for anything magical the player does (see Progress / SpecPowers / Power). */
    /** The ranks built, or what a free soul gives by itself if that is more. They don't add up. */
    static double reach(CompoundTag d,int i){return Math.max(rank(d,i),6*Tao.share(d));}
    static double duration(CompoundTag d){return 1+0.08*reach(d,0);}
    static double power(CompoundTag d){return 1+eternia.power.Scaling.MAGIKA*reach(d,2);}
    static double support(CompoundTag d){return 1+0.10*reach(d,3);}
    static double cooldown(CompoundTag d){return Math.max(0.5,1-0.05*reach(d,4));}
    static double ward(CompoundTag d){return Math.max(0.4,1-0.06*reach(d,5));}
    static int mana(CompoundTag d){return 8*rank(d,1);}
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
