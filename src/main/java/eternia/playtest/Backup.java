package eternia.playtest;

import eternia.admin.Snapshot;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Whether the playtest menu is on in this world, and each tester's character from before the tests. Saved with the world. */
final class Backup extends SavedData {
    private static final SavedDataType<Backup> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "playtest"),
        Backup::new, CompoundTag.CODEC.xmap(Backup::new, b -> b.data), null);
    private final CompoundTag data;
    private Backup() { this(new CompoundTag()); }
    private Backup(CompoundTag data) { this.data = data.copy(); }
    static Backup of(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(TYPE); }

    private CompoundTag part(String name) { if (!data.contains(name)) data.put(name, new CompoundTag()); return data.getCompoundOrEmpty(name); }

    boolean on() { return data.getBooleanOr("on", false); }
    void on(boolean on) { data.putBoolean("on", on); setDirty(); }

    boolean has(ServerPlayer p) { return part("saved").contains(p.getStringUUID()); }

    void save(ServerPlayer p) { part("saved").put(p.getStringUUID(), Snapshot.take(p)); setDirty(); }

    /** Puts the saved character back and forgets the save, so the next test saves again. False if there is none. */
    boolean restore(ServerPlayer p) {
        if (!has(p)) return false;
        Snapshot.put(p, part("saved").getCompoundOrEmpty(p.getStringUUID()).copy(), true);
        part("saved").remove(p.getStringUUID());
        setDirty();
        return true;
    }
}
