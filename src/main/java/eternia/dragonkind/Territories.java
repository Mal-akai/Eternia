package eternia.dragonkind;
import java.util.*;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

/** Dimension-local. A sleeping family retains its claim even across restarts. */
final class Territories extends SavedData {
    final Map<UUID,BlockPos> claims=new HashMap<>();
    final Map<BlockPos,CompoundTag> eggs=new HashMap<>();
    static Territories of(ServerLevel world){
        return world.getDataStorage().computeIfAbsent(TYPE);
    }
    private static final net.minecraft.world.level.saveddata.SavedDataType<Territories> TYPE=new net.minecraft.world.level.saveddata.SavedDataType<>(
        net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia","dragonkind_homes"),Territories::new,
        CompoundTag.CODEC.xmap(Territories::new,t->t.save(new CompoundTag())),null);
    Territories(){}
    Territories(CompoundTag tag){
        var homes=tag.getCompoundOrEmpty("homes");
        for(String key:homes.keySet())claims.put(UUID.fromString(key),BlockPos.of(homes.getLongOr(key,0L)));
        var nests=tag.getCompoundOrEmpty("eggs");
        for(String key:nests.keySet())eggs.put(BlockPos.of(Long.parseLong(key)),nests.getCompoundOrEmpty(key));
    }
    CompoundTag save(CompoundTag t){
        var homes=new CompoundTag();var nests=new CompoundTag();
        claims.forEach((id,p)->homes.putLong(id.toString(),p.asLong()));
        eggs.forEach((p,egg)->nests.put(Long.toString(p.asLong()),egg));
        t.put("homes",homes);t.put("eggs",nests);return t;
    }
    boolean near(BlockPos pos,int distance){
        return claims.values().stream().anyMatch(at->Life.overlap(at.getX(),at.getZ(),pos.getX(),pos.getZ(),distance));
    }
    void forget(BlockPos pos){if(eggs.remove(pos)!=null)setDirty();}
}
