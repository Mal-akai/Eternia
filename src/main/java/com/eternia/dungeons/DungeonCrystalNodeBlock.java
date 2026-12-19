package com.eternia.dungeons;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public final class DungeonCrystalNodeBlock extends Block {
   public DungeonCrystalNodeBlock(Properties properties) {
      super(properties);
   }

   protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      if (random.nextInt(4) == 0 && DungeonRuntime.mayRegrowCrystal(level, pos)) {
         Direction[] sides = new Direction[]{Direction.UP, Direction.EAST, Direction.WEST, Direction.NORTH, Direction.SOUTH};
         Direction chosen = sides[random.nextInt(sides.length)];
         BlockPos target = pos.relative(chosen);
         if (level.getBlockState(target).isAir()) {
            BlockState crystal = (BlockState)((DungeonCrystalBlock)DungeonBlocks.ORE_CRYSTAL.get())
               .defaultBlockState()
               .setValue(DungeonCrystalBlock.FACING, chosen);
            if (level.setBlock(target, crystal, 3)) {
               DungeonRuntime.registerCrystalGrowth(pos, target);
            }
         }
      }
   }
}
