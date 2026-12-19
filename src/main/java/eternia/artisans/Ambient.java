package eternia.artisans;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

final class Ambient {
    static final int CAP=160, TICKS=200;
    static String key(ServerPlayer p){
        var pos=p.chunkPosition();
        return key(p.level(),pos.x(),pos.z());
    }
    static String key(net.minecraft.world.level.Level level,int chunkX,int chunkZ){
        return level.dimension().identifier()+"/"+Math.floorDiv(chunkX,4)+"/"+Math.floorDiv(chunkZ,4);
    }
    static int density(CompoundTag r,long now){
        if(!r.contains("left"))return CAP;
        return (int)Math.min(CAP,Math.max(0,r.getIntOr("left",0))+Math.max(0,now-r.getLongOr("time",0L))/TICKS);
    }
    static int draw(CompoundTag r,long now,int requested){
        int before=density(r,now),amount=Math.clamp(requested,0,before);
        if(amount>0){
            long remainder=before==CAP?0:Math.floorMod(now-r.getLongOr("time",0L),TICKS);
            r.putInt("left",before-amount);r.putLong("time",now-remainder);
        }
        return amount;
    }
    static int magika(ServerPlayer p){
        var db=Meditation.get(p);return db.systemus?density(db.regions.getCompoundOrEmpty("magika/"+key(p)),Meditation.clock(p)):0;
    }
    static int takeMagika(ServerPlayer p,int requested){
        var db=Meditation.get(p);if(!db.systemus)return 0;
        String k="magika/"+key(p);var region=db.regions.getCompoundOrEmpty(k);
        int taken=draw(region,Meditation.clock(p),requested);
        if(taken>0){db.regions.put(k,region);db.setDirty();}
        return taken;
    }
    static int local(ServerPlayer p){return density(Meditation.get(p).regions.getCompoundOrEmpty(key(p)),Meditation.clock(p));}
    static int take(ServerPlayer p,int n){
        var db=Meditation.get(p);String key=key(p);var region=db.regions.getCompoundOrEmpty(key);
        int amount=draw(region,Meditation.clock(p),n);
        if(amount>0){db.regions.put(key,region);db.setDirty();}
        return amount;
    }
}
