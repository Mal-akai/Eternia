package com.eternia.glory.shop;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

/** Server to client: open the shop with every item's price, or refresh one that is already open (prices only if they changed). */
public record ShopOpen(boolean open, UpgradeOdds odds, long bank, long carried, long ordinaryBank, long ordinaryCarried, Map<Item, Double> values, String notice) implements CustomPacketPayload {
    public static final Type<ShopOpen> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia_glory", "shop_open"));
    @Override public Type<ShopOpen> type() { return TYPE; }
    public static final StreamCodec<RegistryFriendlyByteBuf, ShopOpen> CODEC = StreamCodec.of((b, o) -> {
        b.writeBoolean(o.open); b.writeDouble(o.odds.base()); b.writeDouble(o.odds.perCoin()); b.writeDouble(o.odds.cap()); b.writeVarInt(o.odds.itemsPerCoin());
        b.writeVarLong(o.bank); b.writeVarLong(o.carried); b.writeVarLong(o.ordinaryBank); b.writeVarLong(o.ordinaryCarried); b.writeUtf(o.notice); b.writeVarInt(o.values.size());
        o.values.forEach((item, value) -> { b.writeVarInt(BuiltInRegistries.ITEM.getId(item)); b.writeDouble(value); });
    }, b -> {
        boolean open = b.readBoolean();
        var odds = new UpgradeOdds(b.readDouble(), b.readDouble(), b.readDouble(), b.readVarInt());
        long bank = b.readVarLong(), carried = b.readVarLong(), ordinaryBank = b.readVarLong(), ordinaryCarried = b.readVarLong();
        String notice = b.readUtf();
        int n = b.readVarInt();
        var values = new HashMap<Item, Double>();
        for (int i = 0; i < n; i++) values.put(BuiltInRegistries.ITEM.byId(b.readVarInt()), b.readDouble());
        return new ShopOpen(open, odds, bank, carried, ordinaryBank, ordinaryCarried, values, notice);
    });
}
