package com.eternia.dungeons.layout;

public final class RoomGeometry {
   private static long mix(long value) {
      value ^= value >>> 33;
      value *= -49064778989728563L;
      value ^= value >>> 33;
      value *= -4265267296055464877L;
      return value ^ value >>> 33;
   }

   private static boolean guarded(LabyrinthLayout l, LabyrinthLayout.Cell c) {
      return c == l.spawn() || c == l.goal() || c == l.safe();
   }

   public static RoomGeometry.Style style(LabyrinthLayout l, LabyrinthLayout.Cell c, long seed, int floor) {
      if (!guarded(l, c) && c.shape().equals("straight")) {
         long h = mix(seed ^ (long)floor << 32 ^ (long)c.x() << 15 ^ c.z() ^ 1513580321L);
         int n = Math.floorMod(h, 100);
         return n < 36 ? RoomGeometry.Style.LONG_HALL : (n < 72 ? RoomGeometry.Style.WINDING_HALL : RoomGeometry.Style.CHAMBER);
      } else {
         return RoomGeometry.Style.CHAMBER;
      }
   }

   public static boolean join(LabyrinthLayout l, LabyrinthLayout.Cell c, LabyrinthLayout.Direction towards, long seed, int floor, int rank) {
      if (!c.doors().contains(towards)) {
         return false;
      } else {
         int nx = c.x() + towards.dx;
         int nz = c.z() + towards.dz;
         if (nx >= 0 && nz >= 0 && nx < l.size() && nz < l.size()) {
            LabyrinthLayout.Cell next = l.cell(nx, nz);
            if (!guarded(l, c)
               && !guarded(l, next)
               && style(l, c, seed, floor) == RoomGeometry.Style.CHAMBER
               && style(l, next, seed, floor) == RoomGeometry.Style.CHAMBER) {
               int a = Math.min(c.x(), nx);
               int b = Math.min(c.z(), nz);
               int axis = towards.dx != 0 ? 1 : 2;
               long h = mix(seed ^ floor * -7046029254386353131L ^ a * 3266489917L ^ b * 2246822519L ^ axis * 1540483477L);
               int chance = rank >= 4 ? 75 : (rank >= 3 ? 65 : (rank >= 2 ? 55 : (rank >= 1 ? 45 : 35)));
               return Math.floorMod(h, 100) < chance;
            } else {
               return false;
            }
         } else {
            return false;
         }
      }
   }

   public static boolean interiorWall(LabyrinthLayout l, LabyrinthLayout.Cell c, long seed, int floor, int tx, int tz) {
      RoomGeometry.Style style = style(l, c, seed, floor);
      boolean northSouth = c.doors().contains(LabyrinthLayout.Direction.NORTH) && c.doors().contains(LabyrinthLayout.Direction.SOUTH);
      boolean eastWest = c.doors().contains(LabyrinthLayout.Direction.EAST) && c.doors().contains(LabyrinthLayout.Direction.WEST);
      if (style != RoomGeometry.Style.CHAMBER && (northSouth || eastWest)) {
         int along = northSouth ? tz : tx;
         int across = northSouth ? tx : tz;
         if (along < 4 || along > 16 || across < 4 || across > 16) {
            return false;
         } else if (style == RoomGeometry.Style.LONG_HALL) {
            return across <= 6 || across >= 14;
         } else if (along == 8) {
            return across >= 9;
         } else {
            return along == 12 ? across <= 11 : false;
         }
      } else {
         return false;
      }
   }

   private RoomGeometry() {
   }

   public static enum Style {
      CHAMBER,
      LONG_HALL,
      WINDING_HALL;
   }
}
