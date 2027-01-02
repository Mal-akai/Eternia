package eternia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import java.util.LinkedHashMap;
import java.util.Map;

/** Coarse persistent soil moisture, updated only for sampled loaded regions. */
final class SoilMoisture {
    private SoilMoisture(){}
    static final int CELL=32, MAX=8192;
    static final long INTERVAL=200;
    record Cell(float moisture,long tick){}
    static long key(BlockPos p){return ((long)Math.floorDiv(p.getX(),CELL)<<32)|(Math.floorDiv(p.getZ(),CELL)&0xffffffffL);}
    static float baseline(ServerLevel l,BlockPos p){return Loaded.biome(l,p).value().getBaseTemperature()>1.2f?.28f:.48f;}
    static float target(ServerLevel l,BlockPos p){
        var c=Disasters.climate(l);
        float base=c==Disasters.Climate.DROUGHT||c==Disasters.Climate.HEATWAVE?.08f:
            c==Disasters.Climate.DELUGE||l.isRaining()?.85f:baseline(l,p);
        return Math.clamp(base+Influences.wet(l,p)*.65f+eternia.city.Capital.warmth(l,p)*.35f,0f,1f);
    }
    static float approach(float from,float target,long steps){
        // At most one minute of catch-up on a visit. No offscreen simulation or instant transformation.
        return (float)(target+(from-target)*Math.pow(.84,Math.clamp(steps,0L,6L)));
    }
    static float sample(ServerLevel l,BlockPos p){
        var st=Seasons.state(l);var cells=st.soil;long key=key(p),now=l.getGameTime();
        Cell old=cells.get(key);
        if(old!=null&&now>=old.tick&&now-old.tick<INTERVAL)return old.moisture;
        float value=approach(old==null?baseline(l,p):old.moisture,target(l,p),old==null?1:Math.max(1,(now-old.tick)/INTERVAL));
        if(old==null&&cells.size()>=MAX)cells.remove(cells.keySet().iterator().next());
        cells.remove(key);cells.put(key,new Cell(value,now));st.setDirty();return value;
    }
    static float read(ServerLevel l,BlockPos p){Cell c=Seasons.state(l).soil.get(key(p));return c==null?baseline(l,p):c.moisture;}
    static ListTag save(Map<Long,Cell> cells){
        var list=new ListTag();
        for(var entry:cells.entrySet()){var t=new CompoundTag();t.putLong("key",entry.getKey());t.putFloat("wet",entry.getValue().moisture);t.putLong("tick",entry.getValue().tick);list.add(t);}
        return list;
    }
    static void load(ListTag list,LinkedHashMap<Long,Cell> cells){
        for(int i=0;i<Math.min(MAX,list.size());i++){var t=list.getCompoundOrEmpty(i);cells.put(t.getLongOr("key",0),new Cell(Math.clamp(t.getFloatOr("wet",.48f),0f,1f),t.getLongOr("tick",0L)));}
    }
}
