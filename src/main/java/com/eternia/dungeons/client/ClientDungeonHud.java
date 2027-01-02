package com.eternia.dungeons.client;

import com.eternia.dungeons.DungeonHudPayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

public final class ClientDungeonHud {
   private static DungeonHudPayload latest;
   private static String label = "";
   private static int color = -1;
   private static final String[] RARITY_NAMES = new String[]{"Common", "Uncommon", "Rare", "Epic", "Legendary"};
   private static final int[] RARITY_COLORS = new int[]{-4733235, -11750027, -11228696, -4817935, -801699};

   public static void accept(DungeonHudPayload msg) {
      latest = msg;
      int r = Math.max(0, Math.min(4, msg.rarity()));
      color = RARITY_COLORS[r];
      int secs = Math.max(0, msg.seconds());
      label = (r == 4 ? "LABYRINTH" : "DUNGEON") + "  •  " + RARITY_NAMES[r] + "  •  F" + msg.floor() + "/" + msg.floors();
      if (msg.collapsing()) {
         label = "COLLAPSE  •  " + RARITY_NAMES[r] + "  •  " + String.format("%02d:%02d", secs / 60, secs % 60);
      }
   }

   public static void register(RegisterGuiLayersEvent event) {
      event.registerAboveAll(Identifier.fromNamespaceAndPath("eternia_dungeons", "dungeon_status"), ClientDungeonHud::draw);
   }

   /** Where the bar at the top ends, or 0 without one. */
   public static int bottom() {
      var mc = Minecraft.getInstance();
      return latest != null && latest.active() && mc.player != null && mc.player.level().dimension().identifier().equals(Identifier.fromNamespaceAndPath("eternia_dungeons", "dungeon")) ? latest.collapsing() ? 36 : 29 : 0;
   }

   private static void draw(GuiGraphicsExtractor g, DeltaTracker partial) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && latest != null && latest.active()) {
         if (mc.player.level().dimension().identifier().equals(Identifier.fromNamespaceAndPath("eternia_dungeons", "dungeon"))) {
            int secs = Math.max(0, latest.seconds());
            float scale = 0.88F;
            int width = 202;
            g.pose().pushMatrix();
            g.pose().translate((float)(g.guiWidth() / 2.0F),(float)( 8.0F));
            g.pose().scale((float)(scale),(float)( scale));
            int left = -width / 2;
            g.fill(left - 3, 0, left + width + 3, latest.collapsing() ? 29 : 21, -1358556900);
            if (latest.collapsing()) {
               g.fill(left, 23, left + width, 26, -14272444);
               int fill = Math.round(width * Math.max(0.0F, Math.min(1.0F, latest.totalSeconds() > 0 ? (float)secs / latest.totalSeconds() : 0.0F)));
               g.fill(left, 23, left + fill, 26, -1678492);
            }

            g.centeredText(mc.font, label, 0, 5, latest.collapsing() ? -1678492 : color);
            g.pose().popMatrix();
         }
      }
   }
}
