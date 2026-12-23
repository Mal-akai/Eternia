package eternia.world;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server → client: the ground is shaking here with this strength (0 stops it) for this many ticks. */
record Quake(float strength, int ticks) implements CustomPacketPayload {
    static final Type<Quake> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "quake"));
    @Override public Type<Quake> type() { return TYPE; }
    static final StreamCodec<RegistryFriendlyByteBuf, Quake> CODEC = StreamCodec.of(
        (b, q) -> { b.writeFloat(q.strength); b.writeVarInt(q.ticks); }, b -> new Quake(b.readFloat(), b.readVarInt()));
}
