package eternia.artisans;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

public final class Ambient {
    static final int CAP=160, TICKS=200;
    static String key(ServerPlayer p){
        var pos=p.chunkPosition();
        return key(p.level(),pos.x(),pos.z());
    }
    static String key(net.minecraft.world.level.Level level,int chunkX,int chunkZ){
        return level.dimension().identifier()+"/"+Math.floorDiv(chunkX,4)+"/"+Math.floorDiv(chunkZ,4);
    }
    /** Between the worlds, and on the Xenari's, there is no Mana at all. */
    private static boolean empty(net.minecraft.world.level.Level l){return l.dimension().equals(eternia.science.Stars.XENAR);}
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
        var db=Meditation.get(p);return db.systemus&&!empty(p.level())?density(db.regions.getCompoundOrEmpty("magika/"+key(p)),Meditation.clock(p)):0;
    }
    static int takeMagika(ServerPlayer p,int requested){
        var db=Meditation.get(p);if(!db.systemus||empty(p.level()))return 0;
        String k="magika/"+key(p);var region=db.regions.getCompoundOrEmpty(k);
        int taken=draw(region,Meditation.clock(p),requested);
        if(taken>0){db.regions.put(k,region);db.setDirty();}
        return taken;
    }
    static int local(ServerPlayer p){return empty(p.level())?0:density(Meditation.get(p).regions.getCompoundOrEmpty(key(p)),Meditation.clock(p));}
    static int take(ServerPlayer p,int n){
        if(empty(p.level()))return 0;
        var db=Meditation.get(p);String key=key(p);var region=db.regions.getCompoundOrEmpty(key);
        int amount=draw(region,Meditation.clock(p),n);
        if(amount>0){db.regions.put(key,region);db.setDirty();}
        return amount;
    }
    /** The land's own Mana, for machines and metal: how much there is, taking some, and giving some back (never past the cap). */
    public static int land(net.minecraft.server.level.ServerLevel l,net.minecraft.core.BlockPos at){
        return empty(l)?0:density(Meditation.get(l.getServer()).regions.getCompoundOrEmpty(place(l,at)),l.getServer().overworld().getGameTime());
    }
    public static int takeLand(net.minecraft.server.level.ServerLevel l,net.minecraft.core.BlockPos at,int requested){
        if(empty(l))return 0;
        var db=Meditation.get(l.getServer());String k=place(l,at);var region=db.regions.getCompoundOrEmpty(k);
        int taken=draw(region,l.getServer().overworld().getGameTime(),requested);
        if(taken>0){db.regions.put(k,region);db.setDirty();}
        return taken;
    }
    public static void giveLand(net.minecraft.server.level.ServerLevel l,net.minecraft.core.BlockPos at,int amount){
        if(empty(l))return;
        var db=Meditation.get(l.getServer());String k=place(l,at);var region=db.regions.getCompoundOrEmpty(k);
        long now=l.getServer().overworld().getGameTime();int before=density(region,now);
        if(amount<=0||before>=CAP)return;
        long part=Math.floorMod(now-region.getLongOr("time",0L),TICKS);
        region.putInt("left",Math.min(CAP,before+amount));region.putLong("time",now-part);
        db.regions.put(k,region);db.setDirty();
    }
    public static String place(net.minecraft.world.level.Level l,net.minecraft.core.BlockPos at){return "magika/"+key(l,at.getX()>>4,at.getZ()>>4);}
    public static int landCap(){return CAP;}
}
