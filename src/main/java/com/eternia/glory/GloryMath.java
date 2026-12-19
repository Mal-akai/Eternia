package com.eternia.glory;

public final class GloryMath {
   private GloryMath() {
   }

   public static long add(long balance, long amount) {
      requireNonnegative(balance);
      requirePositive(amount);
      return Math.addExact(balance, amount);
   }

   public static long subtract(long balance, long amount) {
      requireNonnegative(balance);
      requirePositive(amount);
      if (balance < amount) {
         throw new IllegalArgumentException("Insufficient Glory");
      } else {
         return balance - amount;
      }
   }

   public static void requirePositive(long amount) {
      if (amount <= 0L) {
         throw new IllegalArgumentException("Amount must be greater than zero");
      }
   }

   public static void requireNonnegative(long amount) {
      if (amount < 0L) {
         throw new IllegalArgumentException("Negative balances are forbidden");
      }
   }
}
