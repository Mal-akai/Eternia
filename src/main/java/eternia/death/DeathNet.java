package eternia.death;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** What the body screen and the Soul Run's display are told, and what the player may ask. */
final class DeathNet {
    private DeathNet() {}
    /** Items shown on the screen, and bodies listed on it. */
    static final int SHOWN = 16, MOST = 20;

    /** {@code where}: "" in this world, else its name. {@code tries}: runs left before the body comes home by itself. {@code dead}: it lies in a dead zone, {@code spot} ("" in a dungeon). {@code dog}: seconds until a dog brings it. */
    record Body(int id, String where, int far, String how, int tao, int tries, List<ItemStack> items, int count, boolean dead, String spot, int dog) {
        static final StreamCodec<RegistryFriendlyByteBuf, Body> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Body::id, ByteBufCodecs.STRING_UTF8, Body::where, ByteBufCodecs.VAR_INT, Body::far, ByteBufCodecs.STRING_UTF8, Body::how,
            ByteBufCodecs.VAR_INT, Body::tao, ByteBufCodecs.VAR_INT, Body::tries, ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list(SHOWN)), Body::items, ByteBufCodecs.VAR_INT, Body::count, ByteBufCodecs.BOOL, Body::dead, ByteBufCodecs.STRING_UTF8, Body::spot, ByteBufCodecs.VAR_INT, Body::dog, Body::new);
    }
    /** {@code purse}: copper in the bank and on hand. {@code treats}: enough bones or meat for a dog. {@code choose}: the ghost stands at the body and has to say where to wake up. */
    record Open(List<Body> bodies, int purse, boolean treats, int streak, boolean choose) implements CustomPacketPayload {
        static final Type<Open> TYPE = new Type<>(Death.id("body"));
        static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.composite(Body.CODEC.apply(ByteBufCodecs.list(MOST)), Open::bodies, ByteBufCodecs.VAR_INT, Open::purse, ByteBufCodecs.BOOL, Open::treats, ByteBufCodecs.VAR_INT, Open::streak, ByteBufCodecs.BOOL, Open::choose, Open::new);
        @Override public Type<Open> type() { return TYPE; }
    }
    /** {@code phase}: 0 no run, 1 getting ready, 2 flying, 3 at the body. */
    record Hud(int phase, int count, int lights, float reaper, float body) implements CustomPacketPayload {
        static final Hud OFF = new Hud(0, 0, 0, 0, 0);
        static final Type<Hud> TYPE = new Type<>(Death.id("soul_run"));
        static final StreamCodec<RegistryFriendlyByteBuf, Hud> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Hud::phase, ByteBufCodecs.VAR_INT, Hud::count, ByteBufCodecs.VAR_INT, Hud::lights, ByteBufCodecs.FLOAT, Hud::reaper, ByteBufCodecs.FLOAT, Hud::body, Hud::new);
        @Override public Type<Hud> type() { return TYPE; }
    }

    /** The zone the player is in now. */
    static final int NO_BODY = 3, GAVE_UP = 8;
    record Here(int zone) implements CustomPacketPayload {
        static final Type<Here> TYPE = new Type<>(Death.id("death_zone"));
        static final StreamCodec<RegistryFriendlyByteBuf, Here> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Here::zone, Here::new);
        @Override public Type<Here> type() { return TYPE; }
    }

    static final int ASK = 0, RUN = 1, DOG = 2, HERE = 3, HOME = 4, BRIBE = 5;
    record Act(int what, int body) implements CustomPacketPayload {
        static final Type<Act> TYPE = new Type<>(Death.id("body_act"));
        static final StreamCodec<RegistryFriendlyByteBuf, Act> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Act::what, ByteBufCodecs.VAR_INT, Act::body, Act::new);
        @Override public Type<Act> type() { return TYPE; }
    }

    static boolean act(ServerPlayer p, Act a) {
        if (!p.isAlive()) return false;
        var b = Fallen.find(p, a.body);
        switch (a.what) {
            case ASK -> { if (!SoulRun.busy(p) || SoulRun.choosing(p)) Fallen.open(p); return true; }
            case RUN -> { return b != null && SoulRun.start(p, b); }
            case DOG, BRIBE -> {
                if (b == null || p.isSpectator() || eternia.creation.Creation.pending(p)) return false;
                return Dogs.send(p, b, a.what == BRIBE);
            }
            case HERE, HOME -> { return SoulRun.finish(p, a.what == HERE); }
            default -> { return false; }
        }
    }
}
