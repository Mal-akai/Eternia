package eternia.hunt;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server → client: open or refresh the bounty board at {@code pos}. */
record BountySync(BlockPos pos, int secondsLeft, List<Row> rows) implements CustomPacketPayload {
    /** One posted goal. {@code reward} is a satchel tier, {@code state} one of the Bounties states. */
    record Row(String name, String task, int reward, int state, int have, int need) {}

    static final Type<BountySync> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "bounty_sync"));
    @Override public Type<BountySync> type() { return TYPE; }

    static final StreamCodec<RegistryFriendlyByteBuf, BountySync> CODEC = StreamCodec.of((b, s) -> {
        b.writeBlockPos(s.pos); b.writeVarInt(s.secondsLeft); b.writeVarInt(s.rows.size());
        for (Row r : s.rows) { b.writeUtf(r.name); b.writeUtf(r.task); b.writeVarInt(r.reward); b.writeVarInt(r.state); b.writeVarInt(r.have); b.writeVarInt(r.need); }
    }, b -> {
        var pos = b.readBlockPos(); int left = b.readVarInt(), n = b.readVarInt();
        var rows = new ArrayList<Row>();
        for (int i = 0; i < n; i++) rows.add(new Row(b.readUtf(), b.readUtf(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt()));
        return new BountySync(pos, left, rows);
    });
}
