package eternia.folk;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server → client: what someone says now and what the player can answer. An empty list of options closes the page. */
public record TalkSync(int entity, String name, String title, String temper, int points, int level, String text, List<Option> options) implements CustomPacketPayload {
    /** {@code hint} is the small grey line behind the label: a price, or what it does. */
    public record Option(String id, String label, String hint) {}
    public static final Type<TalkSync> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "talk_sync"));
    @Override public Type<TalkSync> type() { return TYPE; }
    static final StreamCodec<RegistryFriendlyByteBuf, TalkSync> CODEC = StreamCodec.of((b, s) -> {
        b.writeVarInt(s.entity); b.writeUtf(s.name); b.writeUtf(s.title); b.writeUtf(s.temper); b.writeVarInt(s.points); b.writeVarInt(s.level); b.writeUtf(s.text); b.writeVarInt(s.options.size());
        for (var o : s.options) { b.writeUtf(o.id); b.writeUtf(o.label); b.writeUtf(o.hint); }
    }, b -> {
        int id = b.readVarInt(); String name = b.readUtf(), title = b.readUtf(), temper = b.readUtf(); int points = b.readVarInt(), level = b.readVarInt(); String text = b.readUtf(); int n = b.readVarInt();
        var all = new ArrayList<Option>();
        for (int i = 0; i < n; i++) all.add(new Option(b.readUtf(), b.readUtf(), b.readUtf()));
        return new TalkSync(id, name, title, temper, points, level, text, all);
    });

    /** Client → server: the answer. "" means the page was closed. */
    public record Pick(int entity, String option) implements CustomPacketPayload {
        public static final Type<Pick> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "talk_pick"));
        @Override public Type<Pick> type() { return TYPE; }
        static final StreamCodec<RegistryFriendlyByteBuf, Pick> CODEC = StreamCodec.of((b, s) -> { b.writeVarInt(s.entity); b.writeUtf(s.option, 64); }, b -> new Pick(b.readVarInt(), b.readUtf(64)));
    }
}
