package com.eternia.dungeons;

import net.minecraft.world.item.Item.Properties;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister.Items;

public final class DungeonItems {
   public static final Items ITEMS = DeferredRegister.createItems("eternia_dungeons");
   public static final DeferredItem<DungeonKeyItem> COMMON = register("dungeon_key_common", DungeonRarity.COMMON);
   public static final DeferredItem<DungeonKeyItem> UNCOMMON = register("dungeon_key_uncommon", DungeonRarity.UNCOMMON);
   public static final DeferredItem<DungeonKeyItem> RARE = register("dungeon_key_rare", DungeonRarity.RARE);
   public static final DeferredItem<DungeonKeyItem> EPIC = register("dungeon_key_epic", DungeonRarity.EPIC);
   public static final DeferredItem<DungeonKeyItem> LEGENDARY = register("dungeon_key_legendary", DungeonRarity.LEGENDARY);

   private static DeferredItem<DungeonKeyItem> register(String id, DungeonRarity rarity) {
      return ITEMS.registerItem(id, props -> new DungeonKeyItem(rarity, props), () -> new Properties().stacksTo(1));
   }

   private DungeonItems() {
   }
}
