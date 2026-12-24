package eternia.hunt;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client → server: accept, claim or give up the goal in a slot of the board at {@code pos}. The server checks everything. */
record BountyAction(BlockPos pos, int slot, int kind) implements CustomPacketPayload {
    static final int ACCEPT = 0, CLAIM = 1, ABANDON = 2;
    static final Type<BountyAction> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "bounty_action"));
    @Override public Type<BountyAction> type() { return TYPE; }
    static final StreamCodec<RegistryFriendlyByteBuf, BountyAction> CODEC = StreamCodec.of(
        (b, a) -> { b.writeBlockPos(a.pos); b.writeVarInt(a.slot); b.writeVarInt(a.kind); },
        b -> new BountyAction(b.readBlockPos(), b.readVarInt(), b.readVarInt()));
}
