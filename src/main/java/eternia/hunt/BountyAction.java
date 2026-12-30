package eternia.hunt;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client → server: accept, claim or give up the quest in a slot, at the board at {@code pos} or through the raven (claiming then sends it off). The server checks everything. */
record BountyAction(BlockPos pos, boolean raven, int slot, int kind) implements CustomPacketPayload {
    static final int ACCEPT = 0, CLAIM = 1, ABANDON = 2;
    static final Type<BountyAction> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "bounty_action"));
    @Override public Type<BountyAction> type() { return TYPE; }
    static final StreamCodec<RegistryFriendlyByteBuf, BountyAction> CODEC = StreamCodec.of(
        (b, a) -> { b.writeBlockPos(a.pos); b.writeBoolean(a.raven); b.writeVarInt(a.slot); b.writeVarInt(a.kind); },
        b -> new BountyAction(b.readBlockPos(), b.readBoolean(), b.readVarInt(), b.readVarInt()));
}
