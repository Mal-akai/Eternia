package com.eternia.dungeons;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.world.BossEvent.BossBarColor;

public enum DungeonRarity {
   COMMON("Common", "minecraft:chests/abandoned_mineshaft", 1, 1800, 300, 80.0, 8.0, ChatFormatting.GRAY, BossBarColor.WHITE),
   UNCOMMON("Uncommon", "minecraft:chests/desert_pyramid", 2, 1620, 240, 160.0, 13.0, ChatFormatting.GREEN, BossBarColor.GREEN),
   RARE("Rare", "minecraft:chests/ancient_city", 3, 1440, 180, 350.0, 23.0, ChatFormatting.AQUA, BossBarColor.BLUE),
   EPIC("Epic", "minecraft:chests/bastion_treasure", 4, 1260, 120, 800.0, 38.0, ChatFormatting.LIGHT_PURPLE, BossBarColor.PURPLE),
   LEGENDARY("Legendary", "minecraft:chests/end_city_treasure", 5, 1080, 90, 24000.0, 350.0, ChatFormatting.GOLD, BossBarColor.YELLOW);

   public final String displayName;
   public final String lootTable;
   public final int chestCount;
   public final int runSeconds;
   public final int collapseSeconds;
   public final double bossHealth;
   public final double bossDamage;
   public final ChatFormatting color;
   public final BossBarColor bossbarColor;

   public String worldName() {
      return this == LEGENDARY ? "LABYRINTH" : "DUNGEON";
   }

   public int floors() {
      return switch (this) {
         case COMMON, UNCOMMON -> 2;
         case RARE -> 3;
         case EPIC -> 4;
         case LEGENDARY -> 10;
      };
   }

   private DungeonRarity(
      String displayName,
      String lootTable,
      int chestCount,
      int runSeconds,
      int collapseSeconds,
      double bossHealth,
      double bossDamage,
      ChatFormatting color,
      BossBarColor bossbarColor
   ) {
      this.displayName = displayName;
      this.lootTable = lootTable;
      this.chestCount = chestCount;
      this.runSeconds = runSeconds;
      this.collapseSeconds = collapseSeconds;
      this.bossHealth = bossHealth;
      this.bossDamage = bossDamage;
      this.color = color;
      this.bossbarColor = bossbarColor;
   }

   public static DungeonRarity parse(String input) {
      return valueOf(input.trim().toUpperCase(Locale.ROOT));
   }
}
