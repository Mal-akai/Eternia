package eternia.fun;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: big bouncing words, with one line under them that may use the Emphasis marks. */
public record Cheer(String title, String line, int color) implements CustomPacketPayload {
    public static final Type<Cheer> TYPE = new Type<>(Fun.id("cheer"));
    static final StreamCodec<RegistryFriendlyByteBuf, Cheer> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Cheer::title, ByteBufCodecs.STRING_UTF8, Cheer::line, ByteBufCodecs.INT, Cheer::color, Cheer::new);
    /** Client only: one is on the screen. */
    public static boolean now() { return FunClient.cheering(); }
    /** Client only: one can be seen just now. */
    public static boolean up() { return FunClient.seen(); }
    /** Client only: how high the key tip on the screen stands, or -1. */
    public static int tip() { return FunClient.tip(); }
    @Override public Type<Cheer> type() { return TYPE; }
}
