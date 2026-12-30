package com.eternia.dungeons;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DungeonV2Balance {
   private static final Logger LOG = LoggerFactory.getLogger("EterniaDungeons");
   private static final String DEFAULTS = "{\n  \"version\": 1,\n  \"ordinary_mob_count_multiplier\": 0.5,\n  \"ordinary_melee_damage_multiplier\": 1.0,\n  \"guardian_melee_damage_multiplier\": 1.0,\n  \"ambush_count_multiplier\": 0.5,\n  \"max_room_mobs\": 26,\n  \"ordinary_ep_by_rarity\": [1000, 5000, 15000, 45000, 125000],\n  \"guardian_ep_by_rarity\": [50000, 125000, 350000, 1000000, 3000000]\n}\n";
   /** What worlds were given before 30 Dec 2026, balanced for another mod: monsters hit 3 and guardians 4 times as hard. */
   private static final String OLD_DEFAULTS = DEFAULTS.replace("\"ordinary_melee_damage_multiplier\": 1.0", "\"ordinary_melee_damage_multiplier\": 3.0")
      .replace("\"guardian_melee_damage_multiplier\": 1.0", "\"guardian_melee_damage_multiplier\": 4.0");
   public static final DungeonV2Balance.Values DEFAULT = new DungeonV2Balance.Values(
      0.5, 1.0, 1.0, 0.5, 26, new double[]{1000.0, 5000.0, 15000.0, 45000.0, 125000.0}, new double[]{50000.0, 125000.0, 350000.0, 1000000.0, 3000000.0}
   );
   private static volatile DungeonV2Balance.Values current = DEFAULT;
   private static Path loadedPath;

   private DungeonV2Balance() {
   }

   private static Path file(MinecraftServer server) {
      return server.getWorldPath(LevelResource.ROOT).resolve("serverconfig").resolve("eternia-dungeons").resolve("balance.json");
   }

   private static double number(JsonObject json, String name, double fallback, double min, double max) {
      double value = json.has(name) ? json.get(name).getAsDouble() : fallback;
      if (Double.isFinite(value) && !(value < min) && !(value > max)) {
         return value;
      } else {
         throw new IllegalArgumentException(name + " must be between " + min + " and " + max);
      }
   }

   private static double[] epArray(JsonObject o, String name, double[] fallback) {
      if (!o.has(name)) {
         return (double[])fallback.clone();
      } else {
         JsonArray arr = o.getAsJsonArray(name);
         if (arr.size() != 5) {
            throw new IllegalArgumentException(name + " needs exactly 5 rarity values");
         } else {
            double[] out = new double[5];

            for (int i = 0; i < 5; i++) {
               double n = arr.get(i).getAsDouble();
               if (!Double.isFinite(n) || n < 0.0 || n > 1.0E8) {
                  throw new IllegalArgumentException(name + " contains invalid value");
               }

               out[i] = n;
            }

            return out;
         }
      }
   }

   public static DungeonV2Balance.Values current() {
      return current;
   }

   public static synchronized void ensureLoaded(MinecraftServer server) throws IOException {
      if (!file(server).equals(loadedPath)) {
         reload(server);
      }
   }

   public static synchronized DungeonV2Balance.Values reload(MinecraftServer server) throws IOException {
      Path path = file(server);
      Files.createDirectories(path.getParent());
      if (!Files.exists(path)) {
         Files.writeString(
            path,
            DEFAULTS,
            StandardCharsets.UTF_8,
            StandardOpenOption.CREATE_NEW
         );
      }

      // Nobody changed this file by hand, so the new balance reaches old worlds too.
      if (!Files.isSymbolicLink(path) && Files.isRegularFile(path) && Files.size(path) <= 8192L
         && Files.readString(path, StandardCharsets.UTF_8).equals(OLD_DEFAULTS)) {
         Files.writeString(path, DEFAULTS, StandardCharsets.UTF_8);
      }

      if (!Files.isSymbolicLink(path) && Files.isRegularFile(path) && Files.size(path) <= 8192L) {
         DungeonV2Balance.Values next;
         try {
            JsonObject o = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
            int version = o.has("version") ? o.get("version").getAsInt() : 1;
            if (version != 1) {
               throw new IllegalArgumentException("Unsupported version: " + version);
            }

            next = new DungeonV2Balance.Values(
               number(o, "ordinary_mob_count_multiplier", 0.5, 0.1, 2.0),
               number(o, "ordinary_melee_damage_multiplier", 1.0, 0.1, 12.0),
               number(o, "guardian_melee_damage_multiplier", 1.0, 0.1, 15.0),
               number(o, "ambush_count_multiplier", 0.5, 0.1, 2.0),
               (int)number(o, "max_room_mobs", 26.0, 1.0, 40.0),
               epArray(o, "ordinary_ep_by_rarity", DEFAULT.ordinaryEP()),
               epArray(o, "guardian_ep_by_rarity", DEFAULT.guardianEP())
            );
         } catch (RuntimeException var5) {
            throw new IOException("Invalid dungeon balance JSON; previous valid balance kept", var5);
         }

         current = next;
         loadedPath = path;
         LOG.info("Loaded v2 balance: regular count={} damage={}x, guardian={}x", new Object[]{next.mobCount(), next.ordinaryMelee(), next.guardianMelee()});
         return next;
      } else {
         throw new IOException("Invalid balance file path/size: " + path);
      }
   }

   public static synchronized void reset() {
      loadedPath = null;
      current = DEFAULT;
   }

   public record Values(double mobCount, double ordinaryMelee, double guardianMelee, double ambushCount, int roomCap, double[] ordinaryEP, double[] guardianEP) {
      public double ordinaryEp(int rarity) {
         return this.ordinaryEP[Math.max(0, Math.min(rarity, this.ordinaryEP.length - 1))];
      }

      public double guardianEp(int rarity) {
         return this.guardianEP[Math.max(0, Math.min(rarity, this.guardianEP.length - 1))];
      }
   }
}
