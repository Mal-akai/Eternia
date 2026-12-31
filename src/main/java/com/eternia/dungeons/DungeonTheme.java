package com.eternia.dungeons;

import java.util.Random;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public enum DungeonTheme {
   CRYPT("Crypt of the Unquiet", "ghoul", "cave_lung", Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS),
   OSSUARY("The Ossuary", "flint_sentinel", "dust_jackal", Blocks.CRACKED_STONE_BRICKS, Blocks.STONE_BRICKS),
   WEBBED_DEPTHS("Webbed Depths", "loomback", "gloam_spinner", Blocks.MOSSY_COBBLESTONE, Blocks.DEEPSLATE_BRICKS),
   LUSH_GROTTO("Overgrown Grotto", "bog_crown", "thornrunner", Blocks.MOSS_BLOCK, Blocks.MOSSY_STONE_BRICKS);

   public final String title;
   private final String boss;
   private final String minion;
   public final Block primary;
   public final Block secondary;

   private DungeonTheme(String title, String boss, String minion, Block primary, Block secondary) {
      this.title = title;
      this.boss = boss;
      this.minion = minion;
      this.primary = primary;
      this.secondary = secondary;
   }

   /** The usual monster here, and in a bigger size the guardian. Looked up late: this enum can load before the creatures register. */
   public EntityType<? extends Mob> boss() {
      return eternia.creature.Creatures.BEASTS.get(this.boss).get();
   }

   public EntityType<? extends Mob> minion() {
      return eternia.creature.Creatures.BEASTS.get(this.minion).get();
   }

   public String enemyFamily() {
      return switch (this) {
         case CRYPT -> "Ghouls • Gelatinous Cubes";
         case OSSUARY -> "Flint Sentinels • Dust Jackals";
         case WEBBED_DEPTHS -> "Loombacks • Gloam Spinners";
         case LUSH_GROTTO -> "Shambling Mounds • Thornrunners";
      };
   }

   public static DungeonTheme forSeed(long seed) {
      return values()[new Random(seed ^ 55205141009L).nextInt(values().length)];
   }
}
