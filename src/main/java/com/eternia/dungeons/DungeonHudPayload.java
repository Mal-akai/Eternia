package com.eternia.dungeons;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public record DungeonHudPayload(boolean active, int rarity, int seconds, int totalSeconds, int floor, int floors, boolean collapsing)
   implements CustomPacketPayload {
   public static final Type<DungeonHudPayload> TYPE = new Type(Identifier.fromNamespaceAndPath("eternia_dungeons", "dungeon_hud"));
   public static final StreamCodec<ByteBuf, DungeonHudPayload> STREAM_CODEC = StreamCodec.of(
      (buf, msg) -> {
         ByteBufCodecs.BOOL.encode(buf, msg.active());
         ByteBufCodecs.VAR_INT.encode(buf, msg.rarity());
         ByteBufCodecs.VAR_INT.encode(buf, msg.seconds());
         ByteBufCodecs.VAR_INT.encode(buf, msg.totalSeconds());
         ByteBufCodecs.VAR_INT.encode(buf, msg.floor());
         ByteBufCodecs.VAR_INT.encode(buf, msg.floors());
         ByteBufCodecs.BOOL.encode(buf, msg.collapsing());
      },
      buf -> new DungeonHudPayload(
         (Boolean)ByteBufCodecs.BOOL.decode(buf),
         (Integer)ByteBufCodecs.VAR_INT.decode(buf),
         (Integer)ByteBufCodecs.VAR_INT.decode(buf),
         (Integer)ByteBufCodecs.VAR_INT.decode(buf),
         (Integer)ByteBufCodecs.VAR_INT.decode(buf),
         (Integer)ByteBufCodecs.VAR_INT.decode(buf),
         (Boolean)ByteBufCodecs.BOOL.decode(buf)
      )
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
