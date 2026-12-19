package com.eternia.dungeons;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

public final class DungeonOrePool {
   private static List<DungeonOrePool.Reward> pool;

   private DungeonOrePool() {
   }

   private static synchronized List<DungeonOrePool.Reward> candidates() {
      if (pool != null) {
         return pool;
      } else {
         List<DungeonOrePool.Reward> result = new ArrayList<>();
         result.add(new DungeonOrePool.Reward(Items.COAL, "coal", 0, 9));
         result.add(new DungeonOrePool.Reward(Items.RAW_IRON, "iron", 0, 12));
         result.add(new DungeonOrePool.Reward(Items.RAW_COPPER, "copper", 0, 12));
         result.add(new DungeonOrePool.Reward(Items.LAPIS_LAZULI, "lapis", 0, 10));
         result.add(new DungeonOrePool.Reward(Items.REDSTONE, "redstone", 0, 10));
         result.add(new DungeonOrePool.Reward(Items.RAW_GOLD, "gold", 1, 9));
         result.add(new DungeonOrePool.Reward(Items.EMERALD, "emerald", 1, 4));
         result.add(new DungeonOrePool.Reward(Items.DIAMOND, "diamond", 2, 5));
         Set<Item> seen = new HashSet<>();

         for (DungeonOrePool.Reward r : result) {
            seen.add(r.item());
         }

         for (Item item : BuiltInRegistries.ITEM) {
            if (item != Items.AIR && !seen.contains(item)) {
               Identifier key = BuiltInRegistries.ITEM.getKey(item);
               int tier = DungeonResourceIds.itemTier(key.getNamespace(), key.getPath());
               if (tier >= 0) {
                  result.add(new DungeonOrePool.Reward(item, key.getPath(), tier, 3));
                  seen.add(item);
               }
            }
         }

         for (Block block : BuiltInRegistries.BLOCK) {
            Item itemx = block.asItem();
            if (itemx != Items.AIR && !seen.contains(itemx)) {
               Identifier key = BuiltInRegistries.BLOCK.getKey(block);
               int tier = DungeonResourceIds.oreBlockTier(key.getNamespace(), key.getPath());
               if (tier >= 0) {
                  result.add(new DungeonOrePool.Reward(itemx, key.getPath() + "_ore_block", tier, 1));
                  seen.add(itemx);
               }
            }
         }

         pool = List.copyOf(result);
         return pool;
      }
   }

   private static int count(String name, DungeonRarity rarity, Random rng) {
      if (name.contains("_ore_block")) {
         return 8 + rng.nextInt(17);
      } else if (name.contains("sulfur") || name.contains("sulphur")) {
         return 64 + rng.nextInt(137);
      } else if (name.contains("diamond") || name.contains("emerald")) {
         return 2 + rarity.ordinal() + rng.nextInt(5);
      } else if (name.contains("gold") || name.contains("osmium") || name.contains("uranium")) {
         return 12 + rng.nextInt(25);
      } else {
         return !name.contains("lapis") && !name.contains("redstone") && !name.contains("coal") ? 24 + rng.nextInt(41) : 28 + rng.nextInt(37);
      }
   }

   public static List<ItemStack> rollBundle(ServerLevel level, BlockPos at, DungeonRarity rarity, long seed) {
      Random rng = new Random(level.getGameTime() ^ seed ^ at.asLong() ^ level.getRandom().nextLong());
      List<DungeonOrePool.Reward> enabled = new ArrayList<>();

      for (DungeonOrePool.Reward r : candidates()) {
         if (r.tier() <= rarity.ordinal()) {
            for (int weight = 0; weight < r.weight(); weight++) {
               enabled.add(r);
            }
         }
      }

      if (enabled.isEmpty()) {
         return List.of(new ItemStack(Items.RAW_IRON, 32));
      } else {
         int types = 3 + rng.nextInt(3);
         Set<Item> used = new HashSet<>();
         List<ItemStack> out = new ArrayList<>();
         if (rarity.ordinal() >= 2) {
            DungeonOrePool.Reward prize = resultPrecious(enabled, rng);
            if (prize != null) {
               used.add(prize.item());
               appendStacks(out, prize.item(), count(prize.name(), rarity, rng));
            }
         }

         int attempts = 0;

         while (used.size() < types && attempts++ < 80) {
            DungeonOrePool.Reward rx = enabled.get(rng.nextInt(enabled.size()));
            if (used.add(rx.item())) {
               appendStacks(out, rx.item(), count(rx.name(), rarity, rng));
            }
         }

         return out;
      }
   }

   private static DungeonOrePool.Reward resultPrecious(List<DungeonOrePool.Reward> enabled, Random rng) {
      List<DungeonOrePool.Reward> precious = new ArrayList<>();

      for (DungeonOrePool.Reward r : enabled) {
         if (r.item() == Items.RAW_GOLD || r.item() == Items.DIAMOND || r.item() == Items.LAPIS_LAZULI || r.item() == Items.EMERALD) {
            precious.add(r);
         }
      }

      return precious.isEmpty() ? null : precious.get(rng.nextInt(precious.size()));
   }

   private static void appendStacks(List<ItemStack> out, Item item, int amount) {
      int stackCap = Math.min(64, new ItemStack(item).getMaxStackSize());
      if (stackCap <= 0) {
         stackCap = 64;
      }

      while (amount > 0) {
         int stack = Math.min(stackCap, amount);
         out.add(new ItemStack(item, stack));
         amount -= stack;
      }
   }

   private record Reward(Item item, String name, int tier, int weight) {
   }
}
