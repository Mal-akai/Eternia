package eternia.land;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server to client: the page of a machine, a rite stone or only the Chronicle, see {@link Lands#page}. */
public record LandSync(CompoundTag page) implements CustomPacketPayload {
    public static final Type<LandSync> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "land_page"));
    @Override public Type<LandSync> type() { return TYPE; }
    static final StreamCodec<io.netty.buffer.ByteBuf, LandSync> CODEC = ByteBufCodecs.COMPOUND_TAG.map(LandSync::new, LandSync::page);

    /** Client to server: a click. An empty {@code what} only asks for fresh numbers. */
    public record Act(BlockPos at, String what, String with) implements CustomPacketPayload {
        public static final Type<Act> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "land_act"));
        @Override public Type<Act> type() { return TYPE; }
        static final StreamCodec<RegistryFriendlyByteBuf, Act> CODEC = StreamCodec.of((b, a) -> { b.writeBlockPos(a.at); b.writeUtf(a.what, 16); b.writeUtf(a.with, 32); }, b -> new Act(b.readBlockPos(), b.readUtf(16), b.readUtf(32)));
    }
}
