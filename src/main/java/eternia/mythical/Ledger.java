package eternia.mythical;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Remembers, for the whole save, which mythical beast is awake and where, and until when a defeated one rests. */
final class Ledger extends SavedData {
    private static final SavedDataType<Ledger> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "mythical_beasts"),
        Ledger::new, CompoundTag.CODEC.xmap(Ledger::new, l -> l.data), null);
    private final CompoundTag data;
    private Ledger() { this(new CompoundTag()); }
    private Ledger(CompoundTag data) { this.data = data.copy(); }

    /** Kept with the overworld, so every dimension shares it. */
    static Ledger of(ServerLevel any) { return any.getServer().overworld().getDataStorage().computeIfAbsent(TYPE); }

    private CompoundTag page(String beast) {
        if (!data.contains(beast)) data.put(beast, new CompoundTag());
        return data.getCompoundOrEmpty(beast);
    }
    void awake(String beast, UUID who, BlockPos at, long now) {
        var p = page(beast); p.putString("who", who.toString()); p.putLong("at", at.asLong()); p.putLong("seen", now); setDirty();
    }
    boolean holds(String beast, UUID who) { return data.getCompoundOrEmpty(beast).getStringOr("who", "").equals(who.toString()); }
    /** When the living one last ticked. A page from an older version starts counting now. */
    long seen(String beast, long now) {
        var p = page(beast);
        if (!p.contains("seen")) { p.putLong("seen", now); setDirty(); }
        return p.getLongOr("seen", now);
    }
    /** A second one that a command made must not write off the first, so only the beast on the page can close it. */
    void asleep(String beast, UUID who, long until) {
        var p = page(beast);
        if (!p.getStringOr("who", "").equals(who.toString())) return;
        p.remove("who"); p.putLong("rest", until); setDirty();
    }
    void wake(String beast) { data.remove(beast); setDirty(); }
    /** Where the living one was last written down, or null. */
    BlockPos where(String beast) { var p = data.getCompoundOrEmpty(beast); return p.contains("who") ? BlockPos.of(p.getLongOr("at", 0L)) : null; }
    /** Ticks until a defeated one can be called again; 0 when it can. */
    long rest(String beast, long now) { return Math.max(0, data.getCompoundOrEmpty(beast).getLongOr("rest", 0L) - now); }
}
