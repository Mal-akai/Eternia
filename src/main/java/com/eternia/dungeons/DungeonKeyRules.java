package com.eternia.dungeons;

public final class DungeonKeyRules {
   public static boolean validSize(int rarityOrdinal, int size) {
      return switch (rarityOrdinal) {
         case 0 -> size == 2 || size == 3;
         case 1 -> size == 3;
         case 2 -> size == 3 || size == 4;
         case 3, 4 -> size == 4;
         default -> false;
      };
   }

   private DungeonKeyRules() {
   }
}
