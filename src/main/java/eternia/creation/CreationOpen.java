package eternia.creation;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server → client: open (or refresh) the White Room with the current wish options, what a human body would be born as (in the exchange: the race they are), what the three abilities share, and what a demon body would be born as. */
public record CreationOpen(List<String> names, List<String> descriptions, int rerollsLeft, String birth, int coins, int ticket, boolean exchange, String notice, String theme, String demon) implements CustomPacketPayload {
    public CreationOpen(List<String> names, List<String> descriptions, int rerollsLeft, String birth) {
        this(names, descriptions, rerollsLeft, birth, 0, 0, false, "", "", "demon:1:");
    }
    public static final Type<CreationOpen> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "creation_open"));
    @Override public Type<CreationOpen> type() { return TYPE; }
    private static void w(RegistryFriendlyByteBuf b, List<String> l) { b.writeVarInt(l.size()); for (String s : l) b.writeUtf(s == null ? "" : s, 262144); }
    private static List<String> r(RegistryFriendlyByteBuf b) { int n = b.readVarInt(); var l = new ArrayList<String>(n); for (int i = 0; i < n; i++) l.add(b.readUtf(262144)); return l; }
    public static final StreamCodec<RegistryFriendlyByteBuf, CreationOpen> CODEC = StreamCodec.of(
        (b, o) -> { w(b, o.names); w(b, o.descriptions); b.writeVarInt(o.rerollsLeft); b.writeUtf(o.birth); b.writeVarInt(o.coins); b.writeInt(o.ticket); b.writeBoolean(o.exchange); b.writeUtf(o.notice); b.writeUtf(o.theme); b.writeUtf(o.demon); },
        b -> new CreationOpen(r(b), r(b), b.readVarInt(), b.readUtf(), b.readVarInt(), b.readInt(), b.readBoolean(), b.readUtf(), b.readUtf(), b.readUtf()));
}
