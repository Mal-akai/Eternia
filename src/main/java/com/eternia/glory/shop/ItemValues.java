package com.eternia.glory.shop;

import com.eternia.glory.GloryMod;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

/**
 * What one item is worth, in cobblestones. Raw materials are listed in glory_values.json; everything else is the
 * cheapest way to make it from its real recipes, so modded items price themselves. An item with neither has no price
 * and can't be put on the wheel or won from it: a guess could hand out an ore or a relic for almost nothing.
 */
public final class ItemValues {
    private ItemValues() {}
    private record Way(Item out, int count, List<List<Item>> needs, double extra) {}
    private static Map<Item, Double> values;
    private static Object pricedFor;
    private static ShopSettings pricedWith;
    private static int pricedVersion;

    /** Worked out once, and again whenever the server loads its recipes anew or an admin changes a price. */
    public static synchronized Map<Item, Double> of(MinecraftServer server) {
        Object recipes = server.getRecipeManager().recipeMap();
        var settings = ShopSettings.get(server);
        if (values == null || pricedFor != recipes || pricedWith != settings || pricedVersion != settings.version()) {
            values = price(server, settings.prices());
            pricedFor = recipes; pricedWith = settings; pricedVersion = settings.version();
        }
        return values;
    }

    private static Map<Item, Double> price(MinecraftServer server, Map<String, Double> changed) {
        var out = new IdentityHashMap<Item, Double>();
        var raw = new IdentityHashMap<Item, Boolean>();
        var table = eternia.word.SpecPowers.readPublic("/eternia/registry/glory_values.json").getAsJsonObject("raw");
        for (String price : table.keySet()) for (var id : table.getAsJsonArray(price)) {
            var key = Identifier.parse(id.getAsString());
            if (!BuiltInRegistries.ITEM.containsKey(key)) { GloryMod.LOGGER.warn("Unknown item in glory_values.json: {}", key); continue; }
            Item item = BuiltInRegistries.ITEM.getValue(key);
            out.put(item, Double.parseDouble(price));
            raw.put(item, true);
        }
        // An admin's price replaces the listed or worked-out one, and everything made from that item follows it.
        changed.forEach((id, price) -> {
            var key = Identifier.tryParse(id);
            if (price <= ShopSettings.BANNED || key == null || !BuiltInRegistries.ITEM.containsKey(key)) return;
            out.put(BuiltInRegistries.ITEM.getValue(key), price);
            raw.put(BuiltInRegistries.ITEM.getValue(key), true);
        });
        var ways = new ArrayList<Way>();
        var context = SlotDisplayContext.fromLevel(server.overworld());
        for (var holder : server.getRecipeManager().getRecipes()) {
            try {
                var recipe = holder.value();
                var place = recipe.placementInfo();
                if (recipe.isSpecial() || place.isImpossibleToPlace() || recipe.display().isEmpty()) continue;
                ItemStack made = recipe.display().getFirst().result().resolveForFirstStack(context);
                // A result that only means something with its own data (a certain potion, a certain scroll) has no plain price.
                if (made.isEmpty() || raw.containsKey(made.getItem()) || !made.getComponentsPatch().isEmpty()) continue;
                var options = new ArrayList<List<Item>>();
                for (var ingredient : place.ingredients()) options.add(ingredient.items().map(h -> h.value()).toList());
                var needs = new ArrayList<List<Item>>();
                for (int slot : place.slotsToIngredientIndex()) if (slot >= 0) needs.add(options.get(slot));
                if (!needs.isEmpty()) ways.add(new Way(made.getItem(), made.getCount(), needs, recipe instanceof AbstractCookingRecipe ? 1 : 0));
            } catch (RuntimeException e) {
                GloryMod.LOGGER.warn("Could not price recipe {}", holder.id(), e);
            }
        }
        // Prices only ever go down, so loops such as ingot and block settle by themselves.
        boolean moved = true;
        for (int round = 0; moved && round < 64; round++) {
            moved = false;
            for (var way : ways) {
                double cost = way.extra();
                for (var need : way.needs()) {
                    double best = Double.POSITIVE_INFINITY;
                    for (Item item : need) best = Math.min(best, out.getOrDefault(item, Double.POSITIVE_INFINITY));
                    cost += best;
                }
                cost /= way.count();
                if (cost < out.getOrDefault(way.out(), Double.POSITIVE_INFINITY) - 1e-6) { out.put(way.out(), cost); moved = true; }
            }
        }
        out.keySet().removeIf(item -> barred(item) || changed.getOrDefault(BuiltInRegistries.ITEM.getKey(item).toString(), 1.0) <= ShopSettings.BANNED);
        return out;
    }

    static boolean barred(Item item) {
        return item == Items.AIR || item == GloryMod.GOD_COIN.get() || eternia.economy.Money.isCoin(item);
    }

    /** What one item of this stack is worth on the wheel, or 0 if it can't be used. Wear lowers it. */
    public static double worth(ItemStack stack, Map<Item, Double> values) {
        if (stack.isEmpty() || full(stack)) return 0;
        double value = values.getOrDefault(stack.getItem(), 0.0);
        return stack.isDamageableItem() ? value * Math.max(0, stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage() : value;
    }

    /** A box or bundle with things inside: losing those by surprise would be cruel. */
    private static boolean full(ItemStack stack) {
        var box = stack.get(DataComponents.CONTAINER);
        var bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        return box != null && box.nonEmptyItemCopyStream().findAny().isPresent() || bundle != null && !bundle.isEmpty();
    }
}
