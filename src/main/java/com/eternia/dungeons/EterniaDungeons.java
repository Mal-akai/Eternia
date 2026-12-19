package com.eternia.dungeons;

import com.eternia.dungeons.client.ClientDungeonHud;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;

public final class EterniaDungeons {
   public static final String MOD_ID = "eternia_dungeons";

   public EterniaDungeons(IEventBus modBus) {
      DungeonBlocks.BLOCKS.register(modBus);
      DungeonItems.ITEMS.register(modBus);
      DungeonCreativeTab.TABS.register(modBus);
      modBus.addListener(DungeonNetworking::register);
      if (FMLEnvironment.getDist().isClient()) {
         modBus.addListener(ClientDungeonHud::register);
      }

      NeoForge.EVENT_BUS.addListener(DungeonCommands::register);
      NeoForge.EVENT_BUS.addListener(DungeonRuntime::tick);
      NeoForge.EVENT_BUS.addListener(DungeonRuntime::onServerStopped);
      NeoForge.EVENT_BUS.addListener(DungeonRuntime::onDeath);
      NeoForge.EVENT_BUS.addListener(DungeonRuntime::onDrops);
      NeoForge.EVENT_BUS.addListener(DungeonRuntime::onEntityTravel);
      NeoForge.EVENT_BUS.addListener(DungeonRuntime::onEntityJoin);
      NeoForge.EVENT_BUS.addListener(DungeonRuntime::onLogin);
      NeoForge.EVENT_BUS.addListener(DungeonRuntime::onRespawn);
      NeoForge.EVENT_BUS.addListener(DungeonRuntime::onBreak);
      NeoForge.EVENT_BUS.addListener(DungeonRuntime::onPlace);
      NeoForge.EVENT_BUS.addListener(DungeonRuntime::onExplosion);
   }
}
