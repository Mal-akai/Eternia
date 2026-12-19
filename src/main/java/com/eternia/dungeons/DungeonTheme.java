package com.eternia.dungeons;

import java.util.Random;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public enum DungeonTheme {
   CRYPT("Crypt of the Unquiet", net.minecraft.world.entity.EntityTypes.ZOMBIE, net.minecraft.world.entity.EntityTypes.HUSK, Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS),
   OSSUARY("The Ossuary", net.minecraft.world.entity.EntityTypes.SKELETON, net.minecraft.world.entity.EntityTypes.STRAY, Blocks.CRACKED_STONE_BRICKS, Blocks.STONE_BRICKS),
   WEBBED_DEPTHS("Webbed Depths", net.minecraft.world.entity.EntityTypes.SPIDER, net.minecraft.world.entity.EntityTypes.CAVE_SPIDER, Blocks.MOSSY_COBBLESTONE, Blocks.DEEPSLATE_BRICKS),
   LUSH_GROTTO("Overgrown Grotto", net.minecraft.world.entity.EntityTypes.DROWNED, net.minecraft.world.entity.EntityTypes.ZOMBIE, Blocks.MOSS_BLOCK, Blocks.MOSSY_STONE_BRICKS);

   public final String title;
   public final EntityType<? extends Mob> boss;
   public final EntityType<? extends Mob> minion;
   public final Block primary;
   public final Block secondary;

   private DungeonTheme(String title, EntityType<? extends Mob> boss, EntityType<? extends Mob> minion, Block primary, Block secondary) {
      this.title = title;
      this.boss = boss;
      this.minion = minion;
      this.primary = primary;
      this.secondary = secondary;
   }

   public String enemyFamily() {
      return switch (this) {
         case CRYPT -> "Zombies • Husks";
         case OSSUARY -> "Skeletons • Strays";
         case WEBBED_DEPTHS -> "Spiders • Cave Spiders";
         case LUSH_GROTTO -> "Drowned • Zombies";
      };
   }

   public static DungeonTheme forSeed(long seed) {
      return values()[new Random(seed ^ 55205141009L).nextInt(values().length)];
   }
}
