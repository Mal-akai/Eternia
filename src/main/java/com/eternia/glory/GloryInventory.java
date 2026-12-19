package com.eternia.glory;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class GloryInventory {
   private static final int MAIN_INVENTORY_SIZE = 36;

   private GloryInventory() {
   }

   private static Item coin() {
      return (Item)GloryMod.GOD_COIN.get();
   }

   public static long count(ServerPlayer player) {
      Item coin = coin();
      Inventory inventory = player.getInventory();
      long result = 0L;

      for (int i = 0; i < inventory.getContainerSize(); i++) {
         ItemStack slot = inventory.getItem(i);
         if (slot.is(coin)) {
            result += slot.getCount();
         }
      }

      return result;
   }

   public static ItemStack[] snapshot(ServerPlayer player) {
      Inventory inv = player.getInventory();
      ItemStack[] saved = new ItemStack[inv.getContainerSize()];

      for (int i = 0; i < saved.length; i++) {
         saved[i] = inv.getItem(i).copy();
      }

      return saved;
   }

   public static void restore(ServerPlayer player, ItemStack[] before) {
      Inventory inv = player.getInventory();

      for (int i = 0; i < before.length; i++) {
         inv.setItem(i, before[i].copy());
      }

      changed(player);
   }

   public static void changed(ServerPlayer player) {
      player.getInventory().setChanged();
      player.inventoryMenu.broadcastChanges();
   }

   public static void remove(ServerPlayer player, long amount) {
      if (amount > 0L && count(player) >= amount) {
         Inventory inv = player.getInventory();
         Item coin = coin();
         long remaining = amount;

         for (int i = 0; i < inv.getContainerSize() && remaining > 0L; i++) {
            ItemStack slot = inv.getItem(i);
            if (slot.is(coin)) {
               int take = (int)Math.min((long)slot.getCount(), remaining);
               ItemStack remainder = slot.copy();
               remainder.shrink(take);
               inv.setItem(i, remainder);
               remaining -= take;
            }
         }

         if (remaining != 0L) {
            throw new IllegalStateException("Coin counts changed during deposit");
         }
      } else {
         throw new IllegalArgumentException("Insufficient God Coins");
      }
   }

   private static List<GloryInventory.Placement> plan(ServerPlayer player, long amount) {
      if (amount <= 0L) {
         return null;
      } else {
         Inventory inv = player.getInventory();
         ItemStack base = new ItemStack(coin());
         int size = Math.min(36, inv.getContainerSize());
         long remaining = amount;
         List<GloryInventory.Placement> placements = new ArrayList<>();

         for (int i = 0; i < size && remaining > 0L; i++) {
            ItemStack slot = inv.getItem(i);
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, base)) {
               int max = Math.min(slot.getMaxStackSize(), inv.getMaxStackSize());
               int free = Math.max(0, max - slot.getCount());
               int add = (int)Math.min((long)free, remaining);
               if (add > 0) {
                  placements.add(new GloryInventory.Placement(i, add, false));
                  remaining -= add;
               }
            }
         }

         int emptyMax = Math.min(base.getMaxStackSize(), inv.getMaxStackSize());

         for (int ix = 0; ix < size && remaining > 0L; ix++) {
            if (inv.getItem(ix).isEmpty()) {
               int add = (int)Math.min((long)emptyMax, remaining);
               if (add > 0) {
                  placements.add(new GloryInventory.Placement(ix, add, true));
                  remaining -= add;
               }
            }
         }

         return remaining == 0L ? placements : null;
      }
   }

   public static boolean canFit(ServerPlayer player, long amount) {
      return plan(player, amount) != null;
   }

   public static void insert(ServerPlayer player, long amount) {
      List<GloryInventory.Placement> placements = plan(player, amount);
      if (placements == null) {
         throw new IllegalArgumentException("Not enough empty inventory space");
      } else {
         Inventory inv = player.getInventory();
         ItemStack base = new ItemStack(coin());

         for (GloryInventory.Placement place : placements) {
            ItemStack existing = inv.getItem(place.slot());
            if (place.empty()) {
               if (!existing.isEmpty()) {
                  throw new IllegalStateException("Inventory changed during withdrawal");
               }
            } else if (!ItemStack.isSameItemSameComponents(existing, base)) {
               throw new IllegalStateException("Inventory changed during withdrawal");
            }
         }

         for (GloryInventory.Placement placex : placements) {
            ItemStack stack = placex.empty() ? new ItemStack(coin()) : inv.getItem(placex.slot()).copy();
            if (placex.empty()) {
               stack.setCount(placex.count());
            } else {
               stack.grow(placex.count());
            }

            inv.setItem(placex.slot(), stack);
         }
      }
   }

   private record Placement(int slot, int count, boolean empty) {
   }
}
