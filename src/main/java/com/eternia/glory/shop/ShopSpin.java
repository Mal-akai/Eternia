package com.eternia.glory.shop;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server to client: the wheel has been decided. The gold zone is 0 to chance; the marker stops at {@code at}. */
public record ShopSpin(boolean won, double chance, double at) implements CustomPacketPayload {
    public static final Type<ShopSpin> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia_glory", "shop_spin"));
    @Override public Type<ShopSpin> type() { return TYPE; }
    public static final StreamCodec<RegistryFriendlyByteBuf, ShopSpin> CODEC = StreamCodec.of(
        (b, s) -> { b.writeBoolean(s.won); b.writeDouble(s.chance); b.writeDouble(s.at); },
        b -> new ShopSpin(b.readBoolean(), b.readDouble(), b.readDouble()));
}
