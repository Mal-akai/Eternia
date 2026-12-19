package com.eternia.dungeons;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.slf4j.LoggerFactory;

public final class DungeonCommands {
   public static void register(RegisterCommandsEvent event) {
      event.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dungeon")
                     .then(
                        Commands.literal("objectives")
                           .executes(
                              ctx -> DungeonMessages.notice(
                                 (CommandSourceStack)ctx.getSource(),
                                 "OPTIONAL OBJECTIVES",
                                 DungeonRuntime.objectives(((CommandSourceStack)ctx.getSource()).getPlayerOrException())
                              )
                           )
                     ))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("clears").executes(ctx -> DungeonClearLedger.showOwn((CommandSourceStack)ctx.getSource())))
                        .then(
                           Commands.argument("player", StringArgumentType.word())
                              .executes(ctx -> DungeonClearLedger.showByName((CommandSourceStack)ctx.getSource(), StringArgumentType.getString(ctx, "player")))
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("leaderboard")
                        .executes(ctx -> DungeonClearLedger.leaderboard((CommandSourceStack)ctx.getSource(), "total")))
                     .then(
                        Commands.argument("rarity", StringArgumentType.word())
                           .suggests(
                              (ctx, builder) -> SharedSuggestionProvider.suggest(List.of("total", "common", "uncommon", "rare", "epic", "legendary"), builder)
                           )
                           .executes(ctx -> DungeonClearLedger.leaderboard((CommandSourceStack)ctx.getSource(), StringArgumentType.getString(ctx, "rarity")))
                     )
               )
         );
      event.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                         "edungeon"
                                                      )
                                                      .requires(src -> src.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
                                                   .then(
                                                      ((LiteralArgumentBuilder)Commands.literal("status")
                                                            .executes(
                                                               ctx -> DungeonMessages.status((CommandSourceStack)ctx.getSource(), DungeonRuntime.snapshot())
                                                            ))
                                                         .then(
                                                            Commands.argument("slot", IntegerArgumentType.integer(0, 1023))
                                                               .executes(
                                                                  ctx -> DungeonMessages.status(
                                                                     (CommandSourceStack)ctx.getSource(),
                                                                     DungeonRuntime.snapshot(IntegerArgumentType.getInteger(ctx, "slot"))
                                                                  )
                                                               )
                                                         )
                                                   ))
                                                .then(
                                                   Commands.literal("list")
                                                      .executes(
                                                         ctx -> DungeonMessages.notice(
                                                            (CommandSourceStack)ctx.getSource(), "ACTIVE INSTANCES", DungeonRuntime.list()
                                                         )
                                                      )
                                                ))
                                             .then(
                                                ((LiteralArgumentBuilder)Commands.literal("rooms")
                                                      .then(
                                                         Commands.literal("list")
                                                            .executes(
                                                               ctx -> DungeonMessages.notice(
                                                                  (CommandSourceStack)ctx.getSource(),
                                                                  "ROOM LIBRARY",
                                                                  DungeonRoomLibrary.count() + " validated NBT overlays loaded."
                                                               )
                                                            )
                                                      ))
                                                   .then(
                                                      Commands.literal("reload")
                                                         .executes(
                                                            ctx -> {
                                                               if (DungeonRuntime.active()) {
                                                                  return DungeonMessages.warning(
                                                                     (CommandSourceStack)ctx.getSource(),
                                                                     "ROOMS IN USE",
                                                                     "Finish or reset all active runs before replacing templates."
                                                                  );
                                                               } else {
                                                                  try {
                                                                     int n = DungeonRoomLibrary.reload(((CommandSourceStack)ctx.getSource()).getServer());
                                                                     return DungeonMessages.notice(
                                                                        (CommandSourceStack)ctx.getSource(),
                                                                        "ROOM LIBRARY RELOADED",
                                                                        n + " validated overlays. New runs will use them."
                                                                     );
                                                                  } catch (IOException var2) {
                                                                     LoggerFactory.getLogger("EterniaDungeons").error("Room reload refused", var2);
                                                                     return DungeonMessages.error(
                                                                        (CommandSourceStack)ctx.getSource(),
                                                                        "ROOM TEMPLATE INVALID",
                                                                        "See server log; previous validated room library remains active."
                                                                     );
                                                                  }
                                                               }
                                                            }
                                                         )
                                                   )
                                             ))
                                          .then(
                                             Commands.literal("balance")
                                                .then(
                                                   Commands.literal("reload")
                                                      .executes(
                                                         ctx -> {
                                                            try {
                                                               DungeonV2Balance.Values b = DungeonV2Balance.reload(
                                                                  ((CommandSourceStack)ctx.getSource()).getServer()
                                                               );
                                                               return DungeonMessages.notice(
                                                                  (CommandSourceStack)ctx.getSource(),
                                                                  "BALANCE RELOADED",
                                                                  "Room mobs "
                                                                     + b.mobCount()
                                                                     + "x / melee "
                                                                     + b.ordinaryMelee()
                                                                     + "x / guardian melee "
                                                                     + b.guardianMelee()
                                                                     + "x. New spawns only."
                                                               );
                                                            } catch (IOException var2) {
                                                               LoggerFactory.getLogger("EterniaDungeons").error("Balance reload refused", var2);
                                                               return DungeonMessages.error(
                                                                  (CommandSourceStack)ctx.getSource(),
                                                                  "BALANCE INVALID",
                                                                  "See server log. Previous validated settings remain in use."
                                                               );
                                                            }
                                                         }
                                                      )
                                                )
                                          ))
                                       .then(
                                          Commands.literal("content")
                                             .then(
                                                Commands.literal("reload")
                                                   .executes(
                                                      ctx -> {
                                                         try {
                                                            int count = DungeonContent.reload(((CommandSourceStack)ctx.getSource()).getServer());
                                                            return DungeonMessages.notice(
                                                               (CommandSourceStack)ctx.getSource(),
                                                               "CONTENT RELOADED",
                                                               count + " validated theme definitions. Existing runs keep their selected settings."
                                                            );
                                                         } catch (IOException var2) {
                                                            LoggerFactory.getLogger("EterniaDungeons").error("Theme reload refused", var2);
                                                            return DungeonMessages.error(
                                                               (CommandSourceStack)ctx.getSource(),
                                                               "CONTENT INVALID",
                                                               "Correct theme JSON errors in server logs. Existing content remains loaded."
                                                            );
                                                         }
                                                      }
                                                   )
                                             )
                                       ))
                                    .then(
                                       Commands.literal("compat")
                                          .executes(
                                             ctx -> {
                                                ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                                return DungeonMessages.notice(
                                                   (CommandSourceStack)ctx.getSource(),
                                                   "MOD COMPATIBILITY",
                                                   "Tensura native EP: "
                                                      + (DungeonTensuraBridge.available() ? "API available" : "unavailable")
                                                      + "; Apotheosis player tier: "
                                                      + DungeonApotheosisCompat.getPlayerTier(p)
                                                      + "; loot uses vanilla deferred chest context. Test actual affix drops in dungeon."
                                                );
                                             }
                                          )
                                    ))
                                 .then(
                                    Commands.literal("audit")
                                       .executes(
                                          ctx -> {
                                             try {
                                                DungeonRecoveryJournal.checkReady(((CommandSourceStack)ctx.getSource()).getServer());
                                                DungeonContent.ensureLoaded(((CommandSourceStack)ctx.getSource()).getServer());
                                                return DungeonMessages.notice(
                                                   (CommandSourceStack)ctx.getSource(),
                                                   "RECOVERY AUDIT",
                                                   "Active: "
                                                      + DungeonRuntime.activeCount()
                                                      + "/3, saved player returns: "
                                                      + DungeonRecoveryJournal.pendingPlayers(((CommandSourceStack)ctx.getSource()).getServer())
                                                      + ", pending orphan portals: "
                                                      + DungeonRecoveryJournal.pendingPortals(((CommandSourceStack)ctx.getSource()).getServer())
                                                      + ", content themes: "
                                                      + DungeonContent.count()
                                                      + ", free retired-location reservations: "
                                                      + DungeonLeaseLedger.remaining(((CommandSourceStack)ctx.getSource()).getServer())
                                                );
                                             } catch (IOException var2) {
                                                return DungeonMessages.error(
                                                   (CommandSourceStack)ctx.getSource(),
                                                   "RECOVERY ERROR",
                                                   "Recovery journal unavailable. See server logs before allowing new runs."
                                                );
                                             }
                                          }
                                       )
                                 ))
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("generate")
                                       .executes(ctx -> generate((CommandSourceStack)ctx.getSource(), 3, System.nanoTime())))
                                    .then(
                                       ((RequiredArgumentBuilder)Commands.argument("size", IntegerArgumentType.integer(2, 4))
                                             .executes(
                                                ctx -> generate(
                                                   (CommandSourceStack)ctx.getSource(), IntegerArgumentType.getInteger(ctx, "size"), System.nanoTime()
                                                )
                                             ))
                                          .then(
                                             ((RequiredArgumentBuilder)Commands.argument("seed", LongArgumentType.longArg())
                                                   .executes(
                                                      ctx -> generate(
                                                         (CommandSourceStack)ctx.getSource(),
                                                         IntegerArgumentType.getInteger(ctx, "size"),
                                                         LongArgumentType.getLong(ctx, "seed")
                                                      )
                                                   ))
                                                .then(
                                                   Commands.argument("rarity", StringArgumentType.word())
                                                      .suggests(
                                                         (ctx, builder) -> SharedSuggestionProvider.suggest(
                                                            Arrays.stream(DungeonRarity.values()).map(r -> r.name().toLowerCase()).toList(), builder
                                                         )
                                                      )
                                                      .executes(
                                                         ctx -> {
                                                            String name = StringArgumentType.getString(ctx, "rarity");

                                                            try {
                                                               return generate(
                                                                  (CommandSourceStack)ctx.getSource(),
                                                                  IntegerArgumentType.getInteger(ctx, "size"),
                                                                  LongArgumentType.getLong(ctx, "seed"),
                                                                  DungeonRarity.parse(name)
                                                               );
                                                            } catch (IllegalArgumentException var3) {
                                                               return DungeonMessages.warning(
                                                                  (CommandSourceStack)ctx.getSource(),
                                                                  "UNKNOWN RARITY",
                                                                  "Use common, uncommon, rare, epic or legendary."
                                                               );
                                                            }
                                                         }
                                                      )
                                                )
                                          )
                                    )
                              ))
                           .then(
                              ((LiteralArgumentBuilder)Commands.literal("portal")
                                    .then(
                                       Commands.literal("create")
                                          .executes(
                                             ctx -> {
                                                ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                                String r = DungeonRuntime.portalCreate(p);
                                                return r.startsWith("An animated")
                                                   ? DungeonMessages.notice((CommandSourceStack)ctx.getSource(), "PORTAL CREATED", r)
                                                   : DungeonMessages.warning((CommandSourceStack)ctx.getSource(), "PORTAL UNAVAILABLE", r);
                                             }
                                          )
                                    ))
                                 .then(Commands.literal("remove").executes(ctx -> {
                                    String r = DungeonRuntime.portalRemove(((CommandSourceStack)ctx.getSource()).getServer());
                                    return DungeonMessages.notice((CommandSourceStack)ctx.getSource(), "PORTAL CLEANUP", r);
                                 }))
                           ))
                        .then(Commands.literal("boss").then(Commands.literal("defeat").executes(ctx -> {
                           String r = DungeonRuntime.debugDefeat(((CommandSourceStack)ctx.getSource()).getServer());
                           return DungeonMessages.notice((CommandSourceStack)ctx.getSource(), "GATE OVERRIDE", r);
                        }))))
                     .then(
                        Commands.literal("rescue")
                           .executes(
                              ctx -> {
                                 ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                 String r = DungeonRuntime.rescue(p);
                                 return r.startsWith("Emergency")
                                    ? DungeonMessages.extracted((CommandSourceStack)ctx.getSource())
                                    : DungeonMessages.warning((CommandSourceStack)ctx.getSource(), "NOT INSIDE", r);
                              }
                           )
                     ))
                  .then(
                     Commands.literal("enter")
                        .executes(
                           ctx -> {
                              ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                              String r = DungeonRuntime.enter(p);
                              return r.startsWith("Entered")
                                 ? DungeonMessages.entered((CommandSourceStack)ctx.getSource())
                                 : DungeonMessages.warning((CommandSourceStack)ctx.getSource(), "ENTRY UNAVAILABLE", r);
                           }
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("reset").executes(ctx -> {
                        DungeonRuntime.reset(((CommandSourceStack)ctx.getSource()).getServer());
                        return DungeonMessages.resetting((CommandSourceStack)ctx.getSource());
                     }))
                     .then(
                        Commands.argument("slot", IntegerArgumentType.integer(0, 1023))
                           .executes(
                              ctx -> DungeonMessages.notice(
                                 (CommandSourceStack)ctx.getSource(),
                                 "RESET SLOT",
                                 DungeonRuntime.resetSlot(((CommandSourceStack)ctx.getSource()).getServer(), IntegerArgumentType.getInteger(ctx, "slot"))
                              )
                           )
                     )
               )
         );
   }

   private static int generate(CommandSourceStack source, int size, long seed) {
      return generate(source, size, seed, DungeonRarity.COMMON);
   }

   private static int generate(CommandSourceStack source, int size, long seed, DungeonRarity rarity) {
      String r = DungeonRuntime.generate(source.getServer(), size, seed, rarity);
      return r.equals("Queued generation") ? DungeonMessages.started(source, size, seed, rarity) : DungeonMessages.warning(source, "GENERATION UNAVAILABLE", r);
   }

   private DungeonCommands() {
   }
}
