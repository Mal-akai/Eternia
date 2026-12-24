package eternia.dragonkind;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Shares a flyer's roll so everyone nearby sees it. It is only a look: the roll itself never moves anyone on the server. */
record AirRoll(int player,float angle) implements CustomPacketPayload {
    static final Type<AirRoll> TYPE=new Type<>(Identifier.fromNamespaceAndPath(Dragonkind.ID,"air_roll"));
    static final StreamCodec<RegistryFriendlyByteBuf,AirRoll> CODEC=StreamCodec.composite(
        ByteBufCodecs.VAR_INT,AirRoll::player,ByteBufCodecs.FLOAT,AirRoll::angle,AirRoll::new);
    @Override public Type<AirRoll> type(){return TYPE;}

    /** The local player's own roll, on its way to the server. */
    record Mine(float angle) implements CustomPacketPayload {
        static final Type<Mine> TYPE=new Type<>(Identifier.fromNamespaceAndPath(Dragonkind.ID,"my_air_roll"));
        static final StreamCodec<RegistryFriendlyByteBuf,Mine> CODEC=StreamCodec.composite(ByteBufCodecs.FLOAT,Mine::angle,Mine::new);
        @Override public Type<Mine> type(){return TYPE;}
    }

    static void register(RegisterPayloadHandlersEvent event){
        event.registrar("55").playToServer(Mine.TYPE,Mine.CODEC,(msg,ctx)->{
            if(ctx.player() instanceof ServerPlayer p&&Float.isFinite(msg.angle)&&(msg.angle==0||WingFlap.eligible(p)))
                PacketDistributor.sendToPlayersTrackingEntity(p,new AirRoll(p.getId(),(float)FlightPath.delta(msg.angle)));
        });
        event.registrar("55").playToClient(TYPE,CODEC,(msg,ctx)->RollView.receive(ctx.player().level(),msg));
    }
}
