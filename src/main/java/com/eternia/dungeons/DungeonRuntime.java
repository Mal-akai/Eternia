package com.eternia.dungeons;

import com.eternia.dungeons.layout.DungeonSlotAllocator;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent.Detonate;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.LoggerFactory;

public final class DungeonRuntime {
   public static final ResourceKey<Level> DIMENSION = DungeonSession.DIMENSION;
   private static final ResourceKey<Level> LEGACY_DIMENSION = ResourceKey.create(
      Registries.DIMENSION, Identifier.fromNamespaceAndPath("eternia_dungeons", "labyrinth")
   );
   /** A dungeon world: whatever is left in it is gone when the run ends. */
   public static boolean passing(ResourceKey<Level> dimension) { return dimension.equals(DIMENSION) || dimension.equals(LEGACY_DIMENSION); }
   public static final int MAX_CONCURRENT = 3;
   private static final int TOTAL_BLOCK_BUDGET = 1600;
   private static final int GLOBAL_MONSTER_CAP = 210;
   private static final Map<UUID, DungeonSession> RUNS = new LinkedHashMap<>();
   private static boolean recoveryErrorReported = false;

   public static int remainingGlobalMobBudget() {
      int count = 0;

      for (DungeonSession r : RUNS.values()) {
         count += r.activeMobCount();
      }

      return Math.max(0, 210 - count);
   }

   public static int activeCount() {
      return (int)RUNS.values().stream().filter(DungeonSession::active).count();
   }

   public static int trackedCount() {
      return RUNS.size();
   }

   public static boolean active() {
      return activeCount() > 0;
   }

   public static Collection<DungeonSession> runs() {
      return Collections.unmodifiableCollection(RUNS.values());
   }

   public static DungeonSession byId(UUID id) {
      return RUNS.get(id);
   }

   public static DungeonSession at(BlockPos pos) {
      for (DungeonSession run : RUNS.values()) {
         if (run.contains(pos) && run.active()) {
            return run;
         }
      }

      return null;
   }

   public static DungeonSession ownerRun(UUID playerId) {
      DungeonSession mostRecent = null;

      for (DungeonSession r : RUNS.values()) {
         if (r.active() && r.owner.equals(playerId)) {
            mostRecent = r;
         }
      }

      return mostRecent;
   }

   private static DungeonSession lookup(ServerPlayer p) {
      if (p.level().dimension().equals(DIMENSION)) {
         return at(p.blockPosition());
      } else {
         for (DungeonSession r : RUNS.values()) {
            if (r.hasPlayer(p.getUUID())) {
               return r;
            }
         }

         return null;
      }
   }

   public static String openKey(ServerPlayer player, int size, long seed, DungeonRarity rarity, String themeId) {
      if (!DungeonKeyRules.validSize(rarity.ordinal(), size)) {
         return "Dungeon key data is invalid; size outside its allowed rarity range.";
      } else {
         try {
            DungeonV2Balance.ensureLoaded(player.level().getServer());
         } catch (IOException var14) {
            return "Dungeon balance JSON invalid. Ask an admin to fix it or run /edungeon balance reload.";
         }

         try {
            DungeonRecoveryJournal.checkReady(player.level().getServer());
         } catch (IOException var13) {
            return "Dungeon recovery data is unavailable. Ask an admin to check server logs.";
         }

         try {
            DungeonRoomLibrary.ensureLoaded(player.level().getServer());
            DungeonContent.ensureLoaded(player.level().getServer());
         } catch (IOException var12) {
            org.slf4j.LoggerFactory.getLogger("EterniaDungeons").error("Dungeon themes or rooms could not be read", var12);
            return "Dungeon content validation failed. Ask an admin to run /edungeon rooms reload and check the log.";
         }

         if (activeCount() >= 3) {
            return "All three instances are occupied. Try later.";
         } else {
            String placement = DungeonPortal.placementProblem(player);
            if (placement != null) {
               return placement;
            } else if (player.level().dimension().equals(DIMENSION)) {
               return "Leave the dungeon before opening another.";
            } else {
               if (themeId != null) {
                  try {
                     DungeonContent.Theme theme = DungeonContent.resolve(player.level().getServer(), themeId);
                     if (theme == null || !theme.availableFor(rarity)) {
                        return "Dungeon key theme is unavailable for this rarity. Restore its original JSON.";
                     }
                  } catch (IOException var15) {
                     return "Dungeon theme configuration is invalid.";
                  }
               }

               BlockPos proposedGate = player.blockPosition().relative(player.getDirection(), 5);

               for (DungeonSession existing : RUNS.values()) {
                  DungeonPortal.Gate gate = existing.portal.active();
                  if (existing.active() && gate != null && gate.dimension().equals(player.level().dimension()) && gate.center().distSqr(proposedGate) < 144.0) {
                     return "Move at least 12 blocks from an existing dungeon portal.";
                  }
               }

               DungeonSession newRun;
               try {
                  DungeonSlotAllocator.Slot slot = DungeonLeaseLedger.reserve(player.level().getServer());
                  newRun = new DungeonSession(player.getUUID(), slot, rarity);
               } catch (Exception var11) {
                  return "Could not reserve an isolated dungeon slot: " + var11.getMessage();
               }

               String started = newRun.generate(player.level().getServer(), size, seed, rarity, themeId);
               if (!"Queued generation".equals(started)) {
                  return started;
               } else {
                  RUNS.put(newRun.id, newRun);
                  String portal = newRun.portal.create(player);
                  if (!portal.startsWith("An animated")) {
                     newRun.reset(player.level().getServer());
                     return portal;
                  } else {
                     newRun.watchGeneration(player);
                     return "Queued generation";
                  }
               }
            }
         }
      }
   }

