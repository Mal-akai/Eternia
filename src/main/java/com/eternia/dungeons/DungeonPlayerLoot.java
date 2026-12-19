package com.eternia.dungeons;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.LootParams.Builder;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public final class DungeonPlayerLoot {
   private DungeonPlayerLoot() {
   }

   public static List<ItemStack> roll(ServerLevel level, ResourceKey<LootTable> key, ServerPlayer owner, BlockPos chestPos, long seed, int slotCount) {
      if (owner == null) {
         throw new IllegalArgumentException("Missing activating player");
      } else if (slotCount >= 1 && slotCount <= 54) {
         LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
         ServerLevel originWorld = (ServerLevel)owner.level();
         LootParams params = new Builder(originWorld)
            .withParameter(LootContextParams.ORIGIN, owner.position())
            .withOptionalParameter(LootContextParams.THIS_ENTITY, owner)
            .withLuck(owner.getLuck())
            .create(LootContextParamSets.CHEST);
         SimpleContainer inventory = new SimpleContainer(slotCount);
         table.fill(inventory, params, seed);
         List<ItemStack> out = new ArrayList<>(slotCount);

         for (int slot = 0; slot < slotCount; slot++) {
            out.add(inventory.getItem(slot).copy());
         }

         return List.copyOf(out);
      } else {
         throw new IllegalArgumentException("Invalid loot container size");
      }
   }
}
