package com.eternia.dungeons;

import eternia.text.Voice;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

public final class DungeonMessages {
   private DungeonMessages() {
   }

   private static MutableComponent header(String action, ChatFormatting accent) {
      return Component.empty()
         .append(Component.literal("◆ ").withStyle(ChatFormatting.GOLD))
         .append(Component.literal("ETERNIA").withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD}))
         .append(Component.literal("  /  ").withStyle(ChatFormatting.DARK_GRAY))
         .append(Component.literal("DUNGEONS").withStyle(new ChatFormatting[]{ChatFormatting.DARK_AQUA, ChatFormatting.BOLD}))
         .append(Component.literal("   •   ").withStyle(ChatFormatting.DARK_GRAY))
         .append(Component.literal(action).withStyle(new ChatFormatting[]{accent, ChatFormatting.BOLD}));
   }

   private static MutableComponent line(String label, String value, ChatFormatting accent) {
      return Component.empty()
         .append(Component.literal("\n  " + label + "  ").withStyle(ChatFormatting.GRAY))
         .append(Component.literal(value).withStyle(accent));
   }

   private static MutableComponent hint(String message) {
      return Component.literal("\n  " + message).withStyle(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.ITALIC});
   }

   private static int send(CommandSourceStack source, MutableComponent component, int result) {
      source.sendSuccess(() -> component, false);
      return result;
   }

   public static void playerNotice(ServerPlayer player, String title, String detail, ChatFormatting accent) {
      (accent == ChatFormatting.RED ? Voice.DANGER : accent == ChatFormatting.GOLD ? Voice.COIN : Voice.GUILD).say(title, detail).to(player);
   }

   public static int started(CommandSourceStack source, int size, long seed, DungeonRarity rarity) {
      MutableComponent component = header("GENERATING", ChatFormatting.AQUA)
         .append(line("Layout", size + " × " + size + "  •  " + size * size * rarity.floors() + " chambers", ChatFormatting.WHITE))
         .append(line("Seed", Long.toString(seed), ChatFormatting.AQUA))
         .append(line("Rarity", rarity.displayName, rarity.color))
         .append(hint("Use /edungeon status to check progress."));
      return send(source, component, 1);
   }

   public static int status(CommandSourceStack source, DungeonSession.Snapshot snapshot) {
      if (snapshot == null) {
         return notice(source, "NO ACTIVE DUNGEONS", "Use a dungeon key to create a run.");
      } else {
         DungeonSession.Phase phase = snapshot.phase();
         ChatFormatting color = phase == DungeonSession.Phase.READY
            ? ChatFormatting.GREEN
            : (phase == DungeonSession.Phase.IDLE ? ChatFormatting.GRAY : ChatFormatting.YELLOW);

         String phaseName = switch (phase) {
            case IDLE -> "IDLE";
            case CLEARING_FOR_GENERATION -> "PREPARING";
            case BUILDING -> "BUILDING";
            case READY -> "READY";
            case CLEARING_FOR_RESET -> "RESETTING";
         };
         MutableComponent message = header("STATUS", ChatFormatting.AQUA).append(line("Dungeon", phaseName, color));
         if (phase != DungeonSession.Phase.IDLE) {
            message.append(line("Rarity", snapshot.rarityName(), ChatFormatting.AQUA))
               .append(line("Rooms", Integer.toString(snapshot.rooms()), ChatFormatting.WHITE))
               .append(line("Floors", Integer.toString(snapshot.floors()), ChatFormatting.AQUA))
               .append(line("Theme", snapshot.theme(), ChatFormatting.WHITE))
               .append(line("Seed", snapshot.seed() == null ? "—" : Long.toString(snapshot.seed()), ChatFormatting.AQUA))
               .append(line("Inside", Integer.toString(snapshot.players()), ChatFormatting.WHITE))
               .append(line("Sanctuary", snapshot.safeRoom(), ChatFormatting.AQUA))
               .append(line("Fork rooms", snapshot.forks(), ChatFormatting.WHITE))
               .append(line("Collapse", snapshot.bossDefeated() ? snapshot.remainingSeconds() + " seconds remaining" : "Not started", ChatFormatting.YELLOW))
               .append(line("Loot chests", Integer.toString(snapshot.chests()), ChatFormatting.GOLD))
               .append(
                  line(
                     "Boss",
                     snapshot.bossDefeated() ? "DEFEATED / EXIT OPEN" : (snapshot.bossSpawned() ? snapshot.bossName() + " (ACTIVE)" : "AWAITING PARTY"),
                     ChatFormatting.WHITE
                  )
               )
               .append(line("World portal", snapshot.worldPortal() ? "ACTIVE" : "NOT CREATED", ChatFormatting.WHITE));
            if (phase != DungeonSession.Phase.READY) {
               message.append(line("Block checks", Integer.toString(snapshot.checkedBlocks()), ChatFormatting.GRAY));
            }
         } else {
            message.append(hint("No active dungeon. Use /edungeon generate to begin."));
         }

         return send(source, message, 1);
      }
   }

   public static int entered(CommandSourceStack source) {
      return send(
         source,
         header("DUNGEON ENTERED", ChatFormatting.GREEN)
            .append(line("Status", "You are inside the test dungeon.", ChatFormatting.WHITE))
            .append(hint("Find the sanctuary exit or defeat the guardian to unlock extraction.")),
         1
      );
   }

   public static int extracted(CommandSourceStack source) {
      return send(
         source, header("EXTRACTION COMPLETE", ChatFormatting.GREEN).append(line("Status", "Returned safely from the dungeon.", ChatFormatting.WHITE)), 1
      );
   }

   public static int resetting(CommandSourceStack source) {
      return send(
         source,
         header("RESET QUEUED", ChatFormatting.YELLOW)
            .append(line("Status", "Clearing the dungeon slot.", ChatFormatting.WHITE))
            .append(hint("Wait for IDLE before generating another run.")),
         1
      );
   }

   public static int notice(CommandSourceStack source, String title, String detail) {
      return send(source, header(title, ChatFormatting.AQUA).append(line("Info", detail, ChatFormatting.WHITE)), 1);
   }

   public static int warning(CommandSourceStack source, String title, String detail) {
      return send(source, header(title, ChatFormatting.YELLOW).append(line("Notice", detail, ChatFormatting.WHITE)), 0);
   }

   public static int error(CommandSourceStack source, String title, String detail) {
      return send(source, header(title, ChatFormatting.RED).append(line("Error", detail, ChatFormatting.RED)), 0);
   }
}
