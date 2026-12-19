package com.eternia.dungeons.stats;

public final class ClearCreditRules {
   public static boolean eligible(
      boolean finalPortal,
      boolean bossDefeated,
      boolean adminOverride,
      boolean collapsed,
      boolean creditedAlready,
      boolean spectatorOrCreative,
      boolean returnedOutside
   ) {
      return finalPortal && bossDefeated && !adminOverride && !collapsed && !creditedAlready && !spectatorOrCreative && returnedOutside;
   }

   private ClearCreditRules() {
   }
}
