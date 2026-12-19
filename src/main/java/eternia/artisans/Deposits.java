package eternia.artisans;

import net.minecraft.nbt.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;

final class Deposits extends SavedData {
    private static final net.minecraft.world.level.saveddata.SavedDataType<Deposits> TYPE = new net.minecraft.world.level.saveddata.SavedDataType<>(
        net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia","artisans"), Deposits::new,
        net.minecraft.nbt.CompoundTag.CODEC.xmap(tag -> Deposits.load(tag,null), v -> v.save(new net.minecraft.nbt.CompoundTag(),null)),null);

    final Map<Long,CompoundTag> entries=new HashMap<>();
    static Deposits get(ServerLevel level){
        return level.getDataStorage().computeIfAbsent(TYPE);
    }
    static Deposits load(CompoundTag root,HolderLookup.Provider provider){
        Deposits data=new Deposits();
        for(String key:root.keySet())data.entries.put(Long.parseLong(key),root.getCompoundOrEmpty(key));
        return data;
    }
    public CompoundTag save(CompoundTag root,HolderLookup.Provider provider){
        entries.forEach((key,value)->root.put(key.toString(),value));
        return root;
    }
}
