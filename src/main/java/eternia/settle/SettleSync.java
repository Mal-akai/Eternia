package eternia.settle;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** Server to client: the page of a settlement as this player sees it, see {@link Desk#page}. */
public record SettleSync(CompoundTag page) implements CustomPacketPayload {
    public static final Type<SettleSync> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "settle_page"));
    @Override public Type<SettleSync> type() { return TYPE; }
    static final StreamCodec<io.netty.buffer.ByteBuf, SettleSync> CODEC = ByteBufCodecs.COMPOUND_TAG.map(SettleSync::new, SettleSync::page);

    /** Client to server: a click on the page. An empty {@code what} only asks for fresh numbers. */
    public record Act(int id, String tab, String what, String with, int n) implements CustomPacketPayload {
        public static final Type<Act> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "settle_act"));
        @Override public Type<Act> type() { return TYPE; }
        static final StreamCodec<RegistryFriendlyByteBuf, Act> CODEC = StreamCodec.of((b, a) -> { b.writeVarInt(a.id); b.writeUtf(a.tab, 16); b.writeUtf(a.what, 16); b.writeUtf(a.with, 32); b.writeVarInt(a.n); },
            b -> new Act(b.readVarInt(), b.readUtf(16), b.readUtf(16), b.readUtf(32), b.readVarInt()));
    }
    /** Orders reach a settlement from anywhere, but only its own people give them; a ruin has to be stood in. */
    static void act(ServerPlayer p, Act a) {
        var s = Settlements.byId(p.level(), a.id); if (s == null || p.isSpectator() || !p.isAlive()) return;
        if (s.ruined ? !s.near(p.blockPosition(), 8) || p.level().dimension() != net.minecraft.world.level.Level.OVERWORLD : !s.friend(p.getUUID())) return;
        String said = a.what.isEmpty() ? "" : Desk.act(p, s, a.what, a.with, a.n);
        Settlements.of(p.level()).setDirty();
        if (a.what.equals("plan") && said.isEmpty() || a.what.equals("copy") && said.isEmpty()) return;   // the page closes and the wand takes over
        var page = Desk.page(p, s, a.tab, said); page.putBoolean("reply", true); net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new SettleSync(page));
    }
}
