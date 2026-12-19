package com.eternia.glory;

public final class TossMotion {
   public static final int REVEAL_TICK = 22;
   public static final int LINGER_TICKS = 50;
   public static final int DURATION = 72;
   public static final int HAND_ANIMATION_TICKS = 24;
   public static final int PHYSICAL_DROP_DELAY_TICKS = 2;

   private TossMotion() {
   }

   public static boolean visualComplete(int age) {
      return age >= 72;
   }

   public static boolean physicalDropReady(int age) {
      return age >= 74;
   }

   public static double height(int tick) {
      double progress = Math.max(0.0, (double)Math.min(22, tick)) / 22.0;
      return 1.15 * Math.sin(Math.PI * progress);
   }

   public static double yAt(int tick, double originY, double landingY) {
      double progress = Math.max(0.0, (double)Math.min(22, tick)) / 22.0;
      return originY + (landingY - originY) * progress + height(tick);
   }

   public static float rotation(int tick, boolean heads) {
      double progress = Math.max(0.0, (double)Math.min(22, tick)) / 22.0;
      double eased = 1.0 - Math.pow(1.0 - progress, 2.0);
      return (float)((heads ? 4.25 : 4.75) * 360.0 * eased);
   }
}
