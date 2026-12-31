package eternia.folk;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The public register of every city: which players are its citizens, and what they are there. It is a copy of what each
 * player keeps themselves ({@link Civic}), so that people who are offline can still be listed, and later vote and stand
 * for office. One part per city, by its id, so that another city can keep a register with ranks of its own.
 */
public final class Register extends SavedData {
    private static final SavedDataType<Register> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "civic_register"),
        Register::new, CompoundTag.CODEC.xmap(Register::new, r -> r.data), null);
    /** {@code house} is "" for an independent citizen; {@code rank} is their rank there, from 0. */
    public record Entry(String name, long since, String house, int rank, int service, boolean noble, int merit) {}
    private final CompoundTag data;
    private Register() { this(new CompoundTag()); }
    private Register(CompoundTag data) { this.data = data.copy(); }
    private static Register of(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(TYPE); }

    static void write(MinecraftServer s, String city, UUID who, Entry e) {
        var r = of(s); var all = r.data.getCompoundOrEmpty(city);
        if (e == null) all.remove(who.toString());
        else {
            var t = new CompoundTag();
            t.putString("name", e.name); t.putLong("since", e.since); t.putString("house", e.house); t.putInt("rank", e.rank);
            t.putInt("service", e.service); t.putBoolean("noble", e.noble); t.putInt("merit", e.merit);
            if (t.equals(all.get(who.toString()))) return;
            all.put(who.toString(), t);
        }
        r.data.put(city, all); r.setDirty();
    }
    /** Every citizen of this city, online or not. */
    public static Map<UUID, Entry> citizens(MinecraftServer s, String city) {
        var out = new LinkedHashMap<UUID, Entry>(); var all = of(s).data.getCompoundOrEmpty(city);
        for (String k : all.keySet()) {
            var t = all.getCompoundOrEmpty(k);
            out.put(UUID.fromString(k), new Entry(t.getStringOr("name", "?"), t.getLongOr("since", 0), t.getStringOr("house", ""), t.getIntOr("rank", 0), t.getIntOr("service", 0), t.getBooleanOr("noble", false), t.getIntOr("merit", 0)));
        }
        return out;
    }
}
