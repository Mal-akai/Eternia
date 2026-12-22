package eternia.artisans;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server → client: the state of an in-world crystal extraction (issue #23). The deposit's own face is the work
 * surface; this tells the client which block and face, the seeded fracture path, and how far along the player is,
 * so it can draw the path, the glowing weak points and the bursts. The server alone decides hits and rewards.
 * active=false ends the session (exhausted, shattered, walked away); result is the recovered rarity or -1.
 */
record MineFace(long pos, int face, int tier, int step, int misses, int pattern, int advantage, int details, boolean active, int result)
        implements CustomPacketPayload {
    static final Type<MineFace> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Artisans.ID, "mine_face"));
    @Override public Type<MineFace> type() { return TYPE; }
    static final StreamCodec<RegistryFriendlyByteBuf, MineFace> CODEC = StreamCodec.of((b, m) -> {
        b.writeLong(m.pos); b.writeVarInt(m.face); b.writeVarInt(m.tier); b.writeVarInt(m.step); b.writeVarInt(m.misses);
        b.writeInt(m.pattern); b.writeVarInt(m.advantage + 8); b.writeVarInt(m.details); b.writeBoolean(m.active); b.writeVarInt(m.result + 1);
    }, b -> new MineFace(b.readLong(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readInt(),
        b.readVarInt() - 8, b.readVarInt(), b.readBoolean(), b.readVarInt() - 1));
}
