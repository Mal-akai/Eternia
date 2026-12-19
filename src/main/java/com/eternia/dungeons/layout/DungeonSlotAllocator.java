package com.eternia.dungeons.layout;

public final class DungeonSlotAllocator {
   public static final int SPACING = 8192;

   public static DungeonSlotAllocator.Slot byIndex(int index) {
      if (index >= 0 && index < 1024) {
         int x = 1;
         int z = 0;
         int dx = 0;
         int dz = -1;
         int count = 0;

         for (int k = 0; k < 4096; k++) {
            if ((x != 0 || z != 0) && count++ == index) {
               return new DungeonSlotAllocator.Slot(index, x * 8192, z * 8192);
            }

            if (x == z || x < 0 && x == -z || x > 0 && x == 1 - z) {
               int old = dx;
               dx = -dz;
               dz = old;
            }

            x += dx;
            z += dz;
         }

         throw new IllegalStateException("spiral exhausted");
      } else {
         throw new IllegalArgumentException("slot index 0..1023");
      }
   }

   private DungeonSlotAllocator() {
   }

   public record Slot(int index, int originX, int originZ) {
   }
}
