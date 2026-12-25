package eternia.progress;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server → client: the battery ability held and its tanks. An empty name means no battery. {@code kinds} has one entry
 * a tank: an energy, or "" for the only tank. {@code takes} names this soul's own energies, if they vary.
 */
public record BuildSync(String name, int cap, List<String> kinds, List<Integer> amounts, String takes) implements CustomPacketPayload {
    public static final BuildSync NONE = new BuildSync("", 100, List.of(), List.of(), "");
    public static final Type<BuildSync> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "build_sync"));
    @Override public Type<BuildSync> type() { return TYPE; }
    public static final StreamCodec<RegistryFriendlyByteBuf, BuildSync> CODEC = StreamCodec.of(
        (b, s) -> {
            b.writeUtf(s.name); b.writeVarInt(s.cap); b.writeVarInt(s.kinds.size());
            for (int i = 0; i < s.kinds.size(); i++) { b.writeUtf(s.kinds.get(i)); b.writeVarInt(s.amounts.get(i)); }
            b.writeUtf(s.takes);
        },
        b -> {
            String name = b.readUtf(); int cap = b.readVarInt(), n = b.readVarInt();
            var kinds = new ArrayList<String>(); var amounts = new ArrayList<Integer>();
            for (int i = 0; i < n; i++) { kinds.add(b.readUtf()); amounts.add(b.readVarInt()); }
            return new BuildSync(name, cap, kinds, amounts, b.readUtf());
        });
}
