package com.eternia.glory.shop;

import com.eternia.glory.GloryMod;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.function.BiFunction;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

/** Operators balance the shop while the server runs: /glory odds, /glory price and /glory gamble. Saved with the world. */
public final class ShopAdmin {
    private ShopAdmin() {}

    public static void add(LiteralArgumentBuilder<CommandSourceStack> glory) {
        glory.then(admin("odds").executes(c -> { show(c, "The wheel now: "); return 1; })
            .then(percent("start", (o, v) -> new UpgradeOdds(v, o.perCoin(), o.cap(), o.itemsPerCoin())))
            .then(percent("percoin", (o, v) -> new UpgradeOdds(o.base(), v, o.cap(), o.itemsPerCoin())))
            .then(percent("max", (o, v) -> new UpgradeOdds(o.base(), o.perCoin(), v, o.itemsPerCoin())))
            .then(Commands.literal("itemspercoin").then(Commands.argument("items", IntegerArgumentType.integer(1, 64)).executes(c -> {
                var o = settings(c).odds();
                return odds(c, new UpgradeOdds(o.base(), o.perCoin(), o.cap(), IntegerArgumentType.getInteger(c, "items")));
            })))
            .then(Commands.literal("reset").executes(c -> odds(c, UpgradeOdds.DEFAULT))));

        glory.then(gamble());
        glory.then(admin("price")
            .then(Commands.literal("list").executes(ShopAdmin::list))
            .then(Commands.argument("item", IdentifierArgument.id())
                .suggests((c, b) -> SharedSuggestionProvider.suggestResource(BuiltInRegistries.ITEM.keySet(), b))
                .executes(c -> price(c, null, false))
                .then(Commands.literal("set").then(Commands.argument("value", DoubleArgumentType.doubleArg(0.01, 1e9))
                    .executes(c -> price(c, DoubleArgumentType.getDouble(c, "value"), true))))
                .then(Commands.literal("ban").executes(c -> price(c, ShopSettings.BANNED, true)))
                .then(Commands.literal("reset").executes(c -> price(c, null, true)))));
    }

