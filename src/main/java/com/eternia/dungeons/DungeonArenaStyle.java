package com.eternia.dungeons;

import java.util.Locale;

public enum DungeonArenaStyle {
   COLOSSEUM,
   DOME,
   MAUSOLEUM,
   OVERGROWN,
   CAVERN;

   public static DungeonArenaStyle parse(String text) {
      return valueOf(text.trim().toUpperCase(Locale.ROOT));
   }

   public static DungeonArenaStyle defaultFor(DungeonTheme base) {
      return switch (base) {
         case CRYPT -> MAUSOLEUM;
         case OSSUARY -> COLOSSEUM;
         case WEBBED_DEPTHS -> CAVERN;
         case LUSH_GROTTO -> OVERGROWN;
      };
   }
}
