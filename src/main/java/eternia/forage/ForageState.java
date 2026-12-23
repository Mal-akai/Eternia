package eternia.forage;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server → client: one plant being foraged. spots holds x,y,z (block-local) and a ripeness phase per spot;
 * picked is a bit mask. The client only draws; the server judges every pick. active=false ends the session.
 */
record ForageState(long pos, int glow, float[] spots, int picked, int misses, boolean active, int gathered) implements CustomPacketPayload {
    static final Type<ForageState> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "forage_state"));
    @Override public Type<ForageState> type() { return TYPE; }
    static final StreamCodec<RegistryFriendlyByteBuf, ForageState> CODEC = StreamCodec.of((b, s) -> {
        b.writeLong(s.pos); b.writeInt(s.glow); b.writeVarInt(s.spots.length);
        for (float f : s.spots) b.writeFloat(f);
        b.writeVarInt(s.picked); b.writeVarInt(s.misses); b.writeBoolean(s.active); b.writeVarInt(s.gathered);
    }, b -> {
        long pos = b.readLong(); int glow = b.readInt(); int n = Math.min(64, b.readVarInt());
        float[] f = new float[n]; for (int i = 0; i < n; i++) f[i] = b.readFloat();
        return new ForageState(pos, glow, f, b.readVarInt(), b.readVarInt(), b.readBoolean(), b.readVarInt());
    });
}
