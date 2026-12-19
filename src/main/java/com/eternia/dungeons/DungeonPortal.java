package com.eternia.dungeons;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DungeonPortal {
   private static final Logger LOG = LoggerFactory.getLogger("EterniaDungeons");
   private final DungeonRarity rarity;
   private final UUID sessionId;
   private DungeonPortal.Gate active;
   private long formedAt = -1L;
   private final Map<BlockPos, BlockState> original = new LinkedHashMap<>();

   public DungeonPortal(DungeonRarity rarity, UUID sessionId) {
      this.rarity = rarity;
      this.sessionId = sessionId;
   }

   public static BlockState surface(DungeonRarity rarity, Direction facing, int segment) {
      return (BlockState)((BlockState)((BlockState)((DungeonPortalBlock)DungeonBlocks.PORTAL.get())
               .defaultBlockState()
               .setValue(DungeonPortalBlock.RARITY, rarity.ordinal()))
            .setValue(DungeonPortalBlock.FACING, facing))
         .setValue(DungeonPortalBlock.SEGMENT, segment);
   }

   public static String placementProblem(ServerPlayer owner) {
      if (owner.level().dimension().equals(DungeonRuntime.DIMENSION)) {
         return "Leave the dungeon first.";
      } else if (owner.level() instanceof ServerLevel level) {
         BlockPos var4 = owner.blockPosition().relative(owner.getDirection(), 5);
         if (level.getWorldBorder().isWithinBounds(var4) && level.mayInteract(owner, var4) && level.mayInteract(owner, var4.above())) {
            if (!level.getBlockState(var4.below()).isFaceSturdy(level, var4.below(), Direction.UP)) {
               return "The portal needs solid ground ahead.";
            } else {
               for (int y = 0; y < 2; y++) {
                  if (!level.getBlockState(var4.above(y)).isAir()) {
                     return "The portal requires a clear 1 by 2 area ahead.";
                  }
               }

               return null;
            }
         } else {
            return "You cannot open a dungeon portal at this location.";
         }
      } else {
         return "World is not available.";
      }
   }

   public String create(ServerPlayer owner) {
      if (this.active != null) {
         return "A test portal already exists. Remove it first.";
      } else if (owner.level().dimension().equals(DungeonRuntime.DIMENSION)) {
         return "The entrance must be created outside the dungeon.";
      } else {
         ServerLevel level = (ServerLevel)owner.level();
         Direction facing = owner.getDirection();
         BlockPos center = owner.blockPosition().relative(facing, 5);
         if (level.getWorldBorder().isWithinBounds(center) && level.mayInteract(owner, center) && level.mayInteract(owner, center.above())) {
            if (!level.getBlockState(center.below()).isFaceSturdy(level, center.below(), Direction.UP)) {
               return "Place the portal above solid ground.";
            } else {
               for (int row = 0; row < 2; row++) {
                  if (!level.getBlockState(center.above(row)).isAir()) {
                     return "Need a clear 1x2 space ahead.";
                  }
               }

               try {
                  DungeonRecoveryJournal.recordEntrance(owner.level().getServer(), this.sessionId, level.dimension(), center);
               } catch (IOException var7) {
                  LOG.error("Cannot journal dungeon entrance", var7);
                  return "Portal could not be safely recorded. Contact an admin.";
               }

               for (int rowx = 0; rowx < 2; rowx++) {
                  BlockPos block = center.above(1 - rowx);
                  this.original.put(block, level.getBlockState(block));
               }

               level.setBlock(center, surface(this.rarity, facing, 1), 3);
               this.active = new DungeonPortal.Gate(level.dimension(), center, facing);
               this.formedAt = level.getGameTime();
               return "An animated " + this.rarity.displayName + " gateway has appeared. Walk through it.";
            }
         } else {
            return "You cannot open a dungeon portal at this location.";
         }
      }
   }

   public DungeonPortal.Gate active() {
      return this.active;
   }

   public void advanceConstruction(MinecraftServer server) {
      DungeonPortal.Gate gate = this.active;
      if (gate != null && this.formedAt >= 0L) {
         ServerLevel level = server.getLevel(gate.dimension());
         if (level != null) {
            BlockPos top = gate.center().above();
            if (level.getGameTime() - this.formedAt >= 20L) {
               if (level.getBlockState(top).isAir()) {
                  level.setBlock(top, surface(this.rarity, gate.facing(), 0), 3);
               }

               this.formedAt = -1L;
            }
         }
      }
   }

   public String remove(MinecraftServer server) {
      DungeonPortal.Gate gate = this.active;
      if (gate == null) {
         return "No active entrance portal.";
      } else {
         ServerLevel level = server.getLevel(gate.dimension());
         if (level == null) {
            return "Portal's dimension is unavailable. No blocks changed.";
         } else {
            for (Entry<BlockPos, BlockState> e : this.original.entrySet()) {
               if (level.getBlockState(e.getKey()).getBlock() == DungeonBlocks.PORTAL.get()) {
                  level.setBlock(e.getKey(), e.getValue(), 3);
               }
            }

            this.original.clear();
            this.active = null;
            this.formedAt = -1L;

            try {
               DungeonRecoveryJournal.removeEntrance(server, this.sessionId);
               return "Temporary gateway removed.";
            } catch (IOException var6) {
               LOG.error("Orphan portal recovery journal update failed", var6);
               return "Portal blocks removed, but recovery journal could not be saved. Alert an admin.";
            }
         }
      }
   }

   public void particles(ServerLevel level, DungeonPortal.Gate gate) {
      if (gate != null && level.dimension().equals(gate.dimension())) {
         int[] rgb = switch (this.rarity) {
            case COMMON -> new int[]{170, 184, 190};
            case UNCOMMON -> new int[]{75, 172, 114};
            case RARE -> new int[]{69, 141, 223};
            case EPIC -> new int[]{172, 110, 231};
            case LEGENDARY -> new int[]{226, 170, 64};
         };
         DustParticleOptions dust = new DustParticleOptions((rgb[0]<<16)|(rgb[1]<<8)|rgb[2], 1.0F);
         level.sendParticles(dust, gate.center().getX() + 0.5, gate.center().getY() + 1.6, gate.center().getZ() + 0.5, 5, 0.95, 1.25, 0.15, 0.012);
      }
   }

   public record Gate(ResourceKey<Level> dimension, BlockPos center, Direction facing) {
      public boolean contains(ServerPlayer player) {
         if (!player.level().dimension().equals(this.dimension)) {
            return false;
         } else {
            Direction side = this.facing.getClockWise();
            double dx = player.getX() - (this.center.getX() + 0.5);
            double dz = player.getZ() - (this.center.getZ() + 0.5);
            double across = dx * side.getStepX() + dz * side.getStepZ();
            double depth = dx * this.facing.getStepX() + dz * this.facing.getStepZ();
            return Math.abs(across) < 0.65 && Math.abs(depth) < 0.65 && player.getY() >= this.center.getY() - 0.2 && player.getY() < this.center.getY() + 2.1;
         }
      }

      public double outsideX() {
         return this.center.getX() + 0.5 - this.facing.getStepX() * 2.8;
      }

      public double outsideY() {
         return this.center.getY();
      }

      public double outsideZ() {
         return this.center.getZ() + 0.5 - this.facing.getStepZ() * 2.8;
      }
   }
}
