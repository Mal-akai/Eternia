package eternia.creation;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Client → server, once per join: the player is in the world and in control (any arrival cutscene, such as Dreams
 * Menu's, is over). Only then is a new soul taken to the White Room, so the cutscene is never cut off halfway
 * (which left the player frozen and invisible; Noxys, 21 Dec 2026).
 */
public record ClientReady(int unused) implements CustomPacketPayload {
    public static final Type<ClientReady> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "client_ready"));
    @Override public Type<ClientReady> type() { return TYPE; }
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientReady> CODEC = StreamCodec.of(
        (b, c) -> b.writeVarInt(c.unused), b -> new ClientReady(b.readVarInt()));
}
