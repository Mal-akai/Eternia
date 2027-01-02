package eternia.text;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Brings a {@link Voice.Say} to a player's screen. */
public final class MessageNet {
    private MessageNet() {}

    public record Message(int voice, String sender, String title, Component text, String face) implements CustomPacketPayload {
        public static final Type<Message> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "message"));
        static final StreamCodec<RegistryFriendlyByteBuf, Message> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Message::voice, ByteBufCodecs.STRING_UTF8, Message::sender,
            ByteBufCodecs.STRING_UTF8, Message::title, ComponentSerialization.TRUSTED_STREAM_CODEC, Message::text, ByteBufCodecs.STRING_UTF8, Message::face, Message::new);
        @Override public Type<Message> type() { return TYPE; }
    }

    /** The player opened the page of old messages, so nobody has to tell them about it any more. */
    public record Opened() implements CustomPacketPayload {
        public static final Type<Opened> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "messages_opened"));
        static final StreamCodec<RegistryFriendlyByteBuf, Opened> CODEC = StreamCodec.unit(new Opened());
        @Override public Type<Opened> type() { return TYPE; }
    }

    public static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").playToClient(Message.TYPE, Message.CODEC, (m, c) -> Messages.receive(m))
            .playToServer(Opened.TYPE, Opened.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) eternia.fun.Coach.did(p, "messages"); }));
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) Messages.install(bus);
    }

    static void send(ServerPlayer p, Voice.Say s) {
        if (heard != null) heard.accept(p, s);
        SENT.merge(p.getUUID(), 1, Integer::sum);
        PacketDistributor.sendToPlayer(p, new Message(s.voice().ordinal(), s.sender(), s.title(), s.text(), s.face()));
    }
    private static final java.util.Map<java.util.UUID, Integer> SENT = new java.util.HashMap<>();
    /** How many messages this player got since the server started. */
    public static int count(ServerPlayer p) { return SENT.getOrDefault(p.getUUID(), 0); }
    /** For the launch tests: hears everything that is said, or null. */
    public static java.util.function.BiConsumer<ServerPlayer, Voice.Say> heard;
}
