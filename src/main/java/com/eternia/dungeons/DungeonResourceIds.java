package com.eternia.dungeons;

import java.util.Map;

public final class DungeonResourceIds {
   private static final Map<String, Integer> MINERALS = Map.ofEntries(
      Map.entry("iron", 0),
      Map.entry("copper", 0),
      Map.entry("coal", 0),
      Map.entry("tin", 0),
      Map.entry("zinc", 0),
      Map.entry("lead", 0),
      Map.entry("nickel", 0),
      Map.entry("aluminum", 0),
      Map.entry("aluminium", 0),
      Map.entry("sulfur", 0),
      Map.entry("sulphur", 0),
      Map.entry("saltpeter", 0),
      Map.entry("fluorite", 0),
      Map.entry("quartz", 0),
      Map.entry("lapis", 0),
      Map.entry("redstone", 0),
      Map.entry("gold", 1),
      Map.entry("silver", 1),
      Map.entry("osmium", 1),
      Map.entry("emerald", 1),
      Map.entry("platinum", 2),
      Map.entry("uranium", 2),
      Map.entry("cobalt", 2),
      Map.entry("diamond", 2),
      Map.entry("ruby", 2),
      Map.entry("sapphire", 2),
      Map.entry("iridium", 3),
      Map.entry("mithril", 4),
      Map.entry("mythril", 4),
      Map.entry("adamantine", 4)
   );

   private DungeonResourceIds() {
   }

   private static boolean prohibited(String name) {
      return name.contains("creative")
         || name.contains("hihi")
         || name.contains("netherite")
         || name.contains("spawn")
         || name.contains("infinite")
         || name.contains("dragon")
         || name.contains("fake")
         || name.contains("dummy")
         || name.contains("debris");
   }

   public static int itemTier(String namespace, String id) {
      if (!namespace.equals("minecraft") && !prohibited(id)) {
         String mineral;
         if (id.startsWith("raw_")) {
            mineral = id.substring(4);
         } else if (id.startsWith("dust_")) {
            mineral = id.substring(5);
         } else if (id.endsWith("_dust")) {
            mineral = id.substring(0, id.length() - 5);
         } else if (!id.equals("sulfur") && !id.equals("sulphur")) {
            if (!id.startsWith("crushed_raw_")) {
               return -1;
            }

            mineral = id.substring(12);
         } else {
            mineral = id;
         }

         return MINERALS.getOrDefault(mineral, -1);
      } else {
         return -1;
      }
   }

   public static int oreBlockTier(String namespace, String id) {
      if (namespace.equals("minecraft") || prohibited(id)) {
         return -1;
      } else if (!id.endsWith("_ore")) {
         return -1;
      } else {
         String mineral = id.substring(0, id.length() - 4);

         for (String prefix : new String[]{"deepslate_", "nether_", "end_", "stone_", "tuff_", "netherrack_", "blackstone_"}) {
            if (mineral.startsWith(prefix)) {
               mineral = mineral.substring(prefix.length());
               break;
            }
         }

         return MINERALS.getOrDefault(mineral, -1);
      }
   }
}
