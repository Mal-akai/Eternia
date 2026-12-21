package eternia.vfx;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Server → clients: a player's casting pose (Noxys 21 Dec: "abilities need some animation for the player like
 * moving arms"). Everyone who can see the caster, and the caster in third person, sees the arms move.
 */
public record CastPose(int entity, int kind, int millis) implements CustomPacketPayload {
    /** PUNCH: right fist thrown forward. THRUST: both palms pushed forward (spells, beams). RAISE: both arms up
     * (buffs on yourself). SLAM: arms up, then brought down hard (areas, ground). SPREAD: arms opened wide (allies, storms). */
    public static final int PUNCH = 0, THRUST = 1, RAISE = 2, SLAM = 3, SPREAD = 4;
    public static final Type<CastPose> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "cast_pose"));
    @Override public Type<CastPose> type() { return TYPE; }
    public static final StreamCodec<RegistryFriendlyByteBuf, CastPose> CODEC = StreamCodec.of(
        (b, c) -> { b.writeVarInt(c.entity); b.writeVarInt(c.kind); b.writeVarInt(c.millis); },
        b -> new CastPose(b.readVarInt(), b.readVarInt(), b.readVarInt()));

    public static void play(ServerPlayer p, int kind) {
        int ms = switch (kind) { case PUNCH -> 450; case SLAM -> 700; case SPREAD -> 900; default -> 600; };
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new CastPose(p.getId(), kind, ms));
        if (kind == PUNCH || kind == SLAM) p.swing(InteractionHand.MAIN_HAND, true); // vanilla swing as well
    }

    /** Picks a pose from how a move targets and what it costs. */
    public static int pick(String target, boolean physical, boolean aimedAtSomething) {
        return switch (target) {
            case "self" -> RAISE;
            case "allies" -> SPREAD;
            case "area" -> SLAM;
            case "cone" -> physical ? PUNCH : THRUST;
            case "aimed", "aimed_area" -> physical ? PUNCH : THRUST;
            default -> aimedAtSomething ? (physical ? PUNCH : THRUST) : RAISE;
        };
    }
}
