package com.eternia.glory;

import eternia.text.Voice;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class GloryCommands {
   private static final int PAGE_SIZE = 10;

   private GloryCommands() {
   }

   public static void register(RegisterCommandsEvent event) {
      event.getDispatcher().register(tree("glory"));
   }

   /** All legacy divine commands are also available beneath /currency divine. */
   public static LiteralArgumentBuilder<CommandSourceStack> divineTree() { return tree("divine"); }

   private static LiteralArgumentBuilder<CommandSourceStack> tree(String name) {
      LiteralArgumentBuilder<CommandSourceStack> root = (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal(name)
         .executes(c -> balance((CommandSourceStack)c.getSource()));
      root.then(Commands.literal("shop").executes(c -> {
         ServerPlayer p = sender((CommandSourceStack)c.getSource());
         if (p == null) return fail((CommandSourceStack)c.getSource(), "A player must run this command.");
         return com.eternia.glory.shop.GloryShop.open(p) ? 1 : fail((CommandSourceStack)c.getSource(), "Finish character creation to visit the shop.");
      }));
      com.eternia.glory.shop.ShopAdmin.add(root);
      root.then(Commands.literal("help").executes(c -> help((CommandSourceStack)c.getSource())));
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("list").executes(c -> list((CommandSourceStack)c.getSource(), 1)))
            .then(
               Commands.argument("page", IntegerArgumentType.integer(1))
                  .executes(c -> list((CommandSourceStack)c.getSource(), IntegerArgumentType.getInteger(c, "page")))
            )
      );
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("deposit").then(Commands.literal("all").executes(c -> depositAll((CommandSourceStack)c.getSource()))))
            .then(Commands.argument("amount", LongArgumentType.longArg(1L)).executes(c -> deposit((CommandSourceStack)c.getSource(), amount(c))))
      );
      root.then(
         Commands.literal("withdrawal")
            .then(Commands.argument("amount", LongArgumentType.longArg(1L)).executes(c -> withdrawal((CommandSourceStack)c.getSource(), amount(c))))
      );
      root.then(
         Commands.literal("transfer")
            .then(
               Commands.argument("amount", LongArgumentType.longArg(1L))
                  .then(
                     Commands.argument("player", StringArgumentType.word())
                        .suggests(
                           (ctx, builder) -> SharedSuggestionProvider.suggest(
                              GloryLedger.get(((CommandSourceStack)ctx.getSource()).getServer()).knownNames(), builder
                           )
                        )
                        .executes(c -> transfer((CommandSourceStack)c.getSource(), amount(c), targetName(c)))
                  )
            )
      );
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("challenge")
                     .then(
                        Commands.argument("player", StringArgumentType.word())
                           .suggests(
                              (ctx, builder) -> SharedSuggestionProvider.suggest(
                                 ((CommandSourceStack)ctx.getSource())
                                    .getServer()
                                    .getPlayerList()
                                    .getPlayers()
                                    .stream()
                                    .map(p -> p.getGameProfile().name())
                                    .toList(),
                                 builder
                              )
                           )
                           .then(
                              Commands.argument("amount", LongArgumentType.longArg(1L))
                                 .executes(c -> challenge((CommandSourceStack)c.getSource(), targetName(c), amount(c)))
                           )
                     ))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("accept")
                           .then(Commands.literal("heads").executes(c -> acceptChallenge((CommandSourceStack)c.getSource(), true))))
                        .then(Commands.literal("tails").executes(c -> acceptChallenge((CommandSourceStack)c.getSource(), false)))
                  ))
               .then(Commands.literal("deny").executes(c -> denyChallenge((CommandSourceStack)c.getSource()))))
            .then(Commands.literal("cancel").executes(c -> cancelChallenge((CommandSourceStack)c.getSource())))
      );
      root.then(Commands.literal("flipstats").executes(c -> flipstats((CommandSourceStack)c.getSource())));

      for (String admin : List.of("add", "set", "remove")) {
         root.then(
            ((LiteralArgumentBuilder)Commands.literal(admin).requires(source -> source.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
               .then(
                  Commands.argument("amount", admin.equals("set") ? LongArgumentType.longArg(0L) : LongArgumentType.longArg(1L))
                     .then(
                        Commands.argument("player", StringArgumentType.word())
                           .suggests(
                              (ctx, builder) -> SharedSuggestionProvider.suggest(
                                 GloryLedger.get(((CommandSourceStack)ctx.getSource()).getServer()).knownNames(), builder
                              )
                           )
                           .executes(c -> admin((CommandSourceStack)c.getSource(), admin, amount(c), targetName(c)))
                     )
               )
         );
      }

      return root;
   }

   private static long amount(CommandContext<CommandSourceStack> c) {
      return LongArgumentType.getLong(c, "amount");
   }

   private static String targetName(CommandContext<CommandSourceStack> c) {
      return StringArgumentType.getString(c, "player");
   }

   private static void ok(CommandSourceStack source, String text) {
      source.sendSuccess(() -> Component.literal("§6✦ §e" + text), false);
   }

   private static int fail(CommandSourceStack source, String text) {
      source.sendFailure(Component.literal("§c✦ " + text));
      return 0;
   }

   private static ServerPlayer sender(CommandSourceStack source) {
      return source.getEntity() instanceof ServerPlayer player ? player : null;
   }

   private static GloryLedger ledger(CommandSourceStack source) {
      return GloryLedger.get(source.getServer());
   }

   private static int balance(CommandSourceStack source) {
      ServerPlayer p = sender(source);
      if (p == null) {
         return fail(source, "A player must run this command. Use /glory list on console.");
      } else {
         GloryLedger l = ledger(source);
         l.register(p.getUUID(), p.getGameProfile().name());
         ok(source, "Stored Glory: §f" + fmt(l.balance(p.getUUID())) + "§e | God Coins: §f" + fmt(GloryInventory.count(p)));
         return 1;
      }
   }

   private static int help(CommandSourceStack source) {
      ok(source, "/glory shop, /glory, /glory list [page], /glory deposit <amount|all>, /glory withdrawal <amount>, /glory transfer <amount> <player>, /glory flipstats");
      ok(source, "Challenge: /glory challenge <player> <amount> | accept heads|tails | deny | cancel");
      if (source.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)) {
         ok(source, "Admin: /glory add|set|remove <amount> <player>");
         ok(source, "Upgrade wheel: /glory odds [start|percoin|max <percent> | itemspercoin <n> | reset], /glory price <item> [set <value> | ban | reset], /glory price list");
      }

      return 1;
   }

   private static int flipstats(CommandSourceStack source) {
      GloryLedger l = ledger(source);
      long heads = l.flipHeads();
      long tails = l.flipTails();
      double pct = heads == 0L && tails == 0L ? 0.0 : 100.0 * (heads / ((double)heads + tails));
      ok(source, "Coin flips: Heads §f" + fmt(heads) + "§e | Tails §f" + fmt(tails) + "§e | Heads rate §f" + String.format(Locale.US, "%.2f", pct) + "%");
      return 1;
   }

   private static int list(CommandSourceStack source, int page) {
      List<GloryLedger.Entry> users = ledger(source).sorted();
      int pages = Math.max(1, (users.size() + 10 - 1) / 10);
      if (page > pages) {
         return fail(source, "No such page. Total pages: " + pages);
      } else {
         ok(source, "DIVINE LEDGER — Page " + page + "/" + pages + " (stored Glory)");

         for (int i = (page - 1) * 10; i < Math.min(users.size(), page * 10); i++) {
            GloryLedger.Entry row = users.get(i);
            boolean online = source.getServer().getPlayerList().getPlayer(row.id()) != null;
            ok(source, i + 1 + ". §f" + row.name() + (online ? " §a● Online" : " §7○ Offline") + " §7— §e" + fmt(row.balance()));
         }

         if (users.isEmpty()) {
            ok(source, "No accounts have been registered yet.");
         }

         return 1;
      }
   }

   private static int depositAll(CommandSourceStack source) {
      ServerPlayer player = sender(source);
      if (player == null) {
         return fail(source, "Only players can deposit coins.");
      } else {
         long amount = GloryInventory.count(player);
         return amount == 0L ? fail(source, "You have no God Coins to deposit.") : deposit(source, amount);
      }
   }

   private static int deposit(CommandSourceStack source, long amount) {
      ServerPlayer player = sender(source);
      if (player == null) {
         return fail(source, "Only players can deposit coins.");
      } else {
         GloryLedger l = ledger(source);
         l.register(player.getUUID(), player.getGameProfile().name());
         if (GloryInventory.count(player) < amount) {
            return fail(source, "You do not have " + fmt(amount) + " God Coins.");
         } else {
            try {
               long next = GloryMath.add(l.balance(player.getUUID()), amount);
               GloryCommands.ItemStackSnapshot saved = new GloryCommands.ItemStackSnapshot(GloryInventory.snapshot(player));

               try {
                  GloryInventory.remove(player, amount);
                  l.set(player.getUUID(), next);
               } catch (RuntimeException var9) {
                  GloryInventory.restore(player, saved.items());
                  throw var9;
               }

               GloryInventory.changed(player);
               GloryMod.LOGGER.info("Glory DEPOSIT {} amount={} newBalance={}", new Object[]{player.getGameProfile().name(), amount, next});
               ok(source, "Deposited " + fmt(amount) + " God Coins. Stored Glory: " + fmt(next));
               return 1;
            } catch (RuntimeException var10) {
               GloryMod.LOGGER.error("Deposit failed", var10);
               return fail(source, "Deposit rejected: " + var10.getMessage());
            }
         }
      }
   }

   private static int withdrawal(CommandSourceStack source, long amount) {
      ServerPlayer player = sender(source);
      if (player == null) {
         return fail(source, "Only players can withdraw coins.");
      } else {
         GloryLedger l = ledger(source);
         l.register(player.getUUID(), player.getGameProfile().name());
         if (l.balance(player.getUUID()) < amount) {
            return fail(source, "Insufficient stored Glory.");
         } else if (!GloryInventory.canFit(player, amount)) {
            return fail(source, "Not enough inventory space. No Glory was deducted.");
         } else {
            try {
               long next = GloryMath.subtract(l.balance(player.getUUID()), amount);
               GloryCommands.ItemStackSnapshot saved = new GloryCommands.ItemStackSnapshot(GloryInventory.snapshot(player));

               try {
                  GloryInventory.insert(player, amount);
                  l.set(player.getUUID(), next);
               } catch (RuntimeException var9) {
                  GloryInventory.restore(player, saved.items());
                  throw var9;
               }

               GloryInventory.changed(player);
               GloryMod.LOGGER.info("Glory WITHDRAW {} amount={} newBalance={}", new Object[]{player.getGameProfile().name(), amount, next});
               ok(source, "Withdrew " + fmt(amount) + " God Coins. Stored Glory: " + fmt(next));
               return 1;
            } catch (RuntimeException var10) {
               GloryMod.LOGGER.error("Withdrawal failed", var10);
               return fail(source, "Withdrawal rejected: " + var10.getMessage());
            }
         }
      }
   }

   /** The shop's bank page: the same rules as the commands. Returns the line to show. */
   public static String shopDeposit(ServerPlayer player, long amount) {
      long all = Math.min(amount, GloryInventory.count(player));
      if (all <= 0L) return "You carry no God Coins.";
      return deposit(player.createCommandSourceStack().withSuppressedOutput(), all) == 1 ? "Deposited " + fmt(all) + " God Coins." : "Deposit failed.";
   }

   public static String shopWithdraw(ServerPlayer player, long amount) {
      long all = Math.min(amount, ledger(player.createCommandSourceStack()).balance(player.getUUID()));
      if (all <= 0L) return "Your bank is empty.";
      if (!GloryInventory.canFit(player, all)) return "Not enough inventory space.";
      return withdrawal(player.createCommandSourceStack().withSuppressedOutput(), all) == 1 ? "Withdrew " + fmt(all) + " God Coins." : "Withdrawal failed.";
   }

   private static int transfer(CommandSourceStack source, long amount, String playerName) {
      ServerPlayer sender = sender(source);
      if (sender == null) {
         return fail(source, "Only players can transfer Glory.");
      } else {
         GloryLedger l = ledger(source);
         l.register(sender.getUUID(), sender.getGameProfile().name());
         Optional<UUID> recipient = l.findByName(playerName);
         if (recipient.isEmpty()) {
            return fail(source, "Unknown account. The recipient must have joined this server at least once.");
         } else {
            try {
               l.transfer(sender.getUUID(), recipient.get(), amount);
               GloryMod.LOGGER.info("Glory TRANSFER from={} to={} amount={}", new Object[]{sender.getUUID(), recipient.get(), amount});
               ok(source, "Transferred " + fmt(amount) + " Glory to " + l.name(recipient.get()) + ". Remaining: " + fmt(l.balance(sender.getUUID())));
               ServerPlayer online = source.getServer().getPlayerList().getPlayer(recipient.get());
               if (online != null) {
                  Voice.COIN.say("+" + fmt(amount) + " Glory", "A gift from **" + sender.getGameProfile().name() + "**.").from("Divine Treasury").to(online);
               } else {
                  l.recordOfflineTransfer(recipient.get(), sender.getUUID(), sender.getGameProfile().name(), amount);
               }

               return 1;
            } catch (ArithmeticException | IllegalArgumentException var8) {
               return fail(source, "Transfer rejected: " + var8.getMessage());
            }
         }
      }
   }

   private static int challenge(CommandSourceStack source, String playerName, long amount) {
      ServerPlayer player = sender(source);
      if (player == null) {
         return fail(source, "Only players can issue challenges.");
      } else {
         ServerPlayer recipient = source.getServer().getPlayerList().getPlayerByName(playerName);
         if (recipient == null) {
            return fail(source, "Challenges require both players to be online.");
         } else {
            String problem = ChallengeManager.issue(player, recipient, amount);
            return problem == null ? 1 : fail(source, problem);
         }
      }
   }

   private static int acceptChallenge(CommandSourceStack source, boolean heads) {
      ServerPlayer player = sender(source);
      if (player == null) {
         return fail(source, "Only players can accept challenges.");
      } else {
         String problem = ChallengeManager.accept(player, heads);
         return problem == null ? 1 : fail(source, problem);
      }
   }

   private static int denyChallenge(CommandSourceStack source) {
      ServerPlayer player = sender(source);
      if (player == null) {
         return fail(source, "Only players can decline challenges.");
      } else {
         ok(source, ChallengeManager.deny(player));
         return 1;
      }
   }

   private static int cancelChallenge(CommandSourceStack source) {
      ServerPlayer player = sender(source);
      if (player == null) {
         return fail(source, "Only players can cancel challenges.");
      } else {
         ok(source, ChallengeManager.cancel(player));
         return 1;
      }
   }

   private static int admin(CommandSourceStack source, String action, long amount, String playerName) {
      if (!source.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)) {
         return fail(source, "Admin permission required.");
      } else {
         GloryLedger l = ledger(source);
         Optional<UUID> target = l.findByName(playerName);
         if (target.isEmpty()) {
            return fail(source, "Unknown account. This player must have joined at least once.");
         } else {
            try {
               long previous = l.balance(target.get());

               long next = switch (action) {
                  case "add" -> GloryMath.add(previous, amount);
                  case "remove" -> GloryMath.subtract(previous, amount);
                  case "set" -> amount;
                  default -> throw new IllegalArgumentException("Invalid administrative action");
               };
               l.set(target.get(), next);
               GloryMod.LOGGER
                  .warn("Glory ADMIN {} operator={} account={} previous={} next={}", new Object[]{action, source.getTextName(), target.get(), previous, next});
               ok(source, "Admin " + action + " completed for " + l.name(target.get()) + ": " + fmt(previous) + " → " + fmt(next));
               ServerPlayer online = source.getServer().getPlayerList().getPlayer(target.get());
               if (online != null) {
                  Voice.COIN.say("Your balance is now " + fmt(next), "The staff corrected your **Glory**.").from("Divine Treasury").to(online);
               }

               return 1;
            } catch (ArithmeticException | IllegalArgumentException var13) {
               return fail(source, "Admin operation rejected: " + var13.getMessage());
            }
         }
      }
   }

   private static String fmt(long number) {
      return String.format(Locale.US, "%,d", number);
   }

   private record ItemStackSnapshot(ItemStack[] items) {
   }
}
