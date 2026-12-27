package com.eternia.glory.shop;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

/** Server to client: open the shop with every item's price, or (with no prices) refresh the balances of an open one. */
public record ShopOpen(long bank, long carried, Map<Item, Double> values, String notice) implements CustomPacketPayload {
    public static final Type<ShopOpen> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia_glory", "shop_open"));
    @Override public Type<ShopOpen> type() { return TYPE; }
    public static final StreamCodec<RegistryFriendlyByteBuf, ShopOpen> CODEC = StreamCodec.of((b, o) -> {
        b.writeVarLong(o.bank); b.writeVarLong(o.carried); b.writeUtf(o.notice); b.writeVarInt(o.values.size());
        o.values.forEach((item, value) -> { b.writeVarInt(BuiltInRegistries.ITEM.getId(item)); b.writeDouble(value); });
    }, b -> {
        long bank = b.readVarLong(), carried = b.readVarLong();
        String notice = b.readUtf();
        int n = b.readVarInt();
        var values = new HashMap<Item, Double>();
        for (int i = 0; i < n; i++) values.put(BuiltInRegistries.ITEM.byId(b.readVarInt()), b.readDouble());
        return new ShopOpen(bank, carried, values, notice);
    });
}
