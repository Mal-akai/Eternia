package com.eternia.dungeons;

import java.util.Locale;

public enum DungeonEncounterKind {
   DUNGEON,
   LABYRINTH,
   MONSTER_LAIR,
   BOSS_ROOM,
   STYLED_BATTLE;

   public boolean currentlySupported() {
      return true;
   }

   public boolean isArena() {
      return this == MONSTER_LAIR || this == BOSS_ROOM || this == STYLED_BATTLE;
   }

   public static DungeonEncounterKind parse(String value) {
      return valueOf(value.trim().toUpperCase(Locale.ROOT));
   }
}
