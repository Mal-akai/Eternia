package com.eternia.dungeons.client;

import net.minecraft.client.gui.screens.Screen;

public final class DungeonKeyTooltipClient {
   public static boolean shiftHeld() {
      return net.minecraft.client.Minecraft.getInstance().hasShiftDown();
   }

   private DungeonKeyTooltipClient() {
   }
}
