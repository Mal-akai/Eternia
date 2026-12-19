package com.eternia.glory;

public final class WagerMath {
   private WagerMath() {
   }

   public static long pot(long stake) {
      GloryMath.requirePositive(stake);
      return Math.multiplyExact(stake, 2L);
   }

   public static boolean challengeeWon(boolean callHeads, boolean resultHeads) {
      return callHeads == resultHeads;
   }

   public static long resultingWinnerBalance(long winnerBalance, long stake) {
      return GloryMath.add(GloryMath.subtract(winnerBalance, stake), pot(stake));
   }
}
