package eternia.creation;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client → server: reroll the wish of power, or confirm the character. The server checks everything. */
public record CreationChoice(int action, int ability, String background) implements CustomPacketPayload {
    public static final int REROLL = 0, CONFIRM = 1;
    public static final Type<CreationChoice> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "creation_choice"));
    @Override public Type<CreationChoice> type() { return TYPE; }
    public static final StreamCodec<RegistryFriendlyByteBuf, CreationChoice> CODEC = StreamCodec.of(
        (b, c) -> { b.writeVarInt(c.action); b.writeVarInt(c.ability); b.writeUtf(c.background); },
        b -> new CreationChoice(b.readVarInt(), b.readVarInt(), b.readUtf()));
}
