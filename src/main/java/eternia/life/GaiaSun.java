package eternia.life;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * World ledger for energy that leaves with souls at death. Canon: dead souls travel to Gaia's artificial sun to
 * recover until reincarnation; what happens to unclaimed Tao, and how the sun replenishes, are still open.
 * So unclaimed Tao is neither destroyed nor put back into the world: it is recorded here, keeping every
 * transfer accountable until the reincarnation rules are authored. Nothing reads from it yet.
 */
public final class GaiaSun extends SavedData {
    private long received, souls;

    private static final SavedDataType<GaiaSun> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath("eternia", "gaia_sun"), GaiaSun::new,
        CompoundTag.CODEC.xmap(GaiaSun::load, GaiaSun::save), null);

    private GaiaSun() {}

    private static GaiaSun load(CompoundTag t) { var g = new GaiaSun(); g.received = t.getLongOr("tao", 0L); g.souls = t.getLongOr("souls", 0L); return g; }
    private CompoundTag save() { var t = new CompoundTag(); t.putLong("tao", received); t.putLong("souls", souls); return t; }

    public static GaiaSun get(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(TYPE); }

    /** A soul arrives carrying {@code tao} unclaimed energy. */
    public void receive(long tao) { received += Math.max(0, tao); souls++; setDirty(); }
    /** Tao that reached a creature already too full to hold it: energy only, no soul arrives. */
    public void overflow(long tao) { if (tao > 0) { received += tao; setDirty(); } }
    public long tao() { return received; }
    public long souls() { return souls; }
}