   public static String openKey(ServerPlayer player, int size, long seed, DungeonRarity rarity) {
      return openKey(player, size, seed, rarity, null);
   }

   public static String generate(MinecraftServer server, int size, long seed, DungeonRarity rarity) {
      try {
         DungeonV2Balance.ensureLoaded(server);
      } catch (IOException var11) {
         return "Dungeon balance JSON invalid: " + var11.getMessage();
      }

      try {
         DungeonRecoveryJournal.checkReady(server);
      } catch (IOException var10) {
         return "Dungeon recovery journal unavailable: " + var10.getMessage();
      }

      try {
         DungeonRoomLibrary.ensureLoaded(server);
         DungeonContent.ensureLoaded(server);
      } catch (IOException var9) {
         org.slf4j.LoggerFactory.getLogger("EterniaDungeons").error("Dungeon themes or rooms could not be read", var9);
         return "Dungeon content validation failed; see server log before starting new runs.";
      }

      if (activeCount() >= 3) {
         return "All three instances are occupied.";
      } else {
         try {
            DungeonSlotAllocator.Slot slot = DungeonLeaseLedger.reserve(server);
            DungeonSession run = new DungeonSession(new UUID(0L, 0L), slot, rarity);
            String result = run.generate(server, size, seed, rarity);
            if ("Queued generation".equals(result)) {
               RUNS.put(run.id, run);
            }

            return result;
         } catch (Exception var8) {
            return "Slot reservation failed: " + var8.getMessage();
         }
      }
   }

   public static String generate(MinecraftServer server, int size, long seed) {
      return generate(server, size, seed, DungeonRarity.COMMON);
   }

   public static String portalCreate(ServerPlayer player) {
      DungeonSession run = ownerRun(player.getUUID());
      if (run == null) {
         for (DungeonSession candidate : RUNS.values()) {
            if (candidate.active() && candidate.portal.active() == null) {
               run = candidate;
               break;
            }
         }
      }

      return run == null ? "No dungeon needs an entrance portal." : run.portal.create(player);
   }

   public static String portalRemove(MinecraftServer server) {
      int removed = 0;

      for (DungeonSession run : RUNS.values()) {
         if (run.portal.active() != null) {
            run.portal.remove(server);
            removed++;
         }
      }

      return "Removed " + removed + " dungeon entrances.";
   }

   public static DungeonSession.Snapshot snapshot(int slotIndex) {
      for (DungeonSession r : RUNS.values()) {
         if (r.slotIndex == slotIndex && r.active()) {
            return r.snapshot();
         }
      }

      return null;
   }

   public static DungeonSession.Snapshot snapshot() {
      for (DungeonSession r : RUNS.values()) {
         if (r.active()) {
            return r.snapshot();
         }
      }

      return null;
   }

   public static String objectives(ServerPlayer player) {
      DungeonSession run = lookup(player);
      return run == null ? "No active dungeon objectives for this player." : run.objectiveStatus();
   }

