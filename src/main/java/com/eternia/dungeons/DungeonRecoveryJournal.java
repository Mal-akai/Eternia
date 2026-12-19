package com.eternia.dungeons;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DungeonRecoveryJournal {
   private static final Logger LOG = LoggerFactory.getLogger("EterniaDungeons");
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final String FILE = "eternia-dungeons-recovery.json";
   private static Path loadedPath;
   private static final Map<UUID, DungeonRecoveryJournal.ReturnEntry> RETURNS = new HashMap<>();
   private static final Map<UUID, DungeonRecoveryJournal.GateEntry> GATES = new HashMap<>();
   private static boolean startupRecovered = false;

   private static boolean validLocation(double n) {
      return Double.isFinite(n) && Math.abs(n) < 3.0E7;
   }

   private static String validDimension(String raw) {
      Identifier id = Identifier.parse(raw);
      return id.toString();
   }

   private static void initialize(MinecraftServer server) throws IOException {
      Path path = server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("eternia-dungeons-recovery.json");
      if (!path.equals(loadedPath)) {
         Map<UUID, DungeonRecoveryJournal.ReturnEntry> returns = new HashMap<>();
         Map<UUID, DungeonRecoveryJournal.GateEntry> gates = new HashMap<>();
         if (Files.exists(path)) {
            try {
               if (Files.size(path) > 2000000L) {
                  throw new IllegalStateException("Journal exceeds 2 MB limit");
               }

               JsonObject root = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
               if (root.get("version").getAsInt() != 1) {
                  throw new IllegalStateException("Unknown journal version");
               }

               JsonArray players = root.getAsJsonArray("players");
               JsonArray portals = root.getAsJsonArray("portals");
               if (players == null || portals == null || players.size() > 4096 || portals.size() > 4096) {
                  throw new IllegalStateException("Invalid journal size or schema");
               }

               for (JsonElement el : players) {
                  JsonObject obj = el.getAsJsonObject();
                  UUID id = UUID.fromString(obj.get("uuid").getAsString());
                  String dim = validDimension(obj.get("dimension").getAsString());
                  double x = obj.get("x").getAsDouble();
                  double y = obj.get("y").getAsDouble();
                  double z = obj.get("z").getAsDouble();
                  float yaw = obj.get("yaw").getAsFloat();
                  float pitch = obj.get("pitch").getAsFloat();
                  if (!validLocation(x) || !validLocation(y) || !validLocation(z) || !Float.isFinite(yaw) || !Float.isFinite(pitch)) {
                     throw new IllegalStateException("Invalid return coordinates");
                  }

                  if (returns.putIfAbsent(id, new DungeonRecoveryJournal.ReturnEntry(dim, x, y, z, yaw, pitch)) != null) {
                     throw new IllegalStateException("Duplicate return UUID");
                  }
               }

               for (JsonElement el : portals) {
                  JsonObject objx = el.getAsJsonObject();
                  UUID idx = UUID.fromString(objx.get("uuid").getAsString());
                  String dimx = validDimension(objx.get("dimension").getAsString());
                  int xx = objx.get("x").getAsInt();
                  int yx = objx.get("y").getAsInt();
                  int zx = objx.get("z").getAsInt();
                  if (Math.abs((long)xx) >= 30000000L || Math.abs((long)zx) >= 30000000L || yx < -64 || yx > 1024) {
                     throw new IllegalStateException("Invalid portal coordinates");
                  }

                  if (gates.putIfAbsent(idx, new DungeonRecoveryJournal.GateEntry(dimx, xx, yx, zx)) != null) {
                     throw new IllegalStateException("Duplicate portal UUID");
                  }
               }
            } catch (RuntimeException var20) {
               throw new IOException("Recovery journal is corrupt. Refusing all new key activations; preserve " + path, var20);
            }
         }

         RETURNS.clear();
         RETURNS.putAll(returns);
         GATES.clear();
         GATES.putAll(gates);
         loadedPath = path;
         startupRecovered = false;
      }
   }

   private static void save() throws IOException {
      if (loadedPath == null) {
         throw new IOException("Recovery journal has not been initialized");
      } else {
         Files.createDirectories(loadedPath.getParent());
         JsonObject root = new JsonObject();
         root.addProperty("version", 1);
         JsonArray players = new JsonArray();
         JsonArray portals = new JsonArray();
         RETURNS.entrySet().stream().sorted(Entry.comparingByKey()).forEach(e -> {
            DungeonRecoveryJournal.ReturnEntry p = e.getValue();
            JsonObject r = new JsonObject();
            r.addProperty("uuid", e.getKey().toString());
            r.addProperty("dimension", p.dimension);
            r.addProperty("x", p.x);
            r.addProperty("y", p.y);
            r.addProperty("z", p.z);
            r.addProperty("yaw", p.yaw);
            r.addProperty("pitch", p.pitch);
            players.add(r);
         });
         GATES.entrySet().stream().sorted(Entry.comparingByKey()).forEach(e -> {
            DungeonRecoveryJournal.GateEntry p = e.getValue();
            JsonObject g = new JsonObject();
            g.addProperty("uuid", e.getKey().toString());
            g.addProperty("dimension", p.dimension);
            g.addProperty("x", p.x);
            g.addProperty("y", p.y);
            g.addProperty("z", p.z);
            portals.add(g);
         });
         root.add("players", players);
         root.add("portals", portals);
         Path temp = loadedPath.resolveSibling("eternia-dungeons-recovery.json.tmp");
         Files.writeString(
            temp, GSON.toJson(root) + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE
         );
         if (Files.exists(loadedPath)) {
            Files.copy(loadedPath, loadedPath.resolveSibling("eternia-dungeons-recovery.json.bak"), StandardCopyOption.REPLACE_EXISTING);
         }

         try {
            Files.move(temp, loadedPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (AtomicMoveNotSupportedException var5) {
            Files.move(temp, loadedPath, StandardCopyOption.REPLACE_EXISTING);
         }
      }
   }

   public static synchronized void checkReady(MinecraftServer server) throws IOException {
      initialize(server);
      if (!startupRecovered) {
         recoverOldPortals(server);
      }
   }

   private static void recoverOldPortals(MinecraftServer server) throws IOException {
      Iterator<Entry<UUID, DungeonRecoveryJournal.GateEntry>> iterator = GATES.entrySet().iterator();

      while (iterator.hasNext()) {
         Entry<UUID, DungeonRecoveryJournal.GateEntry> entry = iterator.next();
         DungeonRecoveryJournal.GateEntry gate = entry.getValue();
         ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, Identifier.parse(gate.dimension));
         ServerLevel world = server.getLevel(dimension);
         if (world == null) {
            LOG.error("Cannot recover orphan portal {}: missing dimension {}", entry.getKey(), gate.dimension);
         } else {
            BlockPos pos = new BlockPos(gate.x, gate.y, gate.z);

            for (int y = 0; y < 2; y++) {
               BlockPos part = pos.above(y);
               if (world.getBlockState(part).getBlock() == DungeonBlocks.PORTAL.get()) {
                  world.setBlock(part, Blocks.AIR.defaultBlockState(), 3);
               }
            }

            LOG.warn("Recovered stale dungeon entrance at {} in {}", pos, gate.dimension);
            iterator.remove();
         }
      }

      save();
      startupRecovered = true;
   }

   public static synchronized void recordEntrance(MinecraftServer server, UUID runId, ResourceKey<Level> dim, BlockPos pos) throws IOException {
      checkReady(server);
      DungeonRecoveryJournal.GateEntry previous = GATES.put(
         runId, new DungeonRecoveryJournal.GateEntry(dim.identifier().toString(), pos.getX(), pos.getY(), pos.getZ())
      );

      try {
         save();
      } catch (IOException var6) {
         if (previous == null) {
            GATES.remove(runId);
         } else {
            GATES.put(runId, previous);
         }

         throw var6;
      }
   }

   public static synchronized void removeEntrance(MinecraftServer server, UUID runId) throws IOException {
      checkReady(server);
      DungeonRecoveryJournal.GateEntry old = GATES.remove(runId);
      if (old != null) {
         try {
            save();
         } catch (IOException var4) {
            GATES.put(runId, old);
            throw var4;
         }
      }
   }

   public static synchronized void recordReturn(MinecraftServer server, ServerPlayer player, ResourceKey<Level> dim, Vec3 pos, float yaw, float pitch) throws IOException {
      checkReady(server);
      if (validLocation(pos.x) && validLocation(pos.y) && validLocation(pos.z)) {
         DungeonRecoveryJournal.ReturnEntry previous = RETURNS.put(
            player.getUUID(), new DungeonRecoveryJournal.ReturnEntry(dim.identifier().toString(), pos.x, pos.y, pos.z, yaw, pitch)
         );

         try {
            save();
         } catch (IOException var8) {
            if (previous == null) {
               RETURNS.remove(player.getUUID());
            } else {
               RETURNS.put(player.getUUID(), previous);
            }

            throw var8;
         }
      } else {
         throw new IOException("Invalid player return position");
      }
   }

   public static synchronized void removeReturn(MinecraftServer server, UUID id) throws IOException {
      checkReady(server);
      DungeonRecoveryJournal.ReturnEntry old = RETURNS.remove(id);
      if (old != null) {
         try {
            save();
         } catch (IOException var4) {
            RETURNS.put(id, old);
            throw var4;
         }
      }
   }

   public static synchronized boolean rescueAfterRestart(ServerPlayer player) throws IOException {
      checkReady(player.level().getServer());
      DungeonRecoveryJournal.ReturnEntry p = RETURNS.get(player.getUUID());
      if (p == null) {
         return false;
      } else {
         if (player.level().dimension().equals(DungeonRuntime.DIMENSION)) {
            ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, Identifier.parse(p.dimension));
            ServerLevel destination = player.level().getServer().getLevel(key);
            if (destination == null || destination.dimension().equals(DungeonRuntime.DIMENSION)) {
               destination = player.level().getServer().overworld();
            }

            BlockPos feet = BlockPos.containing(p.x, p.y, p.z);
            boolean safe = destination.dimension().equals(key)
               && destination.getWorldBorder().isWithinBounds(feet)
               && destination.getBlockState(feet).isAir()
               && destination.getBlockState(feet.above()).isAir()
               && !destination.getBlockState(feet.below()).isAir();
            if (safe) {
               player.teleportTo(destination, p.x, p.y, p.z, Set.of(), p.yaw, p.pitch,false);
            } else {
               BlockPos spawn = destination.getRespawnData().pos();
               player.teleportTo(destination, spawn.getX() + 0.5, spawn.getY() + 1, spawn.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(),false);
            }

            LOG.warn("Rescued disconnected dungeon player {} using saved return journal", player.getGameProfile().name());
         }

         removeReturn(player.level().getServer(), player.getUUID());
         return true;
      }
   }

   public static synchronized int pendingPlayers(MinecraftServer server) throws IOException {
      checkReady(server);
      return RETURNS.size();
   }

   public static synchronized int pendingPortals(MinecraftServer server) throws IOException {
      checkReady(server);
      return GATES.size();
   }

   public static synchronized void onStopped() {
      loadedPath = null;
      RETURNS.clear();
      GATES.clear();
      startupRecovered = false;
   }

   private DungeonRecoveryJournal() {
   }

   private record GateEntry(String dimension, int x, int y, int z) {
   }

   private record ReturnEntry(String dimension, double x, double y, double z, float yaw, float pitch) {
   }
}
