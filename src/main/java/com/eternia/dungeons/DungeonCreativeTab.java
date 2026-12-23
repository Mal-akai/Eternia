package com.eternia.dungeons;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class DungeonCreativeTab {
   public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "eternia_dungeons");
   public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register(
      "dungeon_keys",
      () -> CreativeModeTab.builder()
         .title(Component.translatable("itemGroup.eternia_dungeons"))
         .icon(() -> ((DungeonKeyItem)DungeonItems.LEGENDARY.get()).getDefaultInstance())
         .displayItems((parameters, output) -> {
            output.accept((ItemLike)DungeonItems.COMMON.get());
            output.accept((ItemLike)DungeonItems.UNCOMMON.get());
            output.accept((ItemLike)DungeonItems.RARE.get());
            output.accept((ItemLike)DungeonItems.EPIC.get());
            output.accept((ItemLike)DungeonItems.LEGENDARY.get());
            for (int part = 1; part <= 3; part++) output.accept(DungeonKeyFragmentItem.of(part));
         })
         .build()
   );

   private DungeonCreativeTab() {
   }
}