    /** /glory gamble opens the Den for anyone; what follows it is for operators. */
    static LiteralArgumentBuilder<CommandSourceStack> gamble() {
        return Commands.literal("gamble").executes(c -> GloryShop.open(c.getSource().getPlayerOrException(), "Gamble") ? 1 : 0)
            .then(admin("odds").executes(c -> { rules(c, "The Den now: "); return 1; }))
            .then(share("derby", (g, v) -> new Gamble(v, g.heist(), g.reels(), g.maxDivine(), g.maxCoins(), g.open())))
            .then(share("heist", (g, v) -> new Gamble(g.derby(), v, g.reels(), g.maxDivine(), g.maxCoins(), g.open())))
            .then(share("reels", (g, v) -> new Gamble(g.derby(), g.heist(), v, g.maxDivine(), g.maxCoins(), g.open())))
            .then(most("maxgod", Gamble.DIVINE_LIMIT, (g, v) -> new Gamble(g.derby(), g.heist(), g.reels(), v, g.maxCoins(), g.open())))
            .then(most("maxcoins", Gamble.COIN_LIMIT, (g, v) -> new Gamble(g.derby(), g.heist(), g.reels(), g.maxDivine(), v, g.open())))
            .then(admin("on").executes(c -> open(c, true))).then(admin("off").executes(c -> open(c, false)))
            .then(admin("reset").executes(c -> gamble(c, Gamble.DEFAULT)));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> share(String name, BiFunction<Gamble, Double, Gamble> change) {
        return admin(name).then(Commands.argument("percent", DoubleArgumentType.doubleArg(10, 100))
            .executes(c -> gamble(c, change.apply(settings(c).gamble(), DoubleArgumentType.getDouble(c, "percent") / 100))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> most(String name, int limit, BiFunction<Gamble, Integer, Gamble> change) {
        return admin(name).then(Commands.argument("bet", IntegerArgumentType.integer(1, limit))
            .executes(c -> gamble(c, change.apply(settings(c).gamble(), IntegerArgumentType.getInteger(c, "bet")))));
    }

    private static int open(CommandContext<CommandSourceStack> c, boolean open) {
        var g = settings(c).gamble();
        return gamble(c, new Gamble(g.derby(), g.heist(), g.reels(), g.maxDivine(), g.maxCoins(), open));
    }

    private static int gamble(CommandContext<CommandSourceStack> c, Gamble next) {
        settings(c).gamble(next);
        GloryMod.LOGGER.warn("Glory SHOP ADMIN {} set gambling {}", c.getSource().getTextName(), next);
        GloryShop.refresh(c.getSource().getServer());
        rules(c, "Saved. The Den now: ");
        return 1;
    }

    private static void rules(CommandContext<CommandSourceStack> c, String lead) {
        var g = settings(c).gamble();
        say(c, lead + (g.open() ? "{+open}" : "{-closed}") + ". Given back in the long run: derby **" + number(g.derby() * 100) + "%**, heist **" + number(g.heist() * 100) + "%**, reels **"
            + number(g.reels() * 100) + "%**. Largest bet: **" + g.maxDivine() + " God Coins** or **" + eternia.economy.Money.format(g.maxCoins()) + "**.");
    }

    private static LiteralArgumentBuilder<CommandSourceStack> admin(String name) {
        return Commands.literal(name).requires(s -> s.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> percent(String name, BiFunction<UpgradeOdds, Double, UpgradeOdds> change) {
        return Commands.literal(name).then(Commands.argument("percent", DoubleArgumentType.doubleArg(0, 100))
            .executes(c -> odds(c, change.apply(settings(c).odds(), DoubleArgumentType.getDouble(c, "percent") / 100))));
    }

    private static ShopSettings settings(CommandContext<CommandSourceStack> c) { return ShopSettings.get(c.getSource().getServer()); }

    private static void say(CommandContext<CommandSourceStack> c, String text) {
        c.getSource().sendSuccess(() -> eternia.text.Emphasis.CHAT.of(text), false);
    }

    private static int odds(CommandContext<CommandSourceStack> c, UpgradeOdds next) {
        settings(c).odds(next);
        GloryMod.LOGGER.warn("Glory SHOP ADMIN {} set odds {}", c.getSource().getTextName(), next);
        GloryShop.refresh(c.getSource().getServer());
        show(c, "Saved. The wheel now: ");
        return 1;
    }

    private static void show(CommandContext<CommandSourceStack> c, String lead) {
        var o = settings(c).odds();
        say(c, lead + "start **" + number(o.base() * 100) + "%**, each extra coin **+" + number(o.perCoin() * 100) + "%**, max **" + number(o.cap() * 100)
            + "%**, 1 coin per **" + o.itemsPerCoin() + " items**. These are for a fair swap; a dearer prize lowers them.");
    }

    private static int price(CommandContext<CommandSourceStack> c, Double value, boolean change) {
        var id = IdentifierArgument.getId(c, "item");
        if (!BuiltInRegistries.ITEM.containsKey(id)) { c.getSource().sendFailure(Component.literal("No item is called " + id + ".")); return 0; }
        Item item = BuiltInRegistries.ITEM.getValue(id);
        if (change) {
            if (ItemValues.barred(item)) { c.getSource().sendFailure(Component.literal("That item can never go on the wheel.")); return 0; }
            settings(c).price(id.toString(), value);
            GloryMod.LOGGER.warn("Glory SHOP ADMIN {} set price {} = {}", c.getSource().getTextName(), id, value);
            GloryShop.refresh(c.getSource().getServer());
        }
        Double now = ItemValues.of(c.getSource().getServer()).get(item);
        say(c, (change ? "Saved. " : "") + "**" + id + "** " + (now == null ? "is {-not on the wheel}." : "is worth **" + number(now) + "**. For scale: iron 64, diamond 1024.")
            + (settings(c).prices().containsKey(id.toString()) ? " (Set by an admin.)" : ""));
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> c) {
        var prices = settings(c).prices();
        if (prices.isEmpty()) say(c, "No prices have been changed.");
        prices.forEach((id, value) -> say(c, "**" + id + "**: " + (value <= ShopSettings.BANNED ? "{-banned}" : number(value))));
        return 1;
    }

    private static String number(double n) { return java.math.BigDecimal.valueOf(n).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString(); }
}
