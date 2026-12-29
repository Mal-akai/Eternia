package com.eternia.dungeons;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DungeonClearLedger {
   private static final Logger LOG = LoggerFactory.getLogger("EterniaDungeons");
   private static final String FILE = "eternia-dungeons-clears.json";
   private static final Map<UUID, DungeonClearLedger.Entry> ENTRIES = new HashMap<>();
   private static Path loadedPath;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

   private static void load(MinecraftServer server) throws IOException {
      Path path = server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("eternia-dungeons-clears.json");
      if (!path.equals(loadedPath)) {
         Map<UUID, DungeonClearLedger.Entry> next = new HashMap<>();
         if (Files.exists(path)) {
            try {
               JsonObject root = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
               if (root.get("version").getAsInt() != 1) {
                  throw new IllegalStateException("Unknown clear ledger version");
               }

               JsonArray players = root.getAsJsonArray("players");
               if (players == null) {
                  throw new IllegalStateException("Missing players array");
               }

               for (JsonElement element : players) {
                  JsonObject item = element.getAsJsonObject();
                  UUID id = UUID.fromString(item.get("uuid").getAsString());
                  String name = item.get("name").getAsString();
                  if (name.isBlank() || name.length() > 64) {
                     throw new IllegalStateException("Invalid player name");
                  }

                  DungeonClearLedger.Entry row = new DungeonClearLedger.Entry(id, name);
                  JsonObject values = item.getAsJsonObject("clears");
                  if (values == null) {
                     throw new IllegalStateException("Missing counters for " + id);
                  }

                  for (DungeonRarity tier : DungeonRarity.values()) {
                     JsonElement number = values.get(tier.name().toLowerCase(Locale.ROOT));
                     if (number == null) {
                        throw new IllegalStateException("Missing rarity for " + id);
                     }

                     int count = number.getAsInt();
                     if (count < 0) {
                        throw new IllegalStateException("Negative clear count for " + id);
                     }

                     row.clears[tier.ordinal()] = count;
                  }

                  if (next.putIfAbsent(id, row) != null) {
                     throw new IllegalStateException("Duplicate player UUID");
                  }
               }
            } catch (RuntimeException var18) {
               throw new IOException("Clear ledger corrupt; refusing to overwrite " + path, var18);
            }
         }

         ENTRIES.clear();
         ENTRIES.putAll(next);
         loadedPath = path;
      }
   }

   private static void save() throws IOException {
      if (loadedPath == null) {
         throw new IOException("Clear ledger has not been loaded");
      } else {
         Files.createDirectories(loadedPath.getParent());
         JsonObject root = new JsonObject();
         root.addProperty("version", 1);
         JsonArray rows = new JsonArray();
         List<DungeonClearLedger.Entry> all = new ArrayList<>(ENTRIES.values());
         all.sort(Comparator.comparing(row -> row.id.toString()));

         for (DungeonClearLedger.Entry r : all) {
            JsonObject obj = new JsonObject();
            obj.addProperty("uuid", r.id.toString());
            obj.addProperty("name", r.name);
            JsonObject counts = new JsonObject();

            for (DungeonRarity tier : DungeonRarity.values()) {
               counts.addProperty(tier.name().toLowerCase(Locale.ROOT), r.clears[tier.ordinal()]);
            }

            obj.add("clears", counts);
            rows.add(obj);
         }

         root.add("players", rows);
         Path temp = loadedPath.resolveSibling("eternia-dungeons-clears.json.tmp");
         Files.writeString(
            temp, GSON.toJson(root) + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE
         );
         if (Files.exists(loadedPath)) {
            Files.copy(loadedPath, loadedPath.resolveSibling("eternia-dungeons-clears.json.bak"), StandardCopyOption.REPLACE_EXISTING);
         }

         try {
            Files.move(temp, loadedPath, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
         } catch (AtomicMoveNotSupportedException var11) {
            Files.move(temp, loadedPath, StandardCopyOption.REPLACE_EXISTING);
         }
      }
   }

   /** How many dungeons of this rarity or better a player has cleared; 0 if the ledger can't be read. */
   public static synchronized int clears(MinecraftServer server, UUID player, int from) {
      try {
         load(server);
      } catch (IOException e) {
         return 0;
      }
      DungeonClearLedger.Entry row = ENTRIES.get(player);
      int n = 0;
      if (row != null) for (int i = from; i < row.clears.length; i++) n += row.clears[i];
      return n;
   }

   public static synchronized int record(MinecraftServer server, ServerPlayer player, DungeonRarity tier) throws IOException {
      load(server);
      UUID id = player.getUUID();
      String name = player.getGameProfile().name();
      DungeonClearLedger.Entry row = ENTRIES.get(id);
      if (row == null) {
         row = new DungeonClearLedger.Entry(id, name);
         ENTRIES.put(id, row);
      } else {
         row.name = name;
      }

      if (row.clears[tier.ordinal()] == Integer.MAX_VALUE) {
         throw new IOException("Clear counter at maximum");
      } else {
         row.clears[tier.ordinal()]++;

         try {
            save();
         } catch (IOException var7) {
            row.clears[tier.ordinal()]--;
            throw var7;
         }

         LOG.info("Recorded {} clear for {} ({})", new Object[]{tier.name(), name, id});
         return row.clears[tier.ordinal()];
      }
   }

   public static synchronized int showOwn(CommandSourceStack src) {
      try {
         ServerPlayer player = src.getPlayerOrException();
         return show(src, player.getUUID(), player.getGameProfile().name());
      } catch (CommandSyntaxException var2) {
         return DungeonMessages.warning(src, "PLAYER REQUIRED", "Console: use /dungeon clears <player>.");
      }
   }

   public static synchronized int showByName(CommandSourceStack source, String name) {
      try {
         load(source.getServer());

         for (DungeonClearLedger.Entry r : ENTRIES.values()) {
            if (r.name.equalsIgnoreCase(name)) {
               return showEntry(source, r);
            }
         }

         return DungeonMessages.warning(source, "NO RECORD", "No dungeon clears recorded for " + name + ".");
      } catch (IOException var4) {
         return unavailable(source, var4);
      }
   }

   private static int show(CommandSourceStack src, UUID playerId, String defaultName) {
      try {
         load(src.getServer());
         DungeonClearLedger.Entry found = ENTRIES.get(playerId);
         return showEntry(src, found == null ? new DungeonClearLedger.Entry(playerId, defaultName) : found);
      } catch (IOException var4) {
         return unavailable(src, var4);
      }
   }

   private static int showEntry(CommandSourceStack source, DungeonClearLedger.Entry r) {
      MutableComponent msg = Component.literal("✦ ETERNIA  /  DUNGEON CLEARS")
         .withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD})
         .append(Component.literal("\n  Adventurer  " + r.name).withStyle(ChatFormatting.WHITE));

      for (DungeonRarity tier : DungeonRarity.values()) {
         msg.append(
            Component.literal("\n  " + (tier == DungeonRarity.LEGENDARY ? "Labyrinths" : tier.displayName) + "  " + r.clears[tier.ordinal()])
               .withStyle(tier.color)
         );
      }

      msg.append(Component.literal("\n  Total  " + r.total()).withStyle(new ChatFormatting[]{ChatFormatting.AQUA, ChatFormatting.BOLD}));
      source.sendSuccess(() -> msg, false);
      return 1;
   }

   public static synchronized int leaderboard(CommandSourceStack source, String filter) {
      try {
         load(source.getServer());
         DungeonRarity tier = null;
         if (!filter.equalsIgnoreCase("total")) {
            try {
               tier = DungeonRarity.parse(filter);
            } catch (IllegalArgumentException var12) {
               return DungeonMessages.warning(source, "UNKNOWN RARITY", "Use total, common, uncommon, rare, epic or legendary.");
            }
         }

         DungeonRarity selected = tier;
         List<DungeonClearLedger.Entry> rows = new ArrayList<>(ENTRIES.values());
         rows.sort(
            Comparator.<DungeonClearLedger.Entry>comparingInt(row -> selected == null ? row.total() : row.clears[selected.ordinal()])
               .reversed()
               .thenComparing(row -> row.name.toLowerCase(Locale.ROOT))
         );
         String title = selected == null
            ? "ALL RARITIES"
            : (selected == DungeonRarity.LEGENDARY ? "LEGENDARY LABYRINTHS" : selected.displayName.toUpperCase(Locale.ROOT));
         MutableComponent message = Component.literal("✦ ETERNIA  /  " + title + " LEADERBOARD")
            .withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD});
         int count = 0;

         for (DungeonClearLedger.Entry r : rows) {
            int amount = selected == null ? r.total() : r.clears[selected.ordinal()];
            if (amount > 0) {
               if (++count > 10) {
                  break;
               }

               ChatFormatting color = count == 1
                  ? ChatFormatting.GOLD
                  : (count == 2 ? ChatFormatting.AQUA : (count == 3 ? ChatFormatting.YELLOW : ChatFormatting.GRAY));
               message.append(Component.literal("\n  #" + count + "  " + r.name + "  —  " + amount).withStyle(color));
            }
         }

         if (count == 0) {
            message.append(Component.literal("\n  No successful clears recorded yet.").withStyle(ChatFormatting.GRAY));
         }

         source.sendSuccess(() -> message, false);
         return 1;
      } catch (IOException var13) {
         return unavailable(source, var13);
      }
   }

   private static int unavailable(CommandSourceStack source, IOException error) {
      LOG.error("Unable to load or save dungeon clear ledger", error);
      return DungeonMessages.error(source, "RECORDS UNAVAILABLE", "Statistics couldn't be read safely. Check server logs.");
   }

   public static synchronized void onServerStopped() {
      loadedPath = null;
      ENTRIES.clear();
   }

   private DungeonClearLedger() {
   }

   private static final class Entry {
      final UUID id;
      String name;
      final int[] clears = new int[DungeonRarity.values().length];

      Entry(UUID id, String name) {
         this.id = id;
         this.name = name;
      }

      int total() {
         int n = 0;

         for (int c : this.clears) {
            n += c;
         }

         return n;
      }
   }
}
