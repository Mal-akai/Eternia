package com.eternia.dungeons.rooms;

public final class RoomTemplateRules {
   public static final int WIDTH = 13;
   public static final int HEIGHT = 6;
   public static final int DEPTH = 13;
   public static final int GALLERY_LENGTH = 34;
   public static final int MAX_BLOCKS = 500;
   public static final int MAX_INPUT_BLOCKS = 1500;
   public static final int MAX_PALETTE = 64;
   public static final int MAX_FILES = 128;
   public static final long MAX_FILE_BYTES = 262144L;

   public static boolean validDimensions(int x, int y, int z) {
      return x == 13 && y == 6 && z == 13;
   }

   public static boolean validDimensions(int x, int y, int z, RoomTemplateRules.Kind kind, RoomTemplateRules.Axis axis) {
      return kind != RoomTemplateRules.Kind.GALLERY
         ? validDimensions(x, y, z)
         : y == 6 && (axis == RoomTemplateRules.Axis.EW && x == 34 && z == 13 || axis == RoomTemplateRules.Axis.NS && x == 13 && z == 34);
   }

   public static boolean within(int x, int y, int z) {
      return x >= 0 && x < 13 && y >= 0 && y < 6 && z >= 0 && z < 13;
   }

   public static boolean within(int x, int y, int z, RoomTemplateRules.Kind kind, RoomTemplateRules.Axis axis) {
      return kind != RoomTemplateRules.Kind.GALLERY
         ? within(x, y, z)
         : x >= 0 && x < (axis == RoomTemplateRules.Axis.EW ? 34 : 13) && y >= 0 && y < 6 && z >= 0 && z < (axis == RoomTemplateRules.Axis.NS ? 34 : 13);
   }

   public static boolean reserved(int x, int y, int z, RoomTemplateRules.Kind kind) {
      return reserved(x, y, z, kind, RoomTemplateRules.Axis.EW);
   }

   public static boolean reserved(int x, int y, int z, RoomTemplateRules.Kind kind, RoomTemplateRules.Axis axis) {
      if (!within(x, y, z, kind, axis)) {
         return true;
      } else if (y == 0) {
         return false;
      } else if (kind == RoomTemplateRules.Kind.GALLERY) {
         return axis == RoomTemplateRules.Axis.EW
            ? z >= 4 && z <= 8 || x >= 4 && x <= 8 || x >= 25 && x <= 29
            : x >= 4 && x <= 8 || z >= 4 && z <= 8 || z >= 25 && z <= 29;
      } else if (kind == RoomTemplateRules.Kind.BOSS) {
         return x >= 4 && x <= 8 && z <= 10;
      } else {
         return kind == RoomTemplateRules.Kind.TREASURE && x == 2 && z == 2 && y == 1 ? true : x >= 4 && x <= 8 || z >= 4 && z <= 8;
      }
   }

   public static boolean safeFile(String name) {
      return name != null && name.matches("[a-z0-9_\\-]{1,48}\\.nbt") && !name.contains("..");
   }

   private RoomTemplateRules() {
   }

   public static enum Axis {
      EW,
      NS;
   }

   public static enum Kind {
      BOSS,
      CHAMBER,
      HALL,
      HAZARD,
      TREASURE,
      GALLERY;
   }
}
