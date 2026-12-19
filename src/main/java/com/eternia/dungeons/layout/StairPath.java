package com.eternia.dungeons.layout;

public final class StairPath {
   public static StairPath.Style choose(long seed, int floor) {
      return StairPath.Style.values()[(int)Math.floorMod(seed ^ floor * 2654435769L, 3L)];
   }

   public static StairPath.Step[] steps(StairPath.Style style) {
      StairPath.Step[] out = new StairPath.Step[12];

      for (int step = 1; step <= 12; step++) {
         int x;
         int z;
         if (style == StairPath.Style.STRAIGHT) {
            x = 4 + step;
            z = 10;
         } else if (style == StairPath.Style.ELBOW) {
            x = 5 + Math.min(step - 1, 5);
            z = 10 + Math.max(0, step - 6);
         } else if (step <= 6) {
            x = 5 + step;
            z = 7;
         } else if (step <= 9) {
            x = 11;
            z = 7 + step - 6;
         } else {
            x = 11 - (step - 9);
            z = 10;
         }

         out[step - 1] = new StairPath.Step(x, z);
      }

      return out;
   }

   private StairPath() {
   }

   public record Step(int x, int z) {
   }

   public static enum Style {
      STRAIGHT,
      ELBOW,
      CURVED;
   }
}
