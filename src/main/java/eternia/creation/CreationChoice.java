package eternia.creation;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client → server: reroll the wish of power, spin for a race, or confirm the character. The server checks everything. */
public record CreationChoice(int action, int ability, String background, int ticket) implements CustomPacketPayload {
    public static final int REROLL = 0, CONFIRM = 1, BUY = 2, REPLACE = 3, RACE = 4, SPIN = 5;
    public static final Type<CreationChoice> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "creation_choice"));
    @Override public Type<CreationChoice> type() { return TYPE; }
    public static final StreamCodec<RegistryFriendlyByteBuf, CreationChoice> CODEC = StreamCodec.of(
        (b, c) -> { b.writeVarInt(c.action); b.writeVarInt(c.ability); b.writeUtf(c.background); b.writeInt(c.ticket); },
        b -> new CreationChoice(b.readVarInt(), b.readVarInt(), b.readUtf(), b.readInt()));
}
