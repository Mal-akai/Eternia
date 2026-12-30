package eternia.progress;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client → server: learn a node, cast a slot, or put an ability in a slot. The server checks everything. */
public record ProgressAction(int kind, String id, int slot) implements CustomPacketPayload {
    public static final int BUY = 0, CAST = 1, ASSIGN = 2, REFRESH = 3, WORD = 4, WORD_NEXT = 5, PRESET = 6, EVOLVE = 7, APPEARANCE = 8, ASCEND = 9;
    public static final Type<ProgressAction> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "progress_action"));
    @Override public Type<ProgressAction> type() { return TYPE; }
    public static final StreamCodec<RegistryFriendlyByteBuf, ProgressAction> CODEC = StreamCodec.of(
        (b, a) -> { b.writeVarInt(a.kind); b.writeUtf(a.id); b.writeVarInt(a.slot); },
        b -> new ProgressAction(b.readVarInt(), b.readUtf(), b.readVarInt()));
}
