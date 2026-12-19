package eternia.artisans;
import net.minecraft.nbt.CompoundTag;

final class Tao {
    static final int GROWTH=900, CAP=10000, START=200, STORE=100000;
    static int capacity(int saved){return Math.clamp(saved,1,CAP);}
    // Stored balance deliberately may exceed capacity. Recovery is credited by explicit sources.
    static int current(CompoundTag d){return Math.clamp(d.getIntOr("taoLeft",0),0,STORE);}
    static int restore(CompoundTag d,int amount,boolean overflow){
        int before=current(d);
        int added=Math.min(Math.max(0,amount),Math.max(0,(overflow?STORE:capacity(d.getIntOr("tao",0)))-before));
        if(added>0)d.putInt("taoLeft",before+added);
        return added;
    }
    static int kill(CompoundTag d,int energy){return absorb(d,energy,true);}
    static int absorb(CompoundTag d,int energy,boolean overflow){
        int before=current(d),max=capacity(d.getIntOr("tao",0));
        int added=restore(d,energy,overflow);
        // Only the safely contained part contributes to ordinary cultivation.
        int safe=Math.min(added,Math.max(0,max-before));
        d.putInt("assimilation",Math.min(CAP*20,d.getIntOr("assimilation",0)+safe));
        return added;
    }
    static boolean settle(CompoundTag d){
        int max=capacity(d.getIntOr("tao",0)),left=current(d);
        if(left>max){
            int excess=left-max;
            int age=d.getIntOr("overAge",0)+1;
            if(age%5==0&&max<CAP){max++;d.putInt("tao",max);}
            int leak=Math.min(Math.max(0,left-max),2+excess/50);
            d.putInt("taoLeft",left-leak);
            d.putInt("overAge",left-leak>max?age:0);
            return true;
        }
        d.remove("overAge");
        int ready=d.getIntOr("assimilation",0),step=d.getIntOr("assimilateAge",0)+1;
        if(ready>=20&&max<CAP){
            if(step>=5){
                d.putInt("tao",max+1);d.putInt("assimilation",ready-20);step=0;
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
