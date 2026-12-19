package com.eternia.dungeons;

import java.lang.reflect.Method;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

public final class DungeonApotheosisCompat {
   private static boolean checked;
   private static Method getTier;

   private DungeonApotheosisCompat() {
   }

   private static synchronized void init() {
      if (!checked) {
         checked = true;
         if (ModList.get().isLoaded("apotheosis")) {
            try {
               Class<?> worldTier = Class.forName("dev.shadowsoffire.apotheosis.tiers.WorldTier");
               getTier = worldTier.getMethod("getTier", Player.class);
            } catch (LinkageError | ReflectiveOperationException var1) {
               getTier = null;
            }
         }
      }
   }

   public static String getPlayerTier(ServerPlayer player) {
      if (!checked) {
         init();
      }

      if (getTier == null) {
         return ModList.get().isLoaded("apotheosis") ? "API unavailable" : "Not installed";
      } else {
         try {
            Object t = getTier.invoke(null, player);
            return t instanceof Enum<?> e ? e.name() : String.valueOf(t);
         } catch (LinkageError | ReflectiveOperationException var3) {
            return "Error: " + var3.getClass().getSimpleName();
         }
      }
   }
}
