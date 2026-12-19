package com.eternia.dungeons;

public final class DungeonPaletteWeights {
   private DungeonPaletteWeights() {
   }

   public static boolean valid(int base, int primary, int secondary, int accent) {
      return base >= 0
         && primary >= 0
         && secondary >= 0
         && accent >= 0
         && base <= 100
         && primary <= 100
         && secondary <= 100
         && accent <= 100
         && base + primary + secondary + accent == 100;
   }

   public static int pick(int roll, int base, int primary, int secondary, int accent) {
      if (!valid(base, primary, secondary, accent) || roll < 0 || roll >= 100) {
         throw new IllegalArgumentException("Invalid structural palette weights or roll");
      } else if (roll < base) {
         return 0;
      } else if (roll < base + primary) {
         return 1;
      } else {
         return roll < base + primary + secondary ? 2 : 3;
      }
   }
}
