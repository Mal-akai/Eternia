package com.eternia.glory.shop;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server to client: a game in the Den has been decided and paid; the page plays it out. An empty game means the bet was refused.
 * {@code shown}: the winner of the derby, the three pictures of the reels, or 1 or 0 for a grab that worked or woke the dragon.
 */
public record ShopPlay(String game, int[] shown, boolean divine, long stake, long won) implements CustomPacketPayload {
    static final ShopPlay REFUSED = new ShopPlay("", new int[0], false, 0, 0);
    public static final Type<ShopPlay> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia_glory", "shop_play"));
    @Override public Type<ShopPlay> type() { return TYPE; }
    public static final StreamCodec<RegistryFriendlyByteBuf, ShopPlay> CODEC = StreamCodec.of(
        (b, p) -> { b.writeUtf(p.game); b.writeVarIntArray(p.shown); b.writeBoolean(p.divine); b.writeVarLong(p.stake); b.writeVarLong(p.won); },
        b -> new ShopPlay(b.readUtf(), b.readVarIntArray(), b.readBoolean(), b.readVarLong(), b.readVarLong()));
}
