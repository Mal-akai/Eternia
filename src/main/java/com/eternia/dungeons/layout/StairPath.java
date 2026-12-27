package com.eternia.dungeons.layout;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

   /** Every stair block of a flight, three wide. Where a turn overlaps, the lower step wins, so corners stay open to walk. */
   public static List<StairPath.Tread> treads(StairPath.Step[] steps) {
      Map<StairPath.Step, StairPath.Tread> out = new LinkedHashMap<>();

      for (int step = 0; step < steps.length; step++) {
         int dx = step == 0 ? 1 : steps[step].x() - steps[step - 1].x();
         int dz = step == 0 ? 0 : steps[step].z() - steps[step - 1].z();

         for (int width = -1; width <= 1; width++) {
            StairPath.Step at = new StairPath.Step(steps[step].x() + (dz != 0 ? width : 0), steps[step].z() + (dx != 0 ? width : 0));
            out.put(at, new StairPath.Tread(at.x(), at.z(), step, dx, dz));
         }
      }

      return List.copyOf(out.values());
   }

   /** Whether the middle of the flight can be walked one step at a time, never blocked by a higher step. */
   public static boolean walkable(StairPath.Step[] steps) {
      List<StairPath.Tread> treads = treads(steps);

      for (int step = 0; step < steps.length; step++) {
         int down = step;
         StairPath.Step at = steps[step];
         if (treads.stream().noneMatch(t -> t.x() == at.x() && t.z() == at.z() && t.down() == down)) {
            return false;
         }
      }

      return true;
   }

   private StairPath() {
   }

   public record Step(int x, int z) {
   }

   /** One stair block: how many steps down it is, and which way the flight descends there. */
   public record Tread(int x, int z, int down, int dx, int dz) {
   }

   public static enum Style {
      STRAIGHT,
      ELBOW,
      CURVED;
   }
}
