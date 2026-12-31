package com.eternia.glory.shop;

import com.eternia.glory.GloryLedger;
import com.eternia.glory.GloryMod;
import eternia.economy.Money;
import eternia.fun.Fun;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.DoubleSupplier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Goldie's Den, server side. A bet is taken, decided and paid in one step, so closing the page loses nothing. Winnings go
 * to the bank, in the same kind of coin as the bet: ordinary money never turns into God Coins here.
 */
final class Den {
    private Den() {}
    /** Wins of this many bets or more are told to the whole server. */
    static final int NEWS = 12;
    private record News(UUID player, int due, String title, String line) {}
    private static final List<News> NEWS_LATER = new ArrayList<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> tell(e.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> NEWS_LATER.clear());
        eternia.playtest.TestMenu.add("Items", "Goldie's Den", "The gambling page of the shop.", "glory gamble", eternia.playtest.TestMenu.CLOSE);
    }

    /** The shop's action "den". The slot is the racer or, in a heist, 1 to leave; the target is the game; the item is the coin. */
    static String act(ServerPlayer p, ShopAct a) {
        String problem = play(p, a.target(), a.item().equals("divine"), a.amount(), a.slot(), com.eternia.glory.GloryMath.LUCK::nextDouble);
        if (!problem.isEmpty()) PacketDistributor.sendToPlayer(p, ShopPlay.REFUSED);
        return problem;
    }

    /** Plays one bet with the given rolls. Returns what stopped it, having taken nothing, or "" once it is paid and settled. */
    static String play(ServerPlayer p, String game, boolean divine, int stake, int pick, DoubleSupplier roll) {
        var settings = ShopSettings.get(p.level().getServer());
        var rules = settings.gamble();
        var heist = settings.heist(p.getUUID());
        if (game.equals("heist") && heist.on()) return grab(p, settings, heist, pick == 1, roll);
        // A second press on Leave, after the first one was paid, must not become a new bet.
        if (game.equals("heist") && pick == 1) return "You already left with the loot.";
        if (!rules.open()) return "The Den is closed right now.";
        if (!List.of("derby", "heist", "reels").contains(game) || game.equals("derby") && (pick < 0 || pick >= Gamble.HOUSE)) return "Pick a racer first.";
        if (stake < 1 || stake > rules.max(divine)) return "Bets go from 1 to " + rules.max(divine) + ".";
        if (divine ? !Purse.spend(p, stake) : !Money.charge(p, stake)) return !divine && p.isCreative() ? "Ordinary coins don't work in Creative." : "Not enough coins.";
        switch (game) {
            case "derby" -> {
                int winner = rules.winner(roll.getAsDouble());
                pay(p, game, new int[]{winner}, divine, stake, winner == pick ? Gamble.PAYS[pick] : 0, 110);
            }
            case "reels" -> {
                int[] shown = rules.spin(roll);
                pay(p, game, shown, divine, stake, Gamble.multiple(shown), 60);
            }
            default -> { return grab(p, settings, new Heist(divine, stake, 0), false, roll); }
        }
        return "";
    }

    private static String grab(ServerPlayer p, ShopSettings settings, Heist heist, boolean leave, DoubleSupplier roll) {
        var id = p.getUUID();
        if (leave) {
            settings.heist(id, Heist.NONE);
            pay(p, "heist", new int[]{1}, heist.divine(), heist.stake(), Gamble.POT[heist.done() - 1], 0);
        } else if (roll.getAsDouble() >= settings.gamble().grab(heist.done())) {
            settings.heist(id, Heist.NONE);
            pay(p, "heist", new int[]{0}, heist.divine(), heist.stake(), 0, 0);
        } else if (heist.done() + 1 == Gamble.POT.length) {   // nothing left to steal
            settings.heist(id, Heist.NONE);
            pay(p, "heist", new int[]{1}, heist.divine(), heist.stake(), Gamble.POT[heist.done()], 30);
        } else {
            settings.heist(id, new Heist(heist.divine(), heist.stake(), heist.done() + 1));
            PacketDistributor.sendToPlayer(p, new ShopPlay("heist", new int[]{1}, heist.divine(), heist.stake(), 0));
        }
        return "";
    }

    private static void pay(ServerPlayer p, String game, int[] shown, boolean divine, long stake, int multiple, int wait) {
        long won = stake * multiple;
        if (won > 0) {
            var ledger = GloryLedger.get(p.level().getServer());
            var id = p.getUUID();
            if (divine) ledger.set(id, com.eternia.glory.GloryMath.add(ledger.balance(id), won));
            else ledger.setOrdinary(id, com.eternia.glory.GloryMath.add(ledger.ordinaryBalance(id), won));
        }
        GloryMod.LOGGER.info("Glory DEN {} {} bet={} {} won={}", p.getGameProfile().name(), game, stake, divine ? "god" : "copper", won);
        if (multiple >= NEWS) NEWS_LATER.add(new News(p.getUUID(), p.level().getServer().getTickCount() + wait, "WON x" + multiple + "!",
            "**" + p.getGameProfile().name() + "** just won {+" + (divine ? won + " God Coins" : Money.format(won)) + "} in **Goldie's Den**!"));
        PacketDistributor.sendToPlayer(p, new ShopPlay(game, shown, divine, stake, won));
    }

    /** Big wins are shouted only once the winner has seen them. */
    private static void tell(MinecraftServer server) {
        if (NEWS_LATER.isEmpty()) return;
        for (News n : List.copyOf(NEWS_LATER)) if (server.getTickCount() >= n.due) {
            NEWS_LATER.remove(n);
            server.getPlayerList().broadcastSystemMessage(eternia.text.Emphasis.CHAT.of(n.line), false);
            var p = server.getPlayerList().getPlayer(n.player);
            if (p == null) continue;
            Fun.confetti((ServerLevel) p.level(), p.position().add(0, 1.6, 0), 60);
            Fun.cheer(p, n.title, "{+Goldie} is going to need a bigger piggy bank.", 0xffdd63);
        }
    }

    /** Launch test: forced wins and losses with both kinds of coin, a saved heist, refused bets and the admin commands. */
    static void smoke(ServerPlayer p, List<String> bad) {
        var server = p.level().getServer();
        var settings = ShopSettings.get(server);
        var ledger = GloryLedger.get(server);
        var id = p.getUUID();
        var oldRules = settings.gamble(); var oldHeist = settings.heist(id); long oldMoney = ledger.ordinaryBalance(id);
        var mode = p.gameMode();
        var journal = eternia.artisans.PlayerPoints.journal(p);
        boolean created = journal.getBooleanOr("created", false);   // the money bank is shut until a character is made
        java.util.function.LongSupplier god = () -> ledger.balance(id), copper = () -> ledger.ordinaryBalance(id);
        try {
            journal.putBoolean("created", true);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) p.getInventory().setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
            settings.gamble(Gamble.DEFAULT); settings.heist(id, Heist.NONE);
            ledger.set(id, 20); ledger.setOrdinary(id, 500);
            for (String refused : new String[]{play(p, "derby", true, 11, 0, () -> 0), play(p, "derby", true, 0, 0, () -> 0), play(p, "derby", true, -5, 0, () -> 0), play(p, "derby", true, 1, 4, () -> 0),
                play(p, "derby", false, 501, 0, () -> 0), play(p, "poker", true, 1, 0, () -> 0)}) if (refused.isEmpty()) bad.add("den took a bad bet");
            if (god.getAsLong() != 20 || copper.getAsLong() != 500) bad.add("a refused bet took coins");
            play(p, "derby", true, 5, 0, () -> 0);
            if (god.getAsLong() != 25) bad.add("derby win " + god.getAsLong());
            play(p, "derby", true, 5, 0, () -> .999);
            if (god.getAsLong() != 20 || copper.getAsLong() != 500) bad.add("derby loss");
            play(p, "reels", false, 100, 0, () -> 0);
            if (god.getAsLong() != 20 || copper.getAsLong() != 600) bad.add("reels win " + copper.getAsLong());
            play(p, "heist", true, 10, 0, () -> 0); play(p, "heist", true, 10, 0, () -> 0);
            if (settings.heist(id).pot() != 30 || god.getAsLong() != 10) bad.add("heist pot " + settings.heist(id));
            settings.gamble(new Gamble(.95, .95, .95, 10, 1000, false));
            if (play(p, "derby", true, 1, 0, () -> 0).isEmpty()) bad.add("a closed den took a bet");
            if (!ShopSettings.load(settings.save()).heist(id).equals(settings.heist(id)) || !ShopSettings.load(settings.save()).gamble().equals(settings.gamble())) bad.add("den not saved");
            play(p, "heist", true, 0, 1, () -> .999);
            if (god.getAsLong() != 40 || settings.heist(id).on()) bad.add("heist leave " + god.getAsLong());
            settings.gamble(Gamble.DEFAULT);
            if (play(p, "heist", true, 10, 1, () -> 0).isEmpty() || god.getAsLong() != 40) bad.add("leaving twice made a new bet");
            play(p, "heist", true, 10, 0, () -> .999);
            if (god.getAsLong() != 30 || settings.heist(id).on()) bad.add("heist caught");
            for (int i = 0; i < Gamble.POT.length; i++) play(p, "heist", true, 1, 0, () -> 0);
            if (god.getAsLong() != 79 || settings.heist(id).on()) bad.add("heist emptied " + god.getAsLong());
            java.util.function.Consumer<String> run = line -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), line);
            run.accept("glory gamble derby 80"); run.accept("glory gamble heist 70"); run.accept("glory gamble reels 60"); run.accept("glory gamble maxgod 3"); run.accept("glory gamble maxcoins 50"); run.accept("glory gamble off");
            if (!settings.gamble().equals(new Gamble(.8, .7, .6, 3, 50, false))) bad.add("den odds " + settings.gamble());
            server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(net.minecraft.server.permissions.PermissionSet.NO_PERMISSIONS).withSuppressedOutput(), "glory gamble derby 100");
            if (settings.gamble().derby() != .8) bad.add("a player without rights changed the den");
            run.accept("glory gamble reset");
            if (!settings.gamble().equals(Gamble.DEFAULT)) bad.add("den reset");
        } finally {
            NEWS_LATER.removeIf(n -> n.player.equals(id));
            settings.gamble(oldRules); settings.heist(id, oldHeist); ledger.setOrdinary(id, oldMoney);
            p.setGameMode(mode);
            journal.putBoolean("created", created);
        }
    }
}