   public static String list() {
      StringBuilder out = new StringBuilder("Active dungeon sessions: " + activeCount() + "/3");

      for (DungeonSession r : RUNS.values()) {
         if (r.active()) {
            DungeonSession.Snapshot s = r.snapshot();
            out.append("\n#")
               .append(r.slotIndex)
               .append(" ")
               .append(r.id.toString(), 0, 8)
               .append(" ")
               .append(s.rarityName())
               .append(" ")
               .append(s.phase())
               .append(" [")
               .append(r.originX)
               .append(",")
               .append(r.originZ)
               .append("]");
         }
      }

      return out.toString();
   }

   public static String enter(ServerPlayer player) {
      DungeonSession run = ownerRun(player.getUUID());
      if (run == null) {
         for (DungeonSession candidate : RUNS.values()) {
            if (candidate.ready()) {
               if (run != null) {
                  return "Several dungeons exist. Enter through the correct world portal.";
               }

               run = candidate;
            }
         }
      }

      return run == null ? "No ready dungeon" : run.enter(player);
   }

   public static String rescue(ServerPlayer player) {
      DungeonSession r = lookup(player);
      if (r != null) {
         return r.rescue(player);
      } else if (!player.level().dimension().equals(DIMENSION) && !player.level().dimension().equals(LEGACY_DIMENSION)) {
         return "Not inside a dungeon";
      } else {
         sendToWorldSpawn(player);
         return "Emergency extraction completed";
      }
   }

   public static String debugDefeatSlot(MinecraftServer server, int slotIndex) {
      for (DungeonSession r : RUNS.values()) {
         if (r.slotIndex == slotIndex) {
            return r.debugDefeat(server);
         }
      }

      return "No active dungeon in slot " + slotIndex;
   }

   public static String debugDefeat(MinecraftServer server) {
      for (DungeonSession r : RUNS.values()) {
         if (r.ready()) {
            return r.debugDefeat(server);
         }
      }

      return "No ready dungeon";
   }

   public static String resetSlot(MinecraftServer server, int slotIndex) {
      for (DungeonSession r : RUNS.values()) {
         if (r.slotIndex == slotIndex && r.active()) {
            return r.reset(server);
         }
      }

      return "No active dungeon in slot " + slotIndex;
   }

   public static String reset(MinecraftServer server) {
      int count = 0;

      for (DungeonSession r : RUNS.values()) {
         if (r.active()) {
            r.reset(server);
            count++;
         }
      }

      return "Reset queued for " + count + " sessions";
   }

   public static DungeonRarity rarity(BlockPos pos) {
      DungeonSession s = at(pos);
      return s == null ? DungeonRarity.COMMON : s.rarity();
   }

   public static long seed(BlockPos pos) {
      DungeonSession s = at(pos);
      return s == null ? 0L : s.seed();
   }

   public static boolean mayRegrowCrystal(ServerLevel level, BlockPos pos) {
      DungeonSession s = at(pos);
      return s != null && s.mayRegrowCrystal(level, pos);
   }

   public static void registerCrystalGrowth(BlockPos node, BlockPos crystal) {
      DungeonSession s = at(node);
      if (s != null) {
         s.registerCrystalGrowth(node, crystal);
      }
   }

   public static boolean consumeOreCrystal(BlockPos pos) {
      DungeonSession s = at(pos);
      return s != null && s.consumeOreCrystal(pos);
   }

