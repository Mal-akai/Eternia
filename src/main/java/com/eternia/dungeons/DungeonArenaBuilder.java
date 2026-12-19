package com.eternia.dungeons;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class DungeonArenaBuilder {
   private DungeonArenaBuilder() {
   }

   public static void decorate(ServerLevel level, int originX, int floorY, int originZ, DungeonArenaStyle kind) {
      for (int x = 3; x <= 17; x++) {
         for (int z = 3; z <= 17; z++) {
            int dx = x - 10;
            int dz = z - 10;
            int r = dx * dx + dz * dz;
            boolean axis = x >= 8 && x <= 12 || z >= 8 && z <= 12;
            if (r >= 46 && r <= 65 && !axis) {
               BlockState tile = switch (kind) {
                  case COLOSSEUM -> Blocks.POLISHED_ANDESITE.defaultBlockState();
                  case DOME -> Blocks.QUARTZ_BRICKS.defaultBlockState();
                  case MAUSOLEUM -> Blocks.CHISELED_DEEPSLATE.defaultBlockState();
                  case OVERGROWN -> Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
                  case CAVERN -> Blocks.TUFF_BRICKS.defaultBlockState();
               };
               level.setBlock(new BlockPos(originX + x, floorY + 2, originZ + z), tile, 18);
            }
         }
      }

      for (int dx : new int[]{-6, 6}) {
         for (int dz : new int[]{-6, 6}) {
            BlockState pillar = switch (kind) {
               case COLOSSEUM -> Blocks.POLISHED_ANDESITE.defaultBlockState();
               case DOME -> Blocks.QUARTZ_PILLAR.defaultBlockState();
               case MAUSOLEUM -> Blocks.POLISHED_DEEPSLATE.defaultBlockState();
               case OVERGROWN -> Blocks.MOSSY_COBBLESTONE.defaultBlockState();
               case CAVERN -> Blocks.TUFF.defaultBlockState();
            };

            for (int h = 3; h <= 7; h++) {
               level.setBlock(new BlockPos(originX + 10 + dx, floorY + h, originZ + 10 + dz), pillar, 18);
            }

            level.setBlock(new BlockPos(originX + 10 + dx, floorY + 8, originZ + 10 + dz), Blocks.SEA_LANTERN.defaultBlockState(), 18);
         }
      }

      if (kind == DungeonArenaStyle.DOME) {
         for (int x = 4; x <= 16; x++) {
            for (int zx = 4; zx <= 16; zx++) {
               int r = (x - 10) * (x - 10) + (zx - 10) * (zx - 10);
               if (r <= 36) {
                  int y = r <= 9 ? 10 : (r <= 20 ? 9 : 8);
                  level.setBlock(
                     new BlockPos(originX + x, floorY + y, originZ + zx),
                     (r <= 9 ? Blocks.STAINED_GLASS.lightBlue() : Blocks.STAINED_GLASS.blue()).defaultBlockState(),
                     18
                  );
               }
            }
         }
      } else if (kind == DungeonArenaStyle.COLOSSEUM) {
         for (int x = 3; x <= 17; x++) {
            for (int zxx = 3; zxx <= 17; zxx++) {
               int dx = x - 10;
               int dz = zxx - 10;
               int r = dx * dx + dz * dz;
               boolean gate = x >= 8 && x <= 12 || zxx >= 8 && zxx <= 12;
               if (r >= 68 && r <= 80 && !gate) {
                  level.setBlock(new BlockPos(originX + x, floorY + 3, originZ + zxx), Blocks.STONE_BRICK_SLAB.defaultBlockState(), 18);
               }
            }
         }
      }
   }

   public static void decorateLarge(ServerLevel level, int bx, int y, int bz, DungeonArenaStyle style) {
      BlockState column = switch (style) {
         case COLOSSEUM -> Blocks.POLISHED_ANDESITE.defaultBlockState();
         case DOME -> Blocks.QUARTZ_PILLAR.defaultBlockState();
         case MAUSOLEUM -> Blocks.POLISHED_DEEPSLATE.defaultBlockState();
         case OVERGROWN -> Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
         case CAVERN -> Blocks.TUFF_BRICKS.defaultBlockState();
      };

      BlockState trim = switch (style) {
         case COLOSSEUM -> net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("cut_copper")).defaultBlockState();
         case DOME -> Blocks.QUARTZ_BRICKS.defaultBlockState();
         case MAUSOLEUM -> Blocks.CHISELED_DEEPSLATE.defaultBlockState();
         case OVERGROWN -> Blocks.MOSSY_STONE_BRICK_SLAB.defaultBlockState();
         case CAVERN -> Blocks.POLISHED_TUFF.defaultBlockState();
      };

      for (int x = 6; x <= 56; x++) {
         for (int z = 6; z <= 56; z++) {
            int dx = x - 31;
            int dz = z - 31;
            int r = dx * dx + dz * dz;
            if (r >= 324 && r <= 361 && Math.abs(dx) > 3 && Math.abs(dz) > 3) {
               level.setBlock(new BlockPos(bx + x, y + 2, bz + z), trim, 18);
            }
         }
      }

      for (int dx : new int[]{-17, 17}) {
         for (int dz : new int[]{-17, 17}) {
            for (int h = 3; h <= 8; h++) {
               level.setBlock(new BlockPos(bx + 31 + dx, y + h, bz + 31 + dz), column, 18);
            }

            level.setBlock(new BlockPos(bx + 31 + dx, y + 9, bz + 31 + dz), Blocks.SEA_LANTERN.defaultBlockState(), 18);
         }
      }

      if (style == DungeonArenaStyle.DOME) {
         for (int x = 8; x <= 54; x += 2) {
            for (int zx = 8; zx <= 54; zx += 2) {
               int r = (x - 31) * (x - 31) + (zx - 31) * (zx - 31);
               if (r >= 144 && r <= 400) {
                  level.setBlock(new BlockPos(bx + x, y + 9, bz + zx), Blocks.STAINED_GLASS.lightBlue().defaultBlockState(), 18);
               }
            }
         }
      }

      if (style == DungeonArenaStyle.COLOSSEUM) {
         for (int d = -20; d <= 20; d += 4) {
            int zxx = 31 + d;
            if (d * d <= 400) {
               for (int x : new int[]{9, 53}) {
                  level.setBlock(new BlockPos(bx + x, y + 5, bz + zxx), Blocks.STONE_BRICK_SLAB.defaultBlockState(), 18);
               }
            }
         }
      }
   }
}
