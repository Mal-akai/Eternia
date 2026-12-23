package eternia.world;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server → client: the season's temperature shift and look, so rain turns to snow and leaves change colour. */
record SeasonSync(float offset, int season, float progress, int climate) implements CustomPacketPayload {
    static final Type<SeasonSync> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "season_sync"));
    @Override public Type<SeasonSync> type() { return TYPE; }
    static final StreamCodec<RegistryFriendlyByteBuf, SeasonSync> CODEC = StreamCodec.of(
        (b, s) -> { b.writeFloat(s.offset); b.writeVarInt(s.season); b.writeFloat(s.progress); b.writeVarInt(s.climate); },
        b -> new SeasonSync(b.readFloat(), b.readVarInt(), b.readFloat(), b.readVarInt()));
}
