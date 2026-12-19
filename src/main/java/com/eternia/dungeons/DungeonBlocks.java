package com.eternia.dungeons;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister.Blocks;

public final class DungeonBlocks {
   public static final Blocks BLOCKS = DeferredRegister.createBlocks("eternia_dungeons");
   public static final DeferredBlock<DungeonPortalBlock> PORTAL = BLOCKS.registerBlock(
      "portal_surface", DungeonPortalBlock::new, () -> Properties.of().noCollision().noOcclusion().lightLevel(s -> 12).strength(-1.0F, 3600000.0F)
   );
   public static final DeferredBlock<DungeonOreBlock> ORE_NODE = BLOCKS.registerBlock(
      "ore_node", DungeonOreBlock::new, () -> Properties.of().strength(3.0F, 3600000.0F).requiresCorrectToolForDrops().sound(SoundType.AMETHYST)
   );
   public static final DeferredBlock<DungeonCrystalNodeBlock> CRYSTAL_NODE = BLOCKS.registerBlock(
      "dungeon_crystal_node", DungeonCrystalNodeBlock::new, () -> Properties.of().strength(-1.0F, 3600000.0F).randomTicks().sound(SoundType.AMETHYST)
   );
   public static final DeferredBlock<DungeonCrystalBlock> ORE_CRYSTAL = BLOCKS.registerBlock(
      "dungeon_ore_crystal", DungeonCrystalBlock::new, () -> Properties.of().noOcclusion().strength(1.5F, 3600000.0F).requiresCorrectToolForDrops().sound(SoundType.AMETHYST_CLUSTER)
   );

   private DungeonBlocks() {
   }
}
