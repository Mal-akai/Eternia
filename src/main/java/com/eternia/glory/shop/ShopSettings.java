package com.eternia.glory.shop;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** What this world's admins changed about the shop: the wheel's odds and single item prices. Everything else uses the defaults. */
public final class ShopSettings extends SavedData {
    private static final SavedDataType<ShopSettings> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath("eternia", "glory_shop"), ShopSettings::new,
        CompoundTag.CODEC.xmap(ShopSettings::load, ShopSettings::save), null);

    /** The price that means "not on the wheel". */
    public static final double BANNED = 0;
    private UpgradeOdds odds = UpgradeOdds.DEFAULT;
    private final Map<String, Double> prices = new TreeMap<>();
    /** Goes up when a price changes, so the worked-out prices are thrown away. */
    private int version;

    public static ShopSettings get(MinecraftServer server) { return server.getDataStorage().computeIfAbsent(TYPE); }

    public UpgradeOdds odds() { return odds; }
    public Map<String, Double> prices() { return Collections.unmodifiableMap(prices); }
    int version() { return version; }

    public void odds(UpgradeOdds next) { odds = next; setDirty(); }

    /** Sets one item's price, bans it with {@link #BANNED}, or with null goes back to the normal one. */
    public void price(String item, Double value) {
        if (value == null) prices.remove(item); else prices.put(item, value);
        version++;
        setDirty();
    }

    static ShopSettings load(CompoundTag tag) {
        var s = new ShopSettings();
        var d = UpgradeOdds.DEFAULT;
        s.odds = new UpgradeOdds(tag.getDoubleOr("base", d.base()), tag.getDoubleOr("per_coin", d.perCoin()), tag.getDoubleOr("cap", d.cap()), tag.getIntOr("items_per_coin", d.itemsPerCoin()));
        var saved = tag.getCompoundOrEmpty("prices");
        for (String item : saved.keySet()) s.prices.put(item, Math.max(0, saved.getDoubleOr(item, BANNED)));
        return s;
    }

    CompoundTag save() {
        var tag = new CompoundTag();
        tag.putDouble("base", odds.base()); tag.putDouble("per_coin", odds.perCoin()); tag.putDouble("cap", odds.cap()); tag.putInt("items_per_coin", odds.itemsPerCoin());
        var saved = new CompoundTag();
        prices.forEach(saved::putDouble);
        tag.put("prices", saved);
        return tag;
    }
}
