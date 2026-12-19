package com.eternia.dungeons;

import com.eternia.dungeons.client.ClientDungeonHud;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class DungeonNetworking {
   private DungeonNetworking() {
   }

   public static void register(RegisterPayloadHandlersEvent event) {
      event.registrar("1").playToClient(DungeonHudPayload.TYPE, DungeonHudPayload.STREAM_CODEC, DungeonNetworking::handle);
   }

   private static void handle(DungeonHudPayload data, IPayloadContext context) {
      if (FMLEnvironment.getDist().isClient()) {
         ClientDungeonHud.accept(data);
      }
   }
}