   public static void tick(Post event) {
      MinecraftServer server = event.getServer();

      try {
         DungeonRecoveryJournal.checkReady(server);
         recoveryErrorReported = false;
      } catch (IOException var9) {
         if (!recoveryErrorReported) {
            LoggerFactory.getLogger("EterniaDungeons").error("Dungeon recovery journal unusable; new keys disabled until repaired", var9);
            recoveryErrorReported = true;
         }
      }

      int building = Math.max(1, (int)RUNS.values().stream().filter(DungeonSession::building).count());
      int perRun = Math.max(100, 1600 / building);

      for (DungeonSession run : new ArrayList<>(RUNS.values())) {
         run.tick(server, perRun);
      }

      RUNS.values().removeIf(DungeonSession::canForget);

      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         if (player.level().dimension().equals(DIMENSION) || player.level().dimension().equals(LEGACY_DIMENSION)) {
            DungeonSession run = at(player.blockPosition());
            if (run == null || !run.hasPlayer(player.getUUID())) {
               try {
                  if (!DungeonRecoveryJournal.rescueAfterRestart(player)) {
                     sendToWorldSpawn(player);
                  }
               } catch (IOException var8) {
                  sendToWorldSpawn(player);
               }

               PacketDistributor.sendToPlayer(player, new DungeonHudPayload(false, 0, 0, 1, 0, 0, false), new CustomPacketPayload[0]);
            }
         }
      }
   }

   private static void sendToWorldSpawn(ServerPlayer p) {
      ServerLevel world = p.level().getServer().overworld();
      BlockPos pos = world.getRespawnData().pos();
      p.teleportTo(world, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, Set.of(), p.getYRot(), p.getXRot(),false);
   }

   public static void onDeath(LivingDeathEvent event) {
      for (DungeonSession run : RUNS.values()) {
         run.onDeath(event);
      }
   }

   public static void onDrops(LivingDropsEvent event) {
      if (event.getEntity().entityTags().contains("eternia_dungeons_summoned")) {
         for (DungeonSession run : RUNS.values()) {
            if (run.active() && run.suppressNativeBossDrops(event.getEntity())) {
               event.getDrops().clear();
               return;
            }
         }
      }
   }

   public static void onLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         DungeonSession run = lookup(player);
         if (run != null) {
            run.onLogin(event);
         } else if (!player.level().dimension().equals(DIMENSION) && !player.level().dimension().equals(LEGACY_DIMENSION)) {
            try {
               DungeonRecoveryJournal.rescueAfterRestart(player);
            } catch (IOException var4) {
            }
         } else {
            try {
               if (!DungeonRecoveryJournal.rescueAfterRestart(player)) {
                  sendToWorldSpawn(player);
               }
            } catch (IOException var5) {
               sendToWorldSpawn(player);
            }
         }
      }
   }

   public static void onRespawn(PlayerRespawnEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         for (DungeonSession run : RUNS.values()) {
            if (run.hasPlayer(player.getUUID())) {
               run.onRespawn(event);
            }
         }
      }
   }

   public static void onBreak(BreakBlockEvent event) {
      if (event.getState().getBlock() == DungeonBlocks.PORTAL.get()) {
         event.setCanceled(true);
      } else if (event.getLevel() instanceof ServerLevel level && level.dimension().equals(DIMENSION)) {
         if (event.getState().getBlock() != DungeonBlocks.ORE_CRYSTAL.get() && event.getState().getBlock() != Blocks.COBWEB) {
            event.setCanceled(true);
         }
      }
   }

   public static void onPlace(EntityPlaceEvent event) {
      if (event.getLevel() instanceof ServerLevel level && level.dimension().equals(DIMENSION) && event.getEntity() instanceof Player) {
         event.setCanceled(true);
      }
   }

   public static void onExplosion(Detonate event) {
      if (event.getLevel() instanceof ServerLevel level && level.dimension().equals(DIMENSION)) {
         event.getAffectedBlocks().clear();
      }
   }

   public static void onEntityTravel(EntityTravelToDimensionEvent event) {
      if (event.getEntity().entityTags().contains("eternia_dungeons_summoned") && !event.getDimension().equals(DIMENSION)) {
         event.setCanceled(true);
      }
   }

   public static void onEntityJoin(EntityJoinLevelEvent event) {
      Entity entity = event.getEntity();
      if (entity.entityTags().contains("eternia_dungeons_summoned")
         && !(event.getLevel() instanceof ServerLevel level && level.dimension().equals(DIMENSION) && at(entity.blockPosition()) != null)) {
         event.setCanceled(true);
      }

      if (event.getLevel() instanceof ServerLevel level
         && level.dimension().equals(DIMENSION)
         && entity instanceof ItemEntity
         && at(entity.blockPosition()) == null) {
         event.setCanceled(true);
      }
   }

   public static void onServerStopped(ServerStoppedEvent event) {
      RUNS.clear();
      DungeonClearLedger.onServerStopped();
      DungeonRecoveryJournal.onStopped();
      DungeonContent.onStopped();
      DungeonRoomLibrary.onStopped();
      DungeonV2Balance.reset();
      recoveryErrorReported = false;
   }

   private DungeonRuntime() {
   }
}
