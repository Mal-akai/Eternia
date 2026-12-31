package com.eternia.glory.shop;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** What this world's admins changed about the shop: the wheel's odds, single item prices and the Den's rules. It also keeps heists that are still going. Everything else uses the defaults. */
public final class ShopSettings extends SavedData {
    private static final SavedDataType<ShopSettings> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath("eternia", "glory_shop"), ShopSettings::new,
        CompoundTag.CODEC.xmap(ShopSettings::load, ShopSettings::save), null);

    /** The price that means "not on the wheel". */
    public static final double BANNED = 0;
    private UpgradeOdds odds = UpgradeOdds.DEFAULT;
    private Gamble gamble = Gamble.DEFAULT;
    private final Map<UUID, Heist> heists = new HashMap<>();
    private final Map<String, Double> prices = new TreeMap<>();
    /** Goes up when a price changes, so the worked-out prices are thrown away. */
    private int version;

    public static ShopSettings get(MinecraftServer server) { return server.getDataStorage().computeIfAbsent(TYPE); }

    public UpgradeOdds odds() { return odds; }
    public Map<String, Double> prices() { return Collections.unmodifiableMap(prices); }
    int version() { return version; }

    public Gamble gamble() { return gamble; }
    public void gamble(Gamble next) { gamble = next; setDirty(); }
    Heist heist(UUID player) { return heists.getOrDefault(player, Heist.NONE); }
    void heist(UUID player, Heist now) { if (now.on()) heists.put(player, now); else heists.remove(player); setDirty(); }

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
        var g = Gamble.DEFAULT;
        var den = tag.getCompoundOrEmpty("den");
        s.gamble = new Gamble(den.getDoubleOr("derby", g.derby()), den.getDoubleOr("heist", g.heist()), den.getDoubleOr("reels", g.reels()),
            den.getIntOr("max_divine", g.maxDivine()), den.getIntOr("max_coins", g.maxCoins()), den.getBooleanOr("open", g.open()));
        var going = tag.getCompoundOrEmpty("heists");
        for (String id : going.keySet()) {
            var h = going.getCompoundOrEmpty(id);
            int done = h.getIntOr("done", 0);
            long stake = h.getLongOr("stake", 0);
            if (done > 0 && done < Gamble.POT.length && stake > 0 && stake <= Gamble.COIN_LIMIT) s.heists.put(UUID.fromString(id), new Heist(h.getBooleanOr("divine", false), stake, done));
        }
        return s;
    }

    CompoundTag save() {
        var tag = new CompoundTag();
        tag.putDouble("base", odds.base()); tag.putDouble("per_coin", odds.perCoin()); tag.putDouble("cap", odds.cap()); tag.putInt("items_per_coin", odds.itemsPerCoin());
        var saved = new CompoundTag();
        prices.forEach(saved::putDouble);
        tag.put("prices", saved);
        var den = new CompoundTag();
        den.putDouble("derby", gamble.derby()); den.putDouble("heist", gamble.heist()); den.putDouble("reels", gamble.reels());
        den.putInt("max_divine", gamble.maxDivine()); den.putInt("max_coins", gamble.maxCoins()); den.putBoolean("open", gamble.open());
        tag.put("den", den);
        var going = new CompoundTag();
        heists.forEach((id, h) -> {
            var one = new CompoundTag();
            one.putBoolean("divine", h.divine()); one.putLong("stake", h.stake()); one.putInt("done", h.done());
            going.put(id.toString(), one);
        });
        tag.put("heists", going);
        return tag;
    }
}
