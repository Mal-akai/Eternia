package eternia.hunt;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server → client: open or refresh the quest page, from the board at {@code pos} or brought by the raven ({@code viaRaven}).
 * {@code away} is how many seconds the raven still needs (0: it is here), {@code next} the points of the next rank (0: none).
 */
record BountySync(BlockPos pos, boolean viaRaven, int secondsLeft, boolean raven, int away, String ravenName, int rank, int points, int next, List<Row> rows) implements CustomPacketPayload {
    /** One quest. {@code reward} is a satchel tier, {@code state} one of the Bounties states, {@code tale} empty for a daily quest. */
    record Row(String name, String task, String letter, String tale, int reward, int coins, int points, int state, int have, int need) {}

    static final Type<BountySync> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "bounty_sync"));
    @Override public Type<BountySync> type() { return TYPE; }

    static final StreamCodec<RegistryFriendlyByteBuf, BountySync> CODEC = StreamCodec.of((b, s) -> {
        b.writeBlockPos(s.pos); b.writeBoolean(s.viaRaven); b.writeVarInt(s.secondsLeft); b.writeBoolean(s.raven); b.writeVarInt(s.away); b.writeUtf(s.ravenName);
        b.writeVarInt(s.rank); b.writeVarInt(s.points); b.writeVarInt(s.next); b.writeVarInt(s.rows.size());
        for (Row r : s.rows) {
            b.writeUtf(r.name); b.writeUtf(r.task); b.writeUtf(r.letter); b.writeUtf(r.tale);
            b.writeVarInt(r.reward); b.writeVarInt(r.coins); b.writeVarInt(r.points); b.writeVarInt(r.state); b.writeVarInt(r.have); b.writeVarInt(r.need);
        }
    }, b -> {
        var pos = b.readBlockPos(); boolean via = b.readBoolean(); int left = b.readVarInt(); boolean raven = b.readBoolean(); int away = b.readVarInt(); String name = b.readUtf();
        int rank = b.readVarInt(), points = b.readVarInt(), next = b.readVarInt(), n = b.readVarInt();
        var rows = new ArrayList<Row>();
        for (int i = 0; i < n; i++) rows.add(new Row(b.readUtf(), b.readUtf(), b.readUtf(), b.readUtf(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt()));
        return new BountySync(pos, via, left, raven, away, name, rank, points, next, rows);
    });
}
