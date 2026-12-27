package com.eternia.glory.shop;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Client to server: something pressed in the shop. The action names a handler in {@link GloryShop}; each one uses the
 * fields it needs. The server checks everything.
 */
public record ShopAct(String action, int slot, int amount, int coins, String item, String target) implements CustomPacketPayload {
    public ShopAct(String action, int amount) { this(action, 0, amount, 0, "", ""); }
    public static final Type<ShopAct> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia_glory", "shop_act"));
    @Override public Type<ShopAct> type() { return TYPE; }
    public static final StreamCodec<RegistryFriendlyByteBuf, ShopAct> CODEC = StreamCodec.of((b, a) -> {
        b.writeUtf(a.action); b.writeVarInt(a.slot); b.writeVarInt(a.amount); b.writeVarInt(a.coins); b.writeUtf(a.item); b.writeUtf(a.target);
    }, b -> new ShopAct(b.readUtf(64), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readUtf(256), b.readUtf(256)));
}
