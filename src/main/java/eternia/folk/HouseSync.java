package eternia.folk;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server → client: the page of a Great House as this player sees it. {@code rank} is -1 for someone who is no member, {@code to} 0 at the highest rank. */
public record HouseSync(boolean open, String house, String name, String motto, String about, String head, String title, String next, boolean citizen, String mine, int rank, int service, int from, int to,
                        int merit, List<Row> work, String deeds, int steps, int part, int step, List<String> gives, List<String> people) implements CustomPacketPayload {
    /** A piece of today's work. {@code have} is what the player carries of it, such as "3/8". */
    public record Row(String text, boolean done, String have) {}
    public static final Type<HouseSync> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "house_sync"));
    @Override public Type<HouseSync> type() { return TYPE; }
    static final StreamCodec<RegistryFriendlyByteBuf, HouseSync> CODEC = StreamCodec.of((b, s) -> {
        b.writeBoolean(s.open);
        for (String x : new String[] {s.house, s.name, s.motto, s.about, s.head, s.title, s.next, s.mine, s.deeds}) b.writeUtf(x);
        b.writeBoolean(s.citizen);
        for (int x : new int[] {s.rank, s.service, s.from, s.to, s.merit, s.steps, s.part, s.step}) b.writeVarInt(x);
        b.writeVarInt(s.work.size());
        for (var r : s.work) { b.writeUtf(r.text); b.writeBoolean(r.done); b.writeUtf(r.have); }
        for (var all : List.of(s.gives, s.people)) { b.writeVarInt(all.size()); all.forEach(b::writeUtf); }
    }, b -> {
        boolean open = b.readBoolean(); var t = new String[9]; for (int i = 0; i < 9; i++) t[i] = b.readUtf();
        boolean citizen = b.readBoolean(); var n = new int[8]; for (int i = 0; i < 8; i++) n[i] = b.readVarInt();
        var work = new ArrayList<Row>(); for (int i = b.readVarInt(); i > 0; i--) work.add(new Row(b.readUtf(), b.readBoolean(), b.readUtf()));
        var gives = new ArrayList<String>(); for (int i = b.readVarInt(); i > 0; i--) gives.add(b.readUtf());
        var people = new ArrayList<String>(); for (int i = b.readVarInt(); i > 0; i--) people.add(b.readUtf());
        return new HouseSync(open, t[0], t[1], t[2], t[3], t[4], t[5], t[6], citizen, t[7], n[0], n[1], n[2], n[3], n[4], work, t[8], n[5], n[6], n[7], gives, people);
    });

    /** Client → server: shows the page of this house, or the player's own for "". */
    public record Ask(String house) implements CustomPacketPayload {
        public static final Type<Ask> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "house_ask"));
        @Override public Type<Ask> type() { return TYPE; }
        static final StreamCodec<RegistryFriendlyByteBuf, Ask> CODEC = StreamCodec.of((b, s) -> b.writeUtf(s.house, 16), b -> new Ask(b.readUtf(16)));
    }
}
