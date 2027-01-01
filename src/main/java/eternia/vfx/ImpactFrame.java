package eternia.vfx;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Server → client: play an impact frame (anime / fighting-game hit feel, Noxys 20 Dec): a white flash, a black frame
 * with speed lines, and camera shake. {@code strength} 1 (light) to 3 (huge), or 0 for a jolt of the camera and nothing else; {@code rgb} tints the flash.
 */
public record ImpactFrame(int strength, int rgb) implements CustomPacketPayload {
    public static final Type<ImpactFrame> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "impact_frame"));
    @Override public Type<ImpactFrame> type() { return TYPE; }
    public static final StreamCodec<RegistryFriendlyByteBuf, ImpactFrame> CODEC = StreamCodec.of(
        (b, f) -> { b.writeVarInt(f.strength); b.writeInt(f.rgb); }, b -> new ImpactFrame(b.readVarInt(), b.readInt()));

    /** Sends to the caster at full strength and to other players within 24 blocks of {@code at} a step weaker. */
    public static void play(ServerPlayer caster, net.minecraft.world.phys.Vec3 at, int strength, int rgb) {
        if (strength <= 0) return;
        PacketDistributor.sendToPlayer(caster, new ImpactFrame(Math.min(3, strength), rgb));
        if (strength < 2) return;
        for (ServerPlayer o : List.copyOf(((net.minecraft.server.level.ServerLevel) caster.level()).players()))
            if (o != caster && o.distanceToSqr(at) < 24 * 24) PacketDistributor.sendToPlayer(o, new ImpactFrame(strength - 1, rgb));
    }
}
