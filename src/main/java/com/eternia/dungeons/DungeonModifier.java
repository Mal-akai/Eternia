package com.eternia.dungeons;

public enum DungeonModifier {
   NONE("Unmodified"),
   ABUNDANT_ORES("Abundant Ores"),
   TREASURE_HUNTER("Treasure Hunter"),
   CURSED_ENEMIES("Cursed Enemies"),
   UNSTABLE("Unstable Dungeon");

   public final String title;

   private DungeonModifier(String title) {
      this.title = title;
   }

   public static DungeonModifier roll(long seed, int rank) {
      long x = seed ^ -7046029254386353131L * (rank + 1L);
      x ^= x >>> 33;
      x *= -49064778989728563L;
      x ^= x >>> 33;
      x *= -4265267296055464877L;
      x ^= x >>> 33;
      return values()[Math.floorMod(x, values().length)];
   }
}
