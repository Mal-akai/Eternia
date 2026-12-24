package eternia.mythic;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server → client: the Mythic ability held, its meter, and the skill readied (if any). */
public record MythicSync(String ability, int charges, int strain, int uses, String ready, int readyTicks) implements CustomPacketPayload {
    public static final MythicSync NONE = new MythicSync("", 0, 0, 0, "", 0);
    public static final Type<MythicSync> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "mythic_sync"));
    @Override public Type<MythicSync> type() { return TYPE; }
    public static final StreamCodec<RegistryFriendlyByteBuf, MythicSync> CODEC = StreamCodec.of(
        (b, s) -> { b.writeUtf(s.ability); b.writeVarInt(s.charges); b.writeVarInt(s.strain); b.writeVarInt(s.uses); b.writeUtf(s.ready); b.writeVarInt(s.readyTicks); },
        b -> new MythicSync(b.readUtf(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readUtf(), b.readVarInt()));
}
