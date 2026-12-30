package eternia.artisans;
import net.minecraft.nbt.CompoundTag;

final class Tao {
    static final int CAP=10000, START=200, STORE=100000;
    /** Systemus seal (Noxys, 20 Dec 2026): while bound, a soul holds at most SEAL Tao and its maximum does not grow. */
    static final int SEAL=10;
    static int capacity(int saved){return Math.clamp(saved,1,CAP);}
    static boolean sealed(CompoundTag d){return d.getBooleanOr("sealed",false);}
    /** The maximum the soul can actually hold now (the seal included). Use this for players. */
    static int max(CompoundTag d){int m=capacity(d.getIntOr("tao",0));return sealed(d)?Math.min(m,SEAL):Math.min(CAP,m+Math.max(0,d.getIntOr("taoBonus",0)));}
    /** The maximum that feeds the body and its skills: none while Systemus seals the soul. */
    static int free(CompoundTag d){return sealed(d)?0:max(d);}
    /** How much of every rank a free soul gives without any points, 0 to 1. */
    static double share(CompoundTag d){return eternia.power.Scaling.share(free(d));}
    /** Seals a soul under Systemus once. Non-destructive: the old maximum is kept in preSealTao. */
    static boolean seal(CompoundTag d){
        if(d.getIntOr("sealVersion",0)>=1)return false;
        d.putInt("preSealTao",capacity(d.getIntOr("tao",START)));
        d.putBoolean("sealed",true);d.putInt("tao",SEAL);d.putInt("taoLeft",Math.min(current(d),SEAL));
        d.remove("assimilation");d.remove("overAge");d.putInt("sealVersion",1);
        return true;
    }
    /** Lifts the seal (stand-in for ascension until it is designed). The soul grows from its sealed maximum. */
    static boolean unseal(CompoundTag d){if(!sealed(d))return false;d.putBoolean("sealed",false);return true;}
    /** Whether this soul gave its points to Systemus for good (see {@link PlayerPoints#ascend}). */
    static boolean ascended(CompoundTag d){return d.getBooleanOr("ascended",false);}
    /** Something done instead of absorbed that makes the soul grow, in the same measure as absorbed Tao. */
    static void exercise(CompoundTag d,int energy){d.putInt("assimilation",Math.min(CAP*20,d.getIntOr("assimilation",0)+Math.max(0,energy)));}
    // Stored balance deliberately may exceed capacity. Recovery is credited by explicit sources.
    static int current(CompoundTag d){return Math.clamp(d.getIntOr("taoLeft",0),0,STORE);}
    static int restore(CompoundTag d,int amount,boolean overflow){
        int before=current(d);
        if(sealed(d))overflow=false;
        int added=Math.min(Math.max(0,amount),Math.max(0,(overflow?STORE:max(d))-before));
        if(added>0)d.putInt("taoLeft",before+added);
        return added;
    }
    static int kill(CompoundTag d,int energy){return absorb(d,energy,true);}
    static int absorb(CompoundTag d,int energy,boolean overflow){
        int before=current(d),max=max(d);
        int added=restore(d,energy,overflow);
        if(sealed(d))return added; // no growth while sealed
        // Only the safely contained part contributes to ordinary cultivation.
        int safe=Math.min(added,Math.max(0,max-before));
        d.putInt("assimilation",Math.min(CAP*20,d.getIntOr("assimilation",0)+safe));
        return added;
    }
    static boolean settle(CompoundTag d){
        if(sealed(d)){
            boolean changed=current(d)>SEAL||d.contains("assimilation");
            if(current(d)>SEAL)d.putInt("taoLeft",SEAL);
            d.remove("assimilation");d.remove("overAge");d.remove("assimilateAge");
            return changed;
        }
        int saved=capacity(d.getIntOr("tao",0)),max=max(d),left=current(d);
        if(left>max){
            int excess=left-max;
            int age=d.getIntOr("overAge",0)+1;
            if(age%5==0&&saved<CAP){saved++;max++;d.putInt("tao",saved);}
            int leak=Math.min(Math.max(0,left-max),2+excess/50);
            d.putInt("taoLeft",left-leak);
            d.putInt("overAge",left-leak>max?age:0);
            return true;
        }
        d.remove("overAge");
        int ready=d.getIntOr("assimilation",0),step=d.getIntOr("assimilateAge",0)+1;
        if(ready>=20&&saved<CAP){
            if(step>=5){
                d.putInt("tao",saved+1);d.putInt("assimilation",ready-20);step=0;
            }
            d.putInt("assimilateAge",step);return true;
        }
        d.remove("assimilateAge");
        return false;
    }
    // Migration from older versions only. Old delayed regeneration settles once.
    static int available(int max,int saved,long tick,long now){
        long seconds=Math.clamp(now-tick,0L,(long)CAP*20)/20;
        return Math.clamp(Math.max(0,saved)+seconds,0,max);
    }
    static int duration(int max,boolean sight){
        return (sight?40+Math.min(80,(max-START)/5):8+Math.min(12,(max-START)/20))*20;
    }
    static boolean migrate(CompoundTag d,long now){
        if(d.getIntOr("ledgerVersion",0)==5)return false;
        int max=0,left=0;
        if(d.contains("tao")){
            max=capacity(d.getIntOr("tao",0));
            left=d.contains("taoLeft")?available(max,d.getIntOr("taoLeft",0),d.getLongOr("taoTime",0L),now):max;
        }else{
            for(String key:new String[]{"mana","aura"}){
                int limit=Math.clamp(d.getIntOr(key,0),100,5000);max+=limit;
                left+=d.contains(key+"Left")?available(limit,d.getIntOr(key+"Left",0),d.getLongOr(key+"Time",0L),now):limit;
                d.remove(key);d.remove(key+"Time");d.remove(key+"Left");
            }
        }
        d.putInt("tao",max);d.putInt("taoLeft",left);d.remove("taoTime");d.putInt("ledgerVersion",5);
        return true;
    }
}
