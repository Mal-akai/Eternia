package eternia.science;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server → client: what this player knows and is studying. {@code open} shows the page, as when they use a Research Desk. */
public record ScienceSync(List<String> known, List<String> quests, String now, int left, int total, boolean open) implements CustomPacketPayload {
    public static final Type<ScienceSync> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "science_sync"));
    @Override public Type<ScienceSync> type() { return TYPE; }
    private static void strings(RegistryFriendlyByteBuf b, List<String> l) { b.writeVarInt(l.size()); l.forEach(b::writeUtf); }
    private static List<String> strings(RegistryFriendlyByteBuf b) { int n = b.readVarInt(); var l = new ArrayList<String>(); for (int i = 0; i < n; i++) l.add(b.readUtf()); return l; }
    public static final StreamCodec<RegistryFriendlyByteBuf, ScienceSync> CODEC = StreamCodec.of(
        (b, s) -> { strings(b, s.known); strings(b, s.quests); b.writeUtf(s.now); b.writeVarInt(s.left); b.writeVarInt(s.total); b.writeBoolean(s.open); },
        b -> new ScienceSync(strings(b), strings(b), b.readUtf(), b.readVarInt(), b.readVarInt(), b.readBoolean()));

    /** Client → server: study or build. The server checks everything. */
    public record Ask(boolean build, String id) implements CustomPacketPayload {
        public static final Type<Ask> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "science_ask"));
        @Override public Type<Ask> type() { return TYPE; }
        public static final StreamCodec<RegistryFriendlyByteBuf, Ask> CODEC = StreamCodec.of(
            (b, a) -> { b.writeBoolean(a.build); b.writeUtf(a.id); }, b -> new Ask(b.readBoolean(), b.readUtf(16)));
    }
}
