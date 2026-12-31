package com.eternia.glory.shop;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Fixed-price small crafting packs. Dragons and trophies remain hunts, not direct purchases. */
final class TrophyMarket {
    private TrophyMarket() {}
    record Offer(String id, String name, int count, int coins) {
        Item item() { return BuiltInRegistries.ITEM.getValue(Identifier.parse(id)); }
    }
    static final List<Offer> OFFERS = List.of(
        new Offer("eternia:rakefox_pelt","Rakefox pelts",4,2),
        new Offer("eternia:cave_glaze","Cave glaze",4,2),
        new Offer("eternia:heartwood","Heartwood",4,2),
        new Offer("eternia:gloam_thread","Gloam thread",2,3),
        new Offer("eternia:living_stone","Living stone",2,3),
        new Offer("eternia:fire_mote","Fire motes",2,3)
    );
    static String buy(ServerPlayer p, ShopAct action) {
        Offer offer = OFFERS.stream().filter(o -> o.id.equals(action.item())).findFirst().orElse(null);
        if (offer == null || action.amount() != 1 || action.coins() != offer.coins) return "Pick an offered pack.";
        if (!ItemValues.of(p.level().getServer()).containsKey(offer.item())) return "This material is not currently available.";
        if (!Purse.spend(p, offer.coins)) return "Not enough God Coins.";
        p.getInventory().placeItemBackInInventory(new ItemStack(offer.item(), offer.count), net.minecraft.util.Prediction.SERVER_ONLY);
        com.eternia.glory.GloryInventory.changed(p);
        return "Purchased " + offer.count + " " + offer.name + ".";
    }
}
