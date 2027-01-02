package com.eternia.glory.shop;

import com.eternia.glory.GloryCommands;
import com.eternia.glory.GloryInventory;
import com.eternia.glory.GloryMod;
import eternia.economy.Money;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * /glory shop, server side. To add something to the shop: put a handler in {@link #ACTIONS} here and a page in
 * {@code ShopScreen.SECTIONS}. A handler returns the line to show the player, or "" for none.
 */
public final class GloryShop {
    private GloryShop() {}
    private static final Map<String, BiFunction<ServerPlayer, ShopAct, String>> ACTIONS = new HashMap<>();
    static {
        ACTIONS.put("ordinary_deposit", (p, a) -> Money.deposit(p, a.amount()==Integer.MAX_VALUE?Long.MAX_VALUE:a.amount()));
        ACTIONS.put("ordinary_withdraw", (p, a) -> Money.withdraw(p, a.amount()));
        ACTIONS.put("ordinary_change", (p, a) -> Money.exchange(p, Money.Coin.SILVER, 10)?"Changed into 10 silver coins.":"Not enough money or inventory space.");
        ACTIONS.put("deposit", (p, a) -> GloryCommands.shopDeposit(p, a.amount()));
        ACTIONS.put("withdraw", (p, a) -> GloryCommands.shopWithdraw(p, a.amount()));
        ACTIONS.put("gifts", (p, a) -> { eternia.creation.Creation.shop(p); return ""; });
        ACTIONS.put("upgrade", GloryShop::upgrade);
        ACTIONS.put("materials_buy", TrophyMarket::buy);
        ACTIONS.put("den", Den::act);
    }

    public static void register(IEventBus bus) {
        Den.register();
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToServer(ShopAct.TYPE, ShopAct.CODEC, (a, c) -> { if (c.player() instanceof ServerPlayer p) act(p, a); });
            r.playToClient(ShopOpen.TYPE, ShopOpen.CODEC, (o, c) -> ShopClient.open(o));
            r.playToClient(ShopPlay.TYPE, ShopPlay.CODEC, (s, c) -> ShopClient.play(s));
            r.playToClient(ShopSpin.TYPE, ShopSpin.CODEC, (s, c) -> ShopClient.spin(s));
        });
    }

    private static boolean allowed(ServerPlayer p) { return p.isAlive() && !p.isSpectator() && !eternia.creation.Creation.pending(p); }

    public static boolean open(ServerPlayer p) { return open(p, ""); }

    /** Opens at the page with this name, or at the first one. */
    public static boolean open(ServerPlayer p, String page) {
        if (!allowed(p)) return false;
        PacketDistributor.sendToPlayer(p, state(p, true, ItemValues.of(p.level().getServer()), "", page));
        return true;
    }

    private static ShopOpen state(ServerPlayer p, boolean open, Map<Item, Double> values, String notice) { return state(p, open, values, notice, ""); }
    private static ShopOpen state(ServerPlayer p, boolean open, Map<Item, Double> values, String notice, String page) {
        var settings = ShopSettings.get(p.level().getServer());
        return new ShopOpen(open, settings.odds(), Purse.bank(p), GloryInventory.count(p), Money.bank(p), Money.balance(p), values, notice, settings.gamble(), settings.heist(p.getUUID()), page);
    }

    /** After an admin's change: everyone with the shop open sees the new odds and prices at once. */
    static void refresh(net.minecraft.server.MinecraftServer server) {
        var values = ItemValues.of(server);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) PacketDistributor.sendToPlayer(p, state(p, false, values, ""));
    }

    private static void act(ServerPlayer p, ShopAct a) {
        var handler = ACTIONS.get(a.action());
        if (handler == null || !allowed(p)) return;
        String notice = handler.apply(p, a);
        if (!a.action().equals("gifts"))
            PacketDistributor.sendToPlayer(p, state(p, false, Map.of(), notice));
    }

    // ---- The upgrade wheel ----
    private static String upgrade(ServerPlayer p, ShopAct a) {
        double roll = com.eternia.glory.GloryMath.LUCK.nextDouble();
        String problem = upgrade(p, a, roll);
        if (!problem.isEmpty()) PacketDistributor.sendToPlayer(p, new ShopSpin(false, -1, 0));
        return problem;
    }

    /** One spin with the given roll (0 to 1). Returns what stopped it, having taken nothing, or "" once it is paid and settled. */
    static String upgrade(ServerPlayer p, ShopAct a, double roll) {
        var inventory = p.getInventory();
        if (a.slot() < 0 || a.slot() >= 36) return "Pick an item from your inventory.";
        ItemStack stack = inventory.getItem(a.slot());
        int items = a.amount();
        if (stack.isEmpty() || !BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(a.item()) || items < 1 || items > stack.getCount())
            return "That item moved. Pick it again.";
        var values = ItemValues.of(p.level().getServer());
        var id = Identifier.tryParse(a.target());
        Item target = id == null ? null : BuiltInRegistries.ITEM.getValue(id);
        var odds = ShopSettings.get(p.level().getServer()).odds();
        double worth = ItemValues.worth(stack, values);
        if (worth <= 0) return "That item can't go on the wheel.";
        if (target == null || !values.containsKey(target) || target == stack.getItem()) return "Pick something else to win.";
        if (a.coins() < odds.minimum(items)) return "You need at least " + odds.minimum(items) + " God Coins.";
        int coins = Math.min(a.coins(), odds.maximum(items));
        double chance = odds.chance(worth, values.get(target), items, coins);
        if (!Purse.spend(p, coins)) return "Not enough God Coins.";
        String from = items + " " + a.item();
        inventory.removeItem(a.slot(), items);
        boolean won = roll < chance;
        if (won) for (int left = items; left > 0; ) {
            ItemStack prize = new ItemStack(target);
            prize.setCount(Math.min(left, prize.getMaxStackSize()));
            left -= prize.getCount();
            inventory.placeItemBackInInventory(prize, net.minecraft.util.Prediction.SERVER_ONLY);   // drops at their feet when the inventory is full
        }
        GloryInventory.changed(p);
        GloryMod.LOGGER.info("Glory UPGRADE {} {} -> {} coins={} chance={} won={}", p.getGameProfile().name(), from, id, coins, chance, won);
        PacketDistributor.sendToPlayer(p, new ShopSpin(won, chance, roll));
        return "";
    }

    /** Launch test on a real server: prices from real recipes, then a loss, a win and refused spins with real items and coins. */
    public static String smoke(ServerPlayer p) {
        var inventory = p.getInventory();
        var saved = GloryInventory.snapshot(p);
        var ledger = com.eternia.glory.GloryLedger.get(p.level().getServer());
        ledger.register(p.getUUID(), p.getGameProfile().name());
        long bank = ledger.balance(p.getUUID());
        var bad = new java.util.ArrayList<String>();
        var settings = ShopSettings.get(p.level().getServer());
        var oldOdds = settings.odds(); var oldPrices = Map.copyOf(settings.prices());
        settings.odds(UpgradeOdds.DEFAULT);
        oldPrices.keySet().forEach(id -> settings.price(id, null));
        try {
            var v = ItemValues.of(p.level().getServer());
            java.util.function.ToDoubleFunction<String> price = id -> v.getOrDefault(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)), 0.0);
            if (price.applyAsDouble("eternia_dragonkind:inferno_scale") != 8192 || price.applyAsDouble("eternia:barkmaul_hide") != 384 || price.applyAsDouble("eternia:delta_maw_fang") != 6144) bad.add("material defaults");
            if (Math.abs(price.applyAsDouble("minecraft:iron_block") - 9 * price.applyAsDouble("minecraft:iron_ingot")) > .01) bad.add("iron block");
            if (price.applyAsDouble("minecraft:netherite_sword") <= price.applyAsDouble("minecraft:diamond_sword") + price.applyAsDouble("minecraft:netherite_ingot") - .01) bad.add("netherite sword");
            for (String none : new String[]{"minecraft:diamond_ore", "minecraft:bedrock", "minecraft:potion", "minecraft:enchanted_book", "minecraft:zombie_spawn_egg", "eternia_glory:god_coin", "eternia_relics:mjolnir"})
                if (price.applyAsDouble(none) != 0) bad.add(none + " has a price");
            for (int i = 0; i < inventory.getContainerSize(); i++) inventory.setItem(i, ItemStack.EMPTY);
            var coin = GloryMod.GOD_COIN.get();
            inventory.setItem(0, new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 20));
            inventory.setItem(1, new ItemStack(coin, 5));
            ledger.set(p.getUUID(), 3);
            var spin = new ShopAct("upgrade", 0, 20, 1, "minecraft:iron_ingot", "minecraft:gold_ingot");
            if (upgrade(p, spin, 0).isEmpty()) bad.add("20 items for 1 coin");
            if (upgrade(p, new ShopAct("upgrade", 0, 20, 9, "minecraft:iron_ingot", "minecraft:gold_ingot"), 0).isEmpty()) bad.add("spent 9 of 8 coins");
            if (upgrade(p, new ShopAct("upgrade", 0, 20, 2, "minecraft:iron_ingot", "minecraft:diamond_ore"), 0).isEmpty()) bad.add("won an ore");
            if (inventory.getItem(0).getCount() != 20 || Purse.total(p) != 8) bad.add("a refused spin took something");
            String lost = upgrade(p, new ShopAct("upgrade", 0, 4, 2, "minecraft:iron_ingot", "minecraft:gold_ingot"), .999);
            if (!lost.isEmpty() || inventory.getItem(0).getCount() != 16 || inventory.countItem(net.minecraft.world.item.Items.GOLD_INGOT) != 0 || Purse.bank(p) != 1 || Purse.total(p) != 6) bad.add("loss " + lost);
            String won = upgrade(p, new ShopAct("upgrade", 0, 16, 4, "minecraft:iron_ingot", "minecraft:gold_ingot"), 0);
            if (!won.isEmpty() || inventory.countItem(net.minecraft.world.item.Items.IRON_INGOT) != 0 || inventory.countItem(net.minecraft.world.item.Items.GOLD_INGOT) != 16 || Purse.bank(p) != 0 || Purse.total(p) != 2) bad.add("win " + won);
            // The admin commands, as the server console would type them.
            var server = p.level().getServer();
            java.util.function.Consumer<String> run = line -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), line);
            java.util.function.ToDoubleFunction<String> now = id -> ItemValues.of(server).getOrDefault(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)), 0.0);
            run.accept("glory odds start 20"); run.accept("glory odds percoin 1.5"); run.accept("glory odds max 50"); run.accept("glory odds itemspercoin 8");
            if (!settings.odds().equals(new UpgradeOdds(.20, .015, .50, 8))) bad.add("odds " + settings.odds());
            run.accept("glory price eternia_dragonkind:inferno_scale set 500");
            if (now.applyAsDouble("eternia_dragonkind:inferno_scale") != 500 || now.applyAsDouble("eternia_dragonkind:inferno_helmet") <= 2000) bad.add("a priced scale does not price its helmet");
            run.accept("glory price minecraft:diamond ban");
            if (now.applyAsDouble("minecraft:diamond") != 0 || now.applyAsDouble("minecraft:diamond_sword") <= 0) bad.add("ban");
            run.accept("glory price eternia_glory:god_coin set 5");
            if (now.applyAsDouble("eternia_glory:god_coin") != 0) bad.add("god coin priced");
            if (!ShopSettings.load(settings.save()).prices().equals(settings.prices()) || !ShopSettings.load(settings.save()).odds().equals(settings.odds())) bad.add("settings not saved");
            server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(net.minecraft.server.permissions.PermissionSet.NO_PERMISSIONS).withSuppressedOutput(), "glory odds start 99");
            if (settings.odds().base() != .20) bad.add("a player without rights changed the odds");
            run.accept("glory price minecraft:diamond reset"); run.accept("glory price eternia_dragonkind:inferno_scale reset"); run.accept("glory odds reset");
            if (now.applyAsDouble("minecraft:diamond") != 1024 || !settings.odds().equals(UpgradeOdds.DEFAULT) || !settings.prices().isEmpty()) bad.add("reset");
            Den.smoke(p, bad);
            return (bad.isEmpty() ? "glory shop OK: " : "glory shop FAILED " + bad + ": ") + v.size() + " items priced";
        } catch (RuntimeException e) {
            GloryMod.LOGGER.error("glory shop test failed", e);
            return "glory shop FAILED " + e;
        } finally {
            settings.odds(oldOdds);
            java.util.List.copyOf(settings.prices().keySet()).forEach(id -> settings.price(id, null));
            oldPrices.forEach(settings::price);
            GloryInventory.restore(p, saved);
            ledger.set(p.getUUID(), bank);
        }
    }
}
